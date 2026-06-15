package com.trustygorilla.sdk

import com.fasterxml.jackson.databind.ObjectMapper
import com.trustygorilla.sdk.internal.FlagEvaluator
import com.trustygorilla.sdk.internal.RemoteFlag
import dev.openfeature.sdk.ImmutableContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class FlagEvaluatorTest {

    private lateinit var evaluator: FlagEvaluator
    private lateinit var mapper: ObjectMapper

    @BeforeEach
    fun setUp() {
        evaluator = FlagEvaluator()
        mapper = ObjectMapper()
    }

    @Test
    fun `disabled flag returns false`() {
        val flag = makeFlag(enabled = false, strategy = "boolean", rollout = null)
        assertFalse(evaluator.isEnabled(flag, null))
    }

    @Test
    fun `enabled boolean flag returns true`() {
        val flag = makeFlag(enabled = true, strategy = "boolean", rollout = null)
        assertTrue(evaluator.isEnabled(flag, null))
    }

    @Test
    fun `percentage rollout zero percent always off`() {
        val flag = makeFlag(enabled = true, strategy = "percentage", rollout = 0)
        val ctx = ImmutableContext("user-123")
        assertFalse(evaluator.isEnabled(flag, ctx))
    }

    @Test
    fun `percentage rollout hundred percent always on`() {
        val flag = makeFlag(enabled = true, strategy = "percentage", rollout = 100)
        val ctx = ImmutableContext("user-abc")
        assertTrue(evaluator.isEnabled(flag, ctx))
    }

    @Test
    fun `percentage rollout is deterministic`() {
        val flag = makeFlag(enabled = true, strategy = "percentage", rollout = 50)
        val ctx = ImmutableContext("user-xyz")
        val first = evaluator.isEnabled(flag, ctx)
        val second = evaluator.isEnabled(flag, ctx)
        assertEquals(first, second)
    }

    @Test
    fun `string value returns value when enabled`() {
        val flag = makeFlag(enabled = true, strategy = "value", rollout = null).copy(
            value = mapper.readTree("\"blue\""),
            fallbackValue = mapper.readTree("\"red\""),
        )
        assertEquals("blue", evaluator.stringValue(flag, "default", null))
    }

    @Test
    fun `string value returns fallback when disabled`() {
        val flag = makeFlag(enabled = false, strategy = "value", rollout = null).copy(
            value = mapper.readTree("\"blue\""),
            fallbackValue = mapper.readTree("\"red\""),
        )
        assertEquals("red", evaluator.stringValue(flag, "default", null))
    }

    @Test
    fun `int value returns default when no value node`() {
        val flag = makeFlag(enabled = true, strategy = "boolean", rollout = null)
        assertEquals(42, evaluator.intValue(flag, 42, null))
    }

    @Test
    fun `boolean value returns value node when present`() {
        val flag = makeFlag(enabled = true, strategy = "boolean", rollout = null).copy(
            value = mapper.readTree("true"),
        )
        assertTrue(evaluator.booleanValue(flag, false, null))
    }

    @Test
    fun `boolean value falls back to enabled state when no boolean node`() {
        val flag = makeFlag(enabled = true, strategy = "boolean", rollout = null)
        assertTrue(evaluator.booleanValue(flag, false, null))
    }

    @Test
    fun `double value returns number node`() {
        val flag = makeFlag(enabled = true, strategy = "value", rollout = null).copy(
            value = mapper.readTree("3.14"),
        )
        assertEquals(3.14, evaluator.doubleValue(flag, 0.0, null)!!, 0.001)
    }

    @Test
    fun `double value returns default when no value node`() {
        val flag = makeFlag(enabled = true, strategy = "boolean", rollout = null)
        assertEquals(1.5, evaluator.doubleValue(flag, 1.5, null))
    }

    @Test
    fun `reason for disabled flag is DISABLED`() {
        val flag = makeFlag(enabled = false, strategy = "boolean", rollout = null)
        assertEquals("DISABLED", evaluator.reasonFor(flag, null))
    }

    @Test
    fun `reason for percentage flag is SPLIT`() {
        val flag = makeFlag(enabled = true, strategy = "percentage", rollout = 50)
        assertEquals("SPLIT", evaluator.reasonFor(flag, null))
    }

    @Test
    fun `reason for static flag is STATIC`() {
        val flag = makeFlag(enabled = true, strategy = "boolean", rollout = null)
        assertEquals("STATIC", evaluator.reasonFor(flag, null))
    }

    @Test
    fun `string value returns null default when no value`() {
        val flag = makeFlag(enabled = true, strategy = "boolean", rollout = null)
        assertNull(evaluator.stringValue(flag, null, null))
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private fun makeFlag(enabled: Boolean, strategy: String, rollout: Int?): RemoteFlag =
        RemoteFlag(
            key = "test_flag",
            enabled = enabled,
            strategy = strategy,
            rollout = rollout,
        )
}
