# Puls64 0.8.1 · Open source release candidate

> Source revision on December 27, 2026: only the contact **info@boldmerge.io**, privacy policy, source link and content tests changed. The full December 26 build results concern the previous contact revision, with no core changes. CI is to verify the new revision; do not distribute older APK/AAB files as current.

> December 27, 2026 update: the [audit](LEGAL_PRIVACY_AUDIT.md) qualifies this version for public source release, subject to licenses and qualifications. Google Play and APK/AAB distribution remain NO-GO. The following sections describe the original plan and prior status; public policy: [PRIVACY.md](PRIVACY.md).

**Original candidate status (before the source-only GO above): source package prepared, public release and Google Play release pending gate completion.** The publisher chose GPL-3.0-or-later for the original code and identified himself as Marcin Petrów acting under BoldMerge. No functional development in this release. Version 0.8.1, versionCode 9; applicationId pl.puls64 remains unchanged.

## Distribution model
- Free, no ads, no in-app purchases; official Play build under BoldMerge.
- Complete corresponding source of each distributed revision, including original build configuration, source ROM archive, tool sources, modifications and build instructions. Host on a public HTTPS page at https://marcin.petrow.pl/Puls64/sources/ without extra charge, registration, or geographical restriction. Maintain the source for every still-distributed version. Link clearly to the source from Play listing and the app's About dialog.
- Permit redistribution and modification under GPL/LGPL. Do not apply a restrictive EULA or DRM that prevents exercising the licence rights. Rebuilt apps can be signed using the user's own keys; for test builds this implies a different certificate and potentially a different applicationId or uninstalling the official version. Export user data before uninstall. Firmware is replaceable in the app. No production keys are part of corresponding source.
- Keep upstream ROM LGPL notices, other third-party licences (MIT, OFL, Gradle Apache) and exact source archive. Do not distribute original proprietary ROMs or commercial games. Do not suggest how to obtain unauthorized copies.
- No grant of trademark rights beyond necessary truthful identification; avoid implying sponsorship.

## Outstanding gates before public source + Play publication
1. Rights-holder declaration: user chose GPL and self-identified as publisher; confirm the original project and assets are within the publisher's rights, including AI-assisted material and any employment IP obligations. No full originality or trademark clearance. Preliminary web queries on Puls64 and BoldMerge did not produce an unequivocal matching registered mark, but search engines are not registers; a direct TMview visit returned HTTP 403 (Request Rejected). Search EUIPO/TMview and relevant markets, including class 9, similar spellings and logos. Review any conflicts before public distribution.
2. Review exact licence compliance in the proposed Play distribution, including GPLv3 §6/§10 and LGPLv3. Do not claim that GPL guarantees legal clearance or Play approval. If there are conflicting restrictions, resolve them before release.
3. Deploy public site and source archive and confirm HTTPS availability and downloaded SHA-256; publish linked privacy policy. Confirm actual mail/hosting processors, legal basis, retention and any transfers, and enable the support address. Neither the website nor repository was published by creating this package.
4. Push Git repository once above rights gates are closed; then run GitHub Actions. Retain the exact source tag/ZIP for the final AAB. Re-run Gradle full build, lint and all tests on host with SDK, full JDK and dependencies. Test physical Android 15/16, Play internal/closed test (depending on account), then review report and submit. No final signed AAB is included.
5. Assign versionCode 9 only if unused in Play Console; use appropriate greater value otherwise and regenerate corresponding source/artefacts. Sign with publisher upload key outside Git; Play App Signing. Review external Play policies and declarations when submitting.

## References
- GPL-3.0-or-later: https://spdx.org/licenses/GPL-3.0-or-later.html
- GPLv3 source access: https://spdx.org/licenses/GPL-3.0-only.html
- LGPLv3: https://www.gnu.org/licenses/lgpl-3.0.html
- Open ROMs: https://github.com/MEGA65/open-roms
- SIL OFL: https://openfontlicense.org/open-font-license-official-text/
- EUIPO availability: https://www.euipo.europa.eu/en/trade-marks/before-applying/availability
- Google Play IP policy: https://support.google.com/googleplay/android-developer/answer/9888072
- Google Play user data policy: https://support.google.com/googleplay/android-developer/answer/10144311
- GDPR: https://eur-lex.europa.eu/eli/reg/2016/679/oj

Technical audit and recommended actions, not a binding legal opinion. Existing 0.8.0 test reports are historical; see verification/oss-0.8.1/ for current results.
