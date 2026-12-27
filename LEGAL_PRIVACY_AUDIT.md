# Puls64 0.8.1 — Source release audit

> **0.8.2 localization update:** English application notices and complete privacy policy translation; the Polish translation remains available in source. No changes to data collection, permissions, firmware, original examples or license terms. See [verification](verification/localization-0.8.2/RESULTS.md). Existing source GO and public production/direct binary distribution NO-GO remain unchanged; the actual closed Alpha operational status is recorded below.

December 27, 2026 · BoldMerge

> **Closed Alpha operational status, December 27, 2026:** The listing, declarations and closed-test setup are complete. Play Console shows published artifact 11 (0.8.2), under the legacy internal release label “10 (0.8.2)”, available to approved testers in 27 EU countries; 18,532 eligible devices, no listed permissions, target SDK 36 and 16 KB page support. Installer checking was disabled before the new bundle upload. [Code-11 CI passed](https://github.com/MarcinPetrow/Puls64/actions/runs/52164179572). The dashboard showed 2 opted-in testers during verification. Production access is not available yet. The exact candidate source is [`de0856ebf422`](https://github.com/MarcinPetrow/Puls64/tree/de0856ebf422eeda9c0b326c76eda484a7999602). Independent validation of the signed final artifact, physical-device checks, genuine feedback and 12 opted-in testers for 14 continuous days, and legal/hosting verification remain outstanding. This records the actual operational state; it is not legal clearance for production or direct public binary distribution. Official policy: https://marcin.petrow.pl/Puls64/privacy/; corresponding source: https://marcin.petrow.pl/Puls64/sources/.

The site was opened successfully over HTTPS and GitHub Pages HTTPS enforcement enabled. This does not constitute a formal GDPR or trademark opinion; the OVH agreement, support mailbox operation and signed final bundle are still unverified.

## Decision

**GO for the public source repository** (subject to retaining the included licenses and the qualifications below; this is neither a legal guarantee nor an individualized legal opinion). **NO-GO for production Google Play and public APK/AAB distribution** until the separate gates are closed. No functional changes: the audit covers the exact 0.8.1 version (versionCode 9). Following revalidation, only the contact was changed to info@boldmerge.io, together with the policy, source link and privacy test assertions. The emulator was unchanged. Earlier APK/AAB files do not correspond byte-for-byte to this revision; before binary distribution, repeat the build, lint, UI tests and artifact checks.

| Check | Result |
|---|---|
| Rights to original code and assets | Publisher confirmation: Marcin Petrów, an individual operating under BoldMerge, independent from his employment, with rights to publish under GPL-3.0-or-later. Contracts and authorship of individual portions were not independently examined. |
| GPL and separate licenses | Full texts and scope in LICENSE, LICENSE_SCOPE.md and THIRD_PARTY_NOTICES.md. Publish source without additional licensing restrictions. |
| ROMs | Three LGPL Open ROMs reproduced exactly from corresponding source; MIT notices and assembler GPL information retained. No 1541 ROM or commercial firmware. See ROM_LICENSE_AUDIT.md. |
| Examples, graphics, fonts, tests | Original materials according to the publisher's declaration; OFL fonts with licenses; MIT SingleStepTests and Apache-2.0 Gradle Wrapper with notices. No commercial games, original proprietary firmware or files with unestablished rights from earlier exports. No global material similarity search was conducted. |
| Trademarks | Historical searches of the Polish Patent Office (UPRP) and EUIPO and checks of Puls64 / Puls 64 / BoldMerge / Bold Merge found no unambiguous conflict. The web search at the time revealed no matching emulator; an unrelated industrial PULS64 designation exists. This was not a comprehensive search for conflicting or similar marks, logos or international classes; specialist review is recommended before store release. Commodore, C64 and MEGA65 names identify compatibility or origin only; affiliation is not implied. |
| Secrets and user data | File names and secret patterns in text material were reviewed; no production keys, tokens, passwords, account configuration files or private user saves were included. Published contact details are intentionally public. Automated scans cannot establish the absence of every potential secret. |
| Application data | No INTERNET or other declared permissions, external runtime SDKs, analytics or telemetry. Private local storage and SAF. allowBackup=false; device-to-device migration has not been physically verified. |
| Public policy | PRIVACY.md covers the application, support, GitHub and essential GDPR information. The publisher confirmed OVH for hosting/email and no analytics, advertising cookies or tracking. Website configuration, OVH processing agreement, region, transfers, retention and operation of the new info@boldmerge.io email were not independently verified; the same email hosting was assumed based on the domain declaration. |
| Tests and compilation | Revalidation on December 26, 2026 before the contact change: 420/420 core checks, 25,600/25,600 CPU vectors, 42/42 JUnit/Robolectric tests, exact reproduction of 3 ROMs, Gradle APK and unsigned AAB build PASS, lint 0 errors / 15 warnings. See verification/revalidation-0.8.1/. Repeated on December 27: 420/420 core checks, 25,600/25,600 CPU vectors, 4/4 privacy tests on API 28/35, Java compilation and asset inventory PASS ([report](verification/public-contact-2026-12-27/RESULTS.md)). Full Gradle and remaining UI tests require CI. No physical tests or independent build on the publisher's computer were performed. |

## Public GitHub rules

- Maintain the complete source corresponding to each binary version, build instructions and licenses. GitHub allows public copies and forks. Deleting the repository will not revoke GPL rights already received.
- Do not distribute signed or test binaries as an official store release in this operation. The repository may contain Open ROMs, their sources and other licensed assets. Do not distribute private keys, proprietary ROMs or third-party games.
- Do not collect personal data through public issues; direct confidential matters to support email as needed. A public repository and policy do not imply that the boldmerge.io website has been deployed.

## Conditions before Google Play

1. Check the OVH processing agreement (GDPR Article 28), actual services, retention/logs, data locations and possible transfers, and update the policy to reflect the facts. Verify support email functionality.
2. Publish the policy at a stable public HTTPS address meeting Play requirements, along with access to the exact corresponding source of each release; check consistency of in-app and public text, rebuild and verify artifacts. If the website policy needs additional information, supply it before deployment.
3. Verify Data safety against the signed AAB (the current code suggests that the app does not collect/share data, taking Google's definitions and system functions into account), GPL/LGPL obligations for the particular store distribution and trademarks in target countries, including class 9. Do not add a GPL-restricting EULA.
4. Physical Android tests, pre-launch, required Play testing tracks, account configuration, publisher signing, store materials and appropriate declarations. Only then make a separate publication decision.

## Regulatory and upstream sources

- [GDPR, especially Articles 6, 13, 28 and Chapter V](https://eur-lex.europa.eu/eli/reg/2016/679/oj)
- [GPLv3](https://www.gnu.org/licenses/gpl-3.0.html), [LGPLv3](https://www.gnu.org/licenses/lgpl-3.0.html)
- [Open ROMs source](https://github.com/MEGA65/open-roms/tree/5192c683a098204e835b8c5529ecd24c808eba92)
- [GitHub Terms of Service](https://docs.github.com/en/site-policy/github-terms/github-terms-of-service), [GitHub Privacy Statement](https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement)
- [OVHcloud personal data protection](https://www.ovhcloud.com/en/personal-data-protection/)
- [EUIPO availability search](https://www.euipo.europa.eu/en/trade-marks/before-applying/availability)
- [Google Play User Data](https://support.google.com/googleplay/android-developer/answer/10144311), [IP](https://support.google.com/googleplay/android-developer/answer/9888072)
- [SIL OFL](https://openfontlicense.org/open-font-license-official-text/), [SingleStepTests](https://github.com/SingleStepTests/65x02)

The results support a reasonable source-release decision, not an assurance of zero risk. Recheck regulatory and platform sources when releasing binaries. The original audit did not establish that the repository or website was already live.
