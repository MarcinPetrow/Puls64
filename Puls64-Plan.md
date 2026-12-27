# Puls 64 · Plan rozwoju obsługi gier

**Decyzja z 21 grudnia 2026 r.** Stacja dyskietek Commodore 1541 i magnetofon Datasette wracają do planu. Priorytet ma 1541. Punktem wyjścia jest wydanie 0.7.0. Poniższe etapy opisują planowane funkcje.

Gracz wybiera tytuł w **GRY**. Emulator obsługuje nośnik w tle. Prosi o działanie przy zmianie dyskietki, niejednoznacznym wyborze pliku lub braku potrzebnego ROM-u. Samodzielne PRG, BAS i CRT zachowują szybki start.

## 0.8.0 · Stacja 1541

| Kolejność | Praca | Jak sprawdzimy efekt |
| --- | --- | --- |
| 1. Cały obraz D64 | Zachować obraz źródłowy przy wyborze programu z D64, również wewnątrz ZIP-a. Podłączyć roboczą kopię do urządzenia 8 na czas sesji. | Start z biblioteki doczytuje drugi plik bez ręcznego montowania. Wcześniejsza dyskietka z własnymi danymi pozostaje nienaruszona. |
| 2. Elektronika stacji | Użyć drugiej instancji własnego rdzenia 6502. Dodać pamięć stacji, obsługę zgodnego ROM-u 1541 i dwa układy VIA 6522. Zapewnić możliwość wczytania własnego ROM-u. | Po resecie kod ROM-u inicjalizuje stację. Testy obejmują porty, liczniki, przerwania i wykonanie krótkiego programu w RAM stacji. |
| 3. Transmisja i odczyt | Zsynchronizować zegary stacji i C64 oraz linie IEC. Modelować silnik, ruch głowicy, obrót dysku i odczyt danych GCR ze ścieżek tworzonych z D64. | Odczytać katalog i plik przez kod stacji z wyłączonymi skrótami KERNAL. Sprawdzić zawartość pliku i zachowanie po błędzie odczytu. |
| 4. Gry i zapis sesji | Sprawdzić własne procedury szybkiego ładowania, zmianę dyskietki bez resetu oraz zapis stanu obu procesorów, VIA, magistrali i pozycji nośnika. | Gra przechodzi do następnego poziomu. Po wznowieniu w połowie transferu otrzymuje te same dane co przy nieprzerwanym odczycie. Starsze zapisy P64S v1–v3 nadal działają. |
| 5. Wydajność na Androidzie | Uruchamiać model sprzętowy przy potrzebnym nośniku. Opcjonalnie przyspieszać cały emulowany układ w czasie ładowania, zachowując wzajemne proporcje zegarów. | Porównać przebieg zwykły i przyspieszony. Na telefonie zmierzyć czas ładowania, płynność gry i przerwy w dźwięku. |

Po pierwszym etapie można już testować gry korzystające ze standardowego doczytywania. Każdy niestandardowy mechanizm ładowania wymaga oddzielnej próby. Obrazy ścieżkowe G64 przewidujemy w dalszych pracach dla wydań, których nie da się wiernie opisać samymi sektorami D64.

## Kolejny etap · Magnetofon Datasette

- [ ] Zachować szybkie otwieranie programów z T64. Dodać odczyt impulsów kaset C64 w formacie TAP v0 i v1.
- [ ] Połączyć silnik i wykrywanie PLAY z portem 6510, a sygnał odczytu z wejściem FLAG układu CIA1.
- [ ] Automatycznie uruchamiać odtwarzanie przy ładowaniu. Udostępnić zatrzymanie i przewijanie, gdy gra wymaga interwencji.
- [ ] Zapisać pozycję taśmy i czas do następnego impulsu. Zweryfikować standardowy odczyt, przykład turbo, drugi blok oraz wznowienie w trakcie transmisji.

## Pierwszy test regresji

Na rdzeniu **0.7.0** uruchomiono `START` z `samples/puls64.d64` dwa razy, z początkowo pustą stacją. Użyto `tools/compatibility.sh` i scenariusza `tests/scenarios/puls64.d64.keys` z limitem 340 klatek.

| Przebieg | Wynik |
| --- | --- |
| Z poleceniem `1 MOUNT puls64.d64` | 4/4 warunki spełnione. ORBITA wystartowała i zareagowała na joystick. |
| Po usunięciu wyłącznie polecenia `MOUNT` | W klatce 190 zabrakło oczekiwanego napisu ORBITA. |

**Kryterium dla pierwszej zmiany** — ten sam scenariusz ma przejść bez ręcznego `MOUNT` przy otwieraniu D64 bezpośrednio i z ZIP-a. W próbie kontrolnej stacja początkowa powinna zawierać inną wersję pliku ORBITA, aby wykryć przypadkowe odczytanie danych z niewłaściwego obrazu. Trzeba też sprawdzić anulowanie wyboru i powrót do poprzedniej sesji.

W raporcie zgodności rozdzielamy uruchomienie, reakcję na sterowanie, doczytanie dalszej części i wznowienie zapisu. Wynik dla konkretnego wydania gry przypisujemy do sumy SHA-256 obrazu.

## Dokumentacja techniczna

[Tryby emulacji stacji w VICE](https://vice-emu.sourceforge.io/vice_1.html) · [Commodore 1541](https://www.c64-wiki.com/wiki/Commodore_1541) · [Format TAP](https://www.c64-wiki.com/wiki/TAP) · [Układ CIA](https://www.c64-wiki.com/wiki/CIA)
