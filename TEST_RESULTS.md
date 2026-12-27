# Historical 0.8.0 test results

> 0.8.2 (December 27, 2026): [English UI verification](verification/localization-0.8.2/RESULTS.md) — 420/420 core, 25,600/25,600 CPU and 44/44 unique Android tests, Java compile/resource link and asset inventory PASS. Full Gradle and lint for this revision remain with CI.

> Source revision on December 27, 2026: only the contact **info@boldmerge.io**, privacy policy, source link and content tests changed. The full December 26 build results concern the previous contact revision, with no core changes. That revision's [results of December 27, 2026](verification/public-contact-2026-12-27/RESULTS.md) — PASS core 420/420, CPU 25,600/25,600, PrivacyTest 4/4, javac and assets. Full Gradle is to be verified by CI; do not distribute older APK/AAB files as current.

> December 27, 2026 update: the [0.8.1 revalidation report](verification/revalidation-0.8.1/REVALIDATION.md) takes precedence over historical results. Gradle APK/AAB PASS, 420 core checks, 25,600 CPU vectors, 42 JUnit tests, 3 ROMs reproduced exactly; lint 0 errors / 15 warnings. No physical tests or production signature.

0.8.1 update: see [verification/oss-0.8.1/RESULTS.md](verification/oss-0.8.1/RESULTS.md). The following results concern the baseline release.

## Baseline verification report

Tests conducted on December 26, 2026 on Linux x86_64 with full OpenJDK 21.0.13.1. The baseline was the saved Puls64-0.8.0-Projekt.zip (SHA-256 444ce92fcb4e9093c7fe31ecff648a76dddc6e02eabaa5cf945c8916e3816ec6). All core source files were retained. This verification covers that export and is separate from historical results in tests/history/0.8.0.

## Results

| Test | Result |
| --- | --- |
| Gradle Wrapper 8.13, AGP 8.11.1, SDK Platform 36, Build-Tools 36.0.0 | PASS, distribution and dependencies downloaded to an empty cache; SHA-256 of distribution and wrapper JAR verified |
| Gradle clean :app:bundleRelease :app:assembleDebug :app:lintRelease :app:testDebugUnitTest --continue | PASS, BUILD SUCCESSFUL, 91 tasks (88 executed) |
| Extract source release to another directory; separate HOME and GRADLE_USER_HOME, no local.properties or project init files, clean environment, --offline | PASS, clean :app:bundleRelease :app:assembleDebug :app:lintRelease (83 tasks), standard Gradle Wrapper. Only previously downloaded dependencies and wrapper were copied into the new cache; no previous build outputs. |
| AAB — bundletool 1.18.1 validate | PASS, exit code 0. Manifest pl.puls64, versionCode 8 / 0.8.0, min 26 / target 36. |
| Debug APK — apksigner verify | PASS, v2 signature. Key was local and is not supplied. |
| Release lint | 0 errors, 15 warnings. Full report verification/lint-release.txt. |
| UI/JUnit tests | PASS, 38/38 (6 EditorTest, 22 StatePanelTest, 10 UiTest), emulated APIs 28 and 35, no errors, skips or failures. |
| Java core via tools/test.sh | PASS 420/420 checks (10 suites, independent of Android SDK). |
| SingleStepTests CPU | PASS 25,600/25,600 register/RAM and complete bus cycles, 256 opcodes. |
| Optional Klaus Dormann 6502 functional test | PASS, PC $3469 after 30,646,177 instructions; test binary external to archive, SHA-256 fa12bfc761e6f9057e4cc01a665a7b800ff01ae91f598af1e39a1201d01953fd. |
| Full Snake playthrough | PASS, 6499 moves, 158 apples, 162 cells, 1580 points, nine levels, victory and restart. |
| Bundled media scenarios | PASS 16/16 after 640 frames, 6/6 from gry.zip library after 340 frames. |
| Program generators tools/examples.sh | PASS, byte-for-byte comparison of samples, assets and link1541.prg. |
| ROMs | PASS 3/3 reconstructed from corresponding source, byte-identical. |
| APK and AAB assets | PASS 27/27 assets matching source exactly. No native files or additional ROMs; 29 items in assets + res inventory. |
| Optional original 1541 ROM tests | 12 tests requiring external firmware were not repeated. Previous release results remain in the archived report. |
| External games asm-snake, doto, starbraze | Not repeated; binaries are not part of the export. |
| Real phones and Play Console | Not performed. Virtual tests and local compilation do not replace physical testing and Play verification. |

## Technical export changes

The original Gradle project using Java 8 required improvements to its javac and lambda configuration. Java 17 was selected for the app, while the core remains testable through javac --release 8. Build-Tools 36.0.0 and the Google Maven scope in settings.gradle were specified. AGP and wrapper versions were not upgraded.

The first conventional build produced APK and AAB, but lintRelease reported two errors. MainActivity retained the existing Back action (exit zoom or move task to background). Native OnBackInvokedCallback registration was added from API 33 and unregistration on Activity destruction. The manifest enables this mechanism. onBackPressed remains for API 26–32; its SuppressLint annotation covers only the specific false lint diagnosis when registering the native callback. Lint was not disabled globally. The second error concerned the setBreakStrategy constant name in EditorPanel. The recommended LineBreaker.BREAK_STRATEGY_SIMPLE with the same value 0 was used, inlined into bytecode. Lint warns about InlinedApi from 29, but this is an int constant, not a runtime class reference. Verify on API 26 as well. No changes were made to emulator mechanics.

The remaining 15 warnings concern, among others, API prefixes, Polish-language hardcoded strings rather than localization resources, redundant label, allowBackup (newer data extraction rules) and the programmatically created View constructor. Gradle reports features deprecated before 9.0. Warnings are not hidden and require review before publication. Differences from the old configuration were limited to release preparation.

## Reproduction

```sh
./gradlew clean :app:bundleRelease :app:assembleDebug :app:lintRelease :app:testDebugUnitTest
SNAKE=1 ./tools/test.sh /path/to/6502_functional_test.bin
python3 tools/check_export.py app/build/outputs/bundle/release/app-release.aab app/build/outputs/apk/debug/app-debug.apk
python3 tools/verify_firmware.py
```

In that test environment, Robolectric used previously downloaded local instrumented JARs for API 28/35, with robolectric.offline. The project does not include that initialization mechanism or the JARs. On a normal computer, Robolectric downloads them automatically. Full JUnit results without machine names/debug output are in verification/junit; test list in tests/android-ui.txt. Gradle reports with substituted paths are in verification/gradle-final.txt and verification/gradle-isolated.txt. File scenario details are in tests/samples.tsv and tests/starter.tsv, and the complete core log in tests/results.txt. Tool versions and licenses are in verification/dependencies.tsv.

The build ran on a second clean source tree using the same Linux host and conventionally available tools. It was not tested on a separate physical user computer, Windows/macOS or external CI. The ChatGPT environment is not required, but compilation on the publisher's specific device remains to be confirmed. No production artifact was signed or submitted to the store.
