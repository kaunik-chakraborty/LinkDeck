package com.linkdeck.android.core.cleaner

import com.linkdeck.android.core.cleaner.rules.CustomParameterRule
import com.linkdeck.android.core.cleaner.rules.ParameterRuleAction
import com.linkdeck.android.core.intent.IntentSanitizer
import com.linkdeck.android.core.model.SanitizationResult
import org.junit.Assert.assertEquals
import org.junit.Test

class ScopedTrackingRulesTest {
    @Test
    fun amazonAdvertisingFieldsKeepProductPathAndSelection() {
        val product = "https://www.amazon.in/sample-product/dp/TEST000001/ref=sample"
        val raw = "$product?mcid=sample-campaign&hvadid=123" +
            "&hvpos=&hvnetw=g&hvrand=456&hvpone=&hvptwo=&hvqmt=&hvdev=m" +
            "&hvdvcmdl=&hvlocint=&hvlocphy=789&hvtargid=pla-123" +
            "&psc=1&hvocijid=456-TEST000001-&hvexpln=0&th=1&smid=SELLER#reviews"
        assertCleaned(raw, "$product?psc=1&th=1&smid=SELLER#reviews")
    }

    @Test
    fun amazonProductRoutesAndRegionalStorefrontsAreCovered() {
        for (host in listOf("amazon.in", "www.amazon.com", "smile.amazon.co.uk", "www.amazon.co.jp", "www.amazon.com.au")) {
            for (path in listOf("/dp/TEST000001", "/product/dp/TEST000001/", "/gp/product/TEST000001", "/gp/aw/d/TEST000001")) {
                val base = "https://$host$path"
                assertCleaned("$base?tag=ad&linkCode=df0&mcid=x&dib=y&qid=12&psc=1", "$base?psc=1")
            }
        }
    }

    @Test
    fun amazonSearchFiltersSellerAndReferralRoutingFieldsRemain() {
        val query = "k=sample&keywords=item&rh=p_89%3AEXAMPLE&s=price-asc-rank&sr=8-1&ref=search&ref_=x&th=1&psc=1&smid=SELLER&content-id=abc"
        val raw = "https://www.amazon.in/s?$query&utm_source=ad"
        assertCleaned(raw, raw.substringBefore("&utm_"))
        val product = "https://www.amazon.in/dp/TEST000001?$query&hvadid=123"
        assertCleaned(product, product.replace("keywords=item&", "").substringBefore("&hvadid="))
    }

    @Test
    fun amazonRulesDoNotApplyToOtherDomainsOrNonProductPages() {
        for (base in listOf(
            "https://amazon.in.example.org/dp/TEST000001", "https://fakeamazon.in/dp/TEST000001",
            "https://aws.amazon.com/dp/TEST000001", "https://www.amazon.in/ap/signin",
            "https://www.amazon.in/hz/contact-us", "https://www.amazon.in/s"
        )) assertCleaned("$base?mcid=x&hvadid=1&tag=keep", "$base?mcid=x&hvadid=1&tag=keep")
    }

    @Test
    fun youtubeKeepsPlaybackAndPlaylistOptions() {
        for (base in listOf("https://youtu.be/abc", "https://www.youtube.com/watch", "https://m.youtube.com/shorts/abc")) {
            assertCleaned(
                "$base?v=abc&si=share&feature=shared&pp=x&t=90&list=PL123&index=2&start=10&end=30",
                "$base?v=abc&t=90&list=PL123&index=2&start=10&end=30"
            )
        }
        assertCleaned("https://example.com/watch?si=keep&feature=required", "https://example.com/watch?si=keep&feature=required")
        assertCleaned("https://www.youtube.com/redirect?si=keep&q=https%3A%2F%2Fexample.com", "https://www.youtube.com/redirect?si=keep&q=https%3A%2F%2Fexample.com")
    }

    @Test
    fun socialShareTokensAreScopedToTheirServices() {
        val cases = listOf(
            "https://www.instagram.com/reel/abc/?igsi=a&igsh=b&igshid=c&img_index=2" to "https://www.instagram.com/reel/abc/?img_index=2",
            "https://www.facebook.com/photo?fbid=123&set=a.456&mibextid=x" to "https://www.facebook.com/photo?fbid=123&set=a.456",
            "https://x.com/user/status/123?s=46&t=token&ref_src=twsrc&lang=en" to "https://x.com/user/status/123?lang=en",
            "https://open.spotify.com/track/abc?si=token&context=spotify%3Aalbum%3Ax" to "https://open.spotify.com/track/abc?context=spotify%3Aalbum%3Ax",
            "https://www.reddit.com/r/android/comments/abc/?share_id=a&ref=share&sort=new&context=3" to "https://www.reddit.com/r/android/comments/abc/?sort=new&context=3",
            "https://www.tiktok.com/@user/video/123?_t=a&refer=b&lang=en" to "https://www.tiktok.com/@user/video/123?lang=en"
        )
        for ((raw, expected) in cases) assertCleaned(raw, expected)
    }

    @Test
    fun twitterRedirectAndSearchRoutingFieldsRemain() {
        val redirect = "https://x.com/i/redirect?ref_src=required&ref_url=https%3A%2F%2Fexample.com&s=required&t=required"
        assertCleaned(redirect, redirect)
        val search = "https://x.com/search?q=kotlin&s=typed_query&t=required"
        assertCleaned(search, search)
    }

    @Test
    fun linkedinRulesRespectPathScope() {
        assertCleaned("https://www.linkedin.com/jobs/view/123?trackingId=a&refId=b&trk=c&currentJobId=123", "https://www.linkedin.com/jobs/view/123?currentJobId=123")
        val other = "https://www.linkedin.com/settings?refId=required&trackingId=required"
        assertCleaned(other, other)
    }

    @Test
    fun ebayProductVariationAndAliExpressSkuRemain() {
        assertCleaned("https://www.ebay.co.uk/itm/123?var=456&mkcid=1&mkevt=2&_trkparms=a&hash=required", "https://www.ebay.co.uk/itm/123?var=456&hash=required")
        assertCleaned("https://www.aliexpress.com/item/123.html?spm=a&scm=b&pvid=c&algo_exp_id=d&sku_id=456", "https://www.aliexpress.com/item/123.html?sku_id=456")
    }

    @Test
    fun googleSearchKeepsQueryFiltersPaginationAndLanguage() {
        val query = "q=android&tbs=qdr%3Aw&tbm=nws&udm=14&start=20&hl=hi&safe=active"
        assertCleaned("https://www.google.co.in/search?$query&ved=a&ei=b&gs_lcrp=c&source=hp", "https://www.google.co.in/search?$query")
        val other = "https://docs.google.com/document/d/abc?source=required&ei=required"
        assertCleaned(other, other)
    }

    @Test
    fun allowRuleKeepsAmazonFieldAndCustomBlocksStillApply() {
        val raw = "https://www.amazon.in/dp/TEST000001?mcid=keep&hvadid=remove&local_tracker=remove"
        val input = (IntentSanitizer.sanitizeUrl(raw) as SanitizationResult.Success).link
        val result = TrackingParameterCleaner.clean(input, listOf(
            CustomParameterRule(parameterPattern = "mcid", domainPattern = "amazon.in", action = ParameterRuleAction.ALLOW),
            CustomParameterRule(parameterPattern = "local_tracker", domainPattern = "amazon.in")
        ))
        assertEquals("https://www.amazon.in/dp/TEST000001?mcid=keep", result.cleanedLink.rawUrl)
    }

    private fun assertCleaned(raw: String, expected: String) {
        val input = (IntentSanitizer.sanitizeUrl(raw) as SanitizationResult.Success).link
        assertEquals(raw, expected, TrackingParameterCleaner.clean(input).cleanedLink.rawUrl)
    }
}
