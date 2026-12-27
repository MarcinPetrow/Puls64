# Kontrola rewizji kontaktowej — 27.12.2026
Jedynie aktualizacja tekstów kontaktowych i prywatności, odnośnika w About oraz asercji testów. Wersja runtime i kod wersji nie uległy zmianie; rdzeń emulatora pozostaje identyczny.
- PASS: komplet źródeł Java aplikacji skompilowany javac (moduł jdk.compiler, Java 21, source/target 17) z android.jar API 36; standardowe ostrzeżenia deprecjacji.
- PASS: 420/420 kontroli rdzenia i 25 600/25 600 wektorów CPU. Użyto lokalnego skryptu uruchamiającego moduł kompilatora Java, ponieważ tego dnia nie było pliku wykonywalnego javac. Nie zmieniano tools/test.sh.
- PASS: cztery testy PrivacyTest (API 28/35, Robolectric 4.14.1) z aktualnymi zasobami spakowanymi aapt2. JUnit 4.13.2, bez niepowodzeń; ostrzeżenia Invalid ID 0x00000000 podczas testu zasobów. To bezpośrednia kontrola SDK/JUnit, a nie pełny build Gradle.
- PASS: dokładny inwentarz 32 zasobów i czterech znanych stanów P64S.
- Nie wykonano ponownego pełnego builda Gradle, lint ani pozostałych 38 testów UI w tej rewizji. Poprzedni pełny raport (26.12) jest zachowany historycznie; nie jest dowodem tożsamości poprzedniego APK/AAB z aktualnym źródłem.
- Historyczne opisy, które zawierały dawny adres wsparcia, zredagowano jedynie w tym zakresie. Dane i wyniki testów bez zmian.
