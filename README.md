# Čuvari doline

## Preuzmi igru

[Najnovije izdanje za preuzimanje](https://github.com/sShegy/2Dgame/releases/latest)

| Sistem | Paket sa ugrađenom Javom | Pokretanje posle raspakivanja |
| --- | --- | --- |
| Windows 10/11 x64 | [Windows ZIP](https://github.com/sShegy/2Dgame/releases/latest/download/Dolina-Windows-x64.zip) | Otvori folder Dolina i pokreni Dolina.exe. |
| Mac sa M čipom | [Mac ZIP](https://github.com/sShegy/2Dgame/releases/latest/download/Dolina-Mac-Apple-Silicon.zip) | Prevuci Dolina.app u Applications i otvori je. |
| Linux x64 | [Linux arhiva](https://github.com/sShegy/2Dgame/releases/latest/download/Dolina-Linux-x64.tar.gz) | Pokreni `./Dolina/bin/Dolina`. |

Zadrži ceo raspakovani paket na okupu. Na Macu aplikacija nema Apple notarizaciju. Ako macOS blokira otvaranje, posle prvog pokušaja otvori **System Settings → Privacy & Security → Open Anyway**.

Ako već imaš Javu 21 ili noviju, preuzmi [Dolina.jar](https://github.com/sShegy/2Dgame/releases/latest/download/Dolina.jar) i pokreni `java -jar Dolina.jar`.

## Kako se igra

Priđi devojci desno od kuće i pritisni E za lečenje. Levo dole je kovčeg koji povećava broj srca. Na mapi pronađi tri plave rune. Porazi neprijatelje oko svake i pokupi je sa E. Sa tri rune otvori crvenu kapiju na jugoistoku.

| Taster | Akcija |
| --- | --- |
| WASD ili strelice | Kretanje i smer napada |
| J | Udarac mačem, drži za ponavljanje |
| K | Pariraj pred kraj crvene najave, pa uzvrati sa J |
| Space | Izmak u smeru kretanja ili pogleda |
| Q | Talas koji pogađa okolne protivnike |
| H | Napitak za tri srca |
| E | Interakcija ili kraj razgovora |
| M / Esc | Mapa / pauza |
| Enter | Povratak posle poraza ili nova igra posle pobede |

P ili F5 čuva poziciju. Igra automatski čuva napredak kod kovčega i runa. Pri sledećem pokretanju ili posle poraza nastavljaš iz najbližeg naselja sa opremom, novcem i runama. Protivnici se vraćaju. Svako seme ima jedan fajl u ~/.dolina/. Posle pobede Enter počinje novu partiju. Prvo sledeće čuvanje zamenjuje prethodnu poziciju.

Drži J za seriju od tri zamaha. Treći udara jače i ima veći domet. Space prekida napad. Crvena linija pokazuje smer projektila. Pariraj sa K pri dodiru za besplatan talas. Svaka runa skraćuje čekanje na Q. Čuvar kapije sa pola zdravlja ispaljuje gušće salve.

## Razvoj

Iz korena projekta uz JDK 21+ na macOS/Linux sistemu:

```sh
javac --release 21 -encoding UTF-8 -d out src/*/*.java test/Smoke.java
java -ea -Djava.awt.headless=true -cp out:. Smoke
java -Dseed=712 -cp out:. main.Main
jar --create --file Dolina.jar --main-class main.Main -C out main -C out entity -C out tile res/player/player res/player/objects res/player/forest.png res/player/walk.png
```

U IntelliJ-u postavi JDK 21+ i pokreni main.Main. Korenski direktorijum mora biti na classpath-u zbog res/player. Za drugi raspored šume i staza promeni seed.

- World generiše teren, povezuje lokacije i proverava prepreke. Koordinate su u poljima, centar je na (x + 0.5, y + 0.5).
- Actor obrađuje kretanje i stanje borca. Game obrađuje komande, borbu, predmete i tok zadatka u koracima od 1/60 sekunde.
- GameBanner povezuje Swing događaje i simulaciju na istoj niti. View crta kadar, Art učitava spriteove i unapred priprema teren.
- Smoke proverava prohodnost i pojedinačne mehanike uz kontrolisane pozicije likova. Pokreni sa -ea.
