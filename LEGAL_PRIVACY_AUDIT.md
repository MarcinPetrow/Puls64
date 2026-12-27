# Puls64 0.8.1 — audyt wydania źródłowego

> **0.8.2 localization update:** English application notices and complete privacy policy translation; the Polish translation remains available in source. No changes to data collection, permissions, firmware, original examples or license terms. See [verification](verification/localization-0.8.2/RESULTS.md). Existing source-only GO and Google Play/binary publication NO-GO remain unchanged.

27.12.2026 · BoldMerge

## Decyzja
**GO dla publicznego repozytorium źródłowego** (z zachowaniem dołączonych licencji i poniższych zastrzeżeń; nie jest to gwarancja prawna ani indywidualna opinia prawnika). **NO-GO dla produkcyjnego Google Play i publicznej dystrybucji APK/AAB** do zamknięcia odrębnych bramek. Bez zmian funkcjonalnych: audyt dotyczy dokładnej wersji 0.8.1 (versionCode 9). Po rewalidacji zmieniono wyłącznie kontakt na info@boldmerge.io, treść polityki, odnośnik do źródeł i asercje testów prywatności. Nie zmieniono emulatora. Wcześniejsze APK/AAB nie odpowiadają bajtowo tej rewizji; przed dystrybucją binarną trzeba powtórzyć build, lint, testy UI i kontrolę artefaktów.

| Kontrola | Wynik |
|---|---|
| Prawa do kodu i zasobów własnych | Potwierdzenie wydawcy: Marcin Petrów, osoba fizyczna pod marką BoldMerge, projekt niezależny od pracy u pracodawcy, prawa do publikacji GPL-3.0-or-later. Nie badano umów ani niezależnie autorstwa poszczególnych fragmentów. |
| GPL i licencje odrębne | Pełne teksty i zakres w LICENSE, LICENSE_SCOPE.md, THIRD_PARTY_NOTICES.md. Publikować źródła bez dodatkowych ograniczeń licencyjnych. |
| ROM-y | Trzy Open ROMs LGPL, dokładnie odtworzone z odpowiadających źródeł; zachowano informacje o MIT i GPL assemblera. Bez ROM-u 1541 i komercyjnego firmware. Zob. ROM_LICENSE_AUDIT.md. |
| Przykłady, grafika, fonty, testy | Własne materiały zgodnie z deklaracją wydawcy, OFL fonty z licencjami, MIT SingleStepTests i Apache-2.0 Gradle Wrapper z notices. Brak komercyjnych gier, oryginalnego firmware, plików o nieustalonych prawach z wcześniejszych eksportów. Nie wykonano globalnego badania podobieństw materiałów. |
| Znaki towarowe | Historyczne wyszukiwanie UPRP i EUIPO, sprawdzenie nazw Puls64 / Puls 64 / BoldMerge / Bold Merge bez jednoznacznego konfliktu. Obecne wyszukiwanie web nie ujawniło zbieżnego emulatora; występuje niepowiązane przemysłowe oznaczenie PULS64. To nie pełne badanie kolizji, podobnych oznaczeń, logo ani międzynarodowych klas; przed sklepem zalecane badanie przez specjalistę. Nazwy Commodore, C64 i MEGA65 mają wyłącznie funkcję identyfikacji kompatybilności/pochodzenia, nie sugerujemy powiązania. |
| Sekrety i dane użytkownika | Przegląd nazw plików i wzorców sekretów w materiale tekstowym; bez kluczy produkcyjnych, tokenów, haseł, plików konfiguracji kont oraz prywatnych zapisów użytkowników. Opublikowane dane kontaktowe są celowo publiczne. Automatyczne skany nie dowodzą braku każdego potencjalnego sekretu. |
| Dane aplikacji | Brak INTERNET i pozostałych deklarowanych uprawnień, brak zewnętrznych SDK uruchomieniowych, brak analityki/telemetrii. Prywatne lokalne zapisy i SAF. allowBackup=false; migracja urządzenie–urządzenie niezweryfikowana fizycznie. |
| Publiczna polityka | PRIVACY.md obejmuje aplikację, wsparcie, GitHub i podstawowe informacje RODO. Wydawca potwierdził OVH dla hostingu/poczty i brak analityki/cookies reklamowych/trackingu. Nie zweryfikowano niezależnie konfiguracji strony, umowy powierzenia OVH, regionu, transferów, retencji ani działania nowego e-maila info@boldmerge.io; założono ten sam hosting poczty zgodnie z deklaracją dla domeny. |
| Testy i kompilacja | Rewalidacja 26.12.2026 przed zmianą kontaktu: 420/420 kontroli rdzenia, 25 600/25 600 CPU, 42/42 JUnit/Robolectric, dokładność 3 ROM-ów, Gradle build APK i niepodpisanego AAB PASS, lint 0 błędów / 15 ostrzeżeń. Zob. verification/revalidation-0.8.1/. Ponownie 27.12: 420/420 kontroli rdzenia, 25 600/25 600 CPU, 4/4 testy prywatności na API 28/35, kompilacja Java i inwentarz zasobów PASS ([raport](verification/public-contact-2026-12-27/RESULTS.md)). Pełny Gradle i pozostałe testy UI wymagają CI. Nie przeprowadzono testów fizycznych ani niezależnego builda na komputerze wydawcy. |

## Zasady publicznego GitHub
- Utrzymywać pełny kod odpowiadający każdej wersji binarnej, jej kompilację i licencje. GitHub umożliwia publiczne kopie i forki. Usunięcie repozytorium nie cofnie otrzymanych praw GPL.
- Nie udostępniać podpisanych lub testowych binariów jako oficjalnej wersji sklepowej w tej operacji. Repozytorium może zawierać ROM-y Open ROMs, ich źródła i inne licencjonowane zasoby. Nie udostępniać prywatnych kluczy, ROM-ów własnościowych i cudzych gier.
- Nie zbierać danych poprzez publiczne zgłoszenia; w razie potrzeby kierować do poczty wsparcia. Publiczne repozytorium i polityka nie oznaczają wdrożenia strony boldmerge.io.

## Warunki przed Google Play
1. Sprawdzić umowę powierzenia OVH (art. 28 RODO), konkretne usługi, retencję/logi, położenie danych i ewentualne transfery oraz zaktualizować politykę odpowiednio do faktów. Sprawdzić działanie poczty wsparcia.
2. Udostępnić politykę na stabilnym publicznym HTTPS spełniającym wymagania Play oraz dostęp do dokładnego odpowiadającego kodu każdego wydania; sprawdzić zgodność tekstu w aplikacji i publicznej wersji, ponownie zbudować i sprawdzić artefakty. Jeżeli polityka witryny wymaga dodatkowych danych, uzupełnić je przed wdrożeniem.
3. Zweryfikować Data safety wobec podpisanego AAB (obecny kod sugeruje brak zbierania/udostępniania danych przez aplikację, z uwzględnieniem definicji Google i funkcji systemowych), obowiązki GPL/LGPL wobec konkretnej dystrybucji sklepowej oraz znaki towarowe w docelowych krajach, w tym klasie 9. Nie dodawać EULA ograniczającego GPL.
4. Testy fizyczne Android, pre-launch, wymagane ścieżki testów Play, konfiguracja konta, podpisanie wydawcy, materiały i odpowiednie deklaracje. Dopiero po tym osobna decyzja o publikacji.

## Źródła normatywne i upstream
- [RODO, w szczególności art. 6, 13, 28 i rozdział V](https://eur-lex.europa.eu/eli/reg/2016/679/oj)
- [GPLv3](https://www.gnu.org/licenses/gpl-3.0.html), [LGPLv3](https://www.gnu.org/licenses/lgpl-3.0.html)
- [Open ROMs – kod](https://github.com/MEGA65/open-roms/tree/5192c683a098204e835b8c5529ecd24c808eba92)
- [GitHub Terms of Service](https://docs.github.com/en/site-policy/github-terms/github-terms-of-service), [GitHub Privacy Statement](https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement)
- [OVHcloud ochrona danych](https://www.ovhcloud.com/en/personal-data-protection/)
- [EUIPO – wyszukiwanie dostępności](https://www.euipo.europa.eu/en/trade-marks/before-applying/availability)
- [Google Play User Data](https://support.google.com/googleplay/android-developer/answer/10144311), [IP](https://support.google.com/googleplay/android-developer/answer/9888072)
- [SIL OFL](https://openfontlicense.org/open-font-license-official-text/), [SingleStepTests](https://github.com/SingleStepTests/65x02)

Wyniki są podstawą rozsądnej decyzji o wydaniu źródłowym, nie zapewnieniem o braku wszystkich ryzyk. Źródła regulacyjne i platformowe należy ponownie sprawdzić przy wydaniu binarnym. Raport nie stwierdza, że repozytorium lub witryna już istnieją.
