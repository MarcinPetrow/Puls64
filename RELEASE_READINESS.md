# Puls64 Google Play release readiness

> **Closed Alpha operational status, December 27, 2026:** The listing, declarations and closed-test setup are complete. Play Console shows published artifact 11 (0.8.2), under the legacy internal release label “10 (0.8.2)”, available to approved testers in 27 EU countries; 18,532 eligible devices, no listed permissions, target SDK 36 and 16 KB page support. Installer checking was disabled before the new bundle upload. [Code-11 CI passed](https://github.com/MarcinPetrow/Puls64/actions/runs/52164179572). The dashboard showed 2 opted-in testers during verification. Production access is not available yet. The exact candidate source is [`de0856ebf422`](https://github.com/MarcinPetrow/Puls64/tree/de0856ebf422eeda9c0b326c76eda484a7999602). Independent validation of the signed final artifact, physical-device checks, genuine feedback and 12 opted-in testers for 14 continuous days, and legal/hosting verification remain outstanding. This records the actual operational state; it is not legal clearance for production or direct public binary distribution. Official policy: https://marcin.petrow.pl/Puls64/privacy/; corresponding source: https://marcin.petrow.pl/Puls64/sources/.

See [Play testing and signing](PLAY_TESTING.md) for the next steps.

> 0.8.2 (December 27, 2026): English UI and screenshots; see [verification](verification/localization-0.8.2/RESULTS.md). No change to source publication or Google Play readiness gates.

> Source revision on December 27, 2026: only the contact **info@boldmerge.io**, privacy policy, source link and content tests changed. The full December 26 build results concern the previous contact revision, with no core changes. CI is to verify the new revision; do not distribute older APK/AAB files as current.

> December 27, 2026 update: **GO for the public source repository; NO-GO for public production Google Play or direct APK/AAB distribution until the gates are closed.** The historical 0.8.0 plan follows. See [LEGAL_PRIVACY_AUDIT.md](LEGAL_PRIVACY_AUDIT.md), [PRIVACY.md](PRIVACY.md) and [0.8.1 revalidation](verification/revalidation-0.8.1/REVALIDATION.md).

Baseline: 0.8.0 on December 26, 2026. For the 0.8.1 license update, see OPEN_SOURCE_RELEASE.md. The original decision was **NO-GO for public distribution**; the export was intended for BoldMerge preparation and internal testing.

| Area | Status | Action before publication |
| --- | --- | --- |
| Stable 0.8.0 project | Ready to export | Keep source and history in a publisher-controlled repository |
| SDK and Gradle | target/compile API 36, min API 26, AGP 8.11.1, Gradle 8.13 | Standard APK/AAB build and clean rebuild PASS; repeat on publisher's computer |
| Firmware | Source of all three bundled ROMs reproduced exactly | Confirm LGPL terms and public access to corresponding source; no 1541 ROM |
| Remaining assets | OFL fonts, original assets, no commercial games | Confirm publisher's rights and Puls64 and BoldMerge trademarks |
| Android framework | Android 16 compatibility fixes in TEST_RESULTS.md | Check Back gesture, keyboard, edge-to-edge and rotation on a phone |
| Emulator tests | 420 checks, 25,600 CPU vectors, 38 UI tests and 22 scenarios PASS; lint 0 errors, 15 warnings | Real API 26–36 devices, responsiveness, SID, controls, import and malicious/corrupted files |
| App signing | No production key | Create upload key on publisher's computer; Play App Signing; keep outside repository |
| Google Play account | Not verified in this audit | Confirm identity, account type, publisher name, availability of pl.puls64 and possible device requirements |
| Store assets | No verified complete set | Final Play icon (512×512), feature graphic (1024×500), descriptions, screenshots matching current UI and support contact |
| Privacy and Data safety | No INTERNET or external SDKs in code | Approve public privacy policy, Data safety form, import/export behavior and current publisher details |
| Console declarations | Not verified | App content, IARC rating, target audience, ads, app access, distribution and countries |
| Play testing tracks | Not started | Internal test, pre-launch report, closed test, possible production access |

## Application data

The current code has no user accounts, ads, analytics, telemetry, Internet communication or INTERNET permission declaration. Emulator data is stored locally, including BASIC drafts, programs, ROMs, save states and disk images. File access uses the user-selected system Storage Access Framework. External document providers may handle their own cloud copies. allowBackup=false; verify device-to-device copying separately on Android 12+. Uninstalling may remove data. Play declarations must describe actual behavior of the final, signed AAB. No form was completed or submitted as part of the export.

## Historical release plan

1. Initialize a private BoldMerge repository, upload source, run CI with a full JDK and required SDK; keep keys solely in secure storage. (The later source-only GO permits the public source repository.)
2. Verify ROM distribution rights under the specific Play agreement; publish corresponding firmware source and licenses and prepare store materials.
3. Confirm application ID and version code before first publication; create upload key, sign the AAB and verify the signed artifact.
4. Conduct physical tests, including Android 16, Back gestures, rotation, keyboards, sleep, load and audio. Obtain the pre-launch report.
5. Distribute internally. The original audit recorded that personal accounts created after November 13, 2023 require a closed test with at least 12 testers opted in for at least 14 consecutive days before requesting production access. Verify actual requirements in Console.
6. Gradually release the accepted version after closing the gates. Do not claim full C64 compatibility or publish third-party games or ROMs.

Requirement sources (recheck on publication day):

- [Google Play target API](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en) — the original audit recorded API 36 for new phone apps and updates from August 31, 2026. The project already declares API 36.
- [Testing for new personal accounts](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)
- [Data safety](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en)
- [App signing](https://developer.android.com/studio/publish/app-signing)
- [Android 16 Back navigation changes](https://developer.android.com/guide/navigation/custom-back/predictive-back-gesture)
- [Google Play policies](https://support.google.com/googleplay/android-developer/answer/9866151?hl=en)
