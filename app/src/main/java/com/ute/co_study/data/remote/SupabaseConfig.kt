package com.ute.co_study.data.remote

import com.ute.co_study.BuildConfig

data class SupabaseConfig(
    val rawUrl: String,
    val rawAnonKey: String
) {
    val baseUrl: String = rawUrl.trim().trimEnd('/')
    val apiKey: String = rawAnonKey.trim()

    val isConfigured: Boolean =
        (baseUrl.startsWith("https://") || baseUrl.startsWith("http://")) &&
            !baseUrl.contains("YOUR_PROJECT_REF", ignoreCase = true) &&
            apiKey.isNotBlank() &&
            !apiKey.contains("YOUR_SUPABASE", ignoreCase = true)

    val retrofitBaseUrl: String
        get() = "$baseUrl/"

    val storagePublicBaseUrl: String
        get() = "$baseUrl/storage/v1/object/public/$STORAGE_BUCKET"

    val realtimeWebSocketUrl: String
        get() {
            val wsBase = when {
                baseUrl.startsWith("https://") -> "wss://${baseUrl.removePrefix("https://")}"
                baseUrl.startsWith("http://") -> "ws://${baseUrl.removePrefix("http://")}"
                else -> baseUrl
            }
            return "$wsBase/realtime/v1/websocket?apikey=$apiKey&vsn=1.0.0"
        }

    val projectHost: String
        get() = baseUrl.removePrefix("https://").removePrefix("http://").substringBefore("/")

    companion object {
        const val STORAGE_BUCKET = "costudy-media"

        fun fromBuildConfig(): SupabaseConfig {
            return SupabaseConfig(
                rawUrl = BuildConfig.SUPABASE_URL,
                rawAnonKey = BuildConfig.SUPABASE_ANON_KEY
            )
        }
    }
}
