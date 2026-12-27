<div align="center">

# Puls64

**A pocket-sized, open-source C64-compatible computer for Android.**

Write BASIC. Explore the hardware. Run your own retro software.

[![Puls64 CI](https://github.com/MarcinPetrow/Puls64/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/MarcinPetrow/Puls64/actions/workflows/ci.yml)

**Version 0.8.2** · **Android 8.0+ (API 26)** · **Java** · **GPL-3.0-or-later**

[Features](#features) · [Screenshots](#screenshots) · [Quick start](#quick-start) · [Build from source](#build-from-source) · [Compatibility](#compatibility) · [Testing](#testing-and-verification)

<a href="screenshots/landscape-joystick.png"><img src="screenshots/landscape-joystick.png" alt="Orbita running on Puls64 in landscape mode, with an on-screen joystick and fire button" width="780"></a>

*Orbita, one of the original programs included with Puls64, in landscape joystick mode.*

</div>

---

## What is Puls64?

Puls64 is an independent emulator of a PAL C64-compatible computer, built in Java for Android. Rather than wrap an existing emulator, it implements its own 6510 CPU, memory bus, VIC-II graphics, CIA I/O, SID sound and disk-drive models.

The goal is to make the classic 8-bit computing experience accessible on a modern phone while steadily improving hardware and software compatibility. You can boot into BASIC immediately, create your own programs, load compatible software from local files, play with bank-switched cartridges and resume a saved emulation session.

The app uses English by default, works offline, has no ads, requires no account and includes independently developed example programs. Its default system firmware is the MEGA65 Open ROMs Generic set, so a proprietary Commodore ROM is not required to get started.

> **Project status:** Puls64 0.8.2 is available through a limited Google Play closed Alpha test (version code 11). It is not a public production release. Compatibility is still incomplete, and no signed APK or AAB is distributed here.

## Join the closed Android beta

We welcome genuine volunteers in the EU with an Android 8.0+ device. Participation is free and voluntary.

1. Request membership of [Puls64 Beta Testers](https://groups.google.com/g/puls64-beta-testers).
2. Once approved, use the same Google account to [opt into the Google Play test](https://play.google.com/apps/testing/pl.puls64) and install Puls64.
3. Stay opted in for at least 14 continuous days and actively try the emulator: BASIC, controls and joystick, audio, save and restore, and import of files you have rights to use.
4. Report issues or suggestions through Google Play's private testing feedback or to **info@boldmerge.io**. Include your Android version, device model and reproduction steps; do not share private files, third-party ROMs or personal information publicly.

See the [privacy policy](https://marcin.petrow.pl/Puls64/privacy/) and [test instructions](PLAY_TESTING.md). Google Groups and Google Play process account/membership data separately from the offline app. You can leave the test and group whenever you choose.

## Features

| Feature | What you can do |
| --- | --- |
| **6510 CPU and PAL machine** | Run BASIC and compatible machine-code programs on an emulated 64 KiB computer, including RAM/ROM banking and interrupts. |
| **VIC-II graphics** | Display a 368 × 248 PAL frame, including characters, bitmap graphics, sprites, collision registers and raster effects within the current implementation's limits. |
| **SID audio** | Hear synthesized sound from three emulated SID voices with 48 kHz mono PCM output. |
| **CIA and input** | Use the on-screen C64-style keyboard or joystick, select joystick port 1 or 2, and combine directional input with FIRE. |
| **BASIC development** | Edit, syntax-highlight, validate, tokenize, run and save BASIC programs as BAS or PRG. A local draft survives closing the editor. |
| **Cartridge support** | Load selected standard and bank-switched CRT cartridge types, reset or eject them, and experiment with original cartridge demos. |
| **Programs and games** | Browse a searchable collection of included original examples, or open compatible PRG, BAS, P00, CRT, D64, T64 and ZIP files from your phone. |
| **Virtual disk drive** | Read and write supported D64 images, browse directories, create a blank disk and export a modified working copy. |
| **Multi-disk games** | Mount disk sets from ZIP archives and swap disks without restarting the computer. |
| **Three drive modes** | Start with fast KERNAL file operations, use IEC serial-bus emulation, or enable the experimental 1541 hardware model with a lawfully obtained ROM. |
| **Full machine snapshots** | Save three local slots with thumbnails, restore the CPU, RAM, chips, media and active session, or undo the last successful load. |
| **Mobile-first UI** | Switch between portrait and landscape layouts, use touch controls and the built-in editor, and pause or resume emulation. |

## Screenshots

These are fresh captures of the actual Puls64 0.8.2 Android interface, rendered by the automated UI tests on Android API 35. English is the default application language, including on devices configured for Polish. Original C64 program titles, source files and emulated software may retain their original language; Android's system file picker follows the device language. Click any image to view it at full resolution.

### Your C64, ready to use

<p align="center">
  <a href="screenshots/basic.png"><img src="screenshots/basic.png" alt="Puls64 BASIC prompt with virtual keyboard" width="30%"></a>
  <a href="screenshots/joystick.png"><img src="screenshots/joystick.png" alt="Puls64 joystick layout with directional pad and FIRE" width="30%"></a>
  <a href="screenshots/games.png"><img src="screenshots/games.png" alt="Searchable library of original games and programs" width="30%"></a>
</p>

<p align="center"><em>BASIC and keyboard · touch joystick · game and program library</em></p>

### Write and run your own BASIC

The built-in editor makes line-numbered programs easier to work with on a phone. It supports syntax highlighting, BASIC text/PRG import and export, tokenized size feedback, examples, and loading straight into the emulated computer's RAM.

<p align="center">
  <a href="screenshots/basic-editor.png"><img src="screenshots/basic-editor.png" alt="Syntax-highlighted BASIC editor showing the Fala example" width="30%"></a>
  <a href="screenshots/basic-editor-compact.png"><img src="screenshots/basic-editor-compact.png" alt="BASIC editor on a compact portrait screen" width="30%"></a>
  <a href="screenshots/basic-graphics.png"><img src="screenshots/basic-graphics.png" alt="Fala program running in the emulated C64 display" width="30%"></a>
</p>

<p align="center"><em>Program editor · compact portrait layout · Fala output</em></p>

### Explore original games and hardware demos

Puls64 includes example software created for the project, not redistributions of commercial games. Several examples exercise the emulated hardware directly rather than using a separate Android game engine.

<p align="center">
  <a href="screenshots/games-landscape.png"><img src="screenshots/games-landscape.png" alt="Game and program library in landscape mode" width="30%"></a>
  <a href="screenshots/disk-directory.png"><img src="screenshots/disk-directory.png" alt="C64 disk directory displayed in BASIC" width="30%"></a>
  <a href="screenshots/pal-raster.png"><img src="screenshots/pal-raster.png" alt="PAL 64 raster interrupt and input test" width="30%"></a>
</p>

<p align="center"><em>Landscape game library · BASIC disk directory · PAL 64 hardware test</em></p>

### Manage disks and saved sessions

<p align="center">
  <a href="screenshots/drive.png"><img src="screenshots/drive.png" alt="Virtual disk drive 8 with directory of bundled files" width="30%"></a>
  <a href="screenshots/disk-swapping.png"><img src="screenshots/disk-swapping.png" alt="Disk swapping in a multi-disk game" width="30%"></a>
  <a href="screenshots/save-states.png"><img src="screenshots/save-states.png" alt="Saved machine states with screenshots and restore options" width="30%"></a>
</p>

<p align="center"><em>Drive 8 directory · disk set management · full machine snapshots</em></p>

### Play in landscape orientation

<a href="screenshots/landscape-keyboard.png"><img src="screenshots/landscape-keyboard.png" alt="Landscape emulator with display and on-screen keyboard side by side" width="780"></a>

The layout adapts to screen rotation, giving you the choice of a full on-screen keyboard or joystick controls. See the [complete screenshot collection](screenshots/) for more captures.

## Quick start

1. Build the debug APK using the steps in [Build from source](#build-from-source), then install it on an Android 8.0 or newer device.
2. Launch Puls64 and wait for the **READY.** prompt. The bundled Open ROMs firmware is already available.
3. Type a BASIC command using the virtual keyboard, or open **Editor** and create a program.
4. To play an included example, open **Games**, choose *Snake 64* or *Impuls 64*, and tap **Run**. Use the joystick and FIRE.
5. To continue later, open **States** and save the current session to a free slot.

Try this original, simple BASIC program at the prompt or in the editor:

```basic
10 PRINT "HELLO FROM PULS64"
20 FOR I=1 TO 10
30 PRINT I;I*I
40 NEXT I
RUN
```

When using the editor, enter only the numbered lines, then choose **Run**.

### Open your own software

In the games library or load menu, choose the phone's file picker. Puls64 opens user-selected files through Android's Storage Access Framework; it does not scan all your device storage.

| Format | Purpose and support |
| --- | --- |
| `.bas` | Plain-text BASIC source; import, edit or run. |
| `.prg` | BASIC or machine-code program files with a load address. |
| `.p00` | Supported program container; import the program. |
| `.crt` | Supported ROM cartridge images, including selected bank-switched types. |
| `.d64` | Disk images; mount, browse and access supported files. |
| `.t64` | Read supported program entries from tape archive containers; not physical tape-signal emulation. |
| `.zip` | Browse supported programs and disk images inside an unencrypted archive; group disks for multi-disk games. |

Import only software and firmware that you are entitled to use. The project does not include commercial games or original Commodore ROM binaries.

### Disk drive modes

| Mode | When to use it | Disk writes |
| --- | --- | --- |
| **Fast** | Default; convenient for ordinary BASIC and programs using supported KERNAL file operations. | Supported D64 images |
| **IEC** | Test serial-bus transfers and supported DOS commands. | Supported D64 images |
| **1541 hardware** | Experimental second CPU, VIA chips, GCR reading and disk head/motor model. Requires your own lawfully obtained 16 KiB drive ROM. | Read-only |

Multi-disk ZIP sessions can hold up to 16 disks per group. Standard 35-track D64 writing is available in the Fast and IEC modes. Export important disk changes before replacing them. The 1541 mode remains experimental and does not guarantee fastloader compatibility.

### Full machine snapshots

Snapshots use Puls64's native **P64S v4** format and include emulated memory, CPU and chip state, BASIC state, cartridges, ROMs, disk images and ongoing transfers where supported. Older P64S v1–v3 states can be read with some approximations.

The app offers three private local slots and one undo slot; it does not currently export snapshots or import save-state formats from other emulators. App removal or clearing app data may delete the slots. Export important PRG and D64 files separately when possible.

## Included original software

| Example | What it demonstrates |
| --- | --- |
| **Snake 64** | A BASIC game with scoring, levels and pause/restart. |
| **Impuls 64** | A bank-switched Super Games cartridge: sprites, collisions, joystick and SID. |
| **Sygnał 64** | A two-disk game that loads additional data through the emulated computer. |
| **Pryzmat 64** | Cartridge bank switching and palette changes. |
| **Orbita** | Joystick control and sound in a machine-code program. |
| **Fala** | A graphical BASIC example that draws a wave. |
| **Liczba** | A BASIC number-guessing game. |
| **Refleks** | Keyboard input and saving a score to a disk file. |
| **PAL 64** | Raster interrupts, colour changes and input testing. |

The distributable examples are in [samples/](samples/); generators and test tooling are in [tools/](tools/).

## Build from source

The project uses the standard Android Gradle build system. It can be built independently of ChatGPT and does not require the service at runtime.

### Prerequisites

| Tool | Version |
| --- | --- |
| Java Development Kit | Full JDK 17 or 21 |
| Android SDK Platform | 36 |
| Android Build Tools | 36.0.0 |
| Gradle | 8.13, downloaded and verified by the included wrapper |
| Android Gradle Plugin | 8.11.1 |
| Minimum device version | Android 8.0 (API 26) |

Install the Android SDK and command-line tools from the [official Android developer website](https://developer.android.com/studio). Set `JAVA_HOME` and `ANDROID_HOME` to your local installations, or use Android Studio with the appropriate Gradle JDK and SDK.

### Clone and build

```sh
git clone https://github.com/MarcinPetrow/Puls64.git
cd Puls64

sdkmanager "platforms;android-36" "build-tools;36.0.0"
sdkmanager --licenses

./gradlew --version
./gradlew clean :app:assembleDebug :app:bundleRelease :app:lintRelease
./gradlew :app:testDebugUnitTest
```

The first build requires internet access to download Gradle and dependencies from the configured official repositories. A global Gradle installation is not needed. On Windows, use `gradlew.bat` instead of `./gradlew`.

| Output | Location |
| --- | --- |
| Debug APK | `app/build/outputs/apk/debug/app-debug.apk` |
| Unsigned release bundle | `app/build/outputs/bundle/release/app-release.aab` |
| JUnit test report | `app/build/reports/tests/testDebugUnitTest/index.html` |
| Android lint report | `app/build/reports/lint-results-release.html` |

With Android Platform Tools installed and a device configured for debugging:

```sh
adb install app/build/outputs/apk/debug/app-debug.apk
```

A debug APK uses a locally generated debug certificate. A production Google Play release must use a publisher-controlled upload key and Play App Signing. Neither private keys nor production credentials are included in this repository. Export important user files before changing the app's signing certificate or uninstalling it.

## Architecture

Puls64 separates the emulated computer from the Android-specific user interface. The core can be compiled and tested on the JVM without the Android runtime.

```mermaid
flowchart TD
    UI[Android UI: keyboard, joystick, editor, file picker] --> E[Emulation engine and command queue]
    E --> M[Machine: memory bus and timing]
    M --> CPU[6510 CPU]
    M --> VIC[VIC-II graphics]
    M --> CIA[CIA I/O and timers]
    M --> SID[SID sound synthesis]
    M --> D[Drive: Fast, IEC, 1541]
    M <--> S[Snapshot and state serialization]
    VIC --> E
    SID --> E
    E --> UI
```

| Directory | Purpose |
| --- | --- |
| `app/src/main/java/pl/puls64/` | Emulator core, Android UI and lifecycle management |
| `app/src/main/assets/` | Open ROMs binaries, licenses, original examples and other assets |
| `app/src/test/` | Android unit tests with Robolectric |
| `tests/` | Standalone Java tests, CPU vectors and test fixtures |
| `firmware/` | Corresponding source for bundled Open ROMs |
| `tools/` | Test scripts, firmware verification and example generators |
| `verification/` | Test evidence, checksum inventories and release audit reports |
| `screenshots/` | Emulator screenshots |

See [ARCHITECTURE.md](ARCHITECTURE.md) for the detailed component breakdown.

## Compatibility

This is an independently developed emulator, not a claim of full C64 hardware accuracy. In particular:

- The timing model targets PAL; full NTSC emulation is not available.
- Some undocumented CPU behaviour, cycle-sensitive VIC-II and CIA effects, and SID filtering remain approximate.
- BASIC V2 compatibility is partial, especially for software relying on exact ROM behaviour or internal BASIC memory structures.
- Selected CRT types are supported, including standard, Ultimax, Ocean, Fun Play, Super Games, C64GS, Warp Speed, Dinamic, Zaxxon, Magic Desk, EasyFlash, RGCD/Hucky and GMod2. Flash programming and some cartridge-specific hardware features are not implemented.
- The 1541 model requires a separate compatible, user-provided ROM and is read-only. G64, raw GCR writing, many copy-protection schemes and some custom fastloaders are not supported.
- T64 file loading does not emulate Datasette signals or TAP images.

There is no established overall compatibility percentage. Check [KNOWN_ISSUES.md](KNOWN_ISSUES.md) and [USER_GUIDE.md](USER_GUIDE.md) for current limitations and supported cartridge types.

## Testing and verification

The emulator has a standalone Java test suite, CPU instruction vectors, firmware reproduction checks and Android UI tests. CI runs the same core checks plus Android build, lint and unit tests.

| Check | Latest recorded result |
| --- | --- |
| Emulator core | **420 / 420 passed** |
| NMOS 6502 CPU instruction vectors | **25,600 / 25,600 passed**, including registers, RAM and bus cycles |
| Bundled Open ROMs | **3 / 3** exactly reproduced from corresponding sources |
| Android JUnit / Robolectric | **44 / 44 unique tests passed** on API 28 and 35, including English menu on a Polish device |
| Local Android compilation | **Pass**, Java 17 and Android SDK 36; resources compiled and linked |
| Gradle APK and unsigned AAB | Passed for the 0.8.2 code-11 source revision |
| Lint | Passed on the 0.8.2 code-10 source revision; historical 0.8.1 result: 0 errors, 15 warnings |

The latest source revision and build infrastructure are checked by [GitHub Actions](https://github.com/MarcinPetrow/Puls64/actions). The [0.8.2 code-10 CI run](https://github.com/MarcinPetrow/Puls64/actions/runs/52160099026) succeeded, including the Android Gradle and packaged-asset checks. The metadata-only [code-11 CI run](https://github.com/MarcinPetrow/Puls64/actions/runs/52164179572) also passed. The first closed Alpha release contains code 11. The status badge at the top reflects CI; historical results are not a claim that the latest build has passed. Physical device tests and production signing are still required before a store release.

Run the standalone checks on Linux or macOS (or WSL on Windows):

```sh
./tools/test.sh
SNAKE=1 ./tools/test.sh
./tools/examples.sh
python3 tools/verify_firmware.py
python3 tools/check_export.py
```

Firmware verification additionally requires GNU make, a C/C++ compiler and libpng development headers. It reproduces the three bundled Open ROMs. The optional hardware-drive test requires a lawfully held drive ROM supplied locally via `ROM1541`; do not commit it. The optional external CPU functional test binary is also excluded.

For the latest localization results, see [0.8.2 verification](verification/localization-0.8.2/RESULTS.md). Historical evidence: [TEST_RESULTS.md](TEST_RESULTS.md), [verification/revalidation-0.8.1/](verification/revalidation-0.8.1/) and [verification/public-contact-2026-12-27/](verification/public-contact-2026-12-27/).

## Privacy and licensing

Puls64 is designed for local, offline use. The Android manifest does not declare Internet permission. There are no accounts, ads, analytics or tracking SDKs. User-selected file providers may have their own storage and privacy behaviour. For project support and its public repository, see the [Privacy Policy](https://marcin.petrow.pl/Puls64/privacy/) ([repository copy](PRIVACY.md)). Corresponding source is also available on the [public source page](https://marcin.petrow.pl/Puls64/sources/).

The original Puls64 source code is licensed under **[GPL-3.0-or-later](LICENSE)**. Copyright © 2026 Marcin Petrów (BoldMerge). Third-party licenses remain separate:

| Component | License |
| --- | --- |
| Puls64 original code and assets | GPL-3.0-or-later; see [license scope](LICENSE_SCOPE.md) |
| MEGA65 Open ROMs Generic | LGPL-3.0-or-later; additional MIT notices for specifically identified upstream source files |
| DM Mono and Space Grotesk fonts | SIL Open Font License 1.1 |
| SingleStepTests CPU vectors | MIT |
| Gradle Wrapper | Apache-2.0 |

See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md), [ROM_LICENSE_AUDIT.md](ROM_LICENSE_AUDIT.md) and [LEGAL_PRIVACY_AUDIT.md](LEGAL_PRIVACY_AUDIT.md) for the exact license scope, firmware provenance, corresponding source and publication constraints.

No proprietary Commodore ROM binaries, 1541 firmware, commercial games or private signing keys are included. Users may supply their own compatible firmware and software if entitled to use it. Puls64 is an independent project and is not affiliated with or endorsed by Commodore or MEGA65; company and product names are used to describe compatibility or provenance.

## Documentation and contributing

Project documentation is in English. A Polish translation of the privacy policy is retained for Polish-speaking users.

| Document | What it covers |
| --- | --- |
| [User guide](USER_GUIDE.md) | Controls, media formats, BASIC editor and drive operation |
| [Architecture](ARCHITECTURE.md) | Internal emulator design and modules |
| [Known issues](KNOWN_ISSUES.md) | Compatibility gaps and open test areas |
| [Changelog](CHANGELOG.md) | Development history |
| [Test results](TEST_RESULTS.md) | Test procedures, results and evidence |
| [Open-source release](OPEN_SOURCE_RELEASE.md) | Source release requirements |
| [Release readiness](RELEASE_READINESS.md) | Remaining Google Play publication gates |
| [Contributing](CONTRIBUTING.md) | How to contribute improvements and tests |
| [Security](SECURITY.md) | Private vulnerability reporting |

Compatibility reports, focused test programs and contributions are welcome. When reporting an issue, describe the emulator version, Android version, device, file format and selected firmware/drive mode. Include reproducible steps and screenshots only if they contain no personal or proprietary material. Do not attach commercial ROMs, games, private snapshots or credentials.

**Contact:** [info@boldmerge.io](mailto:info@boldmerge.io) · [boldmerge.io](https://boldmerge.io)

<div align="center">

**Puls64 — a BoldMerge open-source project**

</div>
