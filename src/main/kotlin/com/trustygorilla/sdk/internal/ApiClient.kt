package com.trustygorilla.sdk.internal

import com.fasterxml.jackson.databind.ObjectMapper
import com.trustygorilla.sdk.TrustyGorillaConfig
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.logging.Level
import java.util.logging.Logger

/**
 * HTTP client that fetches feature flags from the TrustyGorilla API.
 *
 * Supports conditional GET via ETag / If-None-Match to avoid redundant cache
 * updates when flags have not changed since the last poll.
 */
class ApiClient(private val config: TrustyGorillaConfig) {

    private val log: Logger = Logger.getLogger(ApiClient::class.java.name)

    private val http: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .build()

    private val mapper: ObjectMapper = ObjectMapper()

    /** ETag from the last successful 200 response — sent as If-None-Match on subsequent requests. */
    @Volatile
    private var lastETag: String? = null

    /**
     * Fetch all flags from GET /v1/flags.
     *
     * Returns:
     * - `null`          — server responded 304 Not Modified; existing cache is still valid
     * - empty list      — non-200/304 response (logged as warning)
     * - list of flags   — successful 200 response
     */
    fun fetchFlags(): List<RemoteFlag>? {
        return try {
            val reqBuilder = HttpRequest.newBuilder()
                .uri(URI.create("${config.apiUrl}/v1/flags"))
                .header("Authorization", "Bearer ${config.apiKey}")
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(10))
                .GET()

            lastETag?.let { reqBuilder.header("If-None-Match", it) }

            val res = http.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString())

            when (res.statusCode()) {
                304 -> {
                    // Nothing changed — keep existing cache
                    null
                }
                200 -> {
                    // Store ETag for next poll
                    res.headers().firstValue("ETag").ifPresent { lastETag = it }

                    val root = mapper.readTree(res.body())
                    val flagsNode = root.path("flags")

                    val result = mutableListOf<RemoteFlag>()
                    flagsNode.fields().forEach { (mapKey, flagNode) ->
                        try {
                            val flag = mapper.treeToValue(flagNode, RemoteFlag::class.java)
                            flag.key = mapKey
                            result.add(flag)
                        } catch (e: Exception) {
                            log.warning("[tg-sdk] failed to parse flag: $mapKey")
                        }
                    }
                    result
                }
                else -> {
                    log.warning("[tg-sdk] fetchFlags returned ${res.statusCode()}: ${res.body()}")
                    emptyList()
                }
            }
        } catch (e: Exception) {
            log.log(Level.WARNING, "[tg-sdk] fetchFlags failed", e)
            emptyList()
        }
    }
}
