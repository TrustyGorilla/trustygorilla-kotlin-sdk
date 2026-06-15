package com.trustygorilla.sdk

import com.trustygorilla.sdk.internal.ApiClient
import com.trustygorilla.sdk.internal.FlagCache
import com.trustygorilla.sdk.internal.FlagEvaluator
import com.trustygorilla.sdk.internal.FlagPoller
import com.trustygorilla.sdk.internal.RemoteFlag
import dev.openfeature.sdk.EvaluationContext
import dev.openfeature.sdk.FeatureProvider
import dev.openfeature.sdk.Metadata
import dev.openfeature.sdk.ProviderEvaluation
import dev.openfeature.sdk.Value
import dev.openfeature.sdk.exceptions.FlagNotFoundError
import dev.openfeature.sdk.exceptions.OpenFeatureError

/**
 * OpenFeature [FeatureProvider] implementation for TrustyGorilla.
 *
 * Usage:
 * ```kotlin
 * val config = TrustyGorillaConfig(apiKey = "tg_live_xxxx")
 * val provider = TrustyGorillaProvider(config)
 * OpenFeatureAPI.getInstance().setProviderAndWait(provider)
 * val client = OpenFeatureAPI.getInstance().getClient()
 *
 * val darkMode = client.getBooleanValue("dark_mode", false)
 * ```
 */
class TrustyGorillaProvider(config: TrustyGorillaConfig) : FeatureProvider {

    private val cache: FlagCache = FlagCache()
    private val evaluator: FlagEvaluator = FlagEvaluator()
    private val apiClient: ApiClient = ApiClient(config)
    private val poller: FlagPoller = FlagPoller(config, apiClient, cache)

    /** Returns a snapshot of all currently cached flags. Useful for bulk evaluation. */
    fun getAllFlags(): Map<String, RemoteFlag> = cache.all()

    override fun getMetadata(): Metadata = Metadata { PROVIDER_NAME }

    override fun initialize(evaluationContext: EvaluationContext?) {
        poller.start()
    }

    override fun shutdown() {
        poller.stop()
    }

    // ── Boolean ───────────────────────────────────────────────────────────────

    override fun getBooleanEvaluation(
        flagKey: String,
        defaultValue: Boolean,
        ctx: EvaluationContext?,
    ): ProviderEvaluation<Boolean> {
        val flag = resolve(flagKey)
        return ProviderEvaluation.builder<Boolean>()
            .value(evaluator.booleanValue(flag, defaultValue, ctx))
            .reason(evaluator.reasonFor(flag, ctx))
            .build()
    }

    // ── String ────────────────────────────────────────────────────────────────

    override fun getStringEvaluation(
        flagKey: String,
        defaultValue: String,
        ctx: EvaluationContext?,
    ): ProviderEvaluation<String> {
        val flag = resolve(flagKey)
        return ProviderEvaluation.builder<String>()
            .value(evaluator.stringValue(flag, defaultValue, ctx) ?: defaultValue)
            .reason(evaluator.reasonFor(flag, ctx))
            .build()
    }

    // ── Integer ───────────────────────────────────────────────────────────────

    override fun getIntegerEvaluation(
        flagKey: String,
        defaultValue: Int,
        ctx: EvaluationContext?,
    ): ProviderEvaluation<Int> {
        val flag = resolve(flagKey)
        return ProviderEvaluation.builder<Int>()
            .value(evaluator.intValue(flag, defaultValue, ctx) ?: defaultValue)
            .reason(evaluator.reasonFor(flag, ctx))
            .build()
    }

    // ── Double ────────────────────────────────────────────────────────────────

    override fun getDoubleEvaluation(
        flagKey: String,
        defaultValue: Double,
        ctx: EvaluationContext?,
    ): ProviderEvaluation<Double> {
        val flag = resolve(flagKey)
        return ProviderEvaluation.builder<Double>()
            .value(evaluator.doubleValue(flag, defaultValue, ctx) ?: defaultValue)
            .reason(evaluator.reasonFor(flag, ctx))
            .build()
    }

    // ── Object ────────────────────────────────────────────────────────────────

    override fun getObjectEvaluation(
        flagKey: String,
        defaultValue: Value,
        ctx: EvaluationContext?,
    ): ProviderEvaluation<Value> {
        val flag = resolve(flagKey)
        return ProviderEvaluation.builder<Value>()
            .value(evaluator.objectValue(flag, defaultValue, ctx) ?: defaultValue)
            .reason(evaluator.reasonFor(flag, ctx))
            .build()
    }

    // ── Private ───────────────────────────────────────────────────────────────

    @Throws(OpenFeatureError::class)
    private fun resolve(flagKey: String): RemoteFlag {
        return cache.get(flagKey) ?: throw FlagNotFoundError("Flag not found: $flagKey")
    }

    companion object {
        private const val PROVIDER_NAME = "TrustyGorilla"
    }
}
