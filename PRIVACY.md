# Privacy Policy for LinkDeck

**Last updated: October 16, 2026**

LinkDeck is an Android link routing and cleaning app developed by Kaunik Chakraborty. It has no accounts, advertising SDKs, analytics SDKs, or remote crash reporting. LinkDeck does not operate a backend that receives your links.

## Links and local processing

Tracking-parameter removal, de-AMPing, QR generation, and QR decoding run on your device. Camera frames and imported images are not uploaded. Android package queries discover apps that can open or share a link; the installed-app results are not uploaded.

URLs can contain personal information, login codes, or other sensitive content. LinkDeck keeps the original address for opening, copying, and sharing when you request those actions. Recognized secrets are hidden in inspector diagnostics. Editing reveals the address to you and to the keyboard you use. Redaction cannot identify every kind of personal information in arbitrary URLs.

LinkDeck does not maintain an automatic browsing history. Active links and editing drafts are held for the current session. Android manages activity and intent state. Links you explicitly save to widgets are stored until you delete them. QR images prepared for sharing may remain in the app's private cache until that cache is cleared.

## Local storage and backups

Private app storage holds settings, custom cleaning rules, routing rules, remembered app choices, pinned share targets, and widget links you choose to save. Saved URLs and website patterns may themselves contain personal information.

Android backup is disabled. Backup rules also exclude app files, databases, preferences, and app-managed external files from cloud backup and device transfer. Clearing app storage or uninstalling the app removes its local configuration; copies you have shared to other apps are controlled by those apps.

## Optional network features

### Redirect checking

When redirect checking is enabled, LinkDeck makes GET requests to the selected URL and its redirect destinations to inspect response headers. This can apply to ordinary links as well as shortened links. Those servers receive the requested path and query, your network IP address, and normal connection metadata. Requests do not carry browser cookies or authentication headers from other apps. Response bodies are not used to display pages or stored as browsing history.

Recognized login, signed, and unsubscribe links are excluded from automatic probes to avoid consuming a one-time action. Private, loopback, reserved-network destinations, embedded credentials, and unsupported ports are rejected for network probes. You can disable redirect checking in Settings to prevent these requests.

### Certificate inspection

Tapping Inspect Certificate opens a TLS connection to the destination host and permitted web port. It verifies the hostname and certificate chain and reads public certificate metadata. No HTTP request, URL path, or query is sent by this inspection. The server and network can still observe connection metadata, including the hostname where TLS requires it.

### DNS CNAME inspection

This option is on by default and can be disabled in Settings. When enabled, tapping Inspect Certificate also sends the destination hostname in a DNS-over-HTTPS query to Quad9 at `dns.quad9.net`. Quad9 receives the hostname and connection metadata; the URL path and query are not included. Quad9's handling of requests is governed by [its privacy policy](https://quad9.net/privacy/policy/). An existing explicit setting is retained when updating the app.

## Clipboard, sharing, and the keyboard

LinkDeck reads the clipboard after a user-triggered Paste, widget paste, or Clean Clipboard tile action. It does not monitor the clipboard in the background. Copy actions and successful clipboard cleaning write the requested result back to Android's clipboard. Copied content is marked sensitive so Android versions that support this flag can hide clipboard previews.

Other apps, keyboards, clipboard managers, or device features may access clipboard content under their own permissions and policies. When you open or share a link, the receiving app gets the full address you selected. QR images shared through the system share sheet are made available to the receiving app through a temporary content URI permission.

## Permissions

- **Internet:** redirect requests, certificate inspection, and enabled DNS checks.
- **Camera:** optional, on-device QR scanning. Gallery import uses the system picker.
- **Package visibility:** scoped queries for web handlers and text sharing. LinkDeck does not request QUERY_ALL_PACKAGES.

## Contact and source

The source is available at [LinkDeck on GitHub](https://github.com/kaunik-chakraborty/LinkDeck). Report privacy concerns through the repository's [issue tracker](https://github.com/kaunik-chakraborty/LinkDeck/issues) or contact the developer at contact.kaunik@gmail.com. This developer contact information is public; it is not information collected from app users.
