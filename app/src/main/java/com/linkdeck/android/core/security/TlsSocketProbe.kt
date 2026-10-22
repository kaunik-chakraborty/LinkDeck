package com.linkdeck.android.core.security

import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.security.KeyStore
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLEngine
import javax.net.ssl.SSLException
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509ExtendedTrustManager

internal class TlsSocketProbe(private val trustManager: X509ExtendedTrustManager = platformTrustManager()) {
    fun inspect(target: TlsInspectionTarget, address: InetAddress): TlsInspectionResult {
        val recording = RecordingTrustManager(trustManager)
        val context = SSLContext.getInstance("TLS").apply { init(null, arrayOf(recording), null) }
        return try {
            Socket().use { connection ->
                connection.connect(InetSocketAddress(address, target.port), TIMEOUT_MS)
                (context.socketFactory.createSocket(connection, target.host, target.port, true) as SSLSocket).use { socket ->
                    socket.soTimeout = TIMEOUT_MS
                    socket.sslParameters = socket.sslParameters.apply { endpointIdentificationAlgorithm = "HTTPS" }
                    socket.startHandshake()
                    val session = socket.session
                    val certificate = session.peerCertificates.firstOrNull() as? X509Certificate
                        ?: return TlsInspectionResult.Error("No server certificate presented")
                    TlsInspectionResult.Success(
                        TlsCertificateInspector.parseX509Certificate(certificate, session.protocol, session.cipherSuite)
                    )
                }
            }
        } catch (error: SSLException) {
            // Keep diagnostic metadata from the failed handshake without accepting an untrusted connection.
            val partial = recording.serverCertificate?.let {
                runCatching { TlsCertificateInspector.parseX509Certificate(it, "", "") }.getOrNull()
            }
            TlsInspectionResult.HandshakeFailed(error.localizedMessage ?: "TLS verification failed", partial)
        }
    }

    companion object {
        private const val TIMEOUT_MS = 3500

        private fun platformTrustManager(): X509ExtendedTrustManager {
            val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
            factory.init(null as KeyStore?)
            return factory.trustManagers.filterIsInstance<X509ExtendedTrustManager>().firstOrNull()
                ?: throw SSLException("Platform certificate verification is unavailable")
        }
    }
}

private class RecordingTrustManager(private val delegate: X509ExtendedTrustManager) : X509ExtendedTrustManager() {
    var serverCertificate: X509Certificate? = null
        private set

    override fun getAcceptedIssuers(): Array<X509Certificate> = delegate.acceptedIssuers

    override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
        serverCertificate = chain.firstOrNull()
        delegate.checkServerTrusted(chain, authType)
    }

    override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String, socket: Socket) {
        serverCertificate = chain.firstOrNull()
        delegate.checkServerTrusted(chain, authType, socket)
    }

    override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String, engine: SSLEngine) {
        serverCertificate = chain.firstOrNull()
        delegate.checkServerTrusted(chain, authType, engine)
    }

    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) =
        delegate.checkClientTrusted(chain, authType)

    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String, socket: Socket) =
        delegate.checkClientTrusted(chain, authType, socket)

    override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String, engine: SSLEngine) =
        delegate.checkClientTrusted(chain, authType, engine)
}
