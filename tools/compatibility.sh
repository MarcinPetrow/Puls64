#!/bin/sh
# SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
# SPDX-License-Identifier: GPL-3.0-or-later
set -eu
if [ "$#" -lt 2 ] || [ "$#" -gt 3 ]; then
    echo "Usage: $0 directory new-report.tsv [frames]" >&2
    exit 2
fi
input=$1
report=$2
case "$input" in /*) ;; *) input="$PWD/$input" ;; esac
case "$report" in /*) ;; *) report="$PWD/$report" ;; esac
cd "$(dirname "$0")/.."
dest=$(mktemp -d)
trap 'rm -rf "$dest"' EXIT
src=app/src/main/java/pl/puls64
javac -encoding UTF-8 --release 8 -d "$dest" "$src"/Cpu.java "$src"/Cartridge.java "$src"/StateIO.java "$src"/Snapshot.java "$src"/Machine.java "$src"/Cia.java "$src"/Vic.java "$src"/Sid.java "$src"/Basic.java "$src"/BasicText.java "$src"/BasicIo.java "$src"/Keys.java "$src"/Roms.java "$src"/Media.java "$src"/GameFiles.java "$src"/Drive.java "$src"/Iec.java "$src"/Dos1541.java "$src"/Disk.java "$src"/Unit1541.java "$src"/Via.java "$src"/Gcr.java tests/*.java tools/Compatibility.java
java -Xmx384m -cp "$dest" pl.puls64.Compatibility "$input" "$report" "${3:-240}"
