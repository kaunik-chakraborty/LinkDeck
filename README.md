# LinkDeck

<p align="center">
  <strong>Privacy-first, on-device Android link routing companion &amp; default browser proxy.</strong>
</p>

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=com.linkdeck.android"><img src="https://img.shields.io/badge/Google_Play-Available_Now-414141?style=flat-square&logo=google-play&logoColor=white" alt="Google Play" /></a>
  <a href="https://github.com/kaunik-chakraborty/LinkDeck/stargazers"><img src="https://img.shields.io/github/stars/kaunik-chakraborty/LinkDeck?style=flat-square&color=blue" alt="GitHub Stars" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache_2.0-blue.svg?style=flat-square" alt="License: Apache 2.0" /></a>
  <img src="https://img.shields.io/badge/Platform-Android_10+-brightgreen.svg?style=flat-square" alt="Platform: Android 10+" />
  <img src="https://img.shields.io/badge/Language-Kotlin_100%25-orange.svg?style=flat-square" alt="Kotlin 100%" />
  <img src="https://img.shields.io/badge/Telemetry-0%25_(100%25_On--Device)-success.svg?style=flat-square" alt="Zero Telemetry" />
</p>

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=com.linkdeck.android">
    <img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" height="70" alt="Get it on Google Play" />
  </a>
</p>

---

## Table of Contents

- [Download](#download)
- [Overview](#overview)
- [Key Features](#key-features)
- [Privacy & Security Architecture](#privacy--security-architecture)
- [Walkthrough & First-Time Onboarding](#walkthrough--first-time-onboarding)
- [Home Screen Widgets](#home-screen-widgets)
- [System Requirements](#system-requirements)
- [Building & Testing](#building--testing)
- [Screenshots](#screenshots)
- [Community & Policies](#community--policies)
- [License](#license)

---

## Download

LinkDeck is available for free on Google Play:

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=com.linkdeck.android">
    <img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" height="70" alt="Get it on Google Play" />
  </a>
</p>

Direct Link: [https://play.google.com/store/apps/details?id=com.linkdeck.android](https://play.google.com/store/apps/details?id=com.linkdeck.android)

---

## Overview

**LinkDeck** acts as your smart, lightweight default browser proxy on Android. Whenever you tap a web link in any chat, social media, or email application, LinkDeck intercepts the request and gives you total control:

1. **Unrolls AMP Links On-Device**: Bypasses Google AMP viewers, AMP Project CDN caches, Cloudflare/Bing AMP caches, and publisher subdomains into direct canonical URLs.
2. **Unfurls Shortened Links On-Device**: Probes redirects (`bit.ly`, `t.co`, `tinyurl.com`, `amzn.to`) locally before opening.
3. **Strips Tracking Parameters**: Removes marketing analytics tokens (`utm_*`, `fbclid`, `gclid`, `msclkid`, `twclid`, `igshid`, `_hsenc`).
4. **Applies Custom Routing Rules**: Opens specific websites or wildcard paths (e.g. `youtube.com/shorts/*`) in your favorite native apps.
5. **Presents a Clean Chooser**: Lets you launch with 1 tap, pin favorite share targets, inspect HTTP hops, or toggle "Always" routing per domain.

---

## Key Features

| Feature | Description |
| :--- | :--- |
| **On-Device De-AMPing Engine** | Automatically unrolls Google AMP viewers (`google.com/amp/s/...`), AMP Project CDN caches (`*.cdn.ampproject.org`), Cloudflare/Bing AMP caches, and publisher subdomains (`amp.reddit.com`) into canonical publisher URLs with zero network calls, immediately unlocking native Android app discovery. |
| **On-Device Redirect Resolver** | Unfurls redirect chains on-device with bounded hop limits, timeouts, and cycle detection. |
| **SSRF & Private Network Shield** | Automatically blocks private IPv4/IPv6 ranges (`127.0.0.0/8`, `10.0.0.0/8`, `192.168.0.0/16`, `169.254.0.0/16`, `fc00::/7`, `fe80::/10`, CGNAT, IPv4-mapped IPv6) and dangerous ports. |
| **Smart Tracking Cleaner** | Removes recognized campaign tags and site-specific trackers, including Amazon product ad parameters. Keeps product options, search filters, encoding, parameter order, and fragments; skips recognized signed and authentication URLs. See [cleaning rules](docs/url-cleaning.md). |
| **Copy & Edit URLs** | Copy the active URL from the chooser, or edit it in Link details. Applying an edit checks the new destination and refreshes available apps before you choose where to open it. |
| **Deterministic Routing Rules** | Create custom domain and wildcard path rules (`youtube.com/shorts/*`) to automatically route links to preferred apps. |
| **Per-Domain Saved Preferences** | Choose "Always" or "Just once" per domain with runtime package validation and one-tap "Forget" management. |
| **On-Demand TLS Certificate Inspector** | Probes X.509 certificates, TLS protocols (`TLSv1.3`), cipher suites, issuer CA, subject SANs, validity window, and 1-tap copyable SHA-256 fingerprint on-demand. |
| **On-Device Threat & Phishing Heuristics** | Detects Punycode / IDN homoglyph spoofing (`xn--...`), deceptive userinfo credentials, raw IP hosts, and cleartext HTTP with zero cloud calls. |
| **DNS CNAME Cloaking Detector** | Optional hostname-only checks through Quad9 identify aliases pointing to known tracking services. On by default. |
| **Share Sheet Link Cleaner** | Share links directly to LinkDeck from any app (YouTube, Instagram, X) to strip tracking tokens and forward clean links in 1 tap, with an optional toggle to keep original link. |
| **Link Inspector & Redaction** | Inspect redirect hops, HTTP status codes, and routing explanations with sensitive parameter redaction (`token=[redacted]`, `code=[redacted]`). |
| **Material You & Typography** | Full Material Design 3 Monet dynamic wallpaper tinting and 6 curated modern typefaces (Inter, Outfit, Manrope, DM Sans, Space Grotesk, Plus Jakarta Sans). |
| **Dedicated 2-Tab Features Guide** | Built-in complete guide covering everyday user privacy walkthroughs and in-depth technical security architecture. |
| **Interactive Walkthrough** | Built-in 4-slide onboarding guide for new users, replayable anytime from Settings. |
| **Offline QR Code Scanner &amp; Shield** | High-performance, 100% on-device CameraX &amp; ZXing scanner that intercepts physical QR codes, sanitizes trackers, unrolls AMP links, and evaluates phishing heuristics before opening (anti-quishing protection). Also supports scanning QR codes directly from gallery images and screenshots offline. |
| **Offline QR Code Generator** | Generates high-resolution, high-contrast Material 3 QR codes on-device for any sanitized link with 1-tap clipboard copying and secure PNG sharing via FileProvider. |
| **Quick Settings "Clean Clipboard" Tile** | 1-tap dedicated Android Quick Settings tile to sanitize, de-AMP, and strip tracking from your clipboard in-place with instant visual feedback and lock screen safety. |
| **Home Screen Widgets &amp; Shortcuts** | Multi-link quick paste widget, status widget, and launcher long-press App Shortcuts for 1-tap clipboard cleaning and QR scanning directly from your home screen. |

---

## Privacy & Security Architecture

LinkDeck keeps cleaning and routing rules on the device:

- **Local cleaning**: Parameter removal, de-AMPing, and rule matching use local code. Enabled redirect checks make requests to the selected link and its redirect destinations.
- **No telemetry backend**: No analytics, advertising, or remote crash-reporting SDKs.
- **Local saved data**: No automatic browsing-history database. Widget links and routing choices are saved only when requested.
- **No WebView**: LinkDeck does not render remote pages or execute JavaScript.
- **Backup isolation**: App storage is excluded from Android cloud backup and device transfer.
- **Scoped permissions**: Internet for enabled network checks and optional camera access for QR scanning. No QUERY_ALL_PACKAGES, Accessibility service, overlay, or storage permission.

Read the [privacy policy](PRIVACY.md) for network destinations, clipboard handling, and local storage details.

---

## Walkthrough & First-Time Onboarding

LinkDeck includes an interactive 4-slide onboarding guide introducing users to:
1. **Smart Link Companion**: 1-tap direct launch, browser discovery, and pinned share apps.
2. **Clean & Private by Design**: Tracking parameter stripping and safe redirect unfurling.
3. **Automate with Smart Rules**: Custom domain/path rules and per-domain preferences.
4. **Make LinkDeck Your Default**: 1-tap shortcut to set LinkDeck as the Android Default Browser.

*You can replay the walkthrough anytime from **Settings > About > App Walkthrough**.*

---

## Home Screen Widgets & Quick Settings

- **Quick Settings "Clean Clipboard" Tile**: Add LinkDeck's tile to your Android Quick Settings panel to sanitize, de-AMP, and strip tracking parameters from whatever link is in your clipboard with 1 tap, without leaving your active app.
- **Multi-Link & Quick Paste Widget** (`LinkDeckMultiLinkWidget`): Paste and open links instantly from your clipboard, manage quick links, and jump to settings.
- **Status Widget** (`LinkDeckStatusWidget`): Shows current protection status and offers 1-tap diagnostic test shortcuts.

---

## System Requirements

- **Operating System**: Android 10 (API 29) through Android 16 (API 36)
- **Architecture**: Kotlin application code with CameraX native libraries for ARM and x86 devices. APK checks verify 16 KB library alignment for Android 15/16.

See [Android compatibility testing](docs/android-compatibility.md) for the API matrix and manufacturer device checks.

---

## Building & Testing

### Prerequisites
- JDK 17
- Android SDK 36

### Build Commands
```bash
# Run unit tests
./gradlew testDebugUnitTest

# Assemble debug APK
./gradlew assembleDebug

# Assemble optimized release APK
./gradlew assembleRelease
```

---

## Screenshots

<p align="center">
  <img src="docs/screenshots/LinkDeck_Home.png" width="31%" alt="Home Dashboard" />
  <img src="docs/screenshots/LinkDeck_Chooser_Sheet.png" width="31%" alt="Link Chooser" />
  <img src="docs/screenshots/LinkDeck_Link_Details.png" width="31%" alt="Link Details" />
</p>
<p align="center">
  <img src="docs/screenshots/LinkDeck_Custom_Rules.png" width="31%" alt="Custom Parameter Rules" />
  <img src="docs/screenshots/LinkDeck_Routing_Rule.png" width="31%" alt="Routing Rules" />
  <img src="docs/screenshots/LinkDeck_Settings.png" width="31%" alt="Settings" />
</p>

---

## Community & Policies

We welcome contributions! Please review our community and security guidelines:

- **[Contributing Guide](CONTRIBUTING.md)**: Development setup, architectural rules, and pull request guidelines.
- **[Security Policy](SECURITY.md)**: Threat model, security boundaries, and vulnerability reporting.
- **[Code of Conduct](CODE_OF_CONDUCT.md)**: Contributor standards and community pledge.

---

## License

LinkDeck is open-source software licensed under the **[Apache License, Version 2.0](LICENSE)**. Bundled font licenses are listed in [third-party notices](THIRD_PARTY_NOTICES.md).

---

<p align="center">
  If you find LinkDeck useful, please consider starring the project on <a href="https://github.com/kaunik-chakraborty/LinkDeck">GitHub</a>!
</p>
