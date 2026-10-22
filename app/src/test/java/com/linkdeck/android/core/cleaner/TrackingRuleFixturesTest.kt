package com.linkdeck.android.core.cleaner

import com.linkdeck.android.core.intent.IntentSanitizer
import com.linkdeck.android.core.model.SanitizationResult
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import java.net.URI

@RunWith(Parameterized::class)
class TrackingRuleFixturesTest(
    private val ruleId: String,
    private val input: String,
    private val expected: String
) {
    @Test
    fun cleansOnlyTheExpectedFields() {
        val original = (IntentSanitizer.sanitizeUrl(input) as SanitizationResult.Success).link
        val result = TrackingParameterCleaner.clean(original)
        assertEquals(ruleId, expected, result.cleanedLink.rawUrl)
        assertEquals(original, result.originalLink)

        val before = URI(input)
        val after = URI(result.cleanedLink.rawUrl)
        assertEquals(before.scheme, after.scheme)
        assertEquals(before.rawAuthority, after.rawAuthority)
        assertEquals(before.rawPath, after.rawPath)
        assertEquals(before.rawFragment, after.rawFragment)
        assertFalse(TrackingParameterCleaner.clean(result.cleanedLink).hasRemovedParams)
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{index}: {0}")
        fun cases(): List<Array<String>> {
            val text = checkNotNull(TrackingRuleFixturesTest::class.java.getResourceAsStream("/url-cleaning-cases.json"))
                .bufferedReader().use { it.readText() }
            val array = JSONArray(text)
            return (0 until array.length()).map {
                val fixture = array.getJSONObject(it)
                arrayOf(fixture.getString("ruleId"), fixture.getString("input"), fixture.getString("expected"))
            }
        }
    }
}
