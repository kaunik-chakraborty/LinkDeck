package com.linkdeck.android.ui.guide

/**
 * Typed domain model representing a single guide or specification item.
 */
data class GuideItem(
    val id: String,
    val index: Int,
    val title: String,
    val description: String,
    val example: String? = null
)

/**
 * Central repository delivering data-driven content for the Features & Architecture Guide.
 */
object GuideRepository {

    fun getSimpleGuideItems(): List<GuideItem> = listOf(
        GuideItem(
            id = "default_browser",
            index = 1,
            title = "Default Browser Gateway",
            description = "Android routes all web links through the default browser. Setting LinkDeck as default gives you total control when tapping links in WhatsApp, Instagram, Telegram, Slack, or Gmail.",
            example = "Tapping a link won't force you into Chrome. Instead, LinkDeck displays an interactive chooser with your web browsers and native apps."
        ),
        GuideItem(
            id = "tracking_cleaner",
            index = 2,
            title = "Tracking Parameter Cleaner",
            description = "Removes recognized advertising and analytics fields, including campaign tags, click IDs, Amazon product ad parameters, and social sharing tokens. Site-specific rules keep search filters, product options, and playback settings. Signed links, login flows, and email unsubscribe links are left intact by default.",
            example = "https://example.com/article?id=42&utm_source=share\n→ https://example.com/article?id=42\nUse Copy URL in the chooser, or Edit URL to change the address in Link details."
        ),
        GuideItem(
            id = "de_amping_engine",
            index = 3,
            title = "Automatic On-Device De-AMPing",
            description = "Unwraps Google AMP viewers, AMP Project CDN caches, Cloudflare/Bing AMP caches, and publisher AMP subdomains into direct canonical publisher URLs with zero network calls and zero tracking.",
            example = "https://www.google.com/amp/s/reddit.com/r/android\n→ Unwrapped to: https://reddit.com/r/android\n(Immediately unlocks Android native app discovery so you can open the Reddit app directly instead of being trapped in Google Search!)"
        ),
        GuideItem(
            id = "redirect_unfurler",
            index = 4,
            title = "Short Link Redirect Unfurler",
            description = "Probes shortened links (bit.ly, t.co, tinyurl, amzn.to) safely on-device so you see the real, unshortened destination before your browser loads it.",
            example = "https://go.example/offer\n→ https://shop.example/item/42\nLink details shows the destination and each redirect hop."
        ),
        GuideItem(
            id = "phishing_alerts",
            index = 5,
            title = "Lookalike & Phishing Protection",
            description = "Detects fake lookalike websites using international Cyrillic/Greek letters (Punycode IDN), deceptive embedded credentials, and unencrypted cleartext HTTP.",
            example = "https://xn--pple-43d.com looks like 'apple.com' but uses a Cyrillic 'а'. LinkDeck flags it with a high-severity security alert."
        ),
        GuideItem(
            id = "ssl_inspector",
            index = 6,
            title = "SSL / TLS Certificate Inspector",
            description = "Checks the server certificate and hostname when you tap Inspect Certificate. Shows the issuer, validity dates, negotiated encryption, and SHA-256 fingerprint. An HTTPS address alone does not confirm certificate trust.",
            example = "Warns you if a destination uses unencrypted plain HTTP where credentials can be intercepted over public Wi-Fi."
        ),
        GuideItem(
            id = "cname_cloaking",
            index = 7,
            title = "DNS CNAME Cloaking Detector",
            description = "Checks whether a hostname points to a known tracking service through a DNS alias. On by default. When enabled, certificate inspection sends the hostname to Quad9 over HTTPS; the URL path and query are not included."
        ),
        GuideItem(
            id = "share_clean",
            index = 8,
            title = "Share via LinkDeck (Clean & Forward)",
            description = "Select LinkDeck when sharing a link from any app. Strips tracking parameters instantly and allows 1-tap forwarding to WhatsApp, Signal, or clipboard, with an optional toggle to keep original parameters if desired."
        ),
        GuideItem(
            id = "routing_rules",
            index = 9,
            title = "Custom Routing Rules & Preferred Apps",
            description = "Define automatic routing rules for domains (reddit.com → Reddit app) or specific paths (youtube.com/shorts/* → NewPipe), and save per-domain 'Always' app preferences."
        ),
        GuideItem(
            id = "widgets",
            index = 10,
            title = "Home Screen Widgets & Quick Settings Tile",
            description = "Includes 2 dedicated home screen widgets and a Quick Settings tile:\n• Clean Clipboard QS Tile: Pull down your notification shade and tap to sanitize, de-AMP, and strip tracking from your clipboard in 1 tap.\n• Multi-Link & Paste Widget: 1-tap clipboard paste & open, paste & save, and 4 customizable quick links.\n• Status Widget: Live protection status, 1-tap test link shortcut, and dashboard access."
        ),
        GuideItem(
            id = "appearance",
            index = 11,
            title = "Custom Typography & OLED Dark Theme",
            description = "Personalize your experience with 6 typography options (Inter, Outfit, Manrope, DM Sans, Space Grotesk, Plus Jakarta Sans), Material You dynamic colors, and OLED Pure Dark mode."
        ),
        GuideItem(
            id = "custom_parameter_rules",
            index = 12,
            title = "Custom Parameter Rules",
            description = "Add rules for site-specific parameters the built-in cleaner does not recognize, or allow a parameter a site needs. Rules support exact names, prefix wildcards, and domain scoping. Allow rules take precedence. Explicit block rules also apply to signed links, so scope them to sites you have tested.",
            example = "Block: 'local_tracker' on example.com\nAllow: 'utm_source' on a site that requires it"
        ),
        GuideItem(
            id = "qr_scanner_generator",
            index = 13,
            title = "Offline QR Code Scanner & Generator",
            description = "Safely scan QR codes from your camera or photo gallery without tracking. LinkDeck automatically removes invasive ad tags, unrolls AMP links, and warns you about suspicious phishing links before opening. You can also generate clean QR codes to easily share links with others offline.",
            example = "Point your camera at a restaurant or billboard QR code. LinkDeck strips tracking parameters and gives you an interactive preview with full control before visiting the website."
        )
    )

    fun getTechnicalGuideItems(): List<GuideItem> = listOf(
        GuideItem(
            id = "intent_sanitizer",
            index = 1,
            title = "Intent Sanitization & Scheme Whitelisting",
            description = "• Strict HTTP/HTTPS scheme whitelist in IntentSanitizer. Drops javascript:, content:, file:, and intent: URI schemes to eliminate arbitrary code execution.\n• Strips incoming intent extras and clip data to neutralize Android intent injection attacks.\n• Enforces a 4,096 character upper bound to prevent pathological memory denial-of-service."
        ),
        GuideItem(
            id = "tracking_engine",
            index = 2,
            title = "Query Parameter Cleaning",
            description = "• Matches recognized campaign names and site/path-specific tracking fields locally.\n• Decodes parameter names once for matching, including custom rules. Surviving fields, duplicate values, empty fields, paths, and fragments retain their original encoding and order.\n• Skips automatic cleaning for recognized signatures, authentication fields, email actions, protected redirect wrappers, and ambiguous semicolon-delimited queries.\n• Generic names such as tag, si, source, and feature are only removed in supported site contexts."
        ),
        GuideItem(
            id = "deamp_engine_tech",
            index = 3,
            title = "RFC 3986 On-Device De-AMPing Engine",
            description = "• Pure on-device URI and regex parser unrolls Google AMP viewers (/amp/s/), Google search click redirects (/url?q=), AMP Project CDN caches (*.cdn.ampproject.org), Cloudflare/Bing caches, and publisher subdomains (amp.example.com).\n• Reconstructs canonical publisher URLs with UTF-8 decoding, strips AMP tracking parameters (amp_js_v, amp_gsa, usqp), and preserves functional parameters and fragment anchors.\n• Completely offline with zero network lookups, zero telemetry, and full SSRF safety validation."
        ),
        GuideItem(
            id = "tls_inspector",
            index = 4,
            title = "TLS Certificate Inspection",
            description = "• Connects to a validated public address and verifies the requested hostname with the platform trust manager. No HTTP request is sent.\n• Shows the negotiated TLS protocol and cipher, certificate issuer and subject, validity dates, public key size, and SHA-256 fingerprint.\n• Retains available certificate metadata from a failed handshake without accepting an untrusted connection."
        ),
        GuideItem(
            id = "cname_cloaking_doh",
            index = 5,
            title = "RFC 8484 DNS-over-HTTPS CNAME Engine",
            description = "• On by default. When enabled, sends hostname-only DNS queries to Quad9 using RFC 8484 POST requests.\n• Uses 2.5-second connection/read timeouts and a 5-second request deadline. Validates the question and bounds compressed DNS names, response size, and CNAME chain length.\n• Compares returned aliases with the bundled tracker-domain list. An unavailable lookup does not count as a clean result."
        ),
        GuideItem(
            id = "ssrf_filter",
            index = 6,
            title = "SSRF & Private Network Subnet Filter",
            description = "• Checks every resolved address before redirect requests and certificate connections. Connections use those checked addresses to prevent a second DNS lookup from bypassing validation.\n• Rejects loopback, private, link-local, carrier-grade NAT, and other reserved addresses, including their IPv6 forms."
        ),
        GuideItem(
            id = "binder_caching",
            index = 7,
            title = "Installed App Discovery Cache",
            description = "• AppResolver caches browser discovery in memory for 60 seconds.\n• Reuses cached results to reduce repeated PackageManager calls when opening the chooser."
        ),
        GuideItem(
            id = "widget_remoteviews",
            index = 8,
            title = "AppWidget RemoteViews & QS TileService",
            description = "• Multi-Link and Status widgets dispatch immutable PendingIntent actions to WidgetActionActivity.\n• The Quick Settings tile requests an unlock when needed and opens a foreground activity for clipboard access. Clipboard reads wait for window focus."
        ),
        GuideItem(
            id = "rule_evaluator",
            index = 9,
            title = "Deterministic Rule & Path Pattern Evaluator",
            description = "• RoutingRuleEvaluator executes exact host matching and hierarchical glob/wildcard path pattern matching (e.g. /shorts/*, /r/*).\n• Enforces strict priority resolution: Rule matching precedes 'Always' domain preferences, which precede manual chooser selection."
        ),
        GuideItem(
            id = "zero_telemetry",
            index = 10,
            title = "Zero Telemetry & Local Persistence",
            description = "• Zero tracking SDKs, zero crash reporting services, zero cloud accounts, and zero background data transmission.\n• All routing rules, quick link deck slots, and preferences are stored in app-private SharedPreferences with immediate 1-tap wipe support."
        ),
        GuideItem(
            id = "custom_rules_engine",
            index = 11,
            title = "Custom Parameter Rule Evaluation Engine",
            description = "• Pure, deterministic rule evaluator resolving ALLOW, BLOCK, and NEUTRAL states.\n• ALLOW rules strictly override default blocklists, allowing granular domain unbreaking.\n• In-memory caching with atomic SharedPreferences JSON persistence for zero-latency lookups.\n• Normalizes subdomains and handles wildcard prefixes without regular expression backtracking vulnerabilities."
        ),
        GuideItem(
            id = "qr_engine_tech",
            index = 12,
            title = "On-Device CameraX & ZXing QR Subsystem",
            description = "• High-efficiency ImageAnalysis pipeline extracts 8-bit Y-plane luminance buffers directly from camera frames with PlanarYUVLuminanceSource, bypassing heavy Bitmap conversions.\n• Dual-pass adaptive binarization: HybridBinarizer for optimal edge contrast, with automatic fallback to GlobalHistogramBinarizer for uneven lighting.\n• Scanned web payloads pass through IntentSanitizer, DeAmpEngine, and LinkThreatAnalyzer (Punycode lookalike spoofing, embedded userinfo credentials, raw IP addresses, cleartext HTTP) with zero network lookups.\n• QR matrix generator utilizes ZXing BitMatrix rendering with configurable error correction (Level M/H) and cached FileProvider sharing."
        )
    )
}
