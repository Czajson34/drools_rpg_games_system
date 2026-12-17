# Kontrakt Java ↔ Drools

## Fakty (zadeklarowane w `rules/model.drl`, pakiet `rules`)
| Typ | Pola | Kto wstawia |
|---|---|---|
| `Question` | `id`, `multiple`, `options` (`@key`), `exclusive` | tylko reguły pytań, przez `insertLogical` |
| `Answer` | `question`, `values` | warstwa sterowania (Java), która nigdy nie usuwa `Question`; albo reguły przez `insertLogical` (profil, wnioski z profilu) |
| `Recommendation` | `system` | tylko reguły konkluzji, przez `insertLogical` |

## Konwencja ID (wym. 4)
- Angielski `snake_case`, np. pytanie `genre`, opcja `medieval_fantasy`, system `dnd_3e`.
- Te same ID są kluczami w `i18n/messages_pl.properties` i `messages_en.properties`:
  `pytanie.<id>`, `opcja.<pytanie>.<opcja>`, `system.<id>`, `system.<id>.opis`, `ui.<klucz>`.

## Pliki
- `model.drl` (wspólny: typy faktów), `profile.drl` (wspólny: reguły profilu).
- Po jednym pliku na gałąź diagramu: `fantasy.drl` (Medieval Fantasy), `supers.drl` (Supers),
  `far_future.drl` (Far Future), `near_present.drl` (Near Present),
  `alternate_history.drl` („Other / Alternate History”), `generic.drl` („Genre shouldn't matter”).

## Truth maintenance
- `Question` i `Recommendation` są wstawiane **wyłącznie** przez `insertLogical(...)`.
- Wstawiona `Answer` sprawia, że warunek reguły pytania przestaje być spełniony, więc `Question`
  znika sam. Java nigdy nie usuwa `Question`.
- Usunięcie `Answer` przywraca jej `Question` i wycofuje wszystkie pytania, wywnioskowane
  odpowiedzi i rekomendacje, które **reguły** z niej wyprowadziły. Odpowiedzi wstawione przez Javę
  później zostają: „Wstecz” usuwa odpowiedzi wstawione przez Javę **od najnowszej**, po jednej.
- Odpowiedzi wywnioskowane przez reguły są wstawiane przez
  `insertLogical(new Answer("x", Arrays.asList("v")))`.
- Wyjątek: pętla „No, not really” w `generic.drl`. Przy
  `generic_really = no_not_really` reguła usuwa wstawione przez Javę odpowiedzi `generic_really`,
  `genre` (tylko jeśli było zadane, czyli `liked_genres` ma ≥ 2 wartości) i `liked_genres`, więc
  `liked_genres` pada ponownie; `liked_mechanics` zostaje. „Wstecz” musi pomijać uchwyty
  z historii, które reguła już usunęła (`session.getObject(handle) == null`).

## Wartości odpowiedzi (warstwa sterowania)
Java odpowiada tylko na aktywne `Question`, a jej `values` są:
- niepuste (dokładnie jedna wartość przy pytaniu jednokrotnego wyboru),
- opcjami tego pytania, bez powtórzeń,
- w kolejności `Question.options`,
- opcja z `Question.exclusive` tylko samodzielnie.

Reguły na tym polegają (np. pytanie `genre` kopiuje wartości `liked_genres` jako swoje opcje).
`Engine.answer` tego pilnuje (`IllegalArgumentException`).

## Zasady pisania reguł
1. Reguła pytania ma w `when` wcześniejsze fakty `Answer` (kontekst, wym. 3) oraz
   `not Answer(question == "x")`. Sprawdzanie, czy `Question` już istnieje, nie jest potrzebne.
2. Żadnych `if` / `?:` / pętli na danych przedmiotowych w `then` (wym. 5).
3. Wynik tylko przez `insertLogical(new Recommendation("..."))` w regule konkluzji;
   bez `query` i bez statycznych faktów-wyników (wym. 6).
4. Fakty sterujące tylko do oznaczania faz (wym. 2).
5. Odpowiedzi wielokrotnego wyboru: w `when` używamy `values contains "opcja"`.

## Profil (wym. 7, `rules/profile.drl`)
| ID | Wybór | Kiedy pada | Opcje |
|---|---|---|---|
| `liked_genres` | wielokrotny | brak odpowiedzi | `medieval_fantasy`, `supers`, `far_future`, `near_present`, `alternate_history`, `genre_doesnt_matter` |
| `liked_mechanics` | wielokrotny | jest odpowiedź na `liked_genres` | `d20`, `dice_pool`, `point_buy`, `classes`, `skills`, `simple`, `no_preference` (wykluczająca) |
| `genre` | jednokrotny | jest odpowiedź na `liked_mechanics`, a `liked_genres` ma ≥ 2 wartości | wartości z `liked_genres` |

- Gdy `liked_genres` ma **dokładnie 1** wartość (i jest odpowiedź na `liked_mechanics`), reguła
  wstawia `insertLogical(new Answer("genre", <ta wartość>))` i `genre` nie pada.
  Dotyczy to też samego `genre_doesnt_matter`.
- Przy ≥ 2 wartościach `genre_doesnt_matter` jest zwykłą opcją, więc użytkownik może ją wybrać.
- Gałęzie startują jak wcześniej: `Answer(question == "genre", values contains "supers")` itd.

## Opcje wykluczające
- `Question.exclusive` wymienia opcje, które można wybrać tylko samodzielnie (tylko przy
  wielokrotnym wyborze). Reguły pytań, które takich opcji nie mają, używają konstruktora z pól
  `@key`: `new Question(id, multiple, options)`, więc pole zostaje `null` (Java czyta je jako pustą listę).
- `liked_mechanics` oznacza `no_preference`. `Engine.answer` odrzuca ją w połączeniu z inną
  opcją; w GUI `Selection` odznacza pozostałe opcje po jej zaznaczeniu i odwrotnie.

## Wnioski z profilu (`liked_mechanics`)
Odpowiedź wywnioskowana z profilu pomija swoje pytanie. Reguła **zawsze** wymaga w `when`
odpowiedzi-rodzica (kontekst), żeby nie przeciekała do innych gałęzi. Reguła jest w pliku DRL
swojej gałęzi.

| W `liked_mechanics` | Rodzic (kontekst) | Wywnioskowana odpowiedź |
|---|---|---|
| `d20` | `supers_real_comics = no_or_other` | `supers_like_d20 = yes` |
| `point_buy` | `supers_like_d20 = no` | `supers_point_buy = yes` |
| `d20` i nie `simple` | `np_spies_school = new` | `np_d20_lite = full_d20` |
| `d20` i `simple` | `np_spies_school = new` | `np_d20_lite = lite` |
| `skills` | `mf_races_as_classes = only_two_classes` | `mf_tt_skills = yes` |
| `simple` | `mf_odd_mechanics = no` | `mf_splatbooks = make_it_simple` |
| `dice_pool` | `mf_career_path = good_idea` | `mf_dice_pools = yes` |
| `classes` | `mf_setting = neither` | `mf_hybridize = yes` |
| `point_buy` i nie `classes` | `mf_setting = neither` | `mf_hybridize = no` |
| `dice_pool` i nie `d20` | `supers_real_comics = dc` | `supers_dc = d6_pool` |
| `d20` i nie `dice_pool` | `supers_real_comics = dc` | `supers_dc = modified_d20` |

## Liście z kilkoma ścieżkami
Jeden system, do którego prowadzi kilka ścieżek, ma jedną regułę `Recommendation` z `or` w `when`:
`gurps`, `icons`, `rifts`, `warhammer_40k`, `fantasy_hero`, `rolemaster`.
Pytanie `alt_supernatural_or_pulp` ma dwóch rodziców z różnych gałęzi:
`alt_system_base = fate` (`alternate_history.drl`) i `generic_niche = supernatural_or_pulp` (`generic.drl`).

## Warstwa sterowania (`Engine`)
- `Engine` obsługuje jedną `KieSession`: `state()` (`QUESTION` / `RESULT` / `NO_SOLUTION`), `question()`,
  `recommendations()`, `answer(values)`, `canGoBack()`, `back()`, `restart()`.
- `answered()` zwraca żywe odpowiedzi wstawione przez Javę, od najstarszej (ścieżka odpowiedzi w GUI);
  odpowiedzi usuniętych przez regułę nie ma na liście, wywnioskowanych nie ma nigdy.
- Czyta `Question` / `Recommendation` przez `getFactType` + `ClassObjectFilter` (bez `query`),
  wstawia tylko fakty `Answer` i nigdy nie usuwa `Question`. W Javie nie ma wiedzy dziedzinowej.
- „Wstecz” usuwa najnowszą **żywą** odpowiedź wstawioną przez Javę, po jednej; uchwyty, które
  reguła już usunęła, są pomijane. Nie ma skoku do starszego pytania.
- `NO_SOLUTION` (brak pytania i brak wyniku) to stan dla interfejsu, a nie wyjątek.
- Restart = nowa `KieSession`.
- `Main` uruchamia GUI w JavaFX; nie dziedziczy po `Application`. `ConsoleMain` to wersja
  konsolowa: przy wielokrotnym wyborze numery po przecinku, `b` = wstecz. Błędne dane są
  odrzucane i pytanie pada ponownie. Wszystkie teksty bierze z `Messages` (klucze `ui.console.*`);
  domyślnie po polsku, argument `en` przełącza na angielski.
