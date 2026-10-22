package com.linkdeck.android.core.security

import com.linkdeck.android.core.model.SanitizedLink
import com.linkdeck.android.core.network.NetworkSafetyChecker
import java.io.IOException
import java.net.InetAddress
import java.net.URI
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.security.interfaces.ECPublicKey
import java.security.interfaces.RSAPublicKey

/** Inspects TLS certificates without sending an HTTP request. */
object TlsCertificateInspector {

    fun inspect(link: SanitizedLink): TlsInspectionResult = inspect(
        link,
        resolveDns = { InetAddress.getAllByName(it).toList() },
        probe = { target, address -> TlsSocketProbe().inspect(target, address) }
    )

    internal fun inspect(
        link: SanitizedLink,
        resolveDns: (String) -> List<InetAddress>,
        probe: (TlsInspectionTarget, InetAddress) -> TlsInspectionResult
    ): TlsInspectionResult {
        if (runCatching { URI(link.rawUrl).scheme.equals("http", ignoreCase = true) }.getOrDefault(false)) {
            return TlsInspectionResult.InsecureHttp
        }
        return try {
            val target = TlsInspectionTarget.from(link.rawUrl)
            val addresses = resolveDns(target.host)
            if (!NetworkSafetyChecker.areAddressesSafe(addresses)) {
                return TlsInspectionResult.Error("Destination resolves to a private or reserved network address")
            }
            var lastError: IOException? = null
            for (address in addresses) {
                try {
                    return probe(target, address)
                } catch (error: IOException) {
                    lastError = error
                }
            }
            TlsInspectionResult.Error(lastError?.localizedMessage ?: "Failed to connect to host")
        } catch (error: Exception) {
            TlsInspectionResult.Error(error.localizedMessage ?: "Failed to inspect certificate")
        }
    }

    /**
     * Parses standard X.509 certificate attributes into our domain model.
     */
    fun parseX509Certificate(
        cert: X509Certificate,
        protocol: String,
        cipherSuite: String
    ): TlsCertificateInfo {
        val now = System.currentTimeMillis()
        val validFrom = cert.notBefore
        val validTo = cert.notAfter
        val isExpired = validTo.time < now
        val daysRemaining = if (isExpired) 0L else (validTo.time - now) / (1000 * 60 * 60 * 24)
        val isExpiringSoon = !isExpired && daysRemaining <= 14

        val subjectCn = extractAttribute(cert.subjectX500Principal.name, "CN") ?: cert.subjectX500Principal.name
        val subjectOrg = extractAttribute(cert.subjectX500Principal.name, "O")
        val issuerCn = extractAttribute(cert.issuerX500Principal.name, "CN") ?: cert.issuerX500Principal.name
        val issuerOrg = extractAttribute(cert.issuerX500Principal.name, "O")

        val (keyAlgo, keyBits) = extractPublicKeySpecs(cert)
        val sha256Fingerprint = computeSha256Fingerprint(cert.encoded)
        val serialHex = cert.serialNumber.toString(16).uppercase().chunked(2).joinToString(":")

        val sans = mutableListOf<String>()
        try {
            cert.subjectAlternativeNames?.forEach { item ->
                if (item.size >= 2) {
                    val sanValue = item[1]?.toString()
                    if (!sanValue.isNullOrBlank()) sans.add(sanValue)
                }
            }
        } catch (_: CertificateException) {}

        return TlsCertificateInfo(
            protocol = protocol,
            cipherSuite = cipherSuite,
            subjectCn = subjectCn,
            subjectOrg = subjectOrg,
            issuerCn = issuerCn,
            issuerOrg = issuerOrg,
            validFrom = validFrom,
            validTo = validTo,
            daysRemaining = daysRemaining,
            isExpired = isExpired,
            isExpiringSoon = isExpiringSoon,
            serialNumberHex = serialHex,
            publicKeyAlgorithm = keyAlgo,
            publicKeySizeBits = keyBits,
            signatureAlgorithm = cert.sigAlgName,
            sha256Fingerprint = sha256Fingerprint,
            subjectAlternativeNames = sans
        )
    }

    private fun extractPublicKeySpecs(cert: X509Certificate): Pair<String, Int> {
        val publicKey = cert.publicKey
        val algo = publicKey.algorithm
        val bits = when (publicKey) {
            is RSAPublicKey -> publicKey.modulus.bitLength()
            is ECPublicKey -> publicKey.params.order.bitLength()
            else -> 0
        }
        return Pair(algo, bits)
    }

    private fun extractAttribute(distinguishedName: String, attributeKey: String): String? {
        val pattern = "(?:^|,\\s*)$attributeKey=([^,]*)"
        val regex = Regex(pattern, RegexOption.IGNORE_CASE)
        val match = regex.find(distinguishedName)
        return match?.groupValues?.getOrNull(1)?.trim()?.removeSurrounding("\"")
    }

    private fun computeSha256Fingerprint(derBytes: ByteArray): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256").digest(derBytes)
            digest.joinToString(":") { "%02X".format(it) }
        } catch (_: Exception) {
            "N/A"
        }
    }
}
