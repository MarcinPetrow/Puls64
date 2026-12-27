# Google Play candidate — Report of December 26, 2026

Baseline project: Puls64-source.zip, SHA-256 9636fc2d22fc8bd55245c24f2cdf1f18e159dd4a30664c3aecb6f9b0b09bafa9, audited in the previous step. Every checksum in verification/SHA256SUMS matched before changes.

Changes in app/src were limited to MainActivity.java (privacy policy menu, BoldMerge and ROM source identification in About), assets/privacy-pl.txt and PrivacyTest.java. Core, manifest, Gradle configuration and existing binary assets were unchanged. No INTERNET, native libraries, new SDKs, ads or Billing.

- Gradle Wrapper 8.13, AGP 8.11.1, full JDK 21.0.13.1, SDK Platform 36, Build-Tools 36.0.0.
- Full clean :app:bundleRelease :app:assembleDebug :app:lintRelease :app:testDebugUnitTest attempt ended with BUILD SUCCESSFUL. 40/40 tests (38 regression and 2 privacy policy access tests on API 28/35).
- After receiving the final publisher email, policy text was clarified (including correspondence retention), then :app:bundleRelease :app:assembleDebug :app:lintRelease :app:testDebugUnitTest --tests pl.puls64.PrivacyTest --continue --offline was rerun. BUILD SUCCESSFUL; 2/2 targeted tests confirmed policy availability, dialog contents and no INTERNET permission. Java and emulator binaries were unchanged between those two attempts.
- Lint 0 errors, 16 warnings (15 from previous version plus notice of newer Robolectric availability). No warnings suppressed.
- Bundletool 1.18.1 validate: PASS, manifest pl.puls64 0.8.0/8, API 26/36, zero uses-permission declarations. AAB without production signature. apksigner verify debug APK: PASS (v2, temporary debug key).
- tools/check_export.py: 30 assets and res entries, 28 exact matching assets in debug APK and release AAB, four fixtures with verified Open ROMs. No native libraries. Policy text was identical in both artifacts to the hosting version and contained [previous support address, replaced by info@boldmerge.io].
- 420 core checks, 25,600 CPU vectors, 22 compatibility scenarios, a complete Snake playthrough and reproduction of three ROMs passed in the previous audit. They were not repeated because no core, firmware or program files changed. Earlier evidence remains in TEST_RESULTS.md and the existing verification reports.
- Real-phone tests, 12 tests requiring external 1541 ROM, tests of three external games, physical phone verification in Console, public website deployment, publisher mailbox verification and legal assessment were still outstanding. No upload-key signing or submission to Play occurred.

JUnit results without host names are in junit-full/ and junit-final-policy/. Public pages require publisher approval and deployment to boldmerge.io.
