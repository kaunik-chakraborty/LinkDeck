package com.linkdeck.android.core.security

import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.SocketException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException
import javax.net.ssl.SSLSocket
import javax.net.ssl.X509ExtendedTrustManager

class TlsSocketProbeTest {
    @Test
    fun verifiedHostUsesThePinnedAddressAndSendsNoHttpData() {
        val result = probe("certificate.example", trustCertificate = true)
        assertTrue(result is TlsInspectionResult.Success)
        assertEquals("certificate.example", (result as TlsInspectionResult.Success).certInfo.subjectCn)
        assertTrue(result.certInfo.subjectAlternativeNames.contains("certificate.example"))
    }

    @Test
    fun trustedCertificateForAnotherHostIsRejected() {
        val result = probe("other.example", trustCertificate = true)
        assertTrue(result is TlsInspectionResult.HandshakeFailed)
        assertNotNull((result as TlsInspectionResult.HandshakeFailed).partialCertInfo)
    }

    @Test
    fun untrustedCertificateRetainsDiagnosticsWithoutBecomingSuccessful() {
        val result = probe("certificate.example", trustCertificate = false)
        assertTrue(result is TlsInspectionResult.HandshakeFailed)
        assertEquals("certificate.example", (result as TlsInspectionResult.HandshakeFailed).partialCertInfo?.subjectCn)
    }

    private fun probe(host: String, trustCertificate: Boolean): TlsInspectionResult {
        val certificate = HeldCertificate.Builder().commonName("certificate.example")
            .addSubjectAlternativeName("certificate.example").build()
        val serverCertificates = HandshakeCertificates.Builder().heldCertificate(certificate).build()
        val clientCertificates = HandshakeCertificates.Builder().apply {
            if (trustCertificate) addTrustedCertificate(certificate.certificate)
            else addPlatformTrustedCertificates()
        }.build()
        val loopback = InetAddress.getByName("127.0.0.1")
        val executor = Executors.newSingleThreadExecutor()
        serverCertificates.sslContext().serverSocketFactory.createServerSocket(0, 1, loopback).use { server ->
            server.soTimeout = 5000
            val receivedData = executor.submit<Result<Int>> {
                runCatching {
                    (server.accept() as SSLSocket).use { socket ->
                        socket.soTimeout = 5000
                        socket.startHandshake()
                        socket.inputStream.read()
                    }
                }
            }
            try {
                val result = TlsSocketProbe(clientCertificates.trustManager as X509ExtendedTrustManager)
                    .inspect(TlsInspectionTarget(host, server.localPort), loopback)
                val serverRead = receivedData.get(6, TimeUnit.SECONDS)
                if (result is TlsInspectionResult.HandshakeFailed) {
                    // A rejecting peer can reset TCP while the server sends its TLS 1.3 Finished record.
                    serverRead.exceptionOrNull()?.let {
                        assertTrue(it is SSLException || it is SocketException)
                    }
                    serverRead.onSuccess { assertEquals(-1, it) }
                } else {
                    assertEquals(-1, serverRead.getOrThrow())
                }
                return result
            } finally {
                executor.shutdownNow()
            }
        }
    }
}
