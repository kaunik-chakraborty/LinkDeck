package com.linkdeck.android.core.network

import com.linkdeck.android.core.model.SanitizedLink
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

class DefaultHttpTransportTest {
    @Test
    fun dnsRebindingToLoopbackIsRejectedBeforeRequest() = runTest {
        var lookups = 0
        val transport = DefaultHttpTransport {
            lookups++
            listOf(InetAddress.getByName(if (lookups == 1) "93.184.216.34" else "127.0.0.1"))
        }
        val result = RedirectResolver(transport).resolve(SanitizedLink("https://example.com/item", "https", "example.com"))
        assertTrue(result is RedirectResult.Error)
        assertEquals(RedirectErrorType.BLOCKED_PRIVATE_ADDRESS, (result as RedirectResult.Error).errorType)
        assertEquals(2, lookups)
    }

    @Test
    fun directRequestsRejectMixedPublicAndPrivateDnsAnswers() {
        val transport = DefaultHttpTransport {
            listOf(InetAddress.getByName("93.184.216.34"), InetAddress.getByName("192.168.1.1"))
        }
        assertThrows(UnsafeDestinationException::class.java) {
            transport.requestHop("https://example.com/", "GET", 100, 100)
        }
    }

    @Test
    fun credentialsUnsafePortsAndSchemesAreRejectedBeforeDns() {
        val transport = DefaultHttpTransport { throw AssertionError("DNS must not run") }
        for (url in listOf("https://user:pass@example.com/", "https://example.com:22/", "ftp://example.com/")) {
            assertThrows(UnsafeDestinationException::class.java) { transport.requestHop(url, "GET", 100, 100) }
        }
    }
}
