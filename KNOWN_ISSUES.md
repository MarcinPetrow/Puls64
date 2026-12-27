# Known limitations and outstanding test areas

| Area | Limitation | Impact |
| --- | --- | --- |
| CPU | Unstable opcodes, exact NMI timing and arbitration during stalls are approximate. | Single-instruction tests do not guarantee every game and demo. |
| CIA/VIC-II | Simplified CNT/SP, intra-cycle changes, unusual graphics modes and raster behavior. | Incorrect effects or synchronization may occur. |
| NTSC | The core runs in PAL mode. | No full NTSC model. |
| SID | Three voices, simplified filters/envelopes. | Sound differs from real SID variants; physical-device audio quality has not been confirmed. |
| BASIC | Partial V2 compatibility; Java-based extension data structures and double-precision calculations. | Games dependent on exact memory layout may fail. |
| CRT | Selected 12 identifiers are supported; see USER_GUIDE.md. | Other cartridges, special extensions and protection mechanisms may not work. |
| Disk | Standard 35-track D64 writing in fast modes, without raw sector writes. | Unusual images and formats may be read-only or rejected. |
| 1541 | Simplified GCR/VIA timing, no GCR writing, G64 or certain fastloaders; a user ROM is required. | Not all multi-disk games and protection mechanisms will work. |
| Tape | T64 data reading; no Datasette or TAP emulation. | Games dependent on tape signals are unavailable. |
| Data | Snapshots may contain the user's ROM, program and disk image. | Private states must not be published without inspecting their contents. |
| Android | Virtual tests do not cover actual performance, audio, every screen size or the lifecycle of real devices. | Test at least API 26, 35 and 36 on physical devices before release. |
| Updates | Old APKs used a test certificate. | A different signing certificate generally requires uninstalling, which deletes local data. |

No compatibility percentage for the C64 game catalog has been established. Previous results with three external programs cover short scenarios, not complete playthroughs. Current results and build warnings are in [TEST_RESULTS.md](TEST_RESULTS.md). Full C64 compatibility is not claimed.
