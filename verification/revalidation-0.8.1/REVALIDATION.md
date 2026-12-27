# Puls64 0.8.1 · raport ponownej weryfikacji
**26 grudnia 2026 · BoldMerge**

## Wersja i zakres
Nie zmieniono kodu, funkcji ani aktywów. Zweryfikowano rozpakowany w czystym katalogu, istniejący eksport `Puls64-0.8.1-source.zip` (6 390 460 bajtów; SHA-256 `6353e762cbf51aa8c97388ecd25a1c583338a3294328aa76dc3486c10143e5b8`). Użytkownik może zestawić ten plik z artefaktami z osobnego `Puls64-0.8.1-Build.zip`. Wcześniejsze dokumenty projektu zawierają historyczne statusy; niniejsze wyniki zastępują wcześniejszy techniczny status BLOCKED, nie są zmianą kodu.

## Środowisko i odtwarzalność
Linux x86_64, pełne OpenJDK 21.0.13.1 (javac), Gradle Wrapper 8.13 (pobrana dystrybucja zweryfikowana SHA-256 `20f1b1176237254a6fc204d8434196fa11a4cfb387567519c61556e8710aed78`), AGP 8.11.1, SDK Platform i Build Tools 36.0.0 (platforma API 36), g++, libpng-dev. Pierwsze bezpośrednie próby Gradle zablokowane przez łączność JVM z repozytoriami. W końcowej próbie wrapper użył lokalnej kopii oficjalnej dystrybucji; zależności z tych samych oficjalnych repozytoriów Google Maven, Maven Central, Gradle Plugin Portal przekazywano przez lokalny przekaźnik z walidowanym TLS. Init script i przekaźnik nie należą do projektu i nie są wymagane w standardowym środowisku z dostępem do sieci. Nie zmieniono konfiguracji w ZIP-ie. Nie przeprowadzono kompilacji na urządzeniu właściciela ani CI GitHub; rekomendowana niezależna weryfikacja:

```sh
unzip Puls64-0.8.1-source.zip
cd Puls64
./gradlew --no-daemon :app:assembleDebug :app:bundleRelease :app:lintRelease :app:testDebugUnitTest
./tools/test.sh
python3 tools/verify_firmware.py
python3 tools/check_export.py app/build/outputs/apk/debug/app-debug.apk app/build/outputs/bundle/release/app-release.aab
```

Wymagany JDK 17/21, SDK 36, Build Tools 36.0.0, Python 3, make, g++ i libpng-dev. Do publicznego wydania potrzebne jest jeszcze osobiste podpisanie upload key oraz zatwierdzenie deklaracji Play. Powtarzalność semantyczna kompilacji potwierdzona, bitowo identycznego AAB między hostami nie badano.

## Wyniki
| Kontrola | Rezultat |
|---|---|
| Gradle wrapper | PASS, wersja zgodna z przypiętą sumą |
| Rdzeń | PASS 420/420 |
| CPU NMOS 6502 | PASS 256 opcodes, 25 600/25 600 pełnych wektorów (rejestry/RAM i magistrala) |
| Trzy Open ROM-y | PASS, odtworzone dokładne bajty BASIC 8192 B, KERNAL 8192 B, Character ROM 4096 B, z uwzględnieniem udokumentowanej korekty ciągu identyfikatora wersji przez verify_firmware.py |
| Inwentarz | PASS 32 zasoby, cztery testowe stany zawierające tylko oczekiwane ROM-y |
| Gradle :app:assembleDebug :app:bundleRelease | PASS, BUILD SUCCESSFUL, 77 wykonanych zadań |
| APK | PASS, podpis debug v2, 30 assets zgodnych bajtowo, brak bibliotek natywnych |
| AAB | PASS, bundletool validate, ZIP integrity, 30 assets zgodnych bajtowo, niepodpisany |
| Manifest | PASS, pl.puls64, versionCode 9/versionName 0.8.1, minSdk 26, targetSdk 36, brak deklarowanych uprawnień, allowBackup=false |
| Lint | PASS: **0 errors, 15 warnings** |
| Gradle :app:testDebugUnitTest | PASS: **42/42** (6 EditorTest, 4 PrivacyTest, 22 StatePanelTest, 10 UiTest), 0 failures, 0 errors, 0 skipped; API 28/35, Robolectric |

Dodatkowy przebieg `:app:lintRelease :app:testDebugUnitTest` zakończył się BUILD SUCCESSFUL po 5 min 5 s; 15 zadań wykonanych, 33 up-to-date. Pierwszy build APK/AAB zakończył się BUILD SUCCESSFUL po 1 min 18 s.

## Ostrzeżenia i znane ograniczenia
Raport lint obejmuje: 10 SetTextI18n, po 1 InlinedApi, UnusedAttribute, RedundantLabel, DataExtractionRules i ViewConstructor. Najważniejsze do sprawdzenia na urządzeniach: tekst edytora (stała LineBreaker, API 29), zachowanie predykcyjnego Back na starszych systemach oraz przenoszenie danych między urządzeniami na Android 12+ pomimo allowBackup=false. Lokalizacja ciągów znaków i konstruktor widoku to dalsze usprawnienia, nie błędy lint. Projekt wciąż nie gwarantuje zgodności ze wszystkimi programami C64; lista ograniczeń w KNOWN_ISSUES.md pozostaje aktualna.

## Publikacja i prawo
W poprzedniej próbie tego samego dnia udało się przeprowadzić wyszukiwanie UPRP i EUIPO (zob. TRADEMARK_SEARCH.md), brak wyników dla sprawdzanych nazw; to nie globalne badanie podobieństwa ani gwarancja prawna. Źródła i licencje dystrybuowanych Open ROM-ów są dołączone; odtworzenie binariów przeszło pozytywnie. Oryginalny własny kod opisano GPL-3.0-or-later, oddzielne licencje fontów i firmware zachowano. Nie dołączono oryginalnego komercyjnego ROM-u 1541 ani komercyjnych gier.

GitHub: w poprzedniej próbie uwierzytelnione konto MarcinPetrow zostało potwierdzone; połączenie z API dla MarcinPetrow/Puls64 zwróciło 404 (nie wykazano dostępnego repozytorium). Publicznego repozytorium nie utworzono, ponieważ zgoda wydawcy była warunkowa („jeśli wszystko jest zweryfikowane”). Aktualne bramki:
- potwierdzenie praw wydawcy do własnych materiałów, w tym niezależności projektu od ewentualnych zobowiązań pracowniczych, oraz finalna ocena podobnych znaków i rynków dystrybucji; nie jest to porada ani gwarancja prawna;
- potwierdzenie faktycznego dostawcy hostingu/poczty, użycia analityki/cookies, retencji, transferów i działania [poprzedni adres wsparcia, zastąpiony przez info@boldmerge.io]; dokończenie i wdrożenie polityki prywatności oraz dostępu do odpowiadających źródeł na publicznym HTTPS;
- weryfikacja warunków konkretnej dystrybucji w Google Play w świetle GPL/LGPL, bez dodatkowych ograniczeń licencyjnych; testy na fizycznych urządzeniach Android, w tym wersje 26 i 36, ścieżka testowa Play i raport pre-launch, ostateczna konfiguracja konta i podpisanie AAB przez wydawcę.

**Ocena: techniczny kandydat do testów; NIE jest ostatecznie gotowy do publikacji produkcyjnej.** Nie utworzono zdalnego repozytorium, nie wdrożono witryny ani nie przesłano AAB do Google Play. Brak prywatnych kluczy, haseł i danych uwierzytelniających w dostarczonym ZIP. Do publikacji nie należy wykorzystywać podpisu debug.
