# Puls64 0.8.2 — English interface verification

27 December 2026. Runtime change limited to English UI and defaults for new names, English help/legal/privacy information and version metadata. No changes to emulator algorithms, saved-state format or bundled ROM/game binaries. The Polish privacy translation is retained for reference. User-supplied content and original example software are not localized by the emulator.

| Check | Result |
| --- | --- |
| Java app compilation (Java 17 source/target, Android SDK 36) | PASS |
| Android resource compilation/linking (aapt2) | PASS |
| Standalone core tests | 420/420 PASS |
| 6502 vectors (registers, RAM and bus) | 25,600/25,600 PASS |
| Existing Android Robolectric UI tests on API 28 and 35 | 42/42 PASS |
| Privacy and locale regression tests on API 28 and 35 (including four existing privacy assertions and two new Polish-device menu tests) | 6/6 PASS; 44 unique Android tests across both runs |
| Assets and ROM inventory | 33/33 inventory entries; known bundled ROMs in 4 historical state fixtures PASS |
| Screenshots | 19 fresh PNGs from API 35 UI test captures; manually checked |
| Complete Gradle build, lint and APK/AAB package checks | [GitHub Actions run 52127012574](https://github.com/MarcinPetrow/Puls64/actions/runs/52127012574): independent core and firmware PASS; Android Gradle step blocked by Maven Central HTTP 429 while downloading Robolectric nativeruntime-dist-compat 1.0.16. Full Gradle, lint and package checks not confirmed. |
| Physical phone / Google Play | Not tested; no release signing or publication to Google Play |

Logs: [core](core.txt), [UI](ui.txt), [locale](locale.txt), [assets](assets.txt). Local tests used the SDK and cached Robolectric binaries; the full Gradle check must be retried after the dependency-download failure. The two optional external-ROM and external CPU functional scenarios were not rerun. Earlier ROM source reproducibility evidence remains applicable because the three ROMs and their matching source files are byte-identical.
