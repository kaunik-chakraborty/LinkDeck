package com.linkdeck.android.core.cleaner

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class TrackingRulesIntegrityTest {
    @Test
    fun generatedVersionAndDigestMatchTheReviewedSource() {
        val bytes = resource("/tracking-rules.json")
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        assertEquals(JSONObject(String(bytes, Charsets.UTF_8)).getString("version"), GeneratedTrackingRules.VERSION)
        assertEquals(digest, GeneratedTrackingRules.SOURCE_SHA256)
    }

    @Test
    fun everyRuleGroupHasAnIndependentUrlFixture() {
        val cases = JSONArray(String(resource("/url-cleaning-cases.json"), Charsets.UTF_8))
        val fixtureIds = (0 until cases.length()).map { cases.getJSONObject(it).getString("ruleId") }.toSet()
        assertEquals(GeneratedTrackingRules.rules.map { it.id }.toSet(), fixtureIds)
    }

    @Test
    fun domainScopesRequireLabelBoundaries() {
        val rule = TrackingRule("test", setOf("tracker"), domains = setOf("example.com"))
        assertTrue(rule.appliesTo("example.com", "/"))
        assertTrue(rule.appliesTo("www.example.com", "/"))
        assertFalse(rule.appliesTo("notexample.com", "/"))
        assertFalse(rule.appliesTo("example.com.evil.org", "/"))
    }

    @Test
    fun exactHostScopeDoesNotIncludeUnlistedSubdomains() {
        val rule = TrackingRule("test", setOf("tracker"), hosts = setOf("www.example.com"))
        assertTrue(rule.appliesTo("www.example.com", "/"))
        assertFalse(rule.appliesTo("example.com", "/"))
        assertFalse(rule.appliesTo("api.www.example.com", "/"))
    }

    @Test
    fun excludedPathsOverrideAnOtherwiseMatchingScope() {
        val rule = TrackingRule("test", setOf("tracker"), domains = setOf("example.com"), excludedPaths = setOf("/redirect"))
        assertFalse(rule.appliesTo("www.example.com", "/redirect"))
        assertTrue(rule.appliesTo("www.example.com", "/article"))
    }

    @Test
    fun pathMatchingDoesNotDecodeOrNormalizeRoutingCharacters() {
        val rule = TrackingRule("test", setOf("tracker"), hosts = setOf("example.com"),
            paths = setOf("/watch"), pathPrefixes = listOf("/video/"), pathPatterns = listOf("^/item/[0-9]+$"))
        assertTrue(rule.appliesTo("example.com", "/watch"))
        assertTrue(rule.appliesTo("example.com", "/video/123"))
        assertTrue(rule.appliesTo("example.com", "/item/123"))
        assertFalse(rule.appliesTo("example.com", "/watched"))
        assertFalse(rule.appliesTo("example.com", "/video%2F123"))
        assertFalse(rule.appliesTo("example.com", "/item/123/details"))
    }

    private fun resource(path: String): ByteArray =
        checkNotNull(javaClass.getResourceAsStream(path)).use { it.readBytes() }
}
