# Audyt ROM-ów — Puls64 0.8.0
Data aktualizacji 26.12.2026. Od 0.8.1 kod własny Puls64 przechodzi na GPL-3.0-or-later; firmware pozostaje na swoich licencjach. Ocena techniczna pochodzenia i kompletności źródeł. Wydawca powinien zatwierdzić interpretację warunków licencji i prawa do wszystkich elementów przed dystrybucją komercyjną.

## ROM-y wykonywane w aplikacji

| Plik w app/src/main/assets/rom | Rozmiar | Pochodzenie | Licencja | Decyzja |
| --- | ---: | --- | --- | --- |
| basic_generic.rom | 8192 B | MEGA65 Open ROMs Generic | LGPL-3.0-or-later | pozostaje, z odpowiadającym źródłem |
| kernal_generic.rom | 8192 B | MEGA65 Open ROMs Generic | LGPL-3.0-or-later | pozostaje, z odpowiadającym źródłem |
| chargen_openroms.rom | 4096 B | MEGA65 Open ROMs, assets/8x8font.png | LGPL-3.0-or-later | pozostaje, z odpowiadającym źródłem |
| unit1541.rom | 16384 B | wczytany przez użytkownika, brak określonej licencji | zależna od właściciela | brak w eksporcie |
| basic.rom / kernal.rom / chargen.rom w własnym ZIP | 8192 / 8192 / 4096 B | użytkownik | niepotwierdzona | brak w eksporcie |
| Commodore ROM, hybryda z oryginalnym ROM, dodatkowe ROM-y i gry | — | różni autorzy | niepotwierdzona lub zbędna | poza pakietem |

SHA-256 trzech rzeczywistych plików weryfikuje verification/firmware.txt i verification/assets.sha256. Są to niezmienione obrazy ze zbioru upstream w rewizji [ad178dbe4d48cd6a317737a8e0e7e662f7e33d32](https://github.com/MEGA65/open-roms/tree/ad178dbe4d48cd6a317737a8e0e7e662f7e33d32/bin). Oznaczenie kompilacji firmware DEV.210823.FC.1. Źródła z rewizji **5192c683a098204e835b8c5529ecd24c808eba92** z 23.08.2021 odtwarzają dokładnie dostarczone pliki. To ważne, ponieważ aktualny kod upstream nie musi odpowiadać starszym opublikowanym binariom.

Autorzy Paul Gardner-Stephen (2019), Roman Standzikowski (FeralChild64, 2019–2021) i współtwórcy. Teksty COPYING, COPYING.LESSER, LICENSE, CREDITS.md, CONTRIBUTORS.md zachowano w aplikacji oraz w źródłach firmware. Nowszy plik LICENSE wskazuje dodatkowo MIT Microsoft dla oznaczonych plików BASIC. Nie oznacza to zmiany całej licencji zestawu Generic na MIT.

## Odtworzenie

`firmware/open-roms-5192c683-source.zip` zawiera źródła, dokumentację, Makefile, narzędzia, obraz fontu oraz kod assemblera ACME (submodule [dbddab48a1eaaeee41333178a8964aec23e84961](https://github.com/MEGA65/acme/tree/dbddab48a1eaaeee41333178a8964aec23e84961), GPL-2.0-or-later). Nie dołączono obcych ROM-ów, bin/ poza README, zestawów TAP/testdisk, analiz ciągów z ROM-ów, plików .interop i innych zbędnych binariów. Zachowano katalogi wymagane przez Makefile. Skrypt wyłącznie w tymczasowej kopii ustawia identyfikator commit i buduje trzy cele Generic; następnie wpisuje taki sam znacznik wydania jak upstream tools/release.cc w dwóch 16-bajtowych polach BASIC/KERNAL, po czym porównuje każdy bajt z rzeczywistym plikiem. Brak zmian kodu assemblera lub firmware. Rezultat PASS dla wszystkich trzech.

```sh
# Debian/Ubuntu: build-essential libpng-dev python3
python3 tools/verify_firmware.py
```

Źródło [Open ROMs w rewizji 5192c683](https://github.com/MEGA65/open-roms/tree/5192c683a098204e835b8c5529ecd24c808eba92); szczególne ostrzeżenia w [bin/README.md](https://github.com/MEGA65/open-roms/blob/master/bin/README.md). Nie rozpowszechniać wariantu hybrid z oryginalnym kodem.

## Ślady firmware w plikach danych

Cztery pliki P64S należą do testów historycznej kompatybilności: tests/fixtures/state-v5.p64, orbita-v6.p64, start-v7.p64 oraz app/src/test/resources/snake-v5.p64. Po dekompresji każdy zawiera po jednym pełnym egzemplarzu trzech zweryfikowanych Open ROMs. Są to kontrolowane fixture zawierające własne programy. Obrazy stacja8-v2.bin i stacja8-v3.bin pochodzą z wewnętrznych prób migracji stacji. tests/DriveHardwareTest wykorzystuje własny syntetyczny ROM do testów drugiego CPU. Oddzielny test z ROM-em realnej 1541 jest opcjonalny i dystrybucja tego pliku nie jest potrzebna.

## Co wycofano z eksportu

- Poprzedni pełny snapshot upstream firmware/open-roms-ad178dbe.zip zawierał dodatkowe obrazy i dane testowe o niezakończonej weryfikacji praw. Zastąpiono go wyłącznie odpowiadającymi źródłami bez obcych binariów.
- Nie dołączono oryginalnego firmware Commodore ani plików realnej 1541, własnych zestawów z telefonów, obrazów komercyjnych gier, zewnętrznych trzech gier użytych dawniej w testach, testowego binarium Klausa Dormanna, APK/AAB ani kluczy.
- Importowane zapisy P64S mogą zawierać chronione dane użytkownika. Nie używać takich zapisów jako publicznych przykładów.

## Obowiązki przed Google Play

1. Zachować informacje o autorach i pełne licencje w aplikacji i publicznych źródłach. Obecne menu O aplikacji i licencje podaje również pochodzenie zestawu. Utrzymywać bezpłatny, trwały publiczny sposób uzyskania dokładnego odpowiadającego kodu źródłowego każdej dystrybuowanej wersji ROM-u, narzędzi, potrzebnych instrukcji i zmian; sprawdzić szczegóły GPLv3/LGPLv3 dotyczące dystrybucji kodu obiektowego.
2. Ustalić charakter relacji emulatora i firmware według LGPL. Kod ROM jest osobnym zasobem wykonywanym przez emulowany CPU. Użytkownik może podmienić cały zestaw w menu, także w podpisanej dystrybucji. Zweryfikować obowiązki związane z modyfikacją, debugowaniem i instalacją zmienionych komponentów oraz zgodność warunków Play z licencją.
3. Nie ograniczać praw wynikających z licencji w regulaminie BoldMerge. Nie sugerować, że aplikacja jest oficjalnym produktem Commodore lub MEGA65. Wydawca potwierdza prawo do nazwy i grafiki. Zweryfikować także prawa do przykładowych programów własnych.
4. W instrukcji importu wymagać korzystania z obrazów na podstawie uprawnienia do ich użycia. Nie dystrybuować firmware 1541 do czasu ustalenia jego licencji.

Teksty: [LGPL-3.0-or-later](https://spdx.org/licenses/LGPL-3.0-or-later.html), [GPLv3](https://www.gnu.org/licenses/gpl-3.0.html), [Open ROMs](https://github.com/MEGA65/open-roms). Wynik pozytywnej weryfikacji technicznej nie zastępuje opinii o konkretnym sposobie dystrybucji w Google Play.
