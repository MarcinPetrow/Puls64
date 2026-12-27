// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Locale;

public final class BuildDisk {
    public static void main(String[] args)throws Exception{
        Disk disk=Disk.blank("PULS 64");
        for(String name:new String[]{"snake64","fala"}){
            byte[] bas=Files.readAllBytes(Paths.get("samples",name+".bas"));
            byte[] program=BasicText.compile(BasicText.source(bas),name.equals("snake64"));
            Files.write(Paths.get("samples",name+".prg"),program);
            Files.write(Paths.get("app/src/main/assets",name+".prg"),program);
            Files.write(Paths.get("app/src/main/assets",name+".bas"),bas);
        }
        for(String file:new String[]{"start","orbita","liczba","kolory","refleks","snake64","fala"})
            disk=disk.save(file.toUpperCase(Locale.ROOT),Files.readAllBytes(Paths.get("samples",file+".prg")));
        byte[] image=disk.image();
        Files.write(Paths.get("samples/puls64.d64"),image);
        Files.write(Paths.get("app/src/main/assets/puls64.d64"),image);
        if(args.length!=0)for(int side=1;side<=2;side++){
            Disk stage=Disk.blank("SYGNAL 64 - "+side)
                .save(side==1?"SYGNAL 64":"BAZA 02",Files.readAllBytes(Paths.get(args[0],"sygnal"+side+".prg")));
            byte[] binary=stage.image();
            binary[357*256+163]=(byte)(48+side);
            Files.write(Paths.get(args[0],"sygnal"+side+".d64"),binary);
        }
        System.out.println(disk.title+"   "+image.length+" bytes    "+disk.freeBlocks+" free blocks");
    }
}
