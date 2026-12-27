# Puls 64 dla Androida

Wersja 0.8.0 to niezależny emulator komputera Commodore 64 PAL. Procesor, magistrala, układy VIC-II, CIA i SID, model stacji 1541 oraz aplikacja powstały w Javie. Wbudowane oprogramowanie systemowe pochodzi z projektu MEGA65 Open ROMs. Możesz wymienić cały zestaw ROM-ów w aplikacji.

## Jak zacząć

1. Jeśli masz już Puls 64, zapisz bieżącą sesję w **STANY**. Program BASIC z RAM-u możesz też wyeksportować jako PRG.
2. Zainstaluj kompilację zbudowaną według README na Androidzie 8.0 lub nowszym. Przed zmianą podpisu wyeksportuj dane.
3. Uruchom aplikację. Działa offline. Zaczekaj na `READY.` i dotknij **GRY → Sygnał 64 → Uruchom**. Joystick ustawi się na port 2. Grę można ukończyć od razu z domyślnymi ustawieniami.

## Nowości w 0.8.0

Po wybraniu gry z D64 emulator wkłada do stacji 8 roboczą kopię całej dyskietki. Gra może doczytywać pliki. W ZIP-ie można umieścić kilka dyskietek i zmieniać je w trakcie gry. W **STANY** zapiszesz postęp wraz z całym zestawem. Dla gier wysyłających własny kod do stacji jest dostępny dodatkowy tryb **1541**.

### Pierwsza misja w Sygnał 64

1. Przesuń statek w lewo pod pierwszy czerwony cel. Naciśnij i puść **FIRE**. Powtórz to dla dwóch kolejnych celów.
2. Przy komunikacie `WLOZ DYSK 2` dotknij **DYSK 1/2** pod ekranem C64. W poziomie otwórz **☰ → Stacja 8**.
3. Dotknij **Włóż ›** obok drugiego dysku. Wróć do gry i naciśnij **FIRE**. Jeśli w stacji nadal jest pierwszy dysk, możesz powtórzyć próbę.
4. Po wczytaniu drugiego sektora traf trzy pozostałe cele. Po szóstym trafieniu pojawi się `MISJA WYKONANA`. Aby sprawdzić wznawianie, zapisz stan tuż po zmianie dyskietki i wczytaj go po ponownym otwarciu aplikacji.

![Sygnał 64 i przycisk zmiany dysku](podglad/sygnal.png)

![Wybór drugiej dyskietki](podglad/dyski.png)

Wbudowana gra i plik `sygnal64.zip` zawierają te same dwa obrazy D64. Do prób z zewnętrznym plikiem użyj **Wczytaj → Plik z telefonu**, wskaż ZIP i wybierz **SYGNAL 64**. Pozycja **BAZA 02** uruchamia bezpośrednio drugi sektor. Grę generuje `tools/sygnal.py`. Procesor C64 obsługuje jej grafikę, dźwięk, sterowanie i doczytywanie drugiej części przez KERNAL.

### Własne gry wielodyskowe

- Umieść obrazy D64 jednej gry w jednym ZIP-ie. Kolejność na liście wynika z kolejności wpisów w archiwum. Zestaw mieści do 16 obrazów. Przy większej liczbie importer dzieli je na kolejne grupy po 16.
- Wybierz program startowy z pierwszej dyskietki. Samo przeglądanie listy niczego nie zmienia. Dopiero po potwierdzeniu program zastąpi RAM, a emulator odłoży dotychczasową dyskietkę. Zestaw może zawierać także obrazy z samymi danymi.
- Podczas gry zamieniaj nośnik przyciskiem **DYSK**. Użyj wiersza dysku u góry panelu. Wybranie pliku z katalogu poniżej rozpocznie nową sesję.
- Zmiany w zestawie są tymczasowe. Przed wyjściem użyj **STANY**, aby zachować postęp i wszystkie dyskietki, albo **Eksportuj D64**, aby zachować wybraną dyskietkę w pliku. **Wróć do poprzedniej dyskietki** kończy pracę z zestawem i przywraca odłożoną dyskietkę.
- Aby otworzyć inną grę podczas sesji z dyskietkami, wybierz **Wczytaj → Gry i programy**. Przycisk **GRY** pod ekranem pokazuje w tym czasie numer dysku.

### Kiedy wybrać 1541

| Tryb stacji 8 | Zastosowanie | Zapis na dyskietkę |
| --- | --- | --- |
| **Szybki** | Ustawienie domyślne. Najpierw wypróbuj tu zwykłe pliki i gry doczytujące przez KERNAL. | Na zgodnych obrazach D64 |
| **IEC** | Procedury ROM-u komputera przesyłają dane po liniach szeregowych. Aplikacja obsługuje komendy dyskowe. | Na zgodnych obrazach D64 |
| **1541** | Gry, które przesyłają do stacji własny kod. Drugi procesor uruchamia ROM napędu i czyta ścieżki GCR. | Tylko odczyt |

Aby włączyć model sprzętowy, wybierz **☰ → Stacja 8 → 1541 → Wybierz ROM**. Wskaż własny zgodny obraz ROM-u stacji 1541 o rozmiarze **16 KiB** w jednym pliku binarnym. Zatwierdź opcją **Włącz**, a następnie uruchom grę od początku. ROM stacji pozostaje w prywatnym katalogu aplikacji. Instalator i źródła nie zawierają tego obrazu. Do gry w trybach Szybki i IEC wystarczy wbudowane oprogramowanie.

Zmieniaj tryb po zakończeniu transmisji. Przełączenie modelu sprzętowego resetuje stację. Przed zmianą warto zapisać stan komputera. Podczas gry na niestandardowym loaderze wstrzymaj się ze zmianą trybu do zakończenia sesji.

W trybach IEC i 1541 opcja **Przyspieszenie LOAD** jest domyślnie włączona. Podczas wykrytego `LOAD` przez KERNAL na urządzeniu 8 emulator wykonuje do czterech klatek na jeden krok pętli aplikacji i wycisza odtwarzanie dźwięku. Zegary obu procesorów zachowują wzajemne proporcje. Rzeczywisty czas zależy od telefonu. Własne procedury gry, które omijają KERNAL, mogą pracować ze zwykłą prędkością.

### Inne sposoby uruchomienia

**Impuls 64** uruchom przez **GRY → Impuls 64 → Uruchom**. Naciśnij **FIRE**. Pierwszy kryształ spada prosto na statek. Po złapaniu pierwszego przesuń statek w lewo.

**Żeby zagrać w węża**, wybierz **GRY → Snake 64 → Uruchom**. Telefon przełączy się na joystick w porcie 2. Obróć go poziomo i naciśnij **FIRE**. Pierwsze jabłko leży przed wężem. Po jego zjedzeniu skręć w górę lub w dół przed ścianą. **FIRE** w trakcie gry przełącza pauzę, a po zakończeniu rundy rozpoczyna następną. Na klawiaturze działają też spacja, strzałki, WASD, P i Q. Rekord pozostaje w pamięci do końca sesji gry.

**Żeby napisać program**, dotknij **Edytor** pod ekranem C64 lub wybierz go w menu ☰. Przy pierwszym otwarciu zobaczysz przykład Fala. Zmień w linii 90 liczbę `4` na `6`, wybierz **Uruchom** i zatwierdź. Fala będzie miała większą amplitudę.

Wbudowane pozycje **Wczytaj → Snake 64** i **Wczytaj → Fala** działają niezależnie od dyskietki. Oba programy korzystają z domyślnego ustawienia **Open ROMs + BASIC**. Można je przywrócić w **☰ → Oprogramowanie → Open ROMs z rozszerzeniem BASIC**. Zmiana zestawu resetuje komputer.

## Gry i programy w 0.8.0

**GRY** pod ekranem otwiera listę z wyszukiwarką. W poziomie użyj **Wczytaj → Gry i programy**. Możesz wpisać fragment nazwy lub format, np. `CRT`. Otwarcie listy wstrzymuje emulację. Zamknięcie przywraca poprzedni stan pauzy. Potwierdzenie uruchomienia gry zastąpi zawartość RAM-u.

| Pozycja w zestawie | Jak jej użyć |
| --- | --- |
| Sygnał 64 | Traf sześć celów na dwóch dyskietkach. Na prośbę gry zmień dysk i naciśnij FIRE. |
| Impuls 64 | Łap kryształy, przesuwając statek w lewo i w prawo. Przytrzymanie FIRE przyspiesza ruch. Masz trzy życia i dziewięć poziomów prędkości. |
| Snake 64 | Gra w BASIC-u. Pierwsze 10 punktów zdobędziesz po naciśnięciu FIRE i odczekaniu kilku ruchów. |
| Orbita | Steruj rakietą, sprawdź jednoczesne działanie kierunku i FIRE. |
| Pryzmat 64 | Przełączaj paletę przyciskiem FIRE. |
| Liczba | Zgadnij liczbę, wpisując odpowiedzi z klawiatury. |
| Test PAL | Sprawdź pracę przerwań obrazu oraz przycisku FIRE. |

![Gry i programy w orientacji poziomej](podglad/gry-poziomo.png)

**Własne gry** otwieraj przez **GRY → Otwórz plik lub ZIP** albo **Wczytaj → Plik z telefonu**. Wskaż PRG, CRT, BAS, P00, D64, T64 lub ZIP. Przy jednej pozycji od razu pojawi się okno potwierdzenia. Przy kilku wybierz tytuł z listy. D64 pozostaje dostępne dla gry w stacji 8. Z T64 można uruchomić pojedynczy program.

**Archiwum gier pozostaw spakowane.** Własny ZIP może zawierać podkatalogi. Importer pomija zagnieżdżone archiwa, dokumenty i inne nieobsługiwane typy. Jeżeli obok poprawnych gier znajdzie błędny plik programu, sprawdź przycisk **Pominięto**. Archiwum musi być jednoczęściowe i bez hasła. Limity wynoszą 8 MiB na wskazany plik, 16 MiB po rozpakowaniu, do 256 wpisów ZIP i do 256 programów. Pliki są czytane w pamięci. Lista z telefonu jest tymczasowa. Żeby zachować postęp, użyj **STANY**. Do wznowienia zapisu nie trzeba ponownie wskazywać ZIP-a.

**Impuls 64** to własny kartridż typu Super Games. Kod 6510 pobiera dane z czterech banków ROM, odczytuje joystick i rejestr kolizji `$D01E` oraz steruje dźwiękiem SID. Kod i dane graficzne powstają z `tools/impuls.py`. Plik `samples/impuls64.crt` można otworzyć niezależnie od zestawu. W automatycznej rozgrywce sprawdzono zmianę banku, osiągnięcie dziewiątego poziomu, utratę żyć i ponowny start.

![Impuls 64 uruchomiony na emulatorze](podglad/impuls.png)

Wydanie 0.7.0 rozszerzyło obsługę CRT o siedem typów, poprawiło odczyt grafiki duszków i kolizje w VIC-II oraz wprowadziło zapisy P64S v3. Wersja 0.8.0 rozszerza je o stan stacji i obsługę zestawów D64.

**Sprawdź grafikę i joystick na telefonie.** Zapisz bieżącą sesję. Wybierz **Wczytaj → Test PAL → Uruchom**. Na ekranie pojawi się napis PAL 64. Pod nim powinny przesuwać się kolory, a na pasku IRQ powinien poruszać się żółty punkt. Przytrzymaj **FIRE** w porcie 2. Kolory przestaną się zmieniać, liczba przy FIRE wzrośnie do 1, a punkt będzie dalej się poruszał. Po puszczeniu kolory wrócą do ruchu. Wyjście przez **☰ → Reset komputera**.

![Test PAL w aplikacji](podglad/pal64.png)

`samples/pal64.prg` to samodzielny program w kodzie maszynowym ze startem przez BASIC. Kod wykonuje przerwanie rastra, czyta CIA1, potwierdza przerwanie przez `INC $D019` i zmienia kolor w `$D021`. Nie korzysta z osobnej ścieżki rysowania w aplikacji. Powstaje ze źródła `tools/pal.py` i znajduje się poza dyskietką startową.

## Kartridże CRT

Wybierz **Wczytaj → Plik z telefonu** i wskaż plik `.crt`. Możesz też wybrać **☰ → Kartridże CRT**. Zatwierdź restart. Aplikacja przełączy sterowanie na joystick 2. Jeśli kartridż używa innego portu, dotknij **Port 2**. W każdej chwili możesz wrócić do klawiatury.

**Szybka próba bez własnych plików**. Wybierz **☰ → Kartridże CRT → Pryzmat 64 → Uruchom**. Każde naciśnięcie **FIRE** zmienia paletę przez zapis do rejestru $DE00. Dwa banki ROM-u zawierają kod pod tymi samymi adresami i różne tablice kolorów. Plik `samples/pryzmat64.crt` jest również wbudowany w aplikację. Skrypt `tools/pryzmat.py` odtwarza go z kodu źródłowego.

| Typ w nagłówku CRT | Obsługa |
| --- | --- |
| 0, standard | 8 KiB i 16 KiB, z jednym lub dwoma blokami CHIP. Obsługa wektorów CBM80 przez KERNAL |
| 0, Ultimax | 4 KiB pod $F000, 8 KiB pod $E000 lub 16 KiB z dolnym ROM-em. Start z wektora RESET w kartridżu |
| 5, Ocean | Strony 8 KiB i wybór banku w obszarze I/O 1, do 512 KiB |
| 7, Fun Play / Power Play | 16 stron po 8 KiB. Numeracja liniowa lub według wartości zapisywanych w $DE00 |
| 8, Super Games | 4 banki po 16 KiB, wybór i blokada przez $DF00 |
| 15, C64GS / System 3 | Numer banku z adresu dostępu w $DE00–$DEFF |
| 16, Warp Speed | 16 KiB, odczyt przez obszar I/O i przełączanie widoczności ROM |
| 17, Dinamic | Wybór strony 8 KiB przez odczyt $DE00–$DE0F |
| 18, Zaxxon / Super Zaxxon | Powtórzone 4 KiB w dolnym oknie, odczyt przełącza jeden z dwóch górnych banków |
| 19, Magic Desk | Do 128 banków po 8 KiB, bit 7 wyłącza ROM |
| 32, EasyFlash | Odczyt obrazów do 1 MiB, rejestry $DE00 i $DE02, 256 B RAM w $DF00–$DFFF. Programowanie i kasowanie Flash są niedostępne |
| 57, RGCD / Hucky | Do 8 stron po 8 KiB. Odwrócona kolejność w podtypie Hucky, wyłączenie do resetu |
| 60, GMod2 | Odczyt do 64 stron po 8 KiB. Bez EEPROM i programowania Flash |

Reset zachowuje kartridż i przywraca jego bank startowy. **☰ → Kartridże CRT → Wysuń kartridż** wraca do BASIC-a. Wczytanie pojedynczego programu z menu lub edytora wyjmuje kartridż. Zmiana kartridża czyści RAM, więc wcześniej zapisz bieżący stan. Sprawdzenie nagłówka i bloków CHIP odbywa się przed zmianą sesji.

To wybrane układy kartridży. Gry zależne od konkretnej wersji KERNAL-a, nietypowej elektroniki, dokładnej synchronizacji lub możliwości zapisu do Flash mogą działać niepoprawnie. Testy obejmują grę Impuls 64, demo Pryzmat 64 oraz obrazy generowane do testowania układu pamięci. Zestaw nie zawiera komercyjnych gier.

## Stany komputera

1. W trakcie pracy dotknij **STANY** pod obrazem. W poziomie użyj **☰ → Stany komputera**. Otwarcie panelu zatrzymuje emulację po zakończeniu bieżącej klatki.
2. Przy jednym z trzech miejsc wybierz **Zapisz tutaj**. Miniatura, nazwa i czas ułatwią odnalezienie sesji. Zajęte miejsce można nadpisać lub usunąć po potwierdzeniu.
3. Zamknij panel, żeby wrócić do pracy. Po ponownym uruchomieniu aplikacji otwórz **STANY**, wybierz **Wczytaj** lub miniaturę i potwierdź.
4. Komputer wróci do zapisanej klatki na pauzie. **Dotknij obrazu, żeby wznowić**. W panelu można wybrać też **Cofnij wczytanie**, żeby odzyskać sesję sprzed ostatniego wczytania.

**Uwaga na dyskietkę.** Przywrócenie stanu ze zwykłą dyskietką zastępuje lokalną kopię D64 w stacji 8. Gdy wczytujesz zapis z zestawem gry, aplikacja zachowuje bieżącą prywatną dyskietkę na później. Oryginał wybrany z telefonu pozostaje bez zmian. Każde udane wczytanie zastępuje jedną kopię do cofnięcia. Wyeksportuj ważne pliki z panelu stacji lub zapisz bieżącą sesję w innym miejscu.

Pliki zapisów są prywatne i lokalne. Zamknięcie aplikacji nie tworzy automatycznie nowego zapisu. Usunięcie danych aplikacji lub odinstalowanie jej usuwa zapisy. Wersja 0.8.0 nie oferuje ich eksportu ani importu formatów innych emulatorów.

### Co trafia do zapisu

- Procesor, port 6510, przerwania i rozliczenie cykli, RAM, pamięć koloru, rejestry i ostatni obraz VIC-II, oba układy CIA, stan generatorów, filtrów i próbek SID.
- ROM-y aktywnej sesji, ustawienie rozszerzenia BASIC, obraz i rejestry kartridża, pamięć dodatkowa EasyFlash. Przywrócony zestaw ROM działa w bieżącej sesji. Domyślne ROM-y przy następnym starcie pozostają zgodne z ustawieniem w menu.
- Zmienne, tablice, funkcje, stosy pętli i podprogramów BASIC, pozycja DATA, INPUT, zegar, generator RND, kolejka klawiszy, program oczekujący na uruchomienie i sterowanie joystickiem. Fizycznie przytrzymane przyciski są zwalniane przy otwarciu panelu i powrocie do gry.
- Obraz dyskietki, tryb pracy napędu, otwarte kanały DOS, bufory niezakończonych zapisów i trwająca transmisja IEC. Szkic edytora, głośność i opcje wyświetlacza należą do aplikacji i pozostają niezależne.

Nowe zapisy **P64S v4** zawierają zestaw dyskietek gry, numer włożonej dyskietki oraz stan ładowania. W trybie 1541 obejmują również ROM, RAM, procesor stacji, oba układy VIA, stan linii IEC, silnika, głowicy i położenie na ścieżce. Wznowienie jest możliwe w trakcie odczytu. Do odtworzenia zestawu nie trzeba wskazywać plików źródłowych.

Puls 64 wczytuje też P64S v1 z 0.5.0, v2 z 0.6.0 i v3 z 0.7.0. Brakujące fazy są odtwarzane w przybliżeniu i mogą wpływać na pierwsze cykle po wznowieniu. Starsze wydania nie otworzą zapisu v4. Do czasu sprawdzenia gry zachowaj poprzedni zapis w osobnym miejscu.

P64S wykorzystuje kompresję GZIP, sumę CRC32 i ograniczenie rozmiaru do 12 MiB przed kompresją. Zapis jest wykonywany pomiędzy klatkami przez wątek emulatora z użyciem AtomicFile. Przy odczycie aplikacja tworzy osobny komputer i dopiero po odczytaniu całego stanu i zapisaniu kopii bezpieczeństwa przełącza aktywną sesję.

## Edytor BASIC

Edytor wstrzymuje emulację i przy zamknięciu przywraca poprzedni stan pauzy. Własny szkic jest zapisywany lokalnie, także po przejściu do innej aplikacji. Jest jeden szkic. Przed zastąpieniem zmienionego kodu pojawi się pytanie. Do przechowywania kolejnych programów użyj **Zapisz**. Odinstalowanie aplikacji lub usunięcie jej danych kasuje szkic.

| Przycisk | Działanie |
| --- | --- |
| **Nowy** | Zacznij pusty program. |
| **Otwórz** | Wybierz na telefonie tekst BAS albo PRG z kodem BASIC. Możesz też pobrać program z pamięci C64. |
| **Przykłady** | Otwórz kod Fali lub Snake 64. Edycja zmienia lokalny szkic. |
| **Zapisz** | Utwórz plik tekstowy BAS lub gotowy PRG. Nieukończony szkic też można zapisać jako BAS. |
| **+ Wiersz** | Dopisz na końcu numer większy o 10. |
| **Do RAM** | Po potwierdzeniu zresetuj komputer i umieść program w pamięci pod $0801. Polecenie `RUN` wystartuje program. |
| **Uruchom** | Wczytaj program do RAM i uruchom go. Następne otwarcie edytora przywraca szkic. |

Numeruj wiersze rosnąco od 0 do 63999. Podświetlenie ułatwia odróżnienie poleceń, liczb i napisów. Pasek pod kodem pokazuje wielkość PRG wraz z adresem początkowym. Przy błędnym numerze wiersza lub nieobsługiwanym znaku dotknij komunikatu, aby zaznaczyć problematyczny wiersz. Kontrola podczas pisania obejmuje format listingu i rozmiar. Pozostałe błędy składniowe lub wykonania sygnalizuje BASIC podczas pracy.

Przykład do wklejenia po wybraniu **Nowy**. Po starcie wpisz `2` i naciśnij RETURN. Wynikiem będzie 64.

```basic
10 DIM A(3)
20 DATA 4,8,12
30 FOR I=1 TO 3:READ A(I):NEXT I
40 DEF FN K(X)=X*X
50 INPUT "WYBIERZ 1-3";N
60 IF N<1 OR N>3 THEN 50
70 PRINT FN K(A(N))
```

Zwykłe `LIST` działa przez ROM. Przy włączonym rozszerzeniu wpisz po `READY.` na przykład `LIST 20-40`, `LIST 50` lub `LIST 60-`. W ten sposób obejrzysz tylko część programu.

### Pliki tekstowe i ograniczenia

- **Wczytaj → Plik z telefonu** otwiera BAS do uruchomienia. Aby go edytować, wybierz **Edytor → Otwórz → Plik z telefonu**.
- Obsługiwany jest UTF-8 lub ASCII do 128 KiB, z zakończeniami LF, CRLF lub CR. Używaj alfabetu C64 bez polskich znaków. Litery a–z są zamieniane na wielkie podczas generowania PRG, również w napisach. Plik BAS zachowuje tekst w edytorze.
- W napisach można używać np. `"{CLR}{WHITE}CZESC"` lub zapisu `"{147}"` z dziesiętnym kodem PETSCII od 1 do 255. Znak `?` oznacza PRINT. Program mieści się między $0801 i $9FFF. Limit jednego wiersza wynosi 250 bajtów po zamianie słów kluczowych na tokeny. Przy ręcznym wpisywaniu przez klawiaturę C64 trzymaj się 79 znaków.
- Przy imporcie z pamięci lub PRG edytor odtwarza kod i ponownie generuje PRG. Porównanie bajtów chroni np. przed utratą kodu maszynowego po poleceniu SYS. Programy z takim dodatkiem, niestandardowymi tokenami lub nietypowym układem linii otwieraj bezpośrednio przez **Wczytaj**, a do zachowania oryginalnego programu użyj PRG.
- W przypadku bardzo długiego kodu edytor ogranicza kolorowanie składni. Przy małej dostępnej wysokości ukrywa część pasków, żeby zrobić miejsce na kod. Schowaj klawiaturę ekranową, aby przywrócić przyciski.

## Dyskietka z przykładami

Na początku w **Stacji 8** jest dyskietka PULS 64. Zapisany obraz z wersji 0.2.0 lub 0.3.0 oraz stan pustej stacji mają pierwszeństwo. Jeżeli chcesz wymienić dyskietkę, wyeksportuj własną kopię D64, a następnie wybierz **Stacja 8 → Dyskietka z przykładami**.

Wybierz **☰ → Stacja 8**, wskaż program i naciśnij **Uruchom**. Do przykładów wymagających zapisu użyj trybu Szybki lub IEC.

| Program | Co można sprawdzić |
| --- | --- |
| **SNAKE64** | Zbieraj jabłka. Za każde dostajesz 10 punktów, co cztery rośnie tempo. Zajmij wszystkie 162 pola, by wygrać. |
| **FALA** | Sześć kolorów z DATA i tablica K tworzą wykres sinusoidy w pamięci obrazu. |
| **REFLEKS** | Poczekaj na zielony ekran i naciśnij spację. Gra zapisuje rekord w pliku SEQ o nazwie REFLEKS.REK. Wybierz RUN, aby spróbować ponownie. Wymaga domyślnego rozszerzenia BASIC lub zgodnego zestawu ROM. |
| **LICZBA** | Zgadnij liczbę od 1 do 20. Po każdym typie naciśnij RETURN. Gra w BASIC-u podpowie, w którą stronę iść. Użyj domyślnego rozszerzenia BASIC. |
| **START** | Program w kodzie maszynowym przenosi procedurę wczytującą do $C000 i przez KERNAL doczytuje z tej samej dyskietki plik ORBITA. |
| **ORBITA** | Steruj rakietą joystickiem w porcie 2. Przytrzymaj kierunek i FIRE dwoma palcami. Wysokość lotu wpływa na dźwięk. Aby zakończyć demo, wybierz **☰ → Reset komputera**. |
| **KOLORY** | Krótki program w BASIC-u wyświetla kwadraty liczb. Wpisz `LIST` i naciśnij RETURN, żeby podejrzeć kod. |

## Stacja 8 i własne programy

**Stacja 8 → Otwórz D64** wkłada do stacji kopię obrazu z telefonu i pozostawia bieżący stan komputera. **Nowa** tworzy pustą dyskietkę. **Dyskietka z przykładami** ponownie wkłada czysty zestaw startowy. Samo otwarcie panelu pozwala przejrzeć pliki bez zmiany zawartości RAM.

Po pojawieniu się `READY.` możesz też obsłużyć stację z klawiatury. Zatwierdzaj każdą linię klawiszem RETURN. **Wczytanie katalogu lub innego programu zastąpi bieżący program BASIC.** Zapisz swój kod przed próbą.

```basic
LOAD"$",8
LIST
LOAD"LICZBA",8
RUN
```

Aby sprawdzić doczytywanie, wpisz `LOAD"*",8,1` i po chwili `RUN` na dyskietce z przykładami. Pierwszy plik, START, wczyta ORBITĘ. Przejdź do zakładki **Joystick** i wybierz port 2. Możesz również wyświetlić fragment katalogu przez `LOAD"$:OR*",8` i `LIST` albo wczytać plik przez `LOAD"OR*",8,1`. Znak `?` zastępuje jeden znak nazwy, a `*` oznacza dowolną końcówkę. Parametr `,1` zachowuje adres z pliku.

Po powrocie do `READY.` wypróbuj zapis i ponowne uruchomienie własnego programu. Na dyskietce musi być przynajmniej jeden wolny blok.

```basic
NEW
10 INPUT "IMIE";A$
20 PRINT "CZESC ";A$
SAVE"MOJE",8
VERIFY"MOJE",8
NEW
LOAD"MOJE",8
RUN
```

- `VERIFY` porównuje plik z RAM-em. Zwykłe `SAVE` odrzuci istniejącą nazwę. Do celowego nadpisania własnego, niezablokowanego pliku użyj `SAVE"@0:MOJE",8`.
- Poza sesją z zestawem gry aplikacja przechowuje jedną dyskietkę w prywatnym katalogu. Zmiany po `SAVE` pozostają po resecie i ponownym uruchomieniu aplikacji. Oryginał wybrany z telefonu pozostaje bez zmian. Gwiazdka obok **Stacja 8** sygnalizuje zmiany do wyeksportowania.
- Wybierz **Eksportuj D64**, aby zachować niezależną kopię. Eksport pozostawia bieżącą dyskietkę w stacji. Po eksporcie możesz ponownie wybrać wymianę lub wysunięcie. Odrzucenie zmian, wyczyszczenie danych aplikacji lub odinstalowanie usuwa lokalną kopię.
- **Wczytaj → Plik z telefonu** otwiera też BAS, PRG, P00 i T64. Wybranie **Uruchom** lub **Tylko wczytaj** z okna programu resetuje komputer i zastępuje RAM. Zwykłe `LOAD` z BASIC-a zachowuje pracę komputera bez resetu.
- **☰ → Zapisz program BASIC jako PRG** zapisuje pojedynczy program bezpośrednio do wybranego pliku. Zapis PRG i D64 nie obejmuje zmiennych ani stanu całej gry. Pamięć RAM może zniknąć po zamknięciu procesu przez Androida.

## Obsługa plików przez IEC

W panelu **Stacja 8** wybierz tryb w wierszu **TRYB**. Ustawienie pozostaje po zamknięciu aplikacji. Zmieniaj je po powrocie do `READY.`

- **Szybki** pozostaje domyślny. Przy `LOAD`, `VERIFY` i `SAVE` aplikacja przyspiesza obsługę plików przez KERNAL. Jest to wygodne przy większych programach.
- **IEC** pozwala wykonywać procedury ROM-u dla stacji 8. Bity przechodzą przez port A układu CIA2. Transfer jest wolniejszy. Po wczytaniu programu z panelu aplikacja czeka na zakończenie procedury `LOAD`, zanim wyśle polecenie startowe.
- Samodzielne pliki PRG, P00, BAS i programy z T64 oraz programy z nazwami, których nie da się bezpiecznie wpisać z klawiatury, są nadal wstawiane do pamięci. Przy wyborze gotowej dyskietki z przykładami włącz IEC i wybierz **START**, aby zobaczyć także doczytanie ORBITY.
- W trybach Szybki i IEC liczniki **Do C64** i **Do stacji** pokazują stan z chwili otwarcia panelu. Zliczają bajty przekazywane w fazie danych, w tym nazwy plików, polecenia DOS i komunikaty stacji. Reset komputera lub wymiana dyskietki zeruje liczniki. Sam odczyt przez szybki skrót nie generuje ruchu IEC. W trybie 1541 panel pokazuje ścieżkę i pracę silnika.

### Pliki danych w BASIC-u

Poniższy przykład działa w domyślnym zestawie Open ROMs z rozszerzeniem BASIC w trybie Szybki lub IEC. Wypróbuj go na nowej dyskietce przez **Stacja 8 → Nowa**. Wracaj klawiszem RETURN po każdej linii. W obu trybach odczyt i zapis przez kanały korzystają z procedur szeregowych ROM-u.

```basic
OPEN2,8,2,"DANE,S,W"
PRINT#2,"ZABOR,42"
CLOSE2
OPEN2,8,2,"DANE,S,R"
INPUT#2,A$,B
PRINT A$;B;ST
CLOSE2
```

Wynik zawiera `ZABOR`, liczbę 42 i status końca pliku 64. W panelu dotknij wpisu **SEQ**, aby zobaczyć podgląd tekstowy pierwszych 1024 bajtów. W nazwie `,S,W` oznacza utworzenie pliku sekwencyjnego, `,S,R` odczyt, a `,S,A` dopisanie danych do istniejącego pliku. Zastąpienie własnego pliku wymaga jawnego prefiksu `@0:`.

**Zamykaj pliki wyjściowe poleceniem `CLOSE`.** Do tego momentu ich zawartość jest buforowana i nie trafi do eksportu. Reset lub zamknięcie procesu przed `CLOSE` porzuci taki zapis. Aplikacja odmawia wymiany dyskietki podczas aktywnej transmisji lub otwartego zapisu. Aby zapobiec utracie danych, odczekaj do końca operacji i zamknij plik.

### Kanał poleceń i odczyt sektora

Poniższy przykład odczytuje cztery pierwsze litery nazwy dyskietki. W przypadku obrazu demonstracyjnego wynikiem będzie `PULS`.

```basic
OPEN15,8,15
OPEN2,8,2,"#"
PRINT#15,"U1:2 0 18 0"
PRINT#15,"B-P:2 144"
GET#2,A$,B$,C$,D$
PRINT A$;B$;C$;D$
INPUT#15,E,M$,T,S
PRINT E;M$;T;S
CLOSE2
CLOSE15
```

Kanał 15 zwraca numer błędu, komunikat, ścieżkę i sektor. Odczyt pełnego komunikatu przywraca status OK. Przy nieudanym zapisie ROM może wrócić do `READY.` bez wyświetlania błędu. Sprawdź komunikat aplikacji lub odczytaj kanał 15. Przykładowe kody to 62 przy braku pliku, 63 przy istniejącej nazwie i 66 przy nieprawidłowym sektorze.

## Pętle i klawiatura

Wpisuj każdy wiersz oddzielnie i zatwierdzaj RETURN. Możesz też wybrać **☰ → Wpisz lub wklej tekst**. Wklejony tekst trafia do emulowanej klawiatury, więc wprowadzanie trwa kilka sekund. Polecenia wykonaj po pojawieniu się kursora.

```basic
10 FOR I=1 TO 5
20 PRINT "PULS 64 ";I*I
30 NEXT I
RUN
```

Wpisz `POKE 53280,0`, aby zmienić kolor ramki na czarny. Polecenie `NEW` usuwa program BASIC. SHIFT, CTRL i C= działają na następny klawisz. Funkcje F2, F4, F6 i F8 uzyskasz z SHIFT. STOP odpowiada klawiszowi RUN/STOP. Kod maszynowy, który nie sprawdza klawiatury, może go ignorować. Pauza zatrzymuje cały emulator. Dotknięcie obrazu przełącza powiększenie. W poziomie możesz grać z kierunkami po lewej i FIRE po prawej.

## Pliki i ROM-y

| Format | Zakres obsługi |
| --- | --- |
| BAS | Numerowany program tekstowy do edycji lub bezpośredniego wczytania. |
| PRG | Pierwsze dwa bajty kodują adres docelowy w porządku little endian. Przy adresie $0801 aplikacja wpisuje RUN, dla innych adresów SYS z adresem początkowym. Jeżeli to plik danych albo punkt startowy jest inny, wybierz samo wczytanie. |
| P00 | Odczyt nagłówka PC64 i zawartego w nim PRG. |
| CRT | 12 identyfikatorów sprzętu. Szczegóły w tabeli kartridży. |
| D64 | Program startuje z roboczą kopią całego dysku. W stacji dostępny jest odczyt plików PRG i SEQ z obrazów 35–42 ścieżek. W trybach IEC i Szybki zapis jest możliwy wyłącznie w kopiach standardowych obrazów 35 ścieżek (174 848 B) z prawidłową mapą wolnych bloków i zwykłymi plikami PRG lub SEQ. Obrazy z tabelą błędów, innymi typami plików lub wykrytymi niespójnościami mogą być tylko do odczytu albo zostać odrzucone. Uszkodzone wpisy mogą zostać pominięte. |
| T64 | Odczyt rekordów z poprawnymi adresami startu, końca i przesunięciem w obrazie. |
| ZIP | Gry i programy przez **Wczytaj → Plik z telefonu**. Import zestawu firmware odbywa się w osobnym menu **Oprogramowanie**. |

Domyślnie działa niezmieniony zestaw generic MEGA65 Open ROMs oraz rozszerzenie BASIC napisane na potrzeby aplikacji. Pozycja **☰ → Oprogramowanie** pozwala wyłączyć rozszerzenie lub wybrać ZIP z trzema własnymi zgodnymi obrazami. Użyj plików, do których masz prawa.

| Plik | Rozmiar |
| --- | ---: |
| `basic.rom` | 8192 B |
| `kernal.rom` | 8192 B |
| `chargen.rom` | 4096 B |

Archiwum z wybranymi ROM-ami jest przechowywane lokalnie w prywatnym katalogu aplikacji. Zestaw własny uruchamia się bez rozszerzenia BASIC. Wybór wbudowanego zestawu przywraca działanie komputera po błędnym imporcie. Aplikacja nie zawiera oryginalnego firmware Commodore ani komercyjnych gier.

## Zakres wersji 0.8.0

- CPU 6510 wykonuje udokumentowane instrukcje NMOS 6502 i zestaw dodatkowych rozkazów. Obsługuje dziesiętny ADC i SBC, stos, IRQ i NMI. Emuluje kolejne cykle odczytów i zapisów, w tym odczyty pomocnicze przy indeksowaniu i skokach, podwójny zapis rozkazów RMW oraz opóźnienie obsługi IRQ po zmianie flagi I. Przybliżeniem pozostają m.in. niestabilne rozkazy, dokładny moment sygnału NMI i stan magistrali podczas zatrzymań.
- RAM 64 KiB, bankowanie przez port procesora, pamięć koloru, dwa układy CIA, matryca klawiatury i porty joysticka. Liczniki CIA uwzględniają opóźnienie startu, przeładowanie, kaskadę i wyjścia PB6/PB7. Obsługa przesuwania bitów jest uproszczona. Nie ma pełnego modelu zewnętrznych linii CNT i SP.
- VIC-II generuje 312 linii po 63 cykle. Widoczny kadr ma 368 × 248 pikseli z ramką. Układ obsługuje tekst, bitmapy, tryby wielobarwne, osiem duszków i przerwania rastrowe. Obraz powstaje grupami po osiem pikseli. Na liniach pobierania danych ekranu (bad lines) VIC-II przejmuje magistralę. Uwzględniono blokowanie procesora przez duszki, zmianę ramki w trakcie linii i kolizje. VIC-II pobiera trzy bajty wzoru duszka w dwóch cyklach z jednym wskaźnikiem. Model uwzględnia m.in. skalowanie w obu osiach, zmianę rozszerzenia Y w cyklu 15, kolizje między duszkami poza widocznym kadrem i kolizje z wielobarwnym tłem. Zmiany wewnątrz cyklu, nietypowe tryby graficzne i niektóre sztuczki rastrowe mogą nadal wyglądać inaczej niż na sprzęcie.
- SID generuje trzy głosy i strumień mono 48 kHz. Obwiednia, filtry i przebiegi są modelami uproszczonymi.
- Rozszerzenie BASIC dla dołączonej wersji Open ROMs obsługuje m.in. zmienne, ciągi znaków, FOR/NEXT, IF/THEN, GOSUB/RETURN, PEEK, POKE, PRINT, TAB, DIM, DATA, READ, RESTORE, ON GOTO, ON GOSUB, DEF FN, wielopolowe INPUT i GET, zegar TI i TI$ oraz LIST z zakresem w trybie bezpośrednim. Zwykłe LIST, edycja przez klawiaturę, RUN, GOTO i wyjście znakowe korzystają z ROM-u wykonywanego przez emulowany procesor. Po obliczeniu parametrów SYS i WAIT rozszerzenie przekazuje wykonanie do procedur dołączonego ROM-u.
- Tablice liczbowe, całkowite i tekstowe mają do 16 wymiarów i indeksy od 0 do podanej granicy włącznie. Bez DIM każdy wymiar ma indeksy 0–10. Rozmiar tablic jest ograniczany dostępnym miejscem na program i dane. Zmienne, tablice i funkcje są przechowywane przez rozszerzenie w Javie. Programy zależne od konkretnego układu tych struktur w RAM mogą działać inaczej. Obliczenia korzystają z typu double. Obsługa BASIC V2 jest częściowa.
- Rozszerzenie implementuje także `OPEN`, `PRINT#`, `INPUT#`, `GET#`, `CLOSE` i odczyt `ST` dla urządzenia 8. Parser odczytuje z pliku jeden wiersz z polami rozdzielonymi przecinkami lub pojedyncze bajty. Obsługa PETSCII jest ograniczona. Zestaw własnych ROM-ów korzysta z własnej implementacji poleceń.
- Stacja 8 implementuje standardową transmisję szeregową IEC z liniami ATN, CLK, DATA, sygnalizacją końca danych i zmianą kierunku nadawania. W trybach IEC i Szybki po stronie napędu działa napisany w Javie model plików i kanałów. Obsługuje wybrane polecenia DOS, w tym inicjalizację, status, odczyt sektora `U1` i zmianę pozycji w buforze `B-P`. Zapis surowych sektorów jest zablokowany. Tryb Szybki włącza dodatkowo obsługę trzech funkcji ROM-u przy wejściu do KERNAL LOAD i VERIFY ($FFD5) oraz SAVE ($FFD8).
- Model 1541 wykorzystuje drugi procesor 6502, 2 KiB RAM, 16 KiB ROM i dwa układy 6522. Wykonuje kod w RAM napędu, steruje silnikiem i głowicą, rozpoznaje synchronizację oraz odczytuje syntetyczne ścieżki GCR. Uwzględnia wybrane błędy z tabeli D64. Zakres dostępu do dalszych ścieżek zależy też od kodu stacji.
- Odczyt GCR wykorzystuje granice bajtów. Współpraca procesorów, model VIA, zmiany położenia głowicy i prędkości mają uproszczenia czasowe. Niektóre szybkie procedury ładowania i niestandardowe układy sektorów mogą zawodzić. Brak zapisu GCR i importu G64. Informacje o napędach wypisywane przy starcie przez Open ROMs opisują możliwości firmware.
- [Plan po wydaniu 0.7.0](Puls64-Plan.md) opisuje założenia tego etapu. Do sprawdzenia pozostały pomiary ładowania, płynności gry i dźwięku na fizycznym telefonie. Kolejnym etapem jest magnetofon Datasette i odczyt TAP.

## Testowanie własnych programów

Uruchom w katalogu Puls64 na komputerze z JDK 17 lub 21 i powłoką zgodną z `sh`. Skrypt nie potrzebuje Android SDK. Raport powstaje jako nowy plik. Aby powtórzyć test, wybierz nową nazwę.

```sh
./tools/compatibility.sh /sciezka/do/gier wynik.tsv 340
```

Pierwszy parametr wskazuje katalog z plikami, drugi nowy raport TSV, a trzeci liczbę klatek na program (domyślnie 240). Skrypt przegląda również podkatalogi. Dla każdego programu tworzy nową sesję Open ROMs z rozszerzeniem BASIC i stałym ziarnem generatora losowego. Pliki PRG, CRT, BAS i P00 są otwierane bezpośrednio. Dla osobnego D64 lub T64 skrypt uruchamia pierwszy dostępny program. Stacja początkowo jest pusta. Uruchomienie z D64 automatycznie podłącza jego kopię do stacji 8. Z ZIP-a testuje wszystkie znalezione programy po kolei, również te z obrazów w środku ZIP-a.

Raport zawiera nazwę, status, numer końcowej klatki, liczbę zaliczonych warunków, licznik programu, SHA-256, liczbę klatek ze zmianą obrazu i szczegóły błędu. Dla plików pojedynczych suma dotyczy całego pliku. Dla pozycji ZIP suma obejmuje cały obraz D64 albo uruchamiany plik PRG lub CRT. Po kompilacji BAS może różnić się od sumy źródła. Jeżeli próba nie powiedzie się po utworzeniu komputera, w katalogu obok raportu, np. `wynik.tsv.frames`, pojawi się PNG z klatką w chwili błędu. Liczba zmienionych klatek pomaga w diagnozie. Sama animacja nie przesądza o wyniku próby.

Dla `gra.prg` dodaj obok niej tekstowy plik `gra.prg.keys`. Klatki są numerowane od 1. Przed ich wykonaniem wysyłane są polecenia. Po danej klatce program sprawdza warunki. Przykład dla dołączonego `pal64.prg` wygląda tak.

```text
95 EXPECT FIRE  0
104 JOY2 FIRE
106 EXPECT FIRE  1
110 JOY2 RELEASE
112 EXPECT FIRE  0
```

- `SPACE`, `E`, `RETURN` i inne klawisze z `Keys.java` trafiają do kolejki klawiatury. `JOY1 LEFT+FIRE` oraz `JOY2 UP` ustawiają stan danego portu aż do następnej komendy dla niego. `JOY2 RELEASE` puszcza przyciski.
- `RELOAD` zapisuje stan i wczytuje go do nowej instancji komputera przed wykonaniem klatki. Pozwala sprawdzić, czy gra nadal reaguje na sterowanie.
- `EXPECT_VIC $00 172` sprawdza zapamiętaną wartość rejestru VIC-II o podanym indeksie, w tym przypadku dolny bajt X pierwszego duszka. Dozwolone indeksy to `$00`–`$2E`. Jest to stan wewnętrzny, bez efektów ubocznych odczytu przez CPU, np. kasowania kolizji.
- `SIDE 2` wkłada drugą dyskietkę z aktywnego zestawu bez resetu. Numeracja zaczyna się od 1. Przykład znajduje się w `tests/scenarios/sygnal64.zip.1.keys`.
- `MOUNT puls64.d64` wkłada do stacji kopię podanego obrazu z tego samego katalogu. Dozwolone nazwy to litery i cyfry ASCII, spacje, kropki, myślnik i podkreślenie. Pierwszy znak musi być literą lub cyfrą. Użyj tego polecenia m.in. przy starcie z samodzielnego PRG, który doczytuje dane.
- `EXPECT` szuka dosłownego tekstu w standardowej pamięci ekranu `$0400`. Liczba spacji ma znaczenie. W grach z własnym zestawem znaków albo innym adresem ekranu lepiej sprawdzić `EXPECT_RAM $07F8 $C1` (bajt w fizycznej pamięci RAM) lub `EXPECT_PIXEL 27 91 10` (x, y i kolor 0–15 w obrazie 368 × 248 z ramką). Współrzędne liczymy od zera od lewego górnego rogu.
- `PASS_SCENARIO` oznacza, że wszystkie wskazane warunki zostały spełnione i procesor nie zatrzymał się w czasie próby. `OBSERVE` oznacza brak warunków do sprawdzenia. `JAM` sygnalizuje zatrzymanie procesora. `MISMATCH` wskazuje niespełniony warunek. `CHECK_ERROR` to podejrzenie komunikatu błędu BASIC odczytanego z RAM. `ERROR` oznacza błąd pliku, scenariusza lub wykonania. Problemy powodują kod wyjścia 1 po zapisaniu raportu. Wynik wymaga interpretacji, zwłaszcza w grach, które używają pamięci ekranu na dane.

Aby odtworzyć próby dołączonych przykładów bez zmian w ich katalogu, skopiuj pliki do pustego katalogu roboczego.

```sh
katalog=$(mktemp -d)
cp samples/* tests/scenarios/*.keys "$katalog/"
./tools/compatibility.sh "$katalog" "$katalog/wynik.tsv" 640
```

Porównaj wynik z `tests/samples.tsv`. Scenariusze obejmują 16 przebiegów, w tym różne formaty tych samych programów. Dołączone przykłady sprawdzają m.in. pierwsze 10 punktów w Snake 64, zmianę banku CRT, pracę joysticka, wykres Fali i doczytanie Orbity przez START bez ręcznego montowania obrazu D64. Sygnał 64 przełącza dysk w klatce 301, odtwarza stan w klatce 302 i sprawdza zakończenie misji w klatce 590.

Do odtworzenia sześciu przebiegów z `tests/starter.tsv` użyj poniższych poleceń.

```sh
katalog=$(mktemp -d)
cp app/src/main/assets/gry.zip tests/scenarios/gry.zip.*.keys "$katalog/"
./tools/compatibility.sh "$katalog" "$katalog/wynik.tsv" 340
```

Przy testowaniu ZIP-a pliki poleceń umieszczaj **obok archiwum**. Numeracja zaczyna się od jedynki i odpowiada kolejności programów w raporcie. Dla pierwszej pozycji w `gry.zip` użyj `gry.zip.1.keys`. Dla `sygnal64.zip` odpowiednikiem jest `sygnal64.zip.1.keys`. Skrypt ignoruje pliki poleceń umieszczone wewnątrz archiwum. Po zmianie kolejności w ZIP-ie sprawdź numery w raporcie. Scenariusz Impuls 64 rozpoczyna grę, sprawdza złapanie kryształu, przesuwa statek i przywraca sesję w klatce 150. Drugi punkt wpada po odtworzeniu.

### Trzy zewnętrzne programy

| Źródło i nazwa lokalna | Sprawdzony fragment |
| --- | --- |
| [64snake](https://github.com/b3-17/64snake), plik `snake.prg` jako `asm-snake.prg` | Obraz menu po 95 klatkach, klawisz E w klatce 108, licznik wyniku na planszy w klatce 142, powrót do menu w klatce 194 |
| [Dotosaur Jump](https://github.com/pstankiewicz/dotosaur-jump), plik `bin/doto.min` jako `doto.prg` | Spacja w klatce 49 i wynik 2 w klatce 60 |
| [Starbraze](https://github.com/codeEbooks/Starbraze_C64), plik `Starbraze_FINAL.prg` jako `starbraze.prg` | Tytuł, start przez FIRE, pierwsza fala, pozycja statku i ruch w lewo. W klatce 190 odtworzenie zapisu, następnie ruch w prawo ze strzałem i kontrola rejestrów duszków |

Do odtworzenia tych prób użyj własnych kopii wskazanych plików. Umieść je w katalogu z odpowiednimi plikami `.keys` z `tests/scenarios` i uruchom skrypt z limitem 340 klatek. W `tests/history/0.8.0/external.tsv` znajdują się sumy kontrolne i wyniki. W próbie kontrolnej usunięto komendy sterowania i wznowienia ze scenariuszy, pozostawiając warunki. Po pominięciu sterowania wszystkie trzy scenariusze zgłosiły oczekiwany błąd `MISMATCH`. W `tests/history/0.8.0/no-input.tsv` zachowano raport z odsyłaczami do lokalnych zrzutów. Obrazy odtworzysz przez ponowne wykonanie prób bez sterowania, pozostawiając w plikach `.keys` tylko wiersze z `EXPECT`, `EXPECT_VIC`, `EXPECT_RAM` lub `EXPECT_PIXEL`. Gry zewnętrzne nie są dołączone do pakietu. Te krótkie próby nie obejmują wszystkich poziomów, synchronizacji dźwięku ani zachowania na fizycznym telefonie.

