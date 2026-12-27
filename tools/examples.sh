#!/bin/sh
# SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
# SPDX-License-Identifier: GPL-3.0-or-later
set -eu
cd "$(dirname "$0")/.."
dest=$(mktemp -d)
trap 'rm -rf "$dest"' EXIT
python3 tools/demos.py
python3 tools/sygnal.py "$dest"
python3 tools/probe1541.py
python3 tools/pryzmat.py
python3 tools/pal.py
python3 tools/impuls.py
src=app/src/main/java/pl/puls64
javac -encoding UTF-8 --release 8 -d "$dest" "$src"/Cpu.java "$src"/Cartridge.java "$src"/StateIO.java "$src"/Snapshot.java "$src"/Machine.java "$src"/Cia.java "$src"/Vic.java "$src"/Sid.java "$src"/Basic.java "$src"/BasicText.java "$src"/BasicIo.java "$src"/Keys.java "$src"/Roms.java "$src"/Media.java "$src"/GameFiles.java "$src"/Drive.java "$src"/Iec.java "$src"/Dos1541.java "$src"/Disk.java "$src"/Unit1541.java "$src"/Via.java "$src"/Gcr.java tools/BuildDisk.java
java -cp "$dest" pl.puls64.BuildDisk "$dest"
python3 tools/pack_games.py "$dest"
