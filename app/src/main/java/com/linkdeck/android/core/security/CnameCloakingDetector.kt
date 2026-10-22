package com.linkdeck.android.core.security

import android.content.Context
import com.linkdeck.android.core.network.NetworkSafetyChecker
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.InetAddress
import java.net.Proxy
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.TimeUnit
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * On-demand DNS CNAME chain analyzer that detects third-party tracking cloaking.
 * CNAME cloaking occurs when a website maps a first-party subdomain (e.g. metrics.example.com)
 * to a third-party tracking provider to circumvent browser cookie restrictions and adblockers.
 * Signatures are loaded dynamically from assets/cname_trackers.json with an in-memory fallback.
 */
object CnameCloakingDetector {

    private const val DOH_ENDPOINT = "https://dns.quad9.net/dns-query"
    private val client = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .proxy(Proxy.NO_PROXY)
        .dns(object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                val addresses = Dns.SYSTEM.lookup(hostname)
                if (!NetworkSafetyChecker.areAddressesSafe(addresses)) throw UnknownHostException("Unsafe DNS resolver address")
                return addresses
            }
        })
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(2500, TimeUnit.MILLISECONDS)
        .callTimeout(5, TimeUnit.SECONDS)
        .build()

    data class CloakedTrackerSignature(val domainSuffix: String, val trackerName: String, val category: String = "Tracking")

    private val dynamicSignatures = mutableListOf<CloakedTrackerSignature>()
    private val loadLock = Any()
    @Volatile
    private var isLoadedFromAssets = false

    // Comprehensive baseline fallback in case assets cannot be accessed (e.g. in pure JVM unit tests)
    private val BASELINE_TRACKERS = listOf(
        CloakedTrackerSignature("criteo.net", "Criteo Advertising", "Advertising"),
        CloakedTrackerSignature("criteo.com", "Criteo Advertising", "Advertising"),
        CloakedTrackerSignature("branch.io", "Branch Attribution", "Attribution"),
        CloakedTrackerSignature("app.link", "Branch Attribution", "Attribution"),
        CloakedTrackerSignature("omtrdc.net", "Adobe Audience Manager", "Analytics"),
        CloakedTrackerSignature("demdex.net", "Adobe Audience Manager", "Analytics"),
        CloakedTrackerSignature("eulerian.net", "Eulerian Analytics", "Analytics"),
        CloakedTrackerSignature("keywee.co", "Keywee Content Analytics", "Analytics"),
        CloakedTrackerSignature("wizaly.com", "Wizaly Attribution", "Attribution"),
        CloakedTrackerSignature("at-o.net", "AT Internet (Piano)", "Analytics"),
        CloakedTrackerSignature("wt-eu02.net", "Webtrekk Analytics", "Analytics"),
        CloakedTrackerSignature("segment.io", "Twilio Segment CDP", "Analytics"),
        CloakedTrackerSignature("pardot.com", "Salesforce Pardot", "Marketing"),
        CloakedTrackerSignature("adjust.com", "Adjust Mobile Attribution", "Attribution"),
        CloakedTrackerSignature("appsflyer.com", "AppsFlyer Attribution", "Attribution"),
        CloakedTrackerSignature("affise.com", "Affise Performance Marketing", "Affiliate"),
        CloakedTrackerSignature("kochava.com", "Kochava Attribution", "Attribution"),
        CloakedTrackerSignature("singular.net", "Singular Attribution", "Attribution"),
        CloakedTrackerSignature("tiqcdn.com", "Tealium iQ", "Tag Management"),
        CloakedTrackerSignature("eloqua.com", "Oracle Eloqua", "Marketing"),
        CloakedTrackerSignature("adsrvr.org", "The Trade Desk", "Advertising"),
        CloakedTrackerSignature("mathtag.com", "MediaMath", "Advertising"),
        CloakedTrackerSignature("chartbeat.net", "Chartbeat Analytics", "Analytics"),
        CloakedTrackerSignature("hubspot.com", "HubSpot Platform", "Marketing"),
        CloakedTrackerSignature("sjv.io", "Impact Partnership Tracking", "Affiliate")
    )

    sealed interface CnameResult {
        data class CloakingDetected(val cnameHost: String, val trackerName: String) : CnameResult
        data class Clean(val cnameHost: String) : CnameResult
        data object DirectResolution : CnameResult
        data class Error(val message: String) : CnameResult
    }

    /**
     * Initializes signature rules from application asset file (cname_trackers.json).
     */
    fun loadSignatures(context: Context) {
        if (isLoadedFromAssets) return
        synchronized(loadLock) {
            if (isLoadedFromAssets) return
            try {
                context.assets.open("cname_trackers.json").use { stream ->
                    val text = BufferedReader(InputStreamReader(stream)).readText()
                    val array = JSONArray(text)
                    val parsed = mutableListOf<CloakedTrackerSignature>()
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        parsed.add(
                            CloakedTrackerSignature(
                                domainSuffix = obj.getString("suffix").lowercase(),
                                trackerName = obj.getString("name"),
                                category = obj.optString("category", "Tracking")
                            )
                        )
                    }
                    dynamicSignatures.clear()
                    dynamicSignatures.addAll(parsed)
                    isLoadedFromAssets = true
                }
            } catch (_: Exception) {
                // Keep baseline fallback active
            }
        }
    }

    /**
     * Resolves the DNS CNAME record for the given domain and verifies it against known cloaking networks.
     */
    fun checkCname(host: String, context: Context? = null): CnameResult {
        context?.let { loadSignatures(it) }

        val cleanHost = host.trim().lowercase(Locale.ROOT).removeSuffix(".")
        if (cleanHost.isBlank() || cleanHost == "localhost" || cleanHost.contains(':')) {
            return CnameResult.DirectResolution
        }
        if (!cleanHost.contains('.') || cleanHost.matches(Regex("[0-9.]+")) ||
            listOf(".local", ".localhost", ".internal", ".test", ".invalid", ".example").any(cleanHost::endsWith)) {
            return CnameResult.Error("DNS inspection requires a public hostname")
        }
        return try {
            val body = DnsCnameMessage.query(cleanHost).toRequestBody("application/dns-message".toMediaType())
            val request = Request.Builder().url(DOH_ENDPOINT).post(body)
                .header("Accept", "application/dns-message").build()
            val chain = client.newCall(request).execute().use { response ->
                require(response.isSuccessful) { "DNS query HTTP ${response.code}" }
                val source = response.body?.source() ?: error("Empty DNS response")
                source.request(65536)
                require(source.buffer.size <= 65535) { "DNS response is too large" }
                DnsCnameMessage.canonicalNames(source.readByteArray(), cleanHost)
            }
            val detected = chain.firstNotNullOfOrNull { name -> findCloakedTracker(name)?.let { name to it } }
            when {
                detected != null -> CnameResult.CloakingDetected(detected.first, detected.second.trackerName)
                chain.isNotEmpty() -> CnameResult.Clean(chain.last())
                else -> CnameResult.DirectResolution
            }
        } catch (error: Exception) {
            CnameResult.Error(error.localizedMessage ?: "DNS lookup failed")
        }
    }

    /**
     * Determines whether a given canonical hostname belongs to a known cloaked tracker signature.
     */
    fun findCloakedTracker(cnameHost: String): CloakedTrackerSignature? {
        val lowerCname = cnameHost.lowercase(Locale.ROOT)
        val activeSignatures = if (dynamicSignatures.isNotEmpty()) dynamicSignatures else BASELINE_TRACKERS
        return activeSignatures.firstOrNull { signature ->
            lowerCname == signature.domainSuffix || lowerCname.endsWith(".${signature.domainSuffix}")
        }
    }
}
