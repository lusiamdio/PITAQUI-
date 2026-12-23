package com.example.config

import com.example.BuildConfig

/**
 * Typed access to BuildConfig values injected by the Secrets Gradle Plugin from .env / .env.example.
 * Filters out blank values and placeholder defaults so features can gracefully check availability.
 */
object RuntimeConfig {
    val mapsApiKey: String
        get() = BuildConfig.MAPS_API_KEY.takeIf {
            it.isNotBlank() && !it.endsWith("_PLACEHOLDER") && !it.endsWith("_DEFAULT_VALUE")
        }.orEmpty()

    val hasMapsApiKey: Boolean
        get() = mapsApiKey.isNotEmpty()

    val apiBaseUrl: String
        get() = BuildConfig.PITAQUI_API_BASE_URL.trim()

    val webSocketUrl: String
        get() = BuildConfig.PITAQUI_WS_URL.trim()
}
