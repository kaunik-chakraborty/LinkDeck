package com.linkdeck.android.core.security

import com.linkdeck.android.core.network.NetworkSafetyChecker
import java.net.URI

internal data class TlsInspectionTarget(val host: String, val port: Int) {
    companion object {
        fun from(url: String): TlsInspectionTarget {
            val uri = URI(url)
            require(uri.scheme.equals("https", ignoreCase = true)) { "Only HTTPS supports certificate inspection" }
            require(!NetworkSafetyChecker.hasUserInfo(uri)) { "Embedded credentials are not supported" }
            require(NetworkSafetyChecker.isPortAllowed(uri)) { "Port is not permitted for web inspection" }
            val host = uri.host?.removeSurrounding("[", "]")
            require(!host.isNullOrBlank()) { "Invalid host destination" }
            return TlsInspectionTarget(host, if (uri.port == -1) 443 else uri.port)
        }
    }
}
