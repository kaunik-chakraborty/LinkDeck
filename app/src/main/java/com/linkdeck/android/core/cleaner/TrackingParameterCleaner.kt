package com.linkdeck.android.core.cleaner

import com.linkdeck.android.core.cleaner.rules.CustomParameterRule
import com.linkdeck.android.core.cleaner.rules.CustomRuleEvaluator
import com.linkdeck.android.core.cleaner.rules.RuleDecision
import com.linkdeck.android.core.model.SanitizedLink
import java.net.URI
import java.net.URISyntaxException
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale

data class CleanResult(
    val originalLink: SanitizedLink,
    val cleanedLink: SanitizedLink,
    val removedParams: List<String>
) {
    val hasRemovedParams: Boolean get() = removedParams.isNotEmpty()
}

/** Removes recognized query fields without re-encoding the remaining URL. */
object TrackingParameterCleaner {

    fun clean(
        link: SanitizedLink,
        customRules: List<CustomParameterRule> = emptyList()
    ): CleanResult {
        val unchanged = CleanResult(link, link, emptyList())
        val uri = try {
            URI(link.rawUrl)
        } catch (_: URISyntaxException) {
            return unchanged
        }
        if (uri.scheme?.lowercase(Locale.ROOT) !in setOf("http", "https")) return unchanged
        val host = uri.host?.lowercase(Locale.ROOT)?.removeSuffix(".") ?: return unchanged
        val rawQuery = uri.rawQuery?.takeIf { it.isNotEmpty() } ?: return unchanged

        // Some servers also split on semicolons. Dropping an ampersand-delimited
        // field could then drop a functional parameter embedded in its value.
        if (';' in rawQuery) return unchanged

        val pairs = rawQuery.split('&')
        val keys = pairs.map { decodeKey(it.substringBefore('=')) }
        val applyDefaults = !QueryCleaningProtection.shouldPreserve(uri, keys)
        val preserved = mutableListOf<String>()
        val removed = mutableListOf<String>()

        for ((index, pair) in pairs.withIndex()) {
            val key = keys[index]
            val shouldRemove = when (CustomRuleEvaluator.evaluate(key, host, customRules)) {
                RuleDecision.ALLOW -> false
                RuleDecision.BLOCK -> true
                RuleDecision.NEUTRAL -> applyDefaults &&
                    BuiltInTrackingRules.matches(key.lowercase(Locale.ROOT), host, uri.rawPath.orEmpty())
            }
            if (shouldRemove) removed.add(key) else preserved.add(pair)
        }
        if (removed.isEmpty()) return unchanged

        val queryStart = link.rawUrl.indexOf('?')
        val fragmentStart = link.rawUrl.indexOf('#', queryStart)
        val fragment = if (fragmentStart >= 0) link.rawUrl.substring(fragmentStart) else ""
        val newQuery = preserved.takeIf { it.isNotEmpty() }?.joinToString("&")
        val cleanedUrl = link.rawUrl.substring(0, queryStart) +
            (newQuery?.let { "?$it" } ?: "") + fragment

        return CleanResult(link, link.copy(rawUrl = cleanedUrl, query = URI(cleanedUrl).query), removed)
    }

    private fun decodeKey(rawKey: String): String = try {
        // Decode names for matching only; query values and surviving fields stay verbatim.
        URLDecoder.decode(rawKey.replace("+", "%2B"), StandardCharsets.UTF_8.name())
    } catch (_: IllegalArgumentException) {
        rawKey
    }
}
