package com.supremeaiventures.supertranscriber

import android.content.Context
import android.provider.OpenableColumns
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AudioInspector {
    suspend fun inspect(context: Context, uri: Uri): SelectedAudio = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val metadata = resolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                (if (nameIndex >= 0) cursor.getString(nameIndex) else null) to
                    (if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) cursor.getLong(sizeIndex) else -1L)
            } else {
                null
            }
        }

        val name = metadata?.first?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment.orEmpty()
        val sizeBytes = metadata?.second ?: -1L
        val extension = AudioRules.extensionFor(name)
            ?: throw AudioValidationException("Only .mp3 and .m4a files are supported.")

        if (sizeBytes <= 0L) {
            throw AudioValidationException("Unable to determine the selected file size.")
        }
        if (sizeBytes > AudioRules.maxFileSizeBytes) {
            throw AudioValidationException("The selected file exceeds the 200MB limit.")
        }

        val header = ByteArray(12)
        val bytesRead = resolver.openInputStream(uri)?.use { input ->
            var offset = 0
            while (offset < header.size) {
                val read = input.read(header, offset, header.size - offset)
                if (read <= 0) break
                offset += read
            }
            offset
        } ?: throw AudioValidationException("Unable to read the selected audio file.")

        if (!AudioRules.headerLooksValid(extension, header.copyOf(bytesRead))) {
            throw AudioValidationException("The file header does not look like a valid ${extension.uppercase()}.")
        }

        val durationMs = readDurationMillis(context, uri)
        if (durationMs <= 0L) {
            throw AudioValidationException("Unable to determine the duration of this audio file.")
        }

        SelectedAudio(
            uri = uri,
            name = name,
            sizeBytes = sizeBytes,
            extension = extension,
            contentType = AudioRules.contentTypeFor(extension),
            durationSeconds = ((durationMs + 500L) / 1000L).toInt(),
        )
    }

    private fun readDurationMillis(context: Context, uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?: 0L
        } catch (_: RuntimeException) {
            0L
        } finally {
            retriever.release()
        }
    }
}

class AudioValidationException(message: String) : Exception(message)
