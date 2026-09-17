package com.supremeaiventures.supertranscriber

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class CognitoClient(private val config: RuntimeConfig) {
    suspend fun login(email: String, password: String): AuthSession = withContext(Dispatchers.IO) {
        val response = post(
            target = "InitiateAuth",
            body = JSONObject()
                .put("AuthFlow", "USER_PASSWORD_AUTH")
                .put(
                    "AuthParameters",
                    JSONObject()
                        .put("PASSWORD", password)
                        .put("USERNAME", email),
                )
                .put("ClientId", config.cognitoClientId),
        )
        sessionFromResponse(email, response)
    }

    suspend fun register(email: String, password: String) = withContext(Dispatchers.IO) {
        post(
            target = "SignUp",
            body = JSONObject()
                .put("ClientId", config.cognitoClientId)
                .put("Password", password)
                .put("Username", email)
                .put(
                    "UserAttributes",
                    org.json.JSONArray().put(
                        JSONObject()
                            .put("Name", "email")
                            .put("Value", email),
                    ),
                ),
        )
    }

    suspend fun verify(email: String, code: String) = withContext(Dispatchers.IO) {
        post(
            target = "ConfirmSignUp",
            body = JSONObject()
                .put("ClientId", config.cognitoClientId)
                .put("ConfirmationCode", code)
                .put("Username", email),
        )
    }

    suspend fun refresh(session: AuthSession): AuthSession = withContext(Dispatchers.IO) {
        if (session.refreshToken.isBlank()) {
            throw CognitoException("Your session has expired.")
        }

        val response = post(
            target = "InitiateAuth",
            body = JSONObject()
                .put("AuthFlow", "REFRESH_TOKEN_AUTH")
                .put(
                    "AuthParameters",
                    JSONObject().put("REFRESH_TOKEN", session.refreshToken),
                )
                .put("ClientId", config.cognitoClientId),
        )
        sessionFromResponse(session.email, response).copy(refreshToken = session.refreshToken)
    }

    suspend fun logout(session: AuthSession) = withContext(Dispatchers.IO) {
        post(
            target = "GlobalSignOut",
            body = JSONObject().put("AccessToken", session.accessToken),
        )
    }

    private fun post(target: String, body: JSONObject): JSONObject {
        config.validate()

        val connection = (URL("https://cognito-idp.${config.awsRegion}.amazonaws.com/").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("Content-Type", "application/x-amz-json-1.1")
            setRequestProperty("X-Amz-Target", "AWSCognitoIdentityProviderService.$target")
        }

        return try {
            connection.outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(body.toString())
            }

            val responseBody = readResponseBody(connection)
            val responseJson = JSONObject(responseBody.ifBlank { "{}" })
            if (connection.responseCode !in 200..299) {
                throw CognitoException(
                    responseJson.optString("message")
                        .ifBlank { responseJson.optString("__type") }
                        .ifBlank { "Cognito request failed." },
                )
            }
            responseJson
        } finally {
            connection.disconnect()
        }
    }

    private fun sessionFromResponse(email: String, response: JSONObject): AuthSession {
        val result = response.optJSONObject("AuthenticationResult")
            ?: throw CognitoException("Cognito did not return a usable session.")
        val accessToken = result.optString("AccessToken")
        val idToken = result.optString("IdToken")
        if (accessToken.isBlank() || idToken.isBlank()) {
            throw CognitoException("Cognito did not return a usable session.")
        }

        return AuthSession(
            accessToken = accessToken,
            idToken = idToken,
            refreshToken = result.optString("RefreshToken"),
            email = email,
        )
    }
}

private fun readResponseBody(connection: HttpURLConnection): String {
    val stream = if (connection.responseCode in 200..299) {
        connection.inputStream
    } else {
        connection.errorStream ?: connection.inputStream
    }
    return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
}

class CognitoException(message: String) : Exception(message)
