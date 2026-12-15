package com.anfaro.courier.core.network

data class ApiConfig(
    val defaultBaseUrl: String,
    val isDebug: Boolean,
) {
    companion object {
        fun create(): ApiConfig = ApiConfig(
            defaultBaseUrl = normalizeBaseUrl(BuildConfig.DEFAULT_API_BASE_URL),
            isDebug = BuildConfig.DEBUG,
        )

        fun normalizeBaseUrl(raw: String): String {
            val trimmed = raw.trim()
            require(trimmed.isNotEmpty()) { "Server URL must not be empty" }
            val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "https://$trimmed"
            }
            return withScheme.trimEnd('/') + "/"
        }
    }
}
