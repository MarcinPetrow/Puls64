# Third-party notices

Puls64 0.8.0 · BoldMerge, audit of December 26, 2026.

## Runtime assets

| Component | License | Location / source |
| --- | --- | --- |
| MEGA65 Open ROMs Generic (BASIC, KERNAL, chargen) | LGPL-3.0-or-later; additional MIT notice in newer upstream for marked sources | app/src/main/assets/rom, firmware/open-roms-5192c683-source.zip; https://github.com/MEGA65/open-roms |
| DM Mono Regular v1.000 | SIL OFL 1.1 | app/src/main/assets/type/mono.ttf and OFL-DM.txt; https://github.com/googlefonts/dm-mono |
| Space Grotesk Bold v2.000 | SIL OFL 1.1 | app/src/main/assets/type/display.ttf and OFL-Space.txt; https://github.com/floriankarsten/space-grotesk |

Name table IDs 0/1/2/5/13 in both fonts confirm the authors, version, name and OFL. The exact historical revision of the font binaries was not re-established. The included license texts match the metadata and the fonts are unmodified. See [SIL OFL](https://openfontlicense.org/open-font-license-official-text/).

There are no external implementation/runtimeImplementation dependencies in Gradle. Emulator runtime code uses the Android/Java SDK. The interface, vector icon, game graphics and SID-generated audio are project-created assets. No externally downloaded audio assets were detected. Example programs and disks can be regenerated from tools and samples. The publisher should confirm ownership rights before release and select application licensing terms. Original code is available under GPL-3.0-or-later since 0.8.1; see LICENSE_SCOPE.md for scope. Third-party licenses remain unchanged.

## Tools and tests

| Component | Version | License / information | Status |
| --- | --- | --- | --- |
| Gradle Wrapper | 8.13 | Apache-2.0 (gradle/LICENSE, gradle/NOTICE) | Tool JAR in source; not in APK |
| Android Gradle Plugin | 8.11.1 | Apache-2.0, individual dependency licenses | Downloaded by Gradle; cache not included |
| android-actions/setup-android (CI) | v4, be39fa834029ff78f1a44aa3bb0819b8fc2bd8fd | MIT; https://github.com/android-actions/setup-android/blob/be39fa834029ff78f1a44aa3bb0819b8fc2bd8fd/LICENSE | Downloaded only by GitHub Actions; not in APK or source |
| Android SDK Platform | 36 / Build Tools 36.0.0 | Android SDK terms and tool licenses | Installed from Google; not in ZIP |
| JDK | 17 or 21 | Distribution-specific, e.g. OpenJDK GPL-2.0-with-classpath-exception | Local installation |
| JUnit | 4.13.2 | EPL-1.0 | testImplementation |
| Robolectric | 4.14.1 | MIT | testImplementation |
| Hamcrest Core | 1.3 | BSD-3-Clause | Transitive test dependency |
| SingleStepTests/65x02 | 256 × 100 vectors | MIT, tests/LICENSE-65x02.txt | tests/fixtures/6502-100.bin.gz; tests/vectors.txt documents sources |
| ACME assembler (MEGA65/acme) | dbddab48a1eaaeee41333178a8964aec23e84961 | GPL-2.0-or-later; docs/COPYING | ROM build tool source in firmware |
| pngprepare.c | Included in Open ROMs | X11, Guillaume Cottenceau 2002–2010; Paul Gardner-Stephen 2015–2018 | Code and notice in firmware; libpng installed locally |
| Klaus Dormann 6502 functional test | Optional test | Repository https://github.com/Klaus2m5/6502_65C02_functional_tests | Binary not included |

The full technical list of JAR/AAR files in the resolved Gradle environment is in verification/dependencies.tsv. Licenses listed there come from POM metadata (including parent POMs) or explicitly recorded sources. Not all tooling dependencies have complete license metadata. No JAR/AAR from the Gradle cache is distributed with the project or application runtime. Robolectric downloads additional Android images for API 28/35 tests; they are not part of the Puls64 distribution. The firmware archive contains licenses for the separate firmware and assembler projects.

Official information: https://developer.android.com/studio/terms, https://docs.gradle.org/8.13/userguide/gradle_wrapper.html, https://github.com/junit-team/junit4, https://github.com/robolectric/robolectric, https://github.com/SingleStepTests/65x02. Third-party trademark rights remain with their owners.
