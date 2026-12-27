// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.util.Locale;

/** Bit number = PA line * 8 + PB line on the original keyboard connector. */
final class Keys {
    static final String[] NAMES = {
        "DEL","RETURN","RIGHT","F7","F1","F3","F5","DOWN",
        "3","W","A","4","Z","S","E","SHIFT",
        "5","R","D","6","C","F","T","X",
        "7","Y","G","8","B","H","U","V",
        "9","I","J","0","M","K","O","N",
        "+","P","L","-",".",":","@",",",
        "£","*",";","HOME","RSHIFT","=","↑","/",
        "1","←","CTRL","2","SPACE","CBM","Q","STOP"
    };
    static final long SHIFT=1L<<15;
    static long code(String name) {
        for(int i=0;i<64;i++) if (NAMES[i].equals(name)) return 1L<<i;
        switch (name) {
            case " ": return 1L<<60;
            case "\n": case "\r": return 2;
            case "LEFT": return SHIFT|4;
            case "UP": return SHIFT|128;
            case "CLR": return SHIFT|code("HOME");
            case "INS": return SHIFT|1;
            case "^": return code("↑");
            case "_": return code("←");
            case "F2": case "F4": case "F6": case "F8":
                return SHIFT|code("F"+(name.charAt(1)-'1'));
            default:
                int n="!\"#$%&'()[]<>?".indexOf(name);
                if(n>=0 && name.length()==1) return SHIFT|code("123456789:;,./".substring(n,n+1));
                return 0;
        }
    }
    static long ascii(char ch) { return code(String.valueOf(ch).toUpperCase(Locale.ROOT)); }
    static long textLengthCheck(String text) {
        for(int i=0;i<text.length();i++) if(ascii(text.charAt(i))==0) return i;
        return -1;
    }
    private Keys() {}
}
