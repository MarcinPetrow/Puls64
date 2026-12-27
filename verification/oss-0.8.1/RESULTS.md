# Puls64 0.8.1 — Candidate verification

Date: December 26, 2026. Baseline: Puls64-0.8.0-PlayKit.zip, SHA-256 55b6dcb1663730c6f4ff63c71e12fccde07e19899ae37fe9d8e9bccae361680d.

| Test | Result |
| --- | --- |
| Java core tests | PASS 420/420, 10 suites; tools/test.sh |
| SingleStepTests CPU | PASS 25,600/25,600, all 256 opcodes and bus cycles |
| JUnit/Robolectric | PASS 42/42, API 28/35, including 4 policy and new licensing menu tests; SDK and local JARs used without Gradle |
| Android compilation | PASS: javac -source 17 -target 17, aapt2, D8, unsigned APK assembly; SDK 36; manifest 0.8.1/9, min26/target36, no permissions, 30 APK assets matching project |
| Inventory | PASS 32 assets + res entries, four fixtures with known ROMs. |
| Baseline comparison | PASS 55 firmware, font, game data, example and test fixture files byte-for-byte. Java changes limited to MainActivity (information/licenses dialog) apart from SPDX headers. |
| Gradle Wrapper — full attempt | BLOCKED: Gradle 8.13 download unavailable (Network is unreachable). AGP/Gradle, lintRelease and release AAB were not re-confirmed for this version. Clean build of 0.8.0 previously confirmed. |
| ROM rebuild | BLOCKED: missing png.h header (libpng-dev). ROMs and their corresponding source archive match the earlier successfully verified files. |
| GitHub CI | Workflow prepared and syntax checked locally. CI not run; repository not published at that point. |
| Virtual/physical Android and Play | 0.8.1 installation on a real system not repeated; Robolectric is not a phone test. Final Play tests remain necessary. |
| Website | PASS: HTML policy text matches assets and policy-pl.txt; local test, not deployed to a public address. |

The core was tested in this environment using the JDK 21 compiler module, with -source 8 -target 8 as a substitute (ct.sym unavailable for --release 8). A full JDK 17/21 is recommended for normal compilation. The new UI test ran locally with all 42 tests via JUnit and Robolectric 4.14.1, with android-all API 28/35 and a configuration pointing to the SDK-compiled manifest and resource APK. The message "Invalid ID 0x00000000" appeared in Robolectric logs, but no tests failed. This does not replace full Gradle/lint.

Full logs of these tests are in this directory. The 0.8.0 history is in verification/play-candidate and earlier reports. Keys, debug APK/AAB, Gradle cache and SDK tools were excluded.
