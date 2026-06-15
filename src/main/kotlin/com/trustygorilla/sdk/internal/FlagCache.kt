package com.trustygorilla.sdk.internal

import java.util.concurrent.ConcurrentHashMap

/**
 * Thread-safe in-memory cache of feature flags.
 *
 * The entire cache is replaced atomically on each successful non-304 fetch.
 */
class FlagCache {

    @Volatile
    private var flags: ConcurrentHashMap<String, RemoteFlag> = ConcurrentHashMap()

    /**
     * Atomically replace the full cache contents with [incoming].
     * Called on every successful (non-304) poll response.
     */
    fun update(incoming: List<RemoteFlag>) {
        val next = ConcurrentHashMap<String, RemoteFlag>(incoming.size)
        for (flag in incoming) {
            next[flag.key] = flag
        }
        flags = next
    }

    /** Returns the flag for [key], or null if not found. */
    fun get(key: String): RemoteFlag? = flags[key]

    /** Returns an unmodifiable snapshot of the entire cache. */
    fun all(): Map<String, RemoteFlag> = HashMap(flags)

    /** Returns true if the cache contains no flags. */
    fun isEmpty(): Boolean = flags.isEmpty()
}
