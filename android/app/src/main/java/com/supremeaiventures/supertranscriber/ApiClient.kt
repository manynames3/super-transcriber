package com.supremeaiventures.supertranscriber

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class ApiClient(
    private val config: RuntimeConfig,
    private val cognito: CognitoClient,
    private val sessionProvider: () -> AuthSession?,
    private val sessionUpdater: (AuthSession) -> Unit,
    private val onSessionExpired: () -> Unit,
) {
    private val refreshMutex = Mutex()

    suspend fun requestUploadUrl(extension: String): UploadTarget {
        val response = request(
            path = "/upload-url",
            method = "POST",
            body = JSONObject().put("fileExtension", extension),
        )
        return UploadTarget(
            jobId = response.optString("jobId"),
            presignedUrl = response.optString("presignedUrl"),
            s3Key = response.optString("s3Key"),
        ).also {
            if (it.jobId.isBlank() || it.presignedUrl.isBlank() || it.s3Key.isBlank()) {
                throw ApiException(200, "INVALID_UPLOAD_TARGET", "The API returned an incomplete upload target.")
            }
        }
    }

    suspend fun startTranscription(audio: SelectedAudio, s3Key: String): String {
        val response = request(
            path = "/transcribe",
            method = "POST",
            body = JSONObject()
                .put("durationSeconds", audio.durationSeconds)
                .put("fileName", audio.name)
                .put("s3Key", s3Key)
                .put("speakerCount", 2),
        )
        return response.optString("jobId").ifBlank {
            throw ApiException(200, "INVALID_TRANSCRIPTION_RESPONSE", "The API did not return a job ID.")
        }
    }

    suspend fun startTranscription(
        fileName: String,
        durationSeconds: Int,
        s3Key: String,
    ): String {
        val response = request(
            path = "/transcribe",
            method = "POST",
            body = JSONObject()
                .put("durationSeconds", durationSeconds)
                .put("fileName", fileName)
                .put("s3Key", s3Key)
                .put("speakerCount", 2),
        )
        return response.optString("jobId").ifBlank {
            throw ApiException(200, "INVALID_TRANSCRIPTION_RESPONSE", "The API did not return a job ID.")
        }
    }

    suspend fun listJobs(cursor: String? = null): JobsPage {
        val query = buildString {
            append("?limit=20")
            if (!cursor.isNullOrBlank()) {
                append("&cursor=")
                append(URLEncoder.encode(cursor, Charsets.UTF_8.name()))
            }
        }
        val response = request("/jobs$query")
        val items = response.optJSONArray("items") ?: JSONArray()
        return JobsPage(
            items = buildList {
                for (index in 0 until items.length()) {
                    items.optJSONObject(index)?.let { add(parseJobSummary(it)) }
                }
            },
            nextCursor = response.optString("nextCursor").takeIf { it.isNotBlank() && it != "null" },
        )
    }

    suspend fun getJob(jobId: String): JobDetail {
        val response = request("/job/$jobId")
        return JobDetail(
            summary = parseJobSummary(response),
            rawTranscript = response.opt("rawTranscript")?.takeUnless { it == JSONObject.NULL }?.toString(),
            s3Key = response.optString("s3Key"),
            transcriptText = response.optString("transcriptText").takeIf { it.isNotBlank() },
        )
    }

    suspend fun deleteJob(jobId: String) {
        request("/job/$jobId", method = "DELETE")
    }

    private suspend fun request(
        path: String,
        method: String = "GET",
        body: JSONObject? = null,
        retryOnUnauthorized: Boolean = true,
    ): JSONObject {
        config.validate()
        val response = execute(path, method, body)

        if (response.statusCode == HttpURLConnection.HTTP_UNAUTHORIZED && retryOnUnauthorized) {
            try {
                refreshSession()
            } catch (error: Exception) {
                onSessionExpired()
                throw error
            }
            return request(path, method, body, retryOnUnauthorized = false)
        }

        if (response.statusCode !in 200..299) {
            throw response.toApiException()
        }

        return JSONObject(response.body.ifBlank { "{}" })
    }

    private suspend fun refreshSession() {
        val current = sessionProvider() ?: throw SessionExpiredException("Your session has expired.")
        refreshMutex.withLock {
            val latest = sessionProvider()
            if (latest != null && latest.accessToken != current.accessToken) {
                return@withLock
            }
            sessionUpdater(cognito.refresh(current))
        }
    }

    private suspend fun execute(path: String, method: String, body: JSONObject?): HttpResponse = withContext(Dispatchers.IO) {
        val session = sessionProvider()
        val connection = (URL("${config.normalizedApiBaseUrl}$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            doInput = true
            connectTimeout = 15_000
            readTimeout = 60_000
            setRequestProperty("Accept", "application/json")
            if (session?.accessToken?.isNotBlank() == true) {
                setRequestProperty("Authorization", "Bearer ${session.accessToken}")
            }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
        }

        try {
            if (body != null) {
                connection.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write(body.toString())
                }
            }
            val statusCode = connection.responseCode
            HttpResponse(statusCode, readApiBody(connection))
        } finally {
            connection.disconnect()
        }
    }

    private fun parseJobSummary(json: JSONObject): JobSummary {
        return JobSummary(
            createdAt = json.optString("createdAt"),
            durationSeconds = json.optInt("durationSeconds", 0),
            failureReason = json.optString("failureReason"),
            fileName = json.optString("fileName", "Untitled audio"),
            jobId = json.optString("jobId"),
            status = JobStatus.from(json.optString("status")),
            updatedAt = json.optString("updatedAt"),
            wordCount = json.optInt("wordCount", 0),
        )
    }
}

class S3Uploader(private val context: Context) {
    suspend fun upload(
        audio: SelectedAudio,
        presignedUrl: String,
        onProgress: (Int) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(audio.uri)
            ?: throw ApiException(0, "FILE_READ_ERROR", "Unable to read the selected audio file.")
        val connection = (URL(presignedUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "PUT"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 120_000
            setFixedLengthStreamingMode(audio.sizeBytes)
            setRequestProperty("Content-Type", audio.contentType)
        }

        input.use { source ->
            try {
                connection.outputStream.buffered().use { destination ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var uploaded = 0L
                    while (true) {
                        val read = source.read(buffer)
                        if (read <= 0) break
                        destination.write(buffer, 0, read)
                        uploaded += read
                        onProgress(((uploaded * 100L) / audio.sizeBytes).toInt().coerceIn(0, 100))
                    }
                }
                val responseCode = connection.responseCode
                if (responseCode !in 200..299) {
                    throw ApiException(responseCode, "S3_UPLOAD_ERROR", "S3 rejected the upload (HTTP $responseCode).")
                }
            } finally {
                connection.disconnect()
            }
        }
    }
}

private data class HttpResponse(
    val statusCode: Int,
    val body: String,
) {
    fun toApiException(): ApiException {
        val json = runCatching { JSONObject(body) }.getOrNull()
        val message = json?.optString("error").orEmpty()
            .ifBlank { "Request failed with HTTP $statusCode." }
        val code = json?.optString("code").orEmpty().ifBlank { "HTTP_$statusCode" }
        return ApiException(statusCode, code, message)
    }
}

private fun readApiBody(connection: HttpURLConnection): String {
    val stream = try {
        if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
    } catch (_: Exception) {
        null
    }
    return stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
}

class ApiException(
    val statusCode: Int,
    val code: String,
    message: String,
) : Exception(message)

class SessionExpiredException(message: String) : Exception(message)
