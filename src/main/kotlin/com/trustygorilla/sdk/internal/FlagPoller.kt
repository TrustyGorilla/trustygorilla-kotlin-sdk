package com.trustygorilla.sdk.internal

import com.trustygorilla.sdk.TrustyGorillaConfig
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.logging.Level
import java.util.logging.Logger

/**
 * Polls the TrustyGorilla API at a fixed interval and keeps [FlagCache] up to date.
 *
 * The first fetch happens immediately on [start]; subsequent fetches occur every
 * [TrustyGorillaConfig.pollIntervalSeconds] seconds on a background daemon thread.
 */
class FlagPoller(
    private val config: TrustyGorillaConfig,
    private val client: ApiClient,
    private val cache: FlagCache,
) {
    private val log: Logger = Logger.getLogger(FlagPoller::class.java.name)

    private val scheduler: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor { runnable ->
        Thread(runnable, "tg-sdk-poller").also { it.isDaemon = true }
    }

    private var pollTask: ScheduledFuture<*>? = null

    /** Start polling: fetch immediately, then every [TrustyGorillaConfig.pollIntervalSeconds]. */
    fun start() {
        refresh()
        pollTask = scheduler.scheduleAtFixedRate(
            ::refresh,
            config.pollIntervalSeconds.toLong(),
            config.pollIntervalSeconds.toLong(),
            TimeUnit.SECONDS,
        )
    }

    /** Stop polling and shut down the background executor. */
    fun stop() {
        pollTask?.cancel(false)
        scheduler.shutdownNow()
    }

    private fun refresh() {
        try {
            val flags = client.fetchFlags()
            if (flags != null) {
                // null means 304 Not Modified — existing cache remains valid
                cache.update(flags)
            }
        } catch (e: Exception) {
            log.log(Level.WARNING, "[tg-sdk] flag refresh failed", e)
        }
    }
}
