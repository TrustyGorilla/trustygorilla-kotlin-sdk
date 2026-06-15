package com.trustygorilla.sdk

/**
 * Configuration for the TrustyGorilla Kotlin SDK.
 *
 * Usage:
 * ```
 * val config = TrustyGorillaConfig(
 *     apiKey = "eyJ...",
 *     apiUrl = "https://api.trustygorilla.com",
 *     pollIntervalSeconds = 30
 * )
 * ```
 */
data class TrustyGorillaConfig(
    val apiKey: String,
    val apiUrl: String = "https://api.trustygorilla.com",
    val pollIntervalSeconds: Int = 30,
) {
    init {
        require(apiKey.isNotEmpty()) { "apiKey is required" }
    }
}
