# Puls64 · Game compatibility roadmap

**Decision of December 21, 2026.** The Commodore 1541 disk drive and Datasette tape drive returned to the roadmap. The 1541 has priority. The starting point was version 0.7.0. The stages below describe the historical plan.

The player selects a title in **GAMES**. The emulator handles media in the background. It asks for action when a disk needs swapping, file selection is ambiguous or a required ROM is missing. Standalone PRG, BAS and CRT files retain their quick launch.

## 0.8.0 · 1541 drive

| Order | Work | How to verify |
| --- | --- | --- |
| 1. Complete D64 image | Preserve the source image when selecting a program from D64, including inside ZIP. Mount a working copy on device 8 for the session. | Launching from the library loads a second file without manual mounting. The previous disk containing user data remains intact. |
| 2. Drive electronics | Use a second instance of our 6502 core. Add drive memory, support for compatible 1541 ROM and two 6522 VIA chips. Allow importing a user ROM. | After reset, the ROM code initializes the drive. Tests cover ports, counters, interrupts and a short program running from drive RAM. |
| 3. Transmission and reading | Synchronize drive and C64 clocks and IEC signals. Model the motor, head movement, disk rotation and GCR data reading from tracks generated from D64. | Read a directory and file via drive code with KERNAL shortcuts disabled. Check file contents and behavior after a read error. |
| 4. Games and saved sessions | Verify custom fast-loading routines, swapping disks without reset and saving the state of both processors, VIA, bus and media position. | A game progresses to its next level. Resuming mid-transfer produces the same data as an uninterrupted read. Older P64S v1–v3 saves still work. |
| 5. Android performance | Run the hardware model when the relevant media is needed. Optionally accelerate the entire emulated system during loading while preserving clock ratios. | Compare normal and accelerated execution. Measure loading times, gameplay smoothness and audio interruptions on a phone. |

After the first stage, games using standard file loading can be tested. Every non-standard loader requires separate testing. G64 track images are planned for later work, for releases that cannot be faithfully represented by D64 sectors alone.

## Next stage · Datasette tape drive

- [ ] Retain quick opening of programs from T64. Add C64 tape pulse reading in TAP v0 and v1 formats.
- [ ] Connect the motor and PLAY detection to the 6510 port, and the read signal to CIA1 FLAG.
- [ ] Automatically start playback during loading. Provide stop and rewind when a game requires intervention.
- [ ] Save tape position and time until the next pulse. Verify standard reading, a turbo example, a second block and mid-transfer resume.

## First regression test

On the **0.7.0** core, `START` from `samples/puls64.d64` was run twice, initially with an empty drive. The test used `tools/compatibility.sh` and the scenario `tests/scenarios/puls64.d64.keys`, limited to 340 frames.

| Run | Result |
| --- | --- |
| With `1 MOUNT puls64.d64` | 4/4 conditions met. ORBITA started and responded to the joystick. |
| After removing only the `MOUNT` command | The expected text ORBITA was absent at frame 190. |

**Criterion for the first change** — the same scenario must pass without manual `MOUNT` when opening D64 directly or from ZIP. In the control test, the initial drive should contain a different version of ORBITA to detect unintended reading from the wrong image. Cancellation and returning to the previous session must also be tested.

Compatibility reports distinguish startup, input response, loading subsequent content and resuming a saved state. Results for a specific game release are linked to the image's SHA-256 hash.

## Technical references

[VICE drive emulation modes](https://vice-emu.sourceforge.io/vice_1.html) · [Commodore 1541](https://www.c64-wiki.com/wiki/Commodore_1541) · [TAP format](https://www.c64-wiki.com/wiki/TAP) · [CIA chip](https://www.c64-wiki.com/wiki/CIA)
