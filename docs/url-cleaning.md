# URL cleaning

The cleaner runs locally. It removes recognized tracking query fields without fetching a page or guessing which remaining fields a server needs. The same cleaner serves the chooser, share sheet, clipboard, and QR generator.

## Rule data and builds

The reviewed source is [`tracking-rules.json`](../app/src/main/url-rules/tracking-rules.json). It has a format version, a ruleset version, a review date, query protection exceptions, and named rule groups. Rules can match exact hosts, domains and their subdomains, exact paths, path prefixes, or anchored path patterns. Exceptions take precedence within a rule.

[`generateTrackingRules`](../gradle/url-rules.gradle) validates the source during every build and generates read-only Kotlin collections under `app/build/generated/`. The app indexes exact parameter names once, then checks only relevant rule scopes. It does not parse a JSON asset or fetch rules at runtime.

Validation rejects unknown or missing fields, duplicate IDs or list entries, invalid hosts and paths, invalid regular expressions, broad tracking prefixes, and common functional parameters used as global rules. The generated source carries the ruleset version and SHA-256 digest. Tests check both against the source and require independent URL fixtures for every rule group.

To update a rule, edit the JSON, increment its version, and add removal and compatibility examples in [`url-cleaning-cases.json`](../app/src/test/resources/url-cleaning-cases.json). Include the reason for the change and its compatibility evidence in the pull request. Run `./gradlew generateTrackingRules testDebugUnitTest assembleDebug assembleRelease`.

Test fixtures use synthetic product IDs and campaign values. Site-specific fixtures use the actual host to exercise matching; URL-cleaning examples shown in the app use reserved example domains.

## Matching

Campaign namespaces (`utm_`, `mtm_`, `piwik_`) and recognized analytics/click identifiers are matched case-insensitively. Other families use exact names: a parameter starting with `ad_`, `sc_`, `pk_`, `ig_`, or `tracking_` is not sufficient evidence of tracking.

Ambiguous names require a known host and, where needed, a supported path. Examples include YouTube video sharing tokens, Amazon product advertising fields, eBay item attribution, AliExpress item recommendations, and Google search attribution. Domain comparisons require a label boundary; `amazon.in.example.org` does not match Amazon. Amazon rules are limited to known retail hosts and product routes.

Names are percent-decoded once for matching, including custom rules. Remaining query fields keep their original bytes and order, including duplicates, flags, empty values, and empty fields. Paths, authorities, nested URL values, and fragments are not rewritten.

## Destination safeguards

- Recognized signature and authentication fields disable automatic cleaning for the entire query. Removing even an ordinary campaign field may invalidate a signed URL.
- Email unsubscribe/view links, Hive recipient tokens, known ad redirectors, shorteners, and URL Defense wrappers have exceptions because identifiers can be required to reach the destination. When redirect checking resolves a wrapper, the destination is cleaned separately. If it cannot resolve it, the wrapper query stays intact.
- Semicolon-delimited queries and malformed URIs are left untouched.
- Amazon product options and routing fields such as `psc`, `th`, `smid`, `ref`, `ref_`, `sr`, and `content-id` remain. Search keywords, filters, and sorting remain on search pages. Amazon's `/ref=...` path suffix is also kept.
- YouTube timestamps and playlists, eBay variations, and AliExpress SKU selections remain.
- Automatic redirect requests also skip recognized signed, login, and unsubscribe URLs, so inspecting a link does not consume its one-time action.

Custom allow rules take precedence over block rules and built-in rules. Explicit custom block rules can remove fields even from a signed or authentication URL. Semicolon and URI parsing safeguards still apply.

No list can determine the meaning of every query parameter on every website. Unknown names remain available for custom rules. A new default rule should include evidence of its use, its host/path scope, a removal test, and tests for nearby functional fields.

## Editing from the chooser

Copy URL copies the selected cleaned or original URL. Edit URL opens the inspector with that URL as an editable draft. The read-only diagnostics remain redacted; editing exposes the full address only after that action. Drafts and the selected destination survive configuration changes in memory and are excluded from view saved state and fragment arguments. Rotation reuses completed redirect results.

Apply URL validates HTTP/HTTPS input using the existing sanitizer, then reruns the configured redirect, de-AMP, cleaning, and app discovery steps. A matching saved app does not open automatically after an edit. Cancel discards the draft.
