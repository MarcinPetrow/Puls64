# Historyczne przygotowanie 0.8.0

Dla 0.8.1 patrz OPEN_SOURCE_RELEASE.md.

# Puls64 0.8.0 — kandydat Google Play

Zachowuje applicationId pl.puls64, versionCode 8 oraz versionName 0.8.0. Jeżeli versionCode 8 jest już wykorzystany w Play Console, przed ponownym przesłaniem należy podnieść kod i odtworzyć AAB. Nie zmieniono rdzenia emulatora. Dodano lokalną politykę prywatności dostępną z menu, informacje BoldMerge oraz wskazanie odpowiadającej rewizji źródeł firmware. Tekst publicznej polityki jest dostarczany w osobnym pakiecie sklepowym do zatwierdzenia i opublikowania. Kontakt wydawcy info@boldmerge.io musi zostać uzupełniony w karcie Google Play. Witryna boldmerge.io wymaga opublikowania i sprawdzenia stron.

Poprzednie wyniki w verification i tests/history odnoszą się do zamrożonej wersji przed zmianą menu; bieżąca weryfikacja jest w verification/play-candidate/.

Zobacz README pakietu PlayKit oraz dane w verification/play-candidate. Pierwotne TEST_RESULTS.md dokumentuje audyt stabilnej wersji, a pierwotne RELEASE_READINESS.md opisywało stan przed przygotowaniem sklepu. W kandydacie dodano jedynie menu polityki prywatności, tekst w assets oraz opis informacji o wydawcy i odpowiadających źródłach w oknie O aplikacji. Nie dodano reklamy, internetu, SDK, ani nowych funkcji rdzenia.
