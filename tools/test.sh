#!/bin/sh
# SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
# SPDX-License-Identifier: GPL-3.0-or-later
set -eu
cd "$(dirname "$0")/.."
dest=$(mktemp -d)
trap 'rm -rf "$dest"' EXIT
src=app/src/main/java/pl/puls64
javac -encoding UTF-8 --release 8 -d "$dest" "$src"/Cpu.java "$src"/Cartridge.java "$src"/StateIO.java "$src"/Snapshot.java "$src"/Machine.java "$src"/Cia.java "$src"/Vic.java "$src"/Sid.java "$src"/Basic.java "$src"/BasicText.java "$src"/BasicIo.java "$src"/Keys.java "$src"/Roms.java "$src"/Media.java "$src"/GameFiles.java "$src"/Drive.java "$src"/Iec.java "$src"/Dos1541.java "$src"/Disk.java "$src"/Unit1541.java "$src"/Via.java "$src"/Gcr.java tests/*.java
java -cp "$dest" pl.puls64.MachineTest
java -cp "$dest" pl.puls64.DriveTest
java -cp "$dest" pl.puls64.IecTest
java -cp "$dest" pl.puls64.BasicTest
java -cp "$dest" pl.puls64.CartridgeTest
java -Xmx384m -cp "$dest" pl.puls64.StateTest
java -cp "$dest" pl.puls64.TimingTest
java -cp "$dest" pl.puls64.GamesTest
java -cp "$dest" pl.puls64.ArchiveTest
java -Xmx384m -cp "$dest" pl.puls64.DriveHardwareTest ${ROM1541:+"$ROM1541"}
java -cp "$dest" pl.puls64.CpuVectors < tests/fixtures/6502-100.bin.gz
if [ "$#" -gt 0 ]; then
    java -cp "$dest" pl.puls64.CpuTest "$1"
fi
if [ "${SNAKE:-0}" = "1" ]; then
    java -Xmx384m -cp "$dest" pl.puls64.SnakeRun
fi
