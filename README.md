# Drools RPG games

System ekspercki w Droolsie, który pyta Cię, co lubisz w RPG-ach,
i poleca system do grania. Baza wiedzy powstała na podstawie diagramu
[RPG-genre (NO western, NO mecha)](docs/RPG-genre.NO-western-and-NO-mecha.gif).

GUI jest w JavaFX, w dwóch językach (PL/EN). Ma okładki podręczników, ścieżkę udzielonych
odpowiedzi i przycisk „Wstecz”.

Repozytorium: https://github.com/Czajson34/drools_rpg_games_system

## Autorzy

- Piotr Czajka (Czajson34)
- Damian Golubski (Lokej23)

## Czego potrzeba

| Co | Wersja |
|---|---|
| Java JDK | **11** (testowane na Temurin 11.0.33) |
| Drools | **7.46.0.Final** (pobiera Maven) |
| JavaFX | OpenJFX **17.0.21** (pobiera Maven) |
| Maven | 3.6.3+ |
| Eclipse IDE | **2021-09 (4.21.0)**, Eclipse IDE for Java Developers |

Nie trzeba ręcznie ściągać żadnych bibliotek, bo wszystko jest w `pom.xml`. Gdyby JavaFX jednak
nie chciał się pobrać, to jest do ściągnięcia tutaj: https://openjfx.io/

## Jak odpalić

### Z konsoli

```
mvn clean package      # kompilacja
mvn exec:java          # GUI (JavaFX)
```

Wersja konsolowa bez okienek, na wypadek gdyby JavaFX nie współpracował:

```
mvn exec:java -Dexec.mainClass=com.sample.ConsoleMain                    # po polsku
mvn exec:java -Dexec.mainClass=com.sample.ConsoleMain -Dexec.args=en     # po angielsku
```

W konsoli przy pytaniu wielokrotnego wyboru podajesz numery po przecinku, a `b` cofa o jedno pytanie.
Konsola bierze teksty z tych samych plików `.properties` co GUI.

### Z Eclipse

1. *File → Import → Maven → Existing Maven Projects*, wskazać folder z `pom.xml`
   (albo *File → Import → General → Existing Projects into Workspace*: pliki `.project`, `.classpath`
   i `.settings/` są w repo, projekt ma naturę Maven i m2e i tak pobierze zależności).
2. Poczekać, aż m2e pobierze zależności. Pierwszy raz chwilę to trwa, Drools ma ich sporo.
3. Prawy na `src/main/java/com/sample/Main.java` → *Run As → Java Application*
   (wersja konsolowa: to samo na `ConsoleMain.java`).

W repo są gotowe konfiguracje uruchomienia `Main.launch` i `ConsoleMain.launch`. Mają flagi
`--add-opens`, bez których Drools na Javie 16+ wywala się przy starcie (xstream,
`InaccessibleObjectException`). Dzięki nim projekt działa też na JRE 16 wbudowanym w Eclipse 2021-09
i nie trzeba nic ustawiać. Te same flagi są w `.mvn/jvm.config`, więc `mvn exec:java` działa na JDK 17.

Jak w konsoli pojawi się `Unsupported JavaFX configuration: classes were loaded from 'unnamed module'`,
to jest tylko ostrzeżenie, aplikacja działa normalnie.

## Architektura

Trzy osobne warstwy:

| Warstwa | Gdzie | Co robi |
|---|---|---|
| Baza wiedzy | `src/main/resources/rules/*.drl` | typy faktów (`model.drl`), pytania, wnioskowanie, rekomendacje |
| Sterowanie | `com.sample.Engine` | trzyma `KieSession`, wstawia odpowiedzi, odpala reguły, „Wstecz” |
| GUI | `com.sample.ui` (JavaFX), `com.sample.ConsoleMain` | wyświetla to, co wymyślił Drools |

`com.sample.Messages` tylko wczytuje teksty z plików i18n dla GUI i konsoli.

Zasoby poza kodem:

- `i18n/messages_pl.properties`, `messages_en.properties`: teksty pytań, odpowiedzi i opisy systemów,
- `images/covers/<system>.jpg`: okładki,
- `ui/app.css` i `ui/fonts/`: wygląd.

Jak to działa w skrócie:

- W bazie są trzy typy faktów: `Question`, `Answer` i `Recommendation`.
- `Question` i `Recommendation` wstawiają **tylko reguły** i zawsze przez `insertLogical`. Java wstawia
  tylko `Answer` i nigdy sama nie usuwa pytań.
- Dzięki truth maintenance pytanie znika samo, kiedy pojawia się na nie odpowiedź. Po usunięciu
  odpowiedzi („Wstecz”) Drools sam wycofuje wszystko, co z niej wywnioskował, i pytanie wraca.
- Java odczytuje fakty przez `getFactType` + `ClassObjectFilter`, bez żadnych `query`.

Pliki reguł:

| Plik | Gałąź diagramu |
|---|---|
| `profile.drl` | profil gracza: lubiane gatunki i mechaniki, wybór gatunku |
| `fantasy.drl` | Medieval Fantasy |
| `supers.drl` | Supers |
| `far_future.drl` | Far Future |
| `near_present.drl` | Near Present |
| `alternate_history.drl` | Other / Alternate History |
| `generic.drl` | Genre shouldn't matter (razem z pętlą „No, not really”) |

Szczegóły kontraktu są w [docs/contract.md](docs/contract.md).

## Jak spełniamy wymagania 1–7

1. **Modularność.** Wszystkie typy przedmiotowe są zadeklarowane w `model.drl` (`declare`), a w Javie
   nie ma ani jednej klasy czy enuma z wiedzą o RPG-ach. Teksty siedzą w `.properties`, obrazki
   w `images/`, więc da się je edytować bez ruszania kodu i DRL-i.
2. **Fakty sterujące.** Nie używamy ich. Kolejność pytań wynika wyłącznie z odpowiedzi, jakie już są
   w pamięci roboczej. Jedyne „fazy” to profil gracza w `profile.drl` (gatunki, potem mechaniki),
   ale to też są zwykłe fakty `Answer` od użytkownika.
3. **Kontekst w dialogu.** Każda reguła pytania, poza pierwszym pytaniem `liked_genres`, ma w `when`
   wcześniejsze odpowiedzi plus `not Answer(question == "x")`. Profil skraca dialog: np. zaznaczone `dice_pool` w ulubionych
   mechanikach samo odpowiada na „Dice pools?” w gałęzi Warhammera, więc to pytanie w ogóle nie pada.
   Takich reguł `Infer:` jest 11 (Medieval Fantasy, Supers, Near Present). Przy sprzecznym profilu
   (np. `d20` i `dice_pool` naraz przy pytaniu o DC) reguła nie zgaduje i pytanie pada normalnie.
   Jak wybierzesz tylko jeden gatunek, pytanie `genre` też jest pomijane.
   Poza tym dialog nie jest jedną sekwencją: do kilku liści prowadzą różne ścieżki (`or` w regułach
   `Recommend:`), pytanie `alt_supernatural_or_pulp` ma dwóch rodziców z różnych gałęzi,
   a odpowiedź „No, not really” w gałęzi „Genre shouldn't matter” cofa dialog do profilu.
4. **Spójna reprezentacja.** Jedno ID w `snake_case` (np. `medieval_fantasy`, `dnd_3e`) przechodzi
   przez DRL, Javę, pliki i18n (`pytanie.<id>`, `opcja.<pytanie>.<opcja>`, `system.<id>`) i nazwy
   okładek. Nic po drodze nie zmienia postaci.
5. **Decyzje tylko w `when`.** W `then` nie ma `if`, `?:` ani pętli, jest tylko `insertLogical(...)`,
   a w dwóch regułach pętli „No, not really” (`generic.drl`) `delete(...)` odpowiedzi, które ta reguła
   dopasowała w `when`. Jak jeden system ma kilka ścieżek, robimy jedną regułę z `or` w `when`.
6. **Wynik to nie statyczne dane.** `Recommendation` powstaje wyłącznie w regułach konkluzji
   (`rule "Recommend: ..."`) na końcu ścieżki. Na starcie w sesji nie ma żadnych faktów
   z systemami i nigdzie nie ma `query`.
7. **Forma odpowiedzi.** Pytania jednokrotnego wyboru mają `RadioButton`, a wielokrotnego `CheckBox`
   (np. lubiane gatunki i mechaniki). Nie ma żadnych list rozwijanych. Opcję, której nie da się łączyć
   z innymi (`no_preference` w mechanikach), wskazuje baza wiedzy w polu `Question.exclusive`.
   Zaznaczenie jej odznacza resztę, a `Engine` nie przyjmie jej razem z inną opcją.

## Niejasności diagramu

Kilka miejsc na diagramie jest niedorysowanych albo ma błąd. Zrobiliśmy tak:

- **„Hybridize it moreso with D&D?”** (Medieval Fantasy, Low/High Magic). Na diagramie wychodzi
  stąd tylko „No” → RuneQuest. Dopisaliśmy `yes` → Rolemaster (`fantasy.drl`, reguła
  `Recommend: rolemaster` z `or`).
- **„Dice Pools?”** (Warhammer). Opisana jest tylko krawędź „Yes” → WFRP 2E, druga nie ma podpisu.
  Zostawiliśmy jak narysowane: nieopisana krawędź to `no` → WFRP 3E.
- **„GURPS Trashuman Space”** (Far Future) to literówka, chodzi o *GURPS Transhuman Space*.
  W kodzie i tekstach jest `gurps_transhuman_space`.
- **„Just do a web search for the movie/show and "RPG"”** (Far Future, film/serial „Other”). To nie jest
  system, tylko rada z diagramu. Zostawiliśmy ją jako zwykły liść (`Recommendation` `web_search`), żeby
  dialog kończył się tak jak na diagramie. W GUI ma okładkę z lupą zamiast podręcznika.

## Okładki

Okładki są w `src/main/resources/images/covers/` i nazywają się tak jak ID systemu
(`<system>.jpg`, np. `dnd_3e.jpg`). Gdy okładki brakuje, GUI pokazuje `_placeholder.png`.
Większość pochodzi z Wikipedii. `fantasy_craft`, `icons` i `risus` nie mają tam obrazka,
więc mają proste karty z tytułem, a `web_search` (rada z diagramu, nie system) ma ikonę lupy.
