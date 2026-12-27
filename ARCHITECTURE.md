# Architektura Puls64 0.8.0

Aplikacja Android (Java, natywne Android API) zawiera niezależny rdzeń emulacji. Rdzeń nie wywołuje API Androida i można go budować oraz testować przez javac. Jednostki źródłowe są w app/src/main/java/pl/puls64.

## Przepływ danych

```mermaid
flowchart TD
    UI["MainActivity i panele"] -->|"kolejka poleceń"| E["Engine / wątek PAL"]
    E --> M["Machine / magistrala"]
    M --> CPU["Cpu 6510"]
    M --> CHIP["Vic, Cia, Sid"]
    M --> DISK["Drive / Iec / Unit1541"]
    CHIP -->|"kadr i PCM"| E
    E -->|"obraz i AudioTrack"| UI
    M <--> SNAP["Snapshot / StateIO"]
```

| Obszar | Klasy i odpowiedzialność |
| --- | --- |
| Magistrala i CPU | Machine, Cpu. 64 KiB RAM, port 6510, bankowanie RAM/ROM/I/O, IRQ i NMI. CPU realizuje cykle odczytów i zapisów, również odczyty pomocnicze. |
| Czas i obraz | Vic, Cia. PAL 312 linii × 63 cykle, VIC-II renderuje grupy ośmiu pikseli, kadr 368 × 248, DMA i przerwania rastrowe, matryca klawiatury, joysticki, timery CIA. |
| Dźwięk | Sid. Trzy głosy, synteza PCM 48 kHz mono. Engine przekazuje próbki do AudioTrack. Brak nagranych utworów lub sampli. |
| BASIC | Roms, Basic, BasicText, BasicIo, Keys. Open ROMs uruchamiany przez CPU oraz opcjonalne rozszerzenie BASIC w Javie dla dołączonego zestawu; tokenizacja, dane, kanały i klawiatura. |
| Nośniki | Media, GameFiles, Cartridge, Disk. Rozpoznawanie formatów i ograniczanie rozmiarów danych. D64, T64, ZIP, BAS, PRG, P00 i wybrane CRT. |
| Stacja 8 | Drive, Iec, Dos1541. Modele operacji plikowych oraz linie ATN, CLK, DATA. Tryb Szybki przechwytuje wybrane wejścia do KERNAL. |
| 1541 | Unit1541, Via, Gcr. Drugi Cpu, 2 KiB RAM, 16 KiB ROM użytkownika, dwa 6522, głowica i syntetyczne ścieżki GCR. Wymaga prawidłowego firmware stacji. |
| Stan | Snapshot, StateIO. Format P64S v4, zgodność wsteczna v1–3, GZIP z CRC32 i limitem 12 MiB przed kompresją. Zawiera stan urządzeń, RAM, ROM-y, kartridż, dyski, stan BASIC i transfery. |
| UI i cykl życia | MainActivity, Engine, PanelView, EditorPanel, DrivePanel, GamesPanel, StatePanel. Natywne View, Canvas i mechanizmy importu/eksportu Android SAF. |

## Współbieżność i dane

Engine posiada wątek Puls64-PAL, do którego UI przekazuje akcje przez ConcurrentLinkedQueue. Wątek wykonuje ramki komputera i publikuje obraz oraz PCM. Interfejs Androida odpowiada za nawigację, pliki i cykl życia. Import zestawu ROM tworzy nową maszynę. Import stanu odtwarza poprzedni kontekst, włącznie z obrazem nośnika; zapis może zawierać prywatny ROM użytkownika.

Dane lokalne obejmują private SharedPreferences settings i basic-editor, custom.zip, unit1541.rom, drive8.bin, pending.prg oraz state0.p64–state3.p64 (slot cofania i trzy sloty). Aplikacja używa AtomicFile do wybranych zapisów i Storage Access Framework do plików wskazanych przez użytkownika. Nie deklaruje INTERNET ani uprawnień do całej pamięci telefonu. allowBackup=false. Aplikacje systemowe będące dostawcami dokumentów mogą obsługiwać własne dyski chmurowe.

## Rozdzielenie źródeł

- app/src/main — kod i zasoby aplikacji.
- app/src/test — JUnit/Robolectric, testy Androida API 28/35, historyczne kontrolowane fixture.
- tests — standalone Java, wektory CPU, scenariusze kompatybilności, fixture.
- tools — generatory oryginalnych programów i uruchamianie testów.
- firmware — odpowiadające źródła dołączonych trzech ROM-ów.
- samples — programy własne; podglad — historyczne ilustracje z aplikacji.

Szczegóły map i odchyleń od sprzętu w USER_GUIDE.md i KNOWN_ISSUES.md.
