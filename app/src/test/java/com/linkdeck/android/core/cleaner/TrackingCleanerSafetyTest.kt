package com.linkdeck.android.core.cleaner

import com.linkdeck.android.core.cleaner.rules.CustomParameterRule
import com.linkdeck.android.core.cleaner.rules.ParameterRuleAction
import com.linkdeck.android.core.intent.IntentSanitizer
import com.linkdeck.android.core.model.SanitizationResult
import com.linkdeck.android.core.model.SanitizedLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.net.URI

class TrackingCleanerSafetyTest {
    @Test
    fun expandedAnalyticsFamiliesAreRemoved() {
        val trackers = listOf(
            "utm_source_platform", "mtm_campaign", "piwik_kwd", "gad_campaignid", "srsltid",
            "_ga", "_gl", "__hsfp", "__hssc", "__hstc", "hsCtaTracking", "hsa_cam",
            "mkt_tok", "ck_subscriber_id", "sc_eh", "sc_llid", "sc_customer", "sfmc_id",
            "irclickid", "rb_clickid", "s_cid", "vgo_ee", "oly_enc_id", "et_rid", "syclid",
            "at_recipient_id", "at_campaign", "nb_adid", "pk_kwd", "mat_campaign", "itm_source"
        )
        val raw = "https://example.com/item?id=42&" + trackers.joinToString("&") { "$it=value" }
        val result = TrackingParameterCleaner.clean(link(raw))
        assertEquals("https://example.com/item?id=42", result.cleanedLink.rawUrl)
        assertEquals(trackers, result.removedParams)
    }

    @Test
    fun genericNamesAndBroadPrefixCollisionsRemain() {
        val functional = listOf(
            "tag", "feature", "si", "ref", "ref_src", "ref_url", "source", "affiliate", "affil",
            "click_id", "clickid", "sub_id", "pvid", "spm", "scm", "creative", "tracking_number",
            "ad_id", "ad_format", "sc_mode", "pk_id", "pk_token", "ig_user", "fb_page",
            "mc_quantity", "ga_page", "cq_mode", "thg_session", "product_id", "item_id", "campaign"
        ).joinToString("&") { "$it=" }
        val result = TrackingParameterCleaner.clean(link("https://example.com/?$functional&utm_source=x"))
        assertEquals("https://example.com/?$functional", result.cleanedLink.rawUrl)
        assertEquals(listOf("utm_source"), result.removedParams)
    }

    @Test
    fun signaturesAndAuthenticationQueriesStayByteForByteIntact() {
        for (key in listOf(
            "sig", "Signature", "hmac", "oauth_signature", "AWSAccessKeyId", "Key-Pair-Id",
            "X-Amz-Signature", "X-Goog-Signature", "%73ig", "token", "access_token", "code", "state"
        )) {
            val raw = "https://example.com/download?file=a%2fb&$key=abc%2B123&utm_source=mail#part"
            val result = TrackingParameterCleaner.clean(link(raw))
            assertEquals(key, raw, result.cleanedLink.rawUrl)
            assertFalse(key, result.hasRemovedParams)
        }
    }

    @Test
    fun emailActionsKeepSubscriberAndCampaignFields() {
        for (path in listOf("/unsubscribe", "/Unsubscribe", "/%75nsubscribe", "/email/message", "/emailWebview")) {
            val raw = "https://example.com$path?mkt_tok=a&ck_subscriber_id=b&mc_eid=c&h_sid=d&utm_source=e"
            assertEquals(raw, TrackingParameterCleaner.clean(link(raw)).cleanedLink.rawUrl)
        }
        val raw = "https://example.com/?action=unsubscribe&mc_eid=a&utm_source=email"
        assertEquals(raw, TrackingParameterCleaner.clean(link(raw)).cleanedLink.rawUrl)
    }

    @Test
    fun protectedEmailRedirectWrappersRemainUntouched() {
        val raw = "https://urldefense.com/v3/__https://example.com/__;?utm_source=email&sms_click=abc"
        assertEquals(raw, TrackingParameterCleaner.clean(link(raw)).cleanedLink.rawUrl)
        val hive = "https://app.hive.co/view?h_sid=recipient&h_slt=token&utm_source=mail"
        assertEquals(hive.substringBefore("&utm_"), TrackingParameterCleaner.clean(link(hive)).cleanedLink.rawUrl)
    }

    @Test
    fun unresolvedShortenersAndAdRedirectorsKeepTheirQueries() {
        for (host in listOf("www.googleadservices.com", "ad.doubleclick.net", "t.co", "amzn.to", "bit.ly", "l.facebook.com")) {
            val raw = "https://$host/redirect?url=https%3A%2F%2Fexample.com%2Fitem&gclid=required&utm_source=required"
            assertEquals(raw, TrackingParameterCleaner.clean(link(raw)).cleanedLink.rawUrl)
        }
        val oauth = "https://example.com/authorize?response_type=code&redirect_uri=https%3A%2F%2Fexample.org%2Fcallback&utm_source=required"
        assertEquals(oauth, TrackingParameterCleaner.clean(link(oauth)).cleanedLink.rawUrl)
    }

    @Test
    fun percentEncodedNamesAreMatchedOnceAndValuesRemainEncoded() {
        val raw = "https://example.com/%2f?q=a+b%20c%2Fd&%75tm%5Fsource=mail&%66bclid=x&raw=%26%3D&%2575tm_source=keep#x?utm_source=stay"
        val result = TrackingParameterCleaner.clean(link(raw))
        assertEquals(
            "https://example.com/%2f?q=a+b%20c%2Fd&raw=%26%3D&%2575tm_source=keep#x?utm_source=stay",
            result.cleanedLink.rawUrl
        )
        assertEquals(listOf("utm_source", "fbclid"), result.removedParams)
        assertEquals(URI(result.cleanedLink.rawUrl).query, result.cleanedLink.query)
    }

    @Test
    fun customRulesUseDecodedNamesAndAllowStillWins() {
        val raw = "https://example.com/?%75tm_source=keep&%6cocal_tracker=drop&id=7"
        val rules = listOf(
            CustomParameterRule(parameterPattern = "utm_*", action = ParameterRuleAction.BLOCK),
            CustomParameterRule(parameterPattern = "utm_source", domainPattern = "example.com", action = ParameterRuleAction.ALLOW),
            CustomParameterRule(parameterPattern = "local_tracker")
        )
        val result = TrackingParameterCleaner.clean(link(raw), rules)
        assertEquals("https://example.com/?%75tm_source=keep&id=7", result.cleanedLink.rawUrl)
    }

    @Test
    fun explicitCustomBlocksCanOverrideDefaultQueryProtection() {
        val raw = "https://example.com/?sig=abc&utm_source=email&local_tracker=1"
        val result = TrackingParameterCleaner.clean(link(raw), listOf(CustomParameterRule(parameterPattern = "local_tracker")))
        assertEquals("https://example.com/?sig=abc&utm_source=email", result.cleanedLink.rawUrl)
    }

    @Test
    fun duplicateValuesFlagsAndEmptyFieldsKeepTheirOrder() {
        val raw = "https://example.com/?id=1&&flag&empty=&id=2&utm_source=x&tail=#anchor"
        assertEquals(
            "https://example.com/?id=1&&flag&empty=&id=2&tail=#anchor",
            TrackingParameterCleaner.clean(link(raw)).cleanedLink.rawUrl
        )
    }

    @Test
    fun semicolonDelimitedQueryIsNotPartiallyRemoved() {
        val raw = "https://example.com/?utm_source=email;id=42&fbclid=abc"
        assertEquals(raw, TrackingParameterCleaner.clean(link(raw)).cleanedLink.rawUrl)
    }

    @Test
    fun fragmentRoutesAndNestedUrlsAreNotCleanedAsOuterQueryFields() {
        val fragmentUrl = "https://example.com/#/watch?utm_source=app&id=42"
        assertEquals(fragmentUrl, TrackingParameterCleaner.clean(link(fragmentUrl)).cleanedLink.rawUrl)
        val nested = "https://example.com/?url=https%3A%2F%2Fother.com%2F%3Futm_source%3Drequired&utm_source=x"
        assertEquals(nested.substringBefore("&utm_"), TrackingParameterCleaner.clean(link(nested)).cleanedLink.rawUrl)
    }

    @Test
    fun malformedOrUnsupportedUrlsRemainUntouched() {
        for (raw in listOf(
            "https://example.com/?utm_source=x&bad=%ZZ", "https://example.com/?q=space here&utm_source=x",
            "not a URL?utm_source=x", "ftp://example.com/?utm_source=x"
        )) {
            val candidate = SanitizedLink(raw, "https", "example.com")
            assertEquals(raw, TrackingParameterCleaner.clean(candidate).cleanedLink.rawUrl)
        }
    }

    @Test
    fun domainScopeUsesParsedAuthorityRatherThanSuppliedMetadata() {
        val candidate = SanitizedLink("https://example.com/?si=keep", "https", "youtube.com", "/watch")
        assertEquals(candidate.rawUrl, TrackingParameterCleaner.clean(candidate).cleanedLink.rawUrl)
    }

    @Test
    fun cleaningIsIdempotentAndKeepsDestinationComponents() {
        val input = link("https://user:pass@EXAMPLE.com:8443/%2f?id=1&utm_source=x#part")
        val once = TrackingParameterCleaner.clean(input)
        val twice = TrackingParameterCleaner.clean(once.cleanedLink)
        assertEquals(once.cleanedLink, twice.cleanedLink)
        assertFalse(twice.hasRemovedParams)
        val before = URI(input.rawUrl)
        val after = URI(once.cleanedLink.rawUrl)
        assertEquals(before.rawAuthority, after.rawAuthority)
        assertEquals(before.rawPath, after.rawPath)
        assertEquals(before.rawFragment, after.rawFragment)
    }

    private fun link(url: String): SanitizedLink =
        (IntentSanitizer.sanitizeUrl(url) as SanitizationResult.Success).link
}
