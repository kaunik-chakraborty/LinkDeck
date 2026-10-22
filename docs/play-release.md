# Play Store update

The release configuration is version **1.4.3**, version code **8**, minimum API **29**, and target API **36**.

## Build and signing

Use the project Gradle wrapper with JDK 17:

```sh
./gradlew testDebugUnitTest lintDebug lintRelease assembleRelease bundleRelease
```

The command-line bundle is `app/build/outputs/bundle/release/app-release.aab`. Without a local signing configuration it is unsigned. In Android Studio, generate a signed Android App Bundle using the existing application's upload key. Keep the key, passwords, and signing configuration outside Git. The update must use the same application ID, and its version code must exceed every version code already uploaded to Play Console.

The project selects JDK 17 through Gradle daemon criteria. If Studio retains a stale JVM selection, select the project criteria or a JDK 17 installation in its Gradle settings and sync again. The IDE runtime can remain separate.

## Release verification

1. Run the Android workflow and review every API 29–36 result. Test an internal-track build on manufacturer devices using the [compatibility checks](android-compatibility.md).
2. Validate the AAB using Google's bundletool. Confirm its configuration requests `PAGE_ALIGNMENT_16K`, generate APKs from it, and run `tools/check_apk_compatibility.py` on the generated APKs.
3. Review the updated [privacy policy](../PRIVACY.md) and the Play Console Data safety answers together. Redirect requests contact destination servers; enabled DNS inspection sends hostnames to Quad9. Local cleaning, QR processing, and routing configuration do not use a LinkDeck backend.
4. Check that the signed release has debugging disabled and contains no signing keys, local configuration, credentials, test resources, or retired fonts.
5. Review [font notices](../THIRD_PARTY_NOTICES.md). Earlier repository commits retain the retired font files, former product URL examples, and original screenshot metadata. Current-file replacements do not remove historical copies. Coordinate any published-history cleanup with contributors before rewriting history.

The README and privacy policy contain developer attribution and contact details. Publishing a repository also publishes its commit author metadata. Review those fields before pushing. Secret-pattern scans cannot prove the absence of every possible sensitive value; review the staged diff as well.
