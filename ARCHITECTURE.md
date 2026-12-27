# Puls64 architecture (0.8.0 baseline)

The Android application (Java, native Android APIs) contains an independent emulation core. The core does not call Android APIs and can be built and tested with javac. Its source files are in `app/src/main/java/pl/puls64`.

## Data flow

```mermaid
flowchart TD
    UI["MainActivity and panels"] -->|"command queue"| E["Engine / PAL thread"]
    E --> M["Machine / bus"]
    M --> CPU["Cpu 6510"]
    M --> CHIP["Vic, Cia, Sid"]
    M --> DISK["Drive / Iec / Unit1541"]
    CHIP -->|"frame and PCM"| E
    E -->|"display and AudioTrack"| UI
    M <--> SNAP["Snapshot / StateIO"]
```

| Area | Classes and responsibilities |
| --- | --- |
| Bus and CPU | Machine, Cpu. 64 KiB RAM, 6510 port, RAM/ROM/I/O banking, IRQ and NMI. The CPU performs read and write cycles, including dummy reads. |
| Timing and graphics | Vic, Cia. PAL 312 lines × 63 cycles; VIC-II renders groups of eight pixels, with a 368 × 248 frame, DMA and raster interrupts; keyboard matrix, joysticks and CIA timers. |
| Audio | Sid. Three voices, 48 kHz mono PCM synthesis. Engine passes samples to AudioTrack. No recorded music or samples. |
| BASIC | Roms, Basic, BasicText, BasicIo, Keys. Open ROMs run on the CPU, alongside an optional Java BASIC extension for the bundled ROM set; tokenization, data, channels and keyboard. |
| Media | Media, GameFiles, Cartridge, Disk. Format detection and data size limits. D64, T64, ZIP, BAS, PRG, P00 and selected CRT types. |
| Drive 8 | Drive, Iec, Dos1541. File-operation models and ATN, CLK and DATA lines. Fast mode intercepts selected KERNAL entry points. |
| 1541 | Unit1541, Via, Gcr. Second Cpu, 2 KiB RAM, 16 KiB user-supplied ROM, two 6522 chips, head and synthetic GCR tracks. Requires valid drive firmware. |
| State | Snapshot, StateIO. P64S v4 format, backward compatibility with v1–3, GZIP with CRC32 and a 12 MiB uncompressed limit. Contains device state, RAM, ROMs, cartridge, disks, BASIC state and transfers. |
| UI and lifecycle | MainActivity, Engine, PanelView, EditorPanel, DrivePanel, GamesPanel, StatePanel. Native View, Canvas and Android SAF import/export. |

## Concurrency and data

Engine has a Puls64-PAL thread to which the UI sends actions through a ConcurrentLinkedQueue. The thread runs computer frames and publishes graphics and PCM. The Android interface handles navigation, files and the lifecycle. Importing a ROM set creates a new machine. Importing a state restores the previous context, including media images; a saved state may contain a private user ROM.

Local data includes the private SharedPreferences settings and basic-editor, custom.zip, unit1541.rom, drive8.bin, pending.prg and state0.p64–state3.p64 (undo slot and three save slots). The app uses AtomicFile for selected writes and the Storage Access Framework for user-selected files. It declares neither INTERNET nor access to the entire phone storage. allowBackup=false. System apps acting as document providers may handle their own cloud drives.

## Source layout

- app/src/main — application code and assets.
- app/src/test — JUnit/Robolectric, Android API 28/35 tests and controlled historical fixtures.
- tests — standalone Java, CPU vectors, compatibility scenarios and fixtures.
- tools — generators for original programs and test runners.
- firmware — corresponding source for the three bundled ROMs.
- samples — original programs; screenshots — current application captures.

For memory maps and hardware deviations, see [USER_GUIDE.md](USER_GUIDE.md) and [KNOWN_ISSUES.md](KNOWN_ISSUES.md).
