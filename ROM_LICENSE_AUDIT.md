# ROM audit — Puls64 0.8.0

Updated December 26, 2026. Since 0.8.1, original Puls64 code is under GPL-3.0-or-later; firmware retains its own licenses. This is a technical assessment of origin and source completeness. The publisher should approve the interpretation of license conditions and rights to all components before commercial distribution.

## ROMs executed by the application

| File in app/src/main/assets/rom | Size | Origin | License | Decision |
| --- | ---: | --- | --- | --- |
| basic_generic.rom | 8192 B | MEGA65 Open ROMs Generic | LGPL-3.0-or-later | Retained with corresponding source |
| kernal_generic.rom | 8192 B | MEGA65 Open ROMs Generic | LGPL-3.0-or-later | Retained with corresponding source |
| chargen_openroms.rom | 4096 B | MEGA65 Open ROMs, assets/8x8font.png | LGPL-3.0-or-later | Retained with corresponding source |
| unit1541.rom | 16384 B | Imported by user, no established license | Owner-dependent | Excluded from export |
| basic.rom / kernal.rom / chargen.rom in custom ZIP | 8192 / 8192 / 4096 B | User | Unconfirmed | Excluded from export |
| Commodore ROM, hybrid with original ROM, additional ROMs and games | — | Various authors | Unconfirmed or unnecessary | Excluded from package |

SHA-256 of the three actual files is verified by verification/firmware.txt and verification/assets.sha256. These are unmodified images from upstream revision [ad178dbe4d48cd6a317737a8e0e7e662f7e33d32](https://github.com/MEGA65/open-roms/tree/ad178dbe4d48cd6a317737a8e0e7e662f7e33d32/bin). Firmware build identifier DEV.210823.FC.1. Source from revision **5192c683a098204e835b8c5529ecd24c808eba92**, dated August 23, 2021, reproduces the supplied files exactly. This matters because the current upstream code need not correspond to older published binaries.

Authors are Paul Gardner-Stephen (2019), Roman Standzikowski (FeralChild64, 2019–2021) and contributors. COPYING, COPYING.LESSER, LICENSE, CREDITS.md and CONTRIBUTORS.md are retained in the application and firmware source. The newer LICENSE file also identifies Microsoft's MIT license for marked BASIC files. This does not change the license of the whole Generic set to MIT.

## Reproduction

`firmware/open-roms-5192c683-source.zip` contains source, documentation, Makefile, tools, font image and ACME assembler code (submodule [dbddab48a1eaaeee41333178a8964aec23e84961](https://github.com/MEGA65/acme/tree/dbddab48a1eaaeee41333178a8964aec23e84961), GPL-2.0-or-later). Third-party ROMs, bin/ except README, TAP/test disk sets, ROM string analysis, .interop files and other unnecessary binaries were excluded. Directories needed by Makefile were retained. In a temporary copy only, the script sets the commit identifier, builds the three Generic targets, writes the same release marker as upstream tools/release.cc into the two 16-byte BASIC/KERNAL fields and compares each byte with the actual files. No assembler or firmware code changes. All three passed.

```sh
# Debian/Ubuntu: build-essential libpng-dev python3
python3 tools/verify_firmware.py
```

Source: [Open ROMs at revision 5192c683](https://github.com/MEGA65/open-roms/tree/5192c683a098204e835b8c5529ecd24c808eba92); special warnings in [bin/README.md](https://github.com/MEGA65/open-roms/blob/master/bin/README.md). Do not distribute the hybrid variant containing original proprietary code.

## Firmware traces in data files

Four P64S files belong to historical compatibility tests: tests/fixtures/state-v5.p64, orbita-v6.p64, start-v7.p64 and app/src/test/resources/snake-v5.p64. After decompression, each contains exactly one complete copy of the three verified Open ROMs. These are controlled fixtures containing original programs. The stacja8-v2.bin and stacja8-v3.bin images originate from internal drive migration tests. tests/DriveHardwareTest uses an original synthetic ROM to test the second CPU. The separate test using a real 1541 ROM is optional and distribution of that file is not required.

## Exclusions from the export

- The previous full upstream snapshot firmware/open-roms-ad178dbe.zip contained additional images and test data with incomplete rights verification. It was replaced by corresponding source only, without third-party binaries.
- Original Commodore firmware, real 1541 files, custom phone ROM sets, commercial game images, the three external games previously tested, Klaus Dormann's test binary, APK/AAB files and keys were not included.
- Imported P64S saves may contain protected user data. Do not use such saves as public examples.

## Obligations before Google Play

1. Retain authorship information and full licenses in the application and public source. The About and licenses menu also records the origin of the set. Maintain a free, durable public way to obtain the exact corresponding source of each distributed ROM version, tools, required instructions and modifications; verify GPLv3/LGPLv3 details for object-code distribution.
2. Determine how LGPL applies to the emulator/firmware relationship. ROM code is a separate asset executed by the emulated CPU. Users can replace the whole set through the menu, including in a signed distribution. Verify obligations concerning modification, debugging and installation of modified components and compatibility of Play terms with the license.
3. Do not restrict license rights in BoldMerge terms. Do not suggest that the app is an official Commodore or MEGA65 product. The publisher confirms rights to the name and graphics. Verify rights to original example programs as well.
4. In import instructions, require users to have the right to use the images. Do not distribute 1541 firmware until its license is established.

Texts: [LGPL-3.0-or-later](https://spdx.org/licenses/LGPL-3.0-or-later.html), [GPLv3](https://www.gnu.org/licenses/gpl-3.0.html), [Open ROMs](https://github.com/MEGA65/open-roms). A positive technical verification does not replace advice on the specific Google Play distribution method.
