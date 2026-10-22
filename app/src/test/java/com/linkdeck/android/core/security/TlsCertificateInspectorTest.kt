package com.linkdeck.android.core.security

import com.linkdeck.android.core.model.SanitizedLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

class TlsCertificateInspectorTest {
    @Test
    fun unsupportedUrlsAreRejectedWithoutResolvingOrConnecting() {
        for (url in listOf("ftp://example.com/", "https://user:pass@example.com/", "https://example.com:22/", "invalid")) {
            val result = TlsCertificateInspector.inspect(link(url),
                resolveDns = { throw AssertionError("Unexpected DNS") },
                probe = { _, _ -> throw AssertionError("Unexpected connection") })
            assertTrue(url, result is TlsInspectionResult.Error)
        }
    }

    @Test
    fun httpIsReportedFromTheActualUrlWithoutNetworkAccess() {
        val result = TlsCertificateInspector.inspect(link("http://example.com/"),
            resolveDns = { throw AssertionError("Unexpected DNS") },
            probe = { _, _ -> throw AssertionError("Unexpected connection") })
        assertEquals(TlsInspectionResult.InsecureHttp, result)
    }

    @Test
    fun privateReservedAndMixedDnsAnswersAreRejected() {
        for (addresses in listOf(
            emptyList(), listOf("127.0.0.1"), listOf("192.168.1.1"), listOf("::1"),
            listOf("93.184.216.34", "10.0.0.1")
        )) {
            val result = TlsCertificateInspector.inspect(link("https://example.com/"),
                resolveDns = { addresses.map(InetAddress::getByName) },
                probe = { _, _ -> throw AssertionError("Unsafe connection") })
            assertTrue(result is TlsInspectionResult.Error)
        }
    }

    @Test
    fun ipv6HostAndPortComeFromTheUrlRatherThanLinkMetadata() {
        val address = InetAddress.getByName("2606:4700:4700::1111")
        var called = false
        val result = TlsCertificateInspector.inspect(link("https://[2606:4700:4700::1111]:8443/path"),
            resolveDns = { assertEquals("2606:4700:4700::1111", it); listOf(address) },
            probe = { target, pinned ->
                called = true
                assertEquals(TlsInspectionTarget("2606:4700:4700::1111", 8443), target)
                assertEquals(address, pinned)
                TlsInspectionResult.HandshakeFailed("test failure", null)
            })
        assertTrue(called)
        assertFalse(result is TlsInspectionResult.Success)
    }

    private fun link(url: String) = SanitizedLink(url, "https", "unrelated.example")
}
