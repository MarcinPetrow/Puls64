// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

final class Roms {
    final byte[] basic,kernal,font;
    final boolean custom;
    Roms(byte[] basic,byte[] kernal,byte[] font,boolean custom){
        if(basic.length!=8192 || kernal.length!=8192 || font.length!=4096)
            throw new IllegalArgumentException("ROM sizes must be 8192, 8192 and 4096 bytes.");
        int reset=(kernal[8188]&255)+((kernal[8189]&255)<<8);
        if(reset<0xe000 || reset==65535) throw new IllegalArgumentException("Invalid RESET vector in KERNAL.");
        this.basic=basic; this.kernal=kernal; this.font=font; this.custom=custom;
    }
}
