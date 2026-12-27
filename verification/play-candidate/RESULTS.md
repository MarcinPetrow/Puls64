# Google Play candidate — aktualny raport 26.12.2026

Bazowy projekt: Puls64-source.zip, SHA-256 9636fc2d22fc8bd55245c24f2cdf1f18e159dd4a30664c3aecb6f9b0b09bafa9, audytowany w poprzednim kroku. Przed zmianami wszystkie sumy z verification/SHA256SUMS poprawne.

Zmiany w app/src ograniczone do MainActivity.java (menu polityki prywatności, BoldMerge i identyfikacja źródeł ROM w oknie O aplikacji), assets/privacy-pl.txt, PrivacyTest.java. Rdzeń, manifest, Gradle config i dotychczasowe zasoby binarne niezmienione. Brak INTERNET, natywnych bibliotek, nowych SDK, reklam i Billing.

- Gradle Wrapper 8.13, AGP 8.11.1, pełny JDK 21.0.13.1, SDK Platform 36, Build-Tools 36.0.0.
- Pełna próba clean :app:bundleRelease :app:assembleDebug :app:lintRelease :app:testDebugUnitTest zakończona BUILD SUCCESSFUL. 40/40 testów (38 regresji i 2 testy dostępu do polityki prywatności API 28/35).
- Po otrzymaniu finalnego e-maila wydawcy doprecyzowano tekst polityki (w tym retencję korespondencji) i ponownie wykonano :app:bundleRelease :app:assembleDebug :app:lintRelease :app:testDebugUnitTest --tests pl.puls64.PrivacyTest --continue --offline. BUILD SUCCESSFUL, 2/2 celowane testy potwierdziły dostępność polityki, zawartość w dialogu i brak uprawnienia INTERNET. Kod Java i binaria emulatora bez zmian między tymi dwiema próbami.
- Lint 0 błędów, 16 ostrzeżeń (15 z wcześniejszej wersji plus ostrzeżenie o dostępnej nowszej Robolectric). Bez ukrywania ostrzeżeń.
- Bundletool 1.18.1 validate: PASS, manifest pl.puls64 0.8.0/8, API 26/36, zero deklaracji uses-permission. AAB bez podpisu produkcyjnego. apksigner verify debug APK: PASS (v2, tymczasowy debug key).
- tools/check_export.py: 30 elementów assets i res, 28 zasobów dokładnie zgodnych w debug APK i release AAB, cztery fixture ze zweryfikowanymi Open ROMs. Brak natywnych bibliotek. Dokładna treść polityki w obu artefaktach identyczna z wersją przeznaczoną do hostingu i zawiera [poprzedni adres wsparcia, zastąpiony przez info@boldmerge.io].
- 420 kontroli rdzenia, 25 600 wektorów CPU, 22 scenariusze kompatybilności, pełny Snake i odtworzenie trzech ROM-ów przeszły w poprzednim audycie. Nie powtarzano ich, ponieważ żaden plik rdzenia, firmware lub programów nie zmienił się. Starsze dowody pozostają w TEST_RESULTS.md oraz dotychczasowych verification.
- Nadal nie wykonano prób realnych telefonów, 12 testów wymagających zewnętrznego ROM-u 1541, testów trzech zewnętrznych gier, weryfikacji fizycznego telefonu w Console, publicznego wdrożenia stron, sprawdzenia skrzynki e-mail wydawcy ani oceny prawnej. Nie podpisano kluczem przesyłania i nie wysłano nic do Play.

Wyniki JUnit bez nazw hostów w junit-full/ oraz junit-final-policy/. Publiczne strony wymagają zatwierdzenia ich treści przez wydawcę i wdrożenia do boldmerge.io.
