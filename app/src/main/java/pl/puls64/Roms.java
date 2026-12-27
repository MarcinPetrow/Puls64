// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

final class Roms {
    final byte[] basic,kernal,font;
    final boolean custom;
    Roms(byte[] basic,byte[] kernal,byte[] font,boolean custom){
        if(basic.length!=8192 || kernal.length!=8192 || font.length!=4096)
            throw new IllegalArgumentException("Rozmiary ROM-ów muszą wynosić 8192, 8192 i 4096 bajtów.");
        int reset=(kernal[8188]&255)+((kernal[8189]&255)<<8);
        if(reset<0xe000 || reset==65535) throw new IllegalArgumentException("Niepoprawny wektor RESET w KERNAL.");
        this.basic=basic; this.kernal=kernal; this.font=font; this.custom=custom;
    }
}
