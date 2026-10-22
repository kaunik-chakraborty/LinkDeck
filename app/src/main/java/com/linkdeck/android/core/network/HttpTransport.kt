package com.linkdeck.android.core.network

import okhttp3.ConnectionPool
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import java.net.Proxy
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Encapsulates the response metadata from a single HTTP redirect probe.
 */
data class HttpResponse(
    val statusCode: Int,
    val headers: Map<String, List<String>>,
    val locationHeader: String?,
    val resolvedAddress: String? = null
)

/**
 * Abstraction over raw network calls and DNS resolution to ensure isolated,
 * deterministic unit testing without external network flakiness.
 */
interface HttpTransport {
    fun resolveDns(host: String): List<InetAddress>
    fun requestHop(
        url: String,
        method: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int
    ): HttpResponse
}

/**
 * Performs one request using only the public addresses validated for that request.
 */
class DefaultHttpTransport(
    private val dnsLookup: (String) -> List<InetAddress> = { InetAddress.getAllByName(it).toList() }
) : HttpTransport {

    private val client = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        // Proxy-side DNS would bypass the address checks below.
        .proxy(Proxy.NO_PROXY)
        .connectionPool(ConnectionPool(0, 1, TimeUnit.SECONDS))
        .build()

    override fun resolveDns(host: String): List<InetAddress> {
        return dnsLookup(host)
    }

    override fun requestHop(
        url: String,
        method: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int
    ): HttpResponse {
        val uri = URI(url)
        val host = uri.host?.removeSurrounding("[", "]") ?: throw UnsafeDestinationException("Missing host")
        if (uri.scheme?.lowercase(Locale.ROOT) !in setOf("http", "https") ||
            NetworkSafetyChecker.hasUserInfo(uri) || !NetworkSafetyChecker.isPortAllowed(uri)) {
            throw UnsafeDestinationException("Unsupported network destination")
        }
        val addresses = dnsLookup(host)
        if (!NetworkSafetyChecker.areAddressesSafe(addresses)) {
            throw UnsafeDestinationException("Destination resolves to a private or reserved address")
        }
        val requestClient = client.newBuilder()
            // Returning the checked addresses avoids a second, unchecked DNS lookup at connection time.
            .dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> {
                    if (!hostname.equals(host, ignoreCase = true)) throw UnsafeDestinationException("Unexpected request host")
                    return addresses
                }
            })
            .connectTimeout(connectTimeoutMs.toLong(), TimeUnit.MILLISECONDS)
            .readTimeout(readTimeoutMs.toLong(), TimeUnit.MILLISECONDS)
            .callTimeout(connectTimeoutMs.toLong() + readTimeoutMs, TimeUnit.MILLISECONDS)
            .build()
        val request = Request.Builder().url(url).method(method, null)
            .header("User-Agent", USER_AGENT).header("Accept", "*/*")
            .header("Connection", "close").build()
        return requestClient.newCall(request).execute().use { response ->
            HttpResponse(
                statusCode = response.code,
                headers = response.headers.toMultimap(),
                locationHeader = response.header("Location"),
                resolvedAddress = addresses.firstOrNull()?.hostAddress
            )
        }
    }

    companion object {
        private const val USER_AGENT = "LinkDeck/1.0 (Android; On-Device Resolver)"
    }
}
