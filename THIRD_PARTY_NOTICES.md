# Third-party notices
Puls64 0.8.0 · BoldMerge, audyt 26.12.2026.

## Zasoby uruchomieniowe

| Komponent | Licencja | Lokalizacja / źródło |
| --- | --- | --- |
| MEGA65 Open ROMs Generic (BASIC, KERNAL, chargen) | LGPL-3.0-or-later; dodatkowa informacja MIT w nowszym upstream dla oznaczonych źródeł | app/src/main/assets/rom, firmware/open-roms-5192c683-source.zip; https://github.com/MEGA65/open-roms |
| DM Mono Regular v1.000 | SIL OFL 1.1 | app/src/main/assets/type/mono.ttf i OFL-DM.txt; https://github.com/googlefonts/dm-mono |
| Space Grotesk Bold v2.000 | SIL OFL 1.1 | app/src/main/assets/type/display.ttf i OFL-Space.txt; https://github.com/floriankarsten/space-grotesk |

Pola name ID 0/1/2/5/13 w obu fontach potwierdzają autorów, wersję, nazwę oraz OFL. Dokładna historyczna rewizja binariów fontów nie została ponownie ustalona. Dołączone teksty licencji odpowiadają metadanym i fonty nie są modyfikowane. Zob. [SIL OFL](https://openfontlicense.org/open-font-license-official-text/).

Nie ma zewnętrznych zależności implementation/runtimeImplementation w Gradle. Kod wykonawczy emulatora używa Android/Java SDK. Interfejs, ikona wektorowa, grafika gier i dźwięk generowany przez SID są zasobami powstałymi w projekcie. Nie wykryto zasobów audio pobranych z zewnątrz. Przykładowe programy i dyski można ponownie wygenerować z kodu tools i samples. Wydawca powinien potwierdzić własne prawa przed wydaniem i wybrać warunki licencji aplikacji. Kod własny od 0.8.1 udostępniany jest na GPL-3.0-or-later; szczegółowy zakres w LICENSE_SCOPE.md. Licencje zewnętrzne pozostają bez zmian.

## Narzędzia i testy

| Komponent | Wersja | Licencja / informacja | Status |
| --- | --- | --- | --- |
| Gradle Wrapper | 8.13 | Apache-2.0 (gradle/LICENSE, gradle/NOTICE) | JAR narzędzia w źródłach, brak w APK |
| Android Gradle Plugin | 8.11.1 | Apache-2.0, licencje poszczególnych zależności | pobiera Gradle; nie dołączono jego cache |
| android-actions/setup-android (CI) | v4, be39fa834029ff78f1a44aa3bb0819b8fc2bd8fd | MIT; https://github.com/android-actions/setup-android/blob/be39fa834029ff78f1a44aa3bb0819b8fc2bd8fd/LICENSE | narzędzie pobierane wyłącznie przez GitHub Actions, brak w APK i źródłach |
| Android SDK Platform | 36 / Build Tools 36.0.0 | warunki Android SDK i licencje narzędzi | instalacja od Google, brak w ZIP |
| JDK | 17 lub 21 | zależna od dystrybucji, np. OpenJDK GPL-2.0-with-classpath-exception | instalacja lokalna |
| JUnit | 4.13.2 | EPL-1.0 | testImplementation |
| Robolectric | 4.14.1 | MIT | testImplementation |
| Hamcrest Core | 1.3 | BSD-3-Clause | test tranzytywny |
| SingleStepTests/65x02 | 256 × 100 wektorów | MIT, tests/LICENSE-65x02.txt | tests/fixtures/6502-100.bin.gz; tests/vectors.txt zawiera źródła |
| ACME assembler (MEGA65/acme) | dbddab48a1eaaeee41333178a8964aec23e84961 | GPL-2.0-or-later; docs/COPYING | źródła narzędzia do budowy ROM w firmware |
| pngprepare.c | zawarty w Open ROMs | X11, Guillaume Cottenceau 2002–2010; Paul Gardner-Stephen 2015–2018 | kod i informacja w firmware; libpng instalowany na komputerze |
| Klaus Dormann 6502 functional test | test opcjonalny | repozytorium https://github.com/Klaus2m5/6502_65C02_functional_tests | binarium nie jest dołączone |

Pełny techniczny wykaz JAR/AAR w rozwiązanym środowisku Gradle znajduje się w verification/dependencies.tsv. Licencje w nim pochodzą z metadanych POM (także POM rodzica) lub jawnie odnotowanego źródła. Nie wszystkie zależności narzędzi mają kompletną metadaną licencyjną. Żaden JAR/AAR z cache Gradle nie jest dystrybuowany z projektem ani w kodzie uruchomieniowym aplikacji. Robolectric pobiera dodatkowe obrazy Android do testów API 28/35, nie są częścią dystrybucji Puls64. Plik firmware zawiera licencje oddzielnego projektu i assemblera.

Oficjalne informacje: https://developer.android.com/studio/terms, https://docs.gradle.org/8.13/userguide/gradle_wrapper.html, https://github.com/junit-team/junit4, https://github.com/robolectric/robolectric, https://github.com/SingleStepTests/65x02. Prawa do znaków podmiotów trzecich pozostają przy właścicielach.
