# Contact revision verification — December 27, 2026

Only contact and privacy texts, the link in About and test assertions were updated. The runtime version and version code were unchanged; the emulator core remained identical.

- PASS: complete application Java source compiled by javac (jdk.compiler module, Java 21, source/target 17) with API 36 android.jar; standard deprecation warnings.
- PASS: 420/420 core checks and 25,600/25,600 CPU vectors. A local script invoking the Java compiler module was used because the javac executable was unavailable that day. tools/test.sh was not modified.
- PASS: four PrivacyTest tests (API 28/35, Robolectric 4.14.1) with current resources packaged by aapt2. JUnit 4.13.2, no failures; Invalid ID 0x00000000 warnings during resource tests. This was direct SDK/JUnit verification, not a full Gradle build.
- PASS: exact inventory of 32 assets and four known P64S states.
- The full Gradle build, lint and remaining 38 UI tests were not repeated on this revision. The earlier full report (December 26) is preserved historically; it does not demonstrate identity of the earlier APK/AAB and current source.
- Historical descriptions containing the old support address were edited solely in that respect. Data and test results were unchanged.

## Source publication and first CI run

- Public commit [486f9fe](https://github.com/MarcinPetrow/Puls64/commit/486f9fe5c77eb5a8593a8f136b92ce9e34e08680): all 292 files; Git tree 7ddce5085d223a58cd2dfe22344eebaa8990c3b1 matched the prepared package.
- [First GitHub Actions run](https://github.com/MarcinPetrow/Puls64/actions/runs/52124081106): FAIL at Android SDK installation (sdkmanager command not found, code 127). Tests and compilation did not run.
- CI-only fix: pinned android-actions/setup-android v4, explicit Android 36 packages, additional SDK check. App code and assets were unchanged. Subsequent CI results are available at https://github.com/MarcinPetrow/Puls64/actions.
