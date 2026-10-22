# Android compatibility

LinkDeck supports Android 10 (API 29) through Android 16 (API 36). Builds use JDK 17, Gradle 8.13, and Android Gradle Plugin 8.11.1, which supports compile SDK 36.

The Gradle daemon criteria and Kotlin toolchain select JDK 17. Install JDK 17 before building. In Android Studio, use the project daemon criteria or select a JDK 17 installation as the Gradle JDK. The IDE itself can continue using its bundled runtime. Machine-specific JDK paths belong in ignored local configuration.

## Automated checks

The Android workflow runs unit tests, debug and release lint, both APK builds, and native library alignment checks. Lint errors fail the build. GitHub Actions dependencies are pinned to commits, and jobs have read-only repository permissions.

The emulator matrix covers API 29, 30, 31, 32, 33, 34, 35, and 36. Device tests cover chooser copy/edit/apply/cancel, rotation, back navigation, enlarged action labels, clipboard cleaning after window focus, platform trust-manager availability, widget inflation, font and camera-library loading, and gallery QR decoding. A workflow definition describes the intended coverage; successful runs provide the verification record.

Local verification on October 16, 2026:

| Android version | API | Device tests |
| --- | --- | --- |
| Android 10 | 29 | 18 passed |
| Android 12L | 32 | 18 passed |
| Android 15 | 35 | 18 passed |
| Android 16 | 36 | 18 passed |

The same verification passed 322 unit tests, debug/release builds, AAB validation, and lint with zero errors. Lint still reports 241 warnings. The Android 12L inspector was also checked at 200% system font size. On Android 16, Copy URL, Edit URL, and Inspect Certificate had matching background colors in light/dark themes with dynamic colors enabled and disabled. These runs used ARM64 emulators; the Android 16 emulator reports 4 KB pages. Physical-device and 16 KB runtime results remain unverified. The other API levels are configured in CI and have not been run locally.

An APK generated from the release AAB was also checked on Android 16. The minified build opened the home/settings screens, routing editor, custom parameter rules, chooser, and inspector. A saved Satoshi selection displayed Inter. Documentation screenshots were captured from that build using synthetic links and rules, without EXIF identifiers or capture timestamps.

Local verification on October 23, 2026 passed 323 unit tests and all 20 device tests on both Android 10 and Android 16. The additional tests cover hiding the entire DNS CNAME section when disabled, retaining that behavior after activity recreation, and showing or clearing DNS results. These UI tests use synthetic certificate and DNS results. Settings tests verify the enabled default, reset behavior, and preservation of saved choices. Debug lint reported zero errors and 241 warnings.

The optimized version 1.4.4 release was checked separately on Android 10 and Android 16 emulators on October 23, 2026. A locally rebuilt, unoptimized version code 8 APK and the optimized code 9 APK used the same temporary test signer. Upgrade checks retained onboarding, disabled routing/redirect/DNS preferences, and a custom parameter rule. The optimized APK passed URL cleaning and edit/apply, live certificate verification with the DNS section disabled, font selection, routing-editor inflation, QR generation and image sharing, camera startup, and rotation. These runs recorded no app crashes. Production signing and physical-device checks remain separate release steps.

Run locally with:

```sh
./gradlew testDebugUnitTest lintDebug lintRelease assembleDebug assembleRelease
./gradlew connectedDebugAndroidTest
python3 tools/check_apk_compatibility.py app/build/outputs/apk/debug/app-debug.apk app/build/outputs/apk/release/app-release-unsigned.apk
```

CameraX includes native libraries. The APK check examines ELF LOAD alignment, RELRO protection boundaries, and uncompressed ZIP offsets for 16 KB compatibility. Testing on a 16 KB page-size device provides an additional runtime check.

## Platform behavior

- Quick Settings uses a PendingIntent on Android 14 and newer, with the Intent API retained for Android 10–13.
- Clipboard actions wait for window focus. A timer cannot grant foreground clipboard access.
- Material You is applied when the device supports it and the user enables it. Other configurations use the app palette.
- The inspector handles keyboard and navigation padding once, and action buttons allow labels to wrap as text grows.
- QR camera frames respect row and pixel strides. Gallery decoding runs off the main thread with bounded image dimensions.
- Network probes reject credentials, unsupported ports, and private or reserved addresses. HTTP requests use the checked DNS addresses; certificate probes connect to checked addresses while verifying the requested hostname.
- Certificate failures retain diagnostic metadata without accepting an untrusted TLS connection.
- User data is excluded from cloud backup and device transfer, and copied content is marked sensitive to suppress supported clipboard previews.
- Saved selections for retired fonts map to their open-license replacements.

## Manufacturer device checks

Physical-device validation is needed for Pixel, Nothing, Samsung, Xiaomi, Oppo, and Motorola software. Record the model, Android version, security patch, navigation mode, and result in the release testing notes.

For each device, check:

1. Default browser selection, incoming links, app discovery, saved routing, and sharing to another app.
2. Chooser and inspector actions with gesture and three-button navigation, rotation, split screen, and 200% font size.
3. Light/dark themes and Material You enabled/disabled where available.
4. Quick Settings clipboard cleaning with the device locked and unlocked, plus widget paste/open/save actions.
5. Camera permission denial and revocation, camera QR scanning, torch availability, and gallery import.
6. Redirect and certificate failure handling with no connection, a VPN, IPv6, and private-network destinations.

Manufacturer-specific results must come from those devices. Emulator results cover Android API behavior and do not establish OEM test results.
