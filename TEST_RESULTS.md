# Wyniki historyczne 0.8.0

> 0.8.2 (27.12.2026): [English UI verification](verification/localization-0.8.2/RESULTS.md) — 420/420 core, 25,600/25,600 CPU and 44/44 unique Android tests, Java compile/resource link and asset inventory PASS. Full Gradle and lint for this revision remain with CI.

> Rewizja źródłowa 27.12.2026: wyłącznie kontakt **info@boldmerge.io**, polityka prywatności, odnośnik do źródeł i testy treści. Wyniki pełnego builda z 26.12 dotyczą poprzedniej rewizji kontaktu, bez zmian rdzenia. Aktualna rewizja: [wyniki 27.12.2026](verification/public-contact-2026-12-27/RESULTS.md) — PASS rdzeń 420/420, CPU 25 600/25 600, PrivacyTest 4/4, javac i zasoby. Pełny Gradle ma zweryfikować CI; nie dystrybuować starych APK/AAB jako aktualnych.

> Aktualizacja 27.12.2026: najnowszy [raport ponownej weryfikacji 0.8.1](verification/revalidation-0.8.1/REVALIDATION.md) ma pierwszeństwo przed historycznymi wynikami. Gradle APK/AAB PASS, 420 kontroli rdzenia, 25 600 wektorów CPU, 42 testy JUnit, 3 ROM-y odtworzone dokładnie; lint 0 błędów / 15 ostrzeżeń. Bez fizycznych testów i bez produkcyjnego podpisu.

Aktualizacja 0.8.1: patrz [verification/oss-0.8.1/RESULTS.md](verification/oss-0.8.1/RESULTS.md). Poniższe wyniki dotyczą wydania bazowego.

# Raport aktualnej weryfikacji
Próby wykonane 26.12.2026 na Linux x86_64 z pełnym OpenJDK 21.0.13.1. Bazą jest zapisany Puls64-0.8.0-Projekt.zip (SHA-256 444ce92fcb4e9093c7fe31ecff648a76dddc6e02eabaa5cf945c8916e3816ec6). Wszystkie źródła rdzenia zachowano. Weryfikacja obejmuje aktualny eksport i jest odrębna od wyników historycznych w tests/history/0.8.0.

## Wyniki

| Próba | Wynik |
| --- | --- |
| Gradle Wrapper 8.13, AGP 8.11.1, SDK Platform 36, Build-Tools 36.0.0 | PASS, pobranie dystrybucji i zależności do pustej pamięci podręcznej; zweryfikowano SHA-256 dystrybucji i JAR wrapper |
| Gradle clean :app:bundleRelease :app:assembleDebug :app:lintRelease :app:testDebugUnitTest --continue | PASS, BUILD SUCCESSFUL, 91 zadań (88 wykonanych) |
| Wyodrębnienie wersji źródłowej do innego katalogu, odrębny HOME, GRADLE_USER_HOME, brak plików local.properties i init projektu, wyczyszczone środowisko, --offline | PASS, clean :app:bundleRelease :app:assembleDebug :app:lintRelease (83 zadania), standardowy Gradle Wrapper. Skopiowano wyłącznie wcześniej pobrane zależności i wrapper do nowego cache; brak wcześniejszych wyników budowania. |
| AAB — bundletool 1.18.1 validate | PASS, kod wyjścia 0. Manifest pl.puls64, versionCode 8 / 0.8.0, min 26 / target 36. |
| APK debug — apksigner verify | PASS, podpis v2. Klucz był lokalny i nie jest dostarczany. |
| Lint release | 0 błędów, 15 ostrzeżeń. Pełny raport verification/lint-release.txt. |
| Testy UI/JUnit | PASS, 38/38 (6 EditorTest, 22 StatePanelTest, 10 UiTest), emulowane API 28 i 35, bez błędów, pominięć lub niepowodzeń. |
| Rdzeń Java przez tools/test.sh | PASS 420/420 kontroli (10 zestawów, niezależnych od Android SDK). |
| SingleStepTests CPU | PASS 25 600/25 600 rejestry/RAM i pełne cykle magistrali, 256 kodów op. |
| Optional 6502 functional test Klausa Dormanna | PASS, PC $3469 po 30 646 177 instrukcjach; binarium testu spoza archiwum, SHA-256 fa12bfc761e6f9057e4cc01a665a7b800ff01ae91f598af1e39a1201d01953fd. |
| Snake pełna rozgrywka | PASS, 6499 ruchów, 158 jabłek, 162 pola, 1580 punktów, dziewięć poziomów, wygrana i restart. |
| Scenariusze dołączonych nośników | PASS 16/16 po 640 klatek, 6/6 z biblioteki gry.zip po 340 klatek. |
| Generatory programów tools/examples.sh | PASS, porównanie samples, assets i link1541.prg bajt w bajt. |
| ROM-y | PASS 3/3 odtworzone z odpowiadających źródeł, identyczne bajtowo. |
| Zasoby APK i AAB | PASS 27/27 zasobów dokładnie odpowiadających źródłom. Brak plików natywnych i dodatkowych ROM-ów. 29 pozycji w inwentarzu assets + res. |
| Opcjonalne próby z oryginalnym ROM 1541 | Nie ponowiono 12 testów wymagających zewnętrznego firmware. Wyniki poprzedniego wydania pozostają w archiwalnym raporcie. |
| Zewnętrzne gry asm-snake, doto, starbraze | Nie ponowiono; binaria nie są częścią eksportu. |
| Rzeczywiste telefony i Play Console | Nie wykonano. Testy wirtualne oraz lokalna kompilacja nie zastępują testów fizycznych i weryfikacji Play. |

## Zmiany techniczne w eksporcie

W oryginalnym projekcie Gradle z Java 8 wymagał dopracowania związanej z javac i lambdami konfiguracji. Wybrano Java 17 dla aplikacji, pozostawiając sam rdzeń testowalny przez javac --release 8. Ustalono Build-Tools 36.0.0 i zakres Google Maven w settings.gradle. Nie podnoszono AGP ani wersji wrapper.

Pierwszy standardowy build utworzył APK i AAB, ale lintRelease zgłosił dwa błędy. W MainActivity zachowano dotychczasową akcję Wstecz (wyjście z powiększenia lub przeniesienie zadania w tło). Dodano rejestrację natywnego OnBackInvokedCallback od API 33 i wyrejestrowanie przy niszczeniu Activity. Manifest włącza ten mechanizm. Funkcja onBackPressed pozostaje dla API 26–32; jej adnotacja SuppressLint dotyczy jedynie konkretnej fałszywej diagnozy Lint przy natywnej rejestracji callbacku. Nie wyłączono Lint globalnie. Drugi błąd dotyczył nazwy stałej setBreakStrategy w EditorPanel. Użyto zalecanej LineBreaker.BREAK_STRATEGY_SIMPLE o tej samej wartości 0, stała jest wbudowana w bytecode. Lint ostrzega o InlinedApi od 29, ale jest to stała typu int, nie odwołanie do klasy w czasie działania. Sprawdzić również na API 26. Bez zmian w implementacji mechaniki emulatora.

Pozostałe 15 ostrzeżeń dotyczą m.in. prefiksów API, tekstów polskojęzycznych osadzonych w kodzie zamiast zasobów lokalizacyjnych, redundantnej etykiety, allowBackup (nowsze reguły ekstrakcji danych) oraz konstruktora programowo tworzonego widoku. Gradle zgłasza funkcje deprecjonowane przed 9.0. Ostrzeżenia nie są ukrywane. Do zbadania przed publikacją. Różnice względem starej konfiguracji ograniczono do przygotowania wydania.

## Jak odtworzyć

```sh
./gradlew clean :app:bundleRelease :app:assembleDebug :app:lintRelease :app:testDebugUnitTest
SNAKE=1 ./tools/test.sh /path/to/6502_functional_test.bin
python3 tools/check_export.py app/build/outputs/bundle/release/app-release.aab app/build/outputs/apk/debug/app-debug.apk
python3 tools/verify_firmware.py
```

W bieżącym środowisku testowym Robolectric wykorzystał lokalne instrumentowane JAR dla API 28/35 pobrane wcześniej, z opcją robolectric.offline. Projekt nie zawiera tego mechanizmu inicjalizacyjnego ani JAR-ów. Na normalnym komputerze Robolectric pobiera je automatycznie. Pełne wyniki JUnit bez nazwy maszyny/wyjścia debug są w verification/junit, lista testów w tests/android-ui.txt. Raporty Gradle z zastąpionymi ścieżkami w verification/gradle-final.txt i verification/gradle-isolated.txt. Szczegóły prób plików w tests/samples.tsv i tests/starter.tsv, pełny log rdzenia w tests/results.txt. Wersje i licencje narzędzi w verification/dependencies.tsv.

Build zrealizowano na drugim czystym drzewie źródeł z użyciem tego samego hosta Linux i standardowo dostępnych narzędzi. Nie przetestowano na osobnym fizycznym komputerze użytkownika, Windows/macOS ani w zewnętrznym CI. Nie wymaga środowiska ChatGPT, natomiast kompilacja na konkretnym urządzeniu wydawcy pozostaje do potwierdzenia. Artefakt produkcyjny nie został podpisany ani przesłany do sklepu.
