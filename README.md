# Puls64 · BoldMerge

> Rewizja źródłowa 27.12.2026: wyłącznie kontakt **info@boldmerge.io**, polityka prywatności, odnośnik do źródeł i testy treści. Wyniki pełnego builda z 26.12 dotyczą poprzedniej rewizji kontaktu, bez zmian rdzenia. CI ma zweryfikować nową rewizję; nie dystrybuować starych APK/AAB jako aktualnych.

**Polityka prywatności:** [PRIVACY.md](PRIVACY.md) · **Audyt prawny i prywatności:** [LEGAL_PRIVACY_AUDIT.md](LEGAL_PRIVACY_AUDIT.md). Wydanie źródłowe, nie oficjalne wydanie Google Play.
Niezależny emulator kompatybilny z C64 PAL dla Androida, napisany w Javie. **Wersja 0.8.1** (kod wersji 9, `pl.puls64`) jest wydaniem licencyjnym bez zmian funkcjonalnych w rdzeniu.

**GPL-3.0-or-later · Android 8+ · Java**

Puls64 ma własny rdzeń 6510, VIC, SID, CIA; obsługuje BASIC, CRT, D64, IEC, zapis całego stanu i autorskie przykłady. Nie dołącza oryginalnego firmware Commodore ani komercyjnych gier. Aplikacja nie jest powiązana z Commodore ani MEGA65.

![Puls64 – BASIC](podglad/basic.png)

## Licencja i społeczność

Kod własny: [GPL-3.0-or-later](LICENSE), Copyright (C) 2026 Marcin Petrów (BoldMerge). Licencje komponentów zewnętrznych pozostają odrębne: [LICENSE_SCOPE.md](LICENSE_SCOPE.md), [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). Zobacz [zasady współpracy](CONTRIBUTING.md), [ograniczenia](KNOWN_ISSUES.md) i [politykę bezpieczeństwa](SECURITY.md). Repozytorium zawiera kompletny kod odpowiadający wersji 0.8.1. Przed wydaniem sklepowym należy zapewnić stabilny publiczny dostęp do odpowiadających źródeł każdej wersji.

## Kompilacja w systemie lokalnym

1. Rozpakuj całe archiwum. Otwórz katalog Puls64, w którym znajduje się `settings.gradle`.
2. Zainstaluj pełny JDK 17 lub 21 (nie sam JRE), Android SDK Platform 36 oraz Build-Tools 36.0.0. Ustaw `JAVA_HOME` i `ANDROID_HOME` na lokalne katalogi JDK i SDK. Alternatywnie otwórz projekt w Android Studio z obsługą AGP 8.11.1 i wybierz JDK Gradle. Zaakceptuj wymagane licencje SDK.
3. Pierwsze uruchomienie wymaga dostępu do services.gradle.org, Google Maven, Maven Central i Gradle Plugin Portal. Wrapper pobiera Gradle 8.13 z weryfikacją SHA-256. Nie potrzeba instalować globalnego Gradle.

```sh
# Po instalacji Android SDK Command-line Tools
sdkmanager "platforms;android-36" "build-tools;36.0.0"
sdkmanager --licenses
./gradlew --version
./gradlew clean :app:assembleDebug :app:bundleRelease :app:lintRelease
./gradlew :app:testDebugUnitTest
```

W Windows użyj `gradlew.bat` zamiast `./gradlew`. Ścieżki można ustawić lokalnie w Android Studio lub pliku `local.properties`, ignorowanym przez Git. Nie umieszczaj ścieżek prywatnych w repozytorium.

| Wynik | Ścieżka |
| --- | --- |
| Testowy APK | app/build/outputs/apk/debug/app-debug.apk |
| AAB release bez podpisu produkcyjnego | app/build/outputs/bundle/release/app-release.aab |
| Raport JUnit | app/build/reports/tests/testDebugUnitTest/index.html |
| Lint | app/build/reports/lint-results-release.html |

Debug APK podpisuje Gradle lokalnym kluczem debug. AAB do Google Play wymaga osobnego upload key i konfiguracji Play App Signing. Nie wykorzystuj starego klucza testowego do produkcji. Przy zmianie certyfikatu Android może wymagać odinstalowania starej aplikacji — wyeksportuj wcześniej PRG, dyski, stany i własne ROM-y. Nie zmieniaj identyfikatora pakietu po pierwszym udostępnieniu aplikacji.

## Testy poza Androidem

Uruchom w Linux/macOS, w Windows opcjonalnie w WSL, na pełnym JDK. Python 3 jest potrzebny do generatorów przykładów i weryfikacji firmware.

```sh
./tools/test.sh
SNAKE=1 ./tools/test.sh
./tools/examples.sh
python3 tools/verify_firmware.py
```

Ostatnie polecenie wymaga GNU make, GCC/G++ i nagłówków libpng (np. pakietów build-essential i libpng-dev na Debian/Ubuntu). Konstruuje trzy ROM-y ze źródeł w osobnym katalogu tymczasowym i sprawdza ich bajty. Nie jest wymagane do zwykłego Android builda. W testach opcjonalnych 1541 użyj wyłącznie legalnie posiadanego ROM-u, podając zmienną `ROM1541`. Zewnętrzny test CPU Klausa Dormanna można wskazać jako pierwszy argument tools/test.sh. Tych plików nie dystrybuujemy.

## Dokumentacja

- [OPEN_SOURCE_RELEASE.md](OPEN_SOURCE_RELEASE.md) — aktualny status wydania i warunki publikacji.
- [USER_GUIDE.md](USER_GUIDE.md) — obsługa emulatora, formaty, scenariusze i przykłady.
- [ARCHITECTURE.md](ARCHITECTURE.md) — struktura i działanie.
- [CHANGELOG.md](CHANGELOG.md) — historia wersji.
- [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) — komponenty zewnętrzne, licencje.
- [ROM_LICENSE_AUDIT.md](ROM_LICENSE_AUDIT.md) — pochodzenie firmware i obowiązki dystrybucyjne.
- [RELEASE_READINESS.md](RELEASE_READINESS.md) — bramki wydania.
- [KNOWN_ISSUES.md](KNOWN_ISSUES.md) — ograniczenia i znane ryzyka.
- [TEST_RESULTS.md](TEST_RESULTS.md) — sposób uruchomienia i stan weryfikacji.
- `verification/` — dowody weryfikacji i sumy kontrolne.
- `tests/history/0.8.0/` — wyniki poprzedniego wydania, odróżniane od obecnych.

Wszystkie zasoby uruchomieniowe znajdują się w app/src/main/assets i res. Projekt nie potrzebuje ChatGPT ani połączenia z internetem podczas działania. Brak plików z kluczami, kont, binariów oryginalnego Commodore i zewnętrznych gier komercyjnych. Weryfikuj warunki dystrybucji z audytu przed publikacją. Prawa do marki i sposób dystrybucji wymagają końcowej weryfikacji.
