# Gotowość Puls64 do publikacji w Google Play

> 0.8.2 (27.12.2026): English UI and screenshots; see [verification](verification/localization-0.8.2/RESULTS.md). No change to source publication or Google Play readiness gates.

> Rewizja źródłowa 27.12.2026: wyłącznie kontakt **info@boldmerge.io**, polityka prywatności, odnośnik do źródeł i testy treści. Wyniki pełnego builda z 26.12 dotyczą poprzedniej rewizji kontaktu, bez zmian rdzenia. CI ma zweryfikować nową rewizję; nie dystrybuować starych APK/AAB jako aktualnych.

> Aktualizacja 27.12.2026: **GO dla publicznego repozytorium źródłowego, NO-GO dla Google Play / publikacji APK/AAB.** Poniżej historyczny plan 0.8.0. Zob. [LEGAL_PRIVACY_AUDIT.md](LEGAL_PRIVACY_AUDIT.md), [PRIVACY.md](PRIVACY.md) i [aktualną ponowną weryfikację 0.8.1](verification/revalidation-0.8.1/REVALIDATION.md).
Stan bazowy 0.8.0 na 26 grudnia 2026. Aktualizacja licencyjna 0.8.1: zob. OPEN_SOURCE_RELEASE.md. **Decyzja NO-GO dla publicznej dystrybucji.** Eksport przeznaczony do prac przygotowawczych BoldMerge i testów wewnętrznych.

| Obszar | Stan | Działanie przed publikacją |
| --- | --- | --- |
| Stabilny projekt 0.8.0 | gotowy do eksportu | zachować źródła i historię w repozytorium pod kontrolą wydawcy |
| SDK i Gradle | target/compile API 36, min API 26, AGP 8.11.1, Gradle 8.13 | standardowy build APK/AAB oraz czysty ponowny build PASS; powtórzyć na komputerze wydawcy |
| Firmware | źródła trzech wbudowanych ROM-ów odtworzone dokładnie | zatwierdzić warunki LGPL i zapewnić publiczny dostęp do odpowiadających źródeł; bez ROM-u 1541 |
| Pozostałe aktywa | OFL fonty, zasoby własne, brak komercyjnych gier | potwierdzić prawa wydawcy oraz znaki towarowe Puls64 i BoldMerge |
| Framework Android | poprawki zgodności Android 16 opisane w TEST_RESULTS.md | sprawdzić gest Back, klawiaturę, edge-to-edge i zmianę orientacji na telefonie |
| Testy emulatora | 420 kontroli, 25 600 wektorów CPU, 38 testów UI i 22 scenariusze PASS; Lint 0 błędów, 15 ostrzeżeń | realne urządzenia API 26–36, płynność, SID, sterowanie, import i złośliwe/uszkodzone pliki |
| App signing | brak klucza produkcyjnego | utworzyć upload key na komputerze wydawcy; Play App Signing; przechować poza repozytorium |
| Konto Google Play | niezweryfikowane w tym audycie | potwierdzić tożsamość, typ konta, nazwę wydawcy, dostępność pl.puls64, ewentualne wymagania urządzenia |
| Materiały sklepowe | brak zweryfikowanego kompletu | finalne logo Play (512×512), grafika wyróżniająca (1024×500), opisy, zgodne z aktualnym UI zrzuty, kontakt wsparcia |
| Privacy i Data safety | w kodzie brak INTERNET i zewnętrznych SDK | zatwierdzić publiczną politykę prywatności, formularz Data safety, sposób importu/eksportu i aktualne dane wydawcy |
| Deklaracje w Console | niezweryfikowane | App content, klasyfikacja IARC, odbiorcy docelowi, reklamy, dostęp do aplikacji, dystrybucja i kraje |
| Ścieżki testów Play | nieuruchomione | internal test, pre-launch report, closed test, ewentualny dostęp do produkcji |

## Dane aplikacji

Nie ma kont użytkowników, reklam, analityki, telemetrii, komunikacji przez internet ani deklaracji uprawnienia INTERNET w obecnym kodzie. Dane emulatora są przechowywane lokalnie, w tym szkice BASIC, programy, ROM-y, stany i obrazy dysków. Dostęp do plików odbywa się przez wskazany przez użytkownika systemowy Storage Access Framework. Zewnętrzni dostawcy dokumentów mogą obsługiwać własne kopie chmurowe. allowBackup=false; sprawdzić osobno kopiowanie urządzenie–urządzenie na wersjach Android 12+. Odinstalowanie może usunąć dane. Deklaracje Play muszą opisywać faktyczne zachowanie finalnego, podpisanego AAB. Żaden formularz nie został wypełniony ani wysłany w ramach eksportu.

## Plan wydania

1. Zainicjować prywatne repozytorium BoldMerge, wgrać źródła, uruchomić CI z pełnym JDK i wymaganym SDK, zachować klucze wyłącznie w zabezpieczonym magazynie.
2. Zweryfikować prawa do dystrybucji ROM-ów w ramach konkretnej umowy Play, udostępnić odpowiadające źródła firmware, licencje i przygotować sklep.
3. Potwierdzić identyfikator aplikacji i kod wersji przed pierwszą publikacją; stworzyć upload key, podpisać AAB i zweryfikować artefakt po podpisaniu.
4. Wykonać testy fizyczne, w tym urządzenie z Android 16, gesty Back, obrót, klawiatury, uśpienie, obciążenie i dźwięk. Pobrać raport Pre-launch.
5. Udostępnić wewnętrznie. Jeżeli konto osobiste utworzono po 13.11.2023, Google wymaga zamkniętego testu z co najmniej 12 testerami, którzy pozostają zapisani przez minimum 14 kolejnych dni, przed wnioskiem o produkcję. Zweryfikować rzeczywiste wymagania w Console.
6. Stopniowo wydać zaakceptowaną wersję po zamknięciu bramek. Bez deklaracji pełnej zgodności C64, bez publikacji cudzych gier i ROM-ów.

Źródła wymagań (zweryfikować ponownie w dniu publikacji):

- [Google Play target API](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en) — dla nowych aplikacji i aktualizacji telefonów od 31.08.2026 API 36. Projekt już deklaruje API 36.
- [Testy nowych kont osobistych](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)
- [Data safety](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en)
- [Podpisywanie aplikacji](https://developer.android.com/studio/publish/app-signing)
- [Zmiany Back na Androidzie 16](https://developer.android.com/guide/navigation/custom-back/predictive-back-gesture)
- [Polityki Google Play](https://support.google.com/googleplay/android-developer/answer/9866151?hl=en)
