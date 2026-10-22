package com.linkdeck.android.core.cleaner

/** Matches the validated rules generated from src/main/url-rules/tracking-rules.json. */
internal object BuiltInTrackingRules {
    private val rulesByParameter = GeneratedTrackingRules.rules
        .flatMap { rule -> rule.parameters.map { it to rule } }
        .groupBy({ it.first }, { it.second })
    private val prefixRules = GeneratedTrackingRules.rules.filter { it.prefixes.isNotEmpty() }

    fun matches(key: String, host: String, path: String): Boolean =
        rulesByParameter[key].orEmpty().any { it.appliesTo(host, path) } ||
            prefixRules.any { rule ->
                rule.prefixes.any(key::startsWith) && rule.appliesTo(host, path)
            }
}
