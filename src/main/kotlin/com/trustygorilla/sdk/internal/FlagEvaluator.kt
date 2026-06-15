package com.trustygorilla.sdk.internal

import com.fasterxml.jackson.databind.JsonNode
import dev.openfeature.sdk.EvaluationContext
import dev.openfeature.sdk.Reason
import dev.openfeature.sdk.Value
import java.nio.charset.StandardCharsets

/**
 * Evaluates a [RemoteFlag] against an [EvaluationContext].
 *
 * Supports strategies: "boolean", "percentage", "value".
 * Percentage rollout uses FNV-1a 32-bit hashing for deterministic bucketing.
 */
class FlagEvaluator {

    /**
     * Returns `true` if the flag is enabled for the given context.
     *
     * - If the flag is disabled globally, returns `false`.
     * - If strategy is "percentage", performs FNV-1a bucketing on
     *   `"<flagKey>:<targetingKey>"` and compares against [RemoteFlag.rollout].
     * - Otherwise returns `true` (the flag is unconditionally on).
     */
    fun isEnabled(flag: RemoteFlag, ctx: EvaluationContext?): Boolean {
        if (!flag.enabled) return false

        if (flag.strategy == "percentage" && flag.rollout != null) {
            val targetingKey = ctx?.targetingKey ?: ""
            return bucket(flag.key, targetingKey) < flag.rollout
        }

        return true
    }

    /** Returns the OpenFeature reason string for this flag evaluation. */
    fun reasonFor(flag: RemoteFlag, @Suppress("UNUSED_PARAMETER") ctx: EvaluationContext?): String {
        if (!flag.enabled) return Reason.DISABLED.name
        if (flag.strategy == "percentage") return Reason.SPLIT.name
        return Reason.STATIC.name
    }

    // ── Typed value extractors ─────────────────────────────────────────────────

    fun booleanValue(flag: RemoteFlag, defaultValue: Boolean, ctx: EvaluationContext?): Boolean {
        val on = isEnabled(flag, ctx)
        val node = if (on) flag.value else flag.fallbackValue
        if (node != null && node.isBoolean) return node.booleanValue()
        return on
    }

    fun stringValue(flag: RemoteFlag, defaultValue: String?, ctx: EvaluationContext?): String? {
        val node = valueNode(flag, ctx) ?: return defaultValue
        return if (node.isTextual) node.textValue() else node.toString()
    }

    fun intValue(flag: RemoteFlag, defaultValue: Int?, ctx: EvaluationContext?): Int? {
        val node = valueNode(flag, ctx) ?: return defaultValue
        if (!node.isNumber) return defaultValue
        return node.intValue()
    }

    fun doubleValue(flag: RemoteFlag, defaultValue: Double?, ctx: EvaluationContext?): Double? {
        val node = valueNode(flag, ctx) ?: return defaultValue
        if (!node.isNumber) return defaultValue
        return node.doubleValue()
    }

    fun objectValue(flag: RemoteFlag, defaultValue: Value?, ctx: EvaluationContext?): Value? {
        val node = valueNode(flag, ctx) ?: return defaultValue
        return jsonNodeToValue(node)
    }

    // ── Private helpers ────────────────────────────────────────────────────────

    private fun valueNode(flag: RemoteFlag, ctx: EvaluationContext?): JsonNode? =
        if (isEnabled(flag, ctx)) flag.value else flag.fallbackValue

    /**
     * FNV-1a 32-bit hash bucketing for deterministic percentage rollout.
     * Returns a value in [0, 100).
     */
    private fun bucket(flagKey: String, targetingKey: String?): Int {
        val seed = "$flagKey:${targetingKey ?: ""}"
        var hash = 0x811c9dc5L
        for (b in seed.toByteArray(StandardCharsets.UTF_8)) {
            hash = hash xor (b.toLong() and 0xFFL)
            hash = (hash * 0x01000193L) and 0xFFFFFFFFL
        }
        return (hash % 100).toInt()
    }

    private fun jsonNodeToValue(node: JsonNode): Value = when {
        node.isBoolean -> Value(node.booleanValue())
        node.isInt     -> Value(node.intValue())
        node.isDouble || node.isFloat -> Value(node.doubleValue())
        node.isTextual -> Value(node.textValue())
        node.isNull    -> Value()
        else           -> Value(node.toString())
    }
}
