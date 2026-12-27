# Puls64 0.8.1 · Revalidation report

**December 26, 2026 · BoldMerge**

## Version and scope

No code, functionality or assets were changed. The existing export `Puls64-0.8.1-source.zip` was verified after extracting it into a clean directory (6,390,460 bytes; SHA-256 `6353e762cbf51aa8c97388ecd25a1c583338a3294328aa76dc3486c10143e5b8`). The user can compare this file with artifacts from the separate `Puls64-0.8.1-Build.zip`. Earlier project documents contain historical statuses; these results supersede the earlier technical BLOCKED status and do not represent a code change.

## Environment and reproducibility

Linux x86_64, full OpenJDK 21.0.13.1 (javac), Gradle Wrapper 8.13 (downloaded distribution verified with SHA-256 `20f1b1176237254a6fc204d8434196fa11a4cfb387567519c61556e8710aed78`), AGP 8.11.1, SDK Platform and Build Tools 36.0.0 (API 36 platform), g++, libpng-dev. Initial direct Gradle attempts were blocked by JVM connectivity to repositories. In the final attempt, the wrapper used a local copy of the official distribution; dependencies from the same official Google Maven, Maven Central and Gradle Plugin Portal repositories were passed through a local relay with TLS validation. The init script and relay are not part of the project and are not required in a standard environment with network access. The ZIP configuration was unchanged. No build on the owner's device or GitHub CI was performed at that point; independent verification is recommended:

```sh
unzip Puls64-0.8.1-source.zip
cd Puls64
./gradlew --no-daemon :app:assembleDebug :app:bundleRelease :app:lintRelease :app:testDebugUnitTest
./tools/test.sh
python3 tools/verify_firmware.py
python3 tools/check_export.py app/build/outputs/apk/debug/app-debug.apk app/build/outputs/bundle/release/app-release.aab
```

Requires JDK 17/21, SDK 36, Build Tools 36.0.0, Python 3, make, g++ and libpng-dev. Public release still requires personal upload-key signing and approval of Play declarations. Semantic build reproducibility was confirmed; byte-identical AABs across hosts were not tested.

## Results

| Check | Result |
|---|---|
| Gradle wrapper | PASS, version matches pinned checksum |
| Core | PASS 420/420 |
| CPU NMOS 6502 | PASS 256 opcodes, 25,600/25,600 full vectors (registers/RAM and bus) |
| Three Open ROMs | PASS, exact reproduction of BASIC 8192 B, KERNAL 8192 B, Character ROM 4096 B, including the documented version identifier adjustment by verify_firmware.py |
| Inventory | PASS 32 assets, four test states containing only expected ROMs |
| Gradle :app:assembleDebug :app:bundleRelease | PASS, BUILD SUCCESSFUL, 77 executed tasks |
| APK | PASS, debug v2 signature, 30 byte-identical assets, no native libraries |
| AAB | PASS, bundletool validate, ZIP integrity, 30 byte-identical assets, unsigned |
| Manifest | PASS, pl.puls64, versionCode 9/versionName 0.8.1, minSdk 26, targetSdk 36, no declared permissions, allowBackup=false |
| Lint | PASS: **0 errors, 15 warnings** |
| Gradle :app:testDebugUnitTest | PASS: **42/42** (6 EditorTest, 4 PrivacyTest, 22 StatePanelTest, 10 UiTest), 0 failures, 0 errors, 0 skipped; API 28/35, Robolectric |

An additional `:app:lintRelease :app:testDebugUnitTest` run ended BUILD SUCCESSFUL after 5 minutes 5 seconds; 15 tasks executed, 33 up-to-date. The first APK/AAB build ended BUILD SUCCESSFUL after 1 minute 18 seconds.

## Warnings and known limitations

Lint reports 10 SetTextI18n, and one each of InlinedApi, UnusedAttribute, RedundantLabel, DataExtractionRules and ViewConstructor. Most important to check on devices: editor text (LineBreaker constant, API 29), predictive Back behavior on older systems and device-to-device migration on Android 12+ despite allowBackup=false. String localization and View constructor are potential improvements, not lint errors. The project still does not guarantee compatibility with all C64 programs; the limitations in KNOWN_ISSUES.md remain relevant.

## Publication and legal status at the time

The previous attempt on the same day successfully searched UPRP and EUIPO (see TRADEMARK_SEARCH.md), finding no results for checked names; this was not a global similarity search or legal guarantee. Sources and licenses of distributed Open ROMs were included; reproduction passed. Original code was described as GPL-3.0-or-later, with separate font and firmware licenses retained. No original commercial 1541 ROM or commercial games were included.

GitHub: in the previous attempt, authenticated account MarcinPetrow was confirmed; the API request for MarcinPetrow/Puls64 returned 404 (no accessible repository demonstrated). A public repository was not created at that time because publisher consent was conditional ("if everything is verified"). Outstanding gates at that time:

- Confirmation of publisher rights to original materials, including independence from potential employment obligations, and final assessment of similar marks and distribution markets; not legal advice or a guarantee.
- Confirmation of actual hosting/email provider, analytics/cookie use, retention, transfers and operation of [previous support address, replaced by info@boldmerge.io]; completion and deployment of the privacy policy and corresponding source access on public HTTPS.
- Verification of specific Google Play distribution terms under GPL/LGPL, without additional licensing restrictions; tests on physical Android devices including API 26 and 36, Play testing track and pre-launch report, final account configuration and publisher AAB signing.

**Assessment at the time: technical test candidate; NOT finally ready for production publication.** No remote repository was created then, website deployment was not performed, and no AAB was submitted to Google Play. No private keys, passwords or credentials in the supplied ZIP. The debug signature must not be used for publication. Later source publication is recorded in [the contact-revision report](../public-contact-2026-12-27/RESULTS.md).
