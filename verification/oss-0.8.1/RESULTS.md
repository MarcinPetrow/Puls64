# Puls64 0.8.1 — weryfikacja kandydata
Data: 26.12.2026. Baza: Puls64-0.8.0-PlayKit.zip, SHA-256 55b6dcb1663730c6f4ff63c71e12fccde07e19899ae37fe9d8e9bccae361680d.

| Próba | Wynik |
| --- | --- |
| Testy rdzenia Java | PASS 420/420, 10 zestawów; tools/test.sh |
| SingleStepTests CPU | PASS 25 600/25 600, wszystkie 256 opcodes i cykle magistrali |
| JUnit/Robolectric | PASS 42/42, API 28/35, w tym 4 testy polityki i nowego menu licencji; bez Gradle, użyto SDK i lokalnych JAR |
| Kompilacja Android | PASS: javac -source 17 -target 17, aapt2, D8, złożenie niepodpisanego APK; SDK 36; manifest 0.8.1/9, min26/target36, brak uprawnień, 30 assets w APK zgodnych z projektem |
| Inwentarz | PASS 32 zasoby assets + res, cztery fixture ze znanymi ROM-ami. |
| Porównanie z bazą | PASS 55 plików firmware, fontów, danych gier, przykładów i test fixtures bajt w bajt. Zmiany Java wyłącznie MainActivity (okno informacji/licencji) poza nagłówkami SPDX. |
| Gradle Wrapper — próba pełna | BLOCKED: brak pobrania Gradle 8.13 (Network is unreachable). Nie potwierdzono ponownie AGP/Gradle, lintRelease ani release AAB tej wersji. Czysty build 0.8.0 potwierdzono wcześniej. |
| Ponowna budowa ROM-ów | BLOCKED: brak nagłówka png.h (libpng-dev). ROM-y oraz archiwum odpowiedniego kodu źródłowego identyczne z wcześniej pozytywnie zweryfikowanymi. |
| CI GitHub | Przygotowano workflow, składnia sprawdzona lokalnie. Bieg CI nieuruchomiony; repozytorium nie zostało opublikowane. |
| Wirtualny/fizyczny Android i Play | Nie powtórzono instalacji 0.8.1 na rzeczywistym systemie; Robolectric nie jest testem telefonu. Finalne testy Play nadal potrzebne. |
| Witryna | PASS: tekst HTML polityki zgodny z assets i policy-pl.txt; test lokalny, nie wdrożono pod publicznym adresem. |

Rdzeń testowany w tym środowisku przez kompiler modułowy JDK 21, zastępczo -source 8 -target 8 (brak ct.sym dla --release 8). Do normalnej kompilacji zalecany pełny JDK 17/21. Nowa próba UI przeprowadzona lokalnie z pełnym zestawem 42 testów przez JUnit i Robolectric 4.14.1 z android-all API 28/35 i plikiem konfiguracyjnym wskazującym manifest i APK zasobów skompilowane przez SDK. W logach „Invalid ID 0x00000000” wystąpiło w środowisku Robolectric, ale brak niepowodzeń testów. Nie zastępuje to pełnego Gradle/lint.

Pełne logi bieżących prób w tym katalogu. Historia 0.8.0 w verification/play-candidate oraz starszych raportach. Nie dołączono kluczy, debug APK ani AAB, Gradle cache i narzędzi SDK.
