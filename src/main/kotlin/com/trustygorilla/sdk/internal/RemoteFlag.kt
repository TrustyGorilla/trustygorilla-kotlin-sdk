package com.trustygorilla.sdk.internal

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.databind.JsonNode

/**
 * Represents a feature flag definition received from the TrustyGorilla API.
 *
 * The [key] field is populated from the JSON map key after parsing — it is NOT
 * present in the individual flag JSON body.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
data class RemoteFlag(
    // Set from the map key after parsing — not present in the JSON body
    var key: String = "",

    @JsonProperty("enabled")
    val enabled: Boolean = false,

    @JsonProperty("strategy")
    val strategy: String? = null,   // "boolean" | "percentage" | "value"

    @JsonProperty("description")
    val description: String? = null,

    @JsonProperty("tags")
    val tags: List<String>? = null,

    @JsonProperty("rollout")
    val rollout: Int? = null,       // 0-100, used when strategy=percentage

    @JsonProperty("value")
    val value: JsonNode? = null,    // JSON value returned when flag is on

    @JsonProperty("fallback_value")
    val fallbackValue: JsonNode? = null, // JSON value returned when flag is off

    @JsonProperty("targeting_rules")
    val targetingRules: JsonNode? = null,

    @JsonProperty("variants")
    val variants: JsonNode? = null,
)
