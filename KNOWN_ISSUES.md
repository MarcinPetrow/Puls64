# Znane ograniczenia i otwarte obszary testów

| Obszar | Ograniczenie | Skutek |
| --- | --- | --- |
| CPU | Niestabilne opcodes, dokładny moment NMI i arbitraż podczas zatrzymań są przybliżone. | Testy pojedynczych instrukcji nie gwarantują każdej gry i dema. |
| CIA/VIC-II | Uproszczone CNT/SP, zmiany wewnątrz cyklu, nietypowe tryby grafiki, raster. | Możliwe błędne efekty i synchronizacja. |
| NTSC | Rdzeń pracuje w PAL. | Brak pełnego modelu NTSC. |
| SID | Trzy głosy, uproszczone filtry/obwiednie. | Brzmienie inne od rzeczywistych wariantów SID, brak potwierdzenia jakości dźwięku fizycznego. |
| BASIC | Częściowa zgodność V2; struktury danych rozszerzenia w Javie, obliczenia double. | Gry zależne od dokładnego układu pamięci mogą zawodzić. |
| CRT | Obsługa wybranych 12 identyfikatorów; lista w USER_GUIDE.md. | Inne kartridże, specjalne rozszerzenia, zabezpieczenia mogą nie działać. |
| Dysk | Zapis standardowych 35 ścieżek D64 w szybkich trybach, bez surowego zapisu sektorów. | Nietypowe obrazy i formaty mogą być read-only lub odrzucone. |
| 1541 | Uproszczenia czasowe GCR/VIA, brak zapisu GCR, G64, niektórych fastloaderów; potrzebny własny ROM. | Nie wszystkie gry wielodyskowe i zabezpieczenia zadziałają. |
| Taśma | T64 odczyt danych; brak emulacji Datasette i TAP. | Gry zależne od sygnału taśmy niedostępne. |
| Dane | Snapshot może zawierać ROM użytkownika, program i obraz dysku. | Prywatne stany nie mogą być publikowane bez sprawdzenia zawartości. |
| Android | Testy wirtualne nie obejmują prawdziwej wydajności, dźwięku, wszystkich rozmiarów i cyklu życia urządzeń. | Przed wydaniem sprawdzić przynajmniej API 26, 35, 36 na realnych urządzeniach. |
| Aktualizacje | Stare APK używały testowego certyfikatu. | Nowy podpis zwykle wymaga odinstalowania, co kasuje dane lokalne. |

Nie ustalono procentowej kompatybilności katalogu gier C64. Przeszłe wyniki z trzema zewnętrznymi programami dotyczą krótkich scenariuszy, nie pełnych rozgrywek. Aktualne wyniki i ostrzeżenia kompilacji są w TEST_RESULTS.md. Nie deklarujemy pełnej zgodności z C64.
