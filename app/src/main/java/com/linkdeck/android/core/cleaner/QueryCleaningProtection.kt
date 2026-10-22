package com.linkdeck.android.core.cleaner

import java.net.URI
import java.util.Locale

internal object QueryCleaningProtection {
    fun shouldPreserve(uri: URI, keys: List<String>): Boolean {
        if (hasSensitiveAction(uri, keys)) return true
        val host = uri.host.orEmpty().lowercase(Locale.ROOT).removeSuffix(".")
        return GeneratedTrackingRules.domains.any { TrackingRule.onDomain(host, it) }
    }

    fun hasSensitiveAction(uri: URI, keys: List<String>): Boolean {
        // Signatures may cover the whole query, including fields normally used for tracking.
        if (keys.any {
                val key = it.lowercase(Locale.ROOT)
                key in GeneratedTrackingRules.queryKeys ||
                    GeneratedTrackingRules.queryKeyPrefixes.any(key::startsWith)
            }) return true

        val url = (uri.path.orEmpty() + "?" + uri.query.orEmpty()).lowercase(Locale.ROOT)
        // Subscriber identifiers can be required to unsubscribe or view an email.
        return GeneratedTrackingRules.urlMarkers.any(url::contains)
    }
}
