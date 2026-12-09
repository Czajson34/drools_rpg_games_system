# Szczegółowy opis wymagań

## 1. Modularny charakter projektu

- **Separacja wiedzy oraz danych przedmiotowych od sterowania i interfejsu:** Kryterium projektowe bardzo istotne dla systemów z bazą wiedzy. Oznacza między innymi, że dane przedmiotowe nie mogą znaleźć się w warstwie interfejsu aplikacji i obok – oczywistego w tym projekcie – założenia, iż baza wiedzy jest oddzielona także od sterowania, gwarantuje wyraźny podział systemu eksperckiego na trzy główne komponenty: GUI, mechanizm wnioskowania, bazę wiedzy. Oznacza to, iż wszelkie klasy i typy obiektów przedmiotowych (również wyliczeniowe, zawierające takie informacje czy też napisy) powinny się znaleźć w kodzie plików `*.DRL`, a nie w kodzie języka Java.
- **Dodatkowe pliki zasobowe poza kodem bazy wiedzy i poza językiem interfejsu:** Jeżeli wśród elementów systemu wyróżniono także dodatkowe pliki, zawierające takie dane jak obrazy graficzne, zbiory multimedialne czy też dane niezbędne do uruchamiania aplikacji w różnych wersjach językowych, to powinny być one zdefiniowane poza kodem natywnym języka Java i poza bazą wiedzy DRL, zazwyczaj w zbiorach o innym formacie, umożliwiającym prostą edycję poza środowiskiem programowania (np. JSON, XML itp.).
- **Naruszenie tych wymagań – utrata 50% punktów.**

## 2. Ograniczone wykorzystywanie faktów sterujących

- Fakty sterujące to ta część „faktów”, która tworzona jest sztucznie jedynie w celu narzucenia bardzo ścisłej kontroli przebiegowi procesu wnioskowania. Fakty takie w rzeczywistości nie zawierają żadnych danych z dziedziny, pochodzących od użytkownika albo z procesu przetwarzania tych danych (choć mogą tak wyglądać ze względu na dobrane nazewnictwo), lecz służą jedynie uzyskaniu wybranej i z góry określonej ścieżki wnioskowania albo jej kontroli z obawy o zejście systemu z „właściwej” ścieżki wnioskowania.
- Niekiedy stosowanie takich faktów jest dopuszczalne, ale tylko tam, gdzie twórca systemu zamierza wyróżnić pewne fazy/etapy/grupy reguł w procesie wnioskowania (np. zbieranie kilku koniecznych na początku faktów o użytkowniku, zanim przejdzie do kolejnych etapów przetwarzania).
- **Naruszenie tych wymagań – utrata 20% punktów.**

## 3. Obecność kontekstu w regułach podczas dialogu z użytkownikiem

- Przebieg dialogu z użytkownikiem powinien odzwierciedlać naturę procesu wnioskowania, który opiera się na poszukiwaniu rozwiązania w pewnej przestrzeni, a nie jego ewaluacji/wyliczaniu drogą znanego z góry algorytmu. W dialogu powinny być zatem zawsze uwzględniane uzyskane dotychczas od użytkownika informacje (choć niekoniecznie wszystkie), gdyż właśnie w ten sposób w systemie regułowym realizujemy wieloetapowy proces dochodzenia do wniosków końcowych różnymi ścieżkami, a nie sekwencyjnym wykonywaniem kroków pewnego ustalonego algorytmu.
- Reguły, które odpowiadają za generowanie pytań, powinny w części warunkowej korzystać ze zgromadzonych już w pamięci roboczej faktów przedmiotowych w celu ustalenia, czy zachodzi sytuacja, w której można postawić następne pytanie użytkownikowi albo podać już znalezione rozwiązanie.
- System nie może działać w oparciu o uporządkowaną jedną sekwencję zapytań, w której przejście od jednego pytania do drugiego jest zrealizowane „na sztywno” w sposób z góry ustalony – na podobieństwo ciągu instrukcji warunkowych w innych językach programowania.
- **Naruszenie tych wymagań – utrata 20% punktów.**

## 4. Spójność i konsekwencja w reprezentacji danych przedmiotowych

- **Niezmienność postaci czy formy reprezentacji danych przedmiotowych:** w trakcie przetwarzania, przechowywania i komunikacji na styku Java ↔ Drools dane nie mogą zmieniać swej postaci czy też formy reprezentacji w sposób uniemożliwiający ich jednoznaczną identyfikację i właściwą interpretację, czyli taką, jaka wynika z treści pytań stawianych użytkownikowi i wybieranych przez niego odpowiedzi.
- **Czytelne nazwy klas i obiektów** pojawiających się w kodzie bazy wiedzy (zwłaszcza wartości opcji wyboru prezentowanych użytkownikowi) oraz zachowanie ich pierwotnego typu (oryginalne w danej dziedzinie wartości symboliczne pozostają w bazie wiedzy symbolicznymi, numeryczne – numerycznymi itd.).
- **Dodatkowe pliki zasobowe** z takimi danymi również muszą spełniać to założenie w stopniu umożliwiającym jednoznaczne powiązanie ich zawartości z danymi przedmiotowymi w regułach. Pliki zasobowe zawierające np. pełną treść pytań i odpowiedzi prezentowanych użytkownikowi (np. ze względu na zamiar tworzenia aplikacji w różnych wersjach językowych) mogą mieć formę skróconą, ale nadal powinna być ona symboliczna i w miarę możliwości czytelna; pliki takie wykorzystywać może wtedy zarówno warstwa GUI realizowana w języku Java, jak i warstwa wnioskowania realizowana w Droolsie.
- **Naruszenie wymagań – utrata 20% punktów.**

## 5. Decyzje przedmiotowe tylko w warunkach reguł

- Wszelkie dane przedmiotowe, których wartość ma znaczenie dla przebiegu procesu wnioskowania, powinny być sprawdzane w regułach bazy wiedzy wyłącznie w ich części warunkowej (pomiędzy `when` a `then`).
- **Zakaz stosowania konstrukcji sterujących do przetwarzania danych przedmiotowych:** w części wykonawczej/decyzyjnej reguły (pomiędzy `then` a `end`) nie mogą pojawić się instrukcje takie jak instrukcja warunkowa `if-else`, operator warunkowy `?:` czy inne metody obejścia tego zakazu (np. pętla `while`, która wykonuje się tylko raz), przetwarzające dane przedmiotowe w sposób mający wpływ na przebieg procesu wnioskowania.
- Zalecenie to nie dotyczy innych rodzajów danych (pozaprzedmiotowych), które mogą być w ten sposób przetwarzane w akcjach reguł.
- **Naruszenie tych wymagań – utrata 50% punktów.**

## 6. Rozwiązania końcowe to nie statyczne dane

- Rozwiązania końcowe (konkluzje) powinny być zawsze reprezentowane w postaci reguł produkcji lub też powinny być dopiero konstruowane w trakcie wnioskowania (jak np. w systemach planowania tras poprzez dokładanie fragmentów cząstkowych do rozwiązania).
- Rozwiązania, które otrzymujemy w momencie zakończenia procesu wnioskowania, nie mogą być reprezentowane w bazie wiedzy w postaci statycznych faktów (utworzonych już w stanie początkowym procesu wnioskowania).
- Do końcowej konkluzji należy dojść na drodze przeszukiwania opartego na regułach w trakcie kontekstowego dialogu z użytkownikiem.
- **Zakaz stosowania mechanizmów selekcji i projekcji rozwiązań** z pewnych przyjętych a priori zbiorów faktów początkowych, dobieranych jedynie na podstawie wartości ich atrybutów/cech podanych przez użytkownika – w Droolsie oznacza to zakaz stosowania mechanizmu `query...end` w operacjach na danych przedmiotowych. Taki sposób uzyskiwania rozwiązań oznaczałby, iż korzystamy z mechanizmów „zapytań” właściwych raczej systemom baz danych, a nie systemom z bazą wiedzy, a to nie może być przedmiotem projektu w dziedzinie takiej jak sztuczna inteligencja (przynajmniej nie naszych ;)).
- **Naruszenie tych wymagań – projekt do poprawy!**

## 7. Właściwa i naturalna forma wyboru odpowiedzi przez użytkownika na poziomie interfejsu

- Forma odpowiedzi udzielanych przez użytkownika w trakcie dialogu powinna wynikać z natury przedmiotu pytania, a nie z ograniczeń narzuconych sztucznie przez założenia przyjęte a priori (często wtedy błędnie!) przy projektowaniu aplikacji. W interfejsie powinny być zatem obecne zarówno opcje jednokrotnego, jak i wielokrotnego wyboru, o ile wymaga tego charakter pytania (a właściwie charakter udzielanych na nie odpowiedzi).
- Należy unikać rozwijanych list, gdyż ich zastosowanie jest uzasadnione tylko w przypadku bardzo dużej liczby możliwych wartości do wyboru (rzędu kilkudziesięciu).
- **Naruszenie tych wymagań – utrata 20% punktów.**

## 8. Czas realizacji

Czas przeznaczony na realizację zadania: **2 tygodnie** (każdy kolejny rozpoczęty tydzień spóźnienia – utrata 25% punktów).

## 9. Forma prezentacji projektu

- Gotowy projekt (wyeksportowany w formacie zgodnym z IDE Eclipse) należy przesłać na skrzynkę mailową prowadzącego w postaci spakowanego archiwum ZIP (sugerowana jest zmiana nazwy rozszerzenia pliku w celu ominięcia zabezpieczeń klientów/serwerów pocztowych albo używanie innego archiwizatora)

  **albo**

  przekazać link do odpowiedniego repozytorium, np. GitHuba (**preferowana forma dostarczania projektu!**).
- Projekt musi poprawnie importować się, kompilować i uruchamiać dla **Java JDK 11** oraz **Runtime Drools 7.46**. Wykorzystywanie niestandardowych bibliotek Javy jest dopuszczalne, ale muszą one znajdować się w importowanym projekcie (a jeśli są zbyt pojemne, należy podać w pliku README link do strony pobierania tych bibliotek). W celach informacyjnych warto podać również wersję środowiska Eclipse IDE, w którym realizowano projekt.
- Zwolennicy IntelliJ IDEA koniecznie powinni skorzystać z wtyczki do eksportowania projektów w formacie IDE Eclipse ;)
- Wszelkie przeciągające się problemy z importowaniem projektu będą skutkować jego odesłaniem do poprawki (proszę wystrzegać się argumentacji w stylu „...ale u mnie wszystko się kompiluje poprawnie...”).
