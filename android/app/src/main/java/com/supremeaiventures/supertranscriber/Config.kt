package com.supremeaiventures.supertranscriber

data class RuntimeConfig(
    val apiBaseUrl: String,
    val awsRegion: String,
    val cognitoClientId: String,
) {
    fun validate() {
        val missing = buildList {
            if (apiBaseUrl.isBlank()) add("SUPER_TRANSCRIBER_API_BASE_URL")
            if (awsRegion.isBlank()) add("SUPER_TRANSCRIBER_AWS_REGION")
            if (cognitoClientId.isBlank()) add("SUPER_TRANSCRIBER_COGNITO_CLIENT_ID")
        }

        if (missing.isNotEmpty()) {
            throw ConfigException("Missing Android configuration: ${missing.joinToString(", ")}.")
        }
    }

    val normalizedApiBaseUrl: String
        get() = apiBaseUrl.trimEnd('/')
}

class ConfigException(message: String) : Exception(message)

val runtimeConfig = RuntimeConfig(
    apiBaseUrl = BuildConfig.API_BASE_URL,
    awsRegion = BuildConfig.AWS_REGION,
    cognitoClientId = BuildConfig.COGNITO_CLIENT_ID,
)
