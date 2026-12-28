# Wymagania

Priorytety według MoSCoW. Pełne kryteria akceptacji są w dokumentacji projektowej (Word).

| ID | Wymaganie | Priorytet |
|---|---|---|
| FR-01 | Użytkownik akceptuje regulamin i wybiera tryb: przeglądanie albo symulator | Must |
| FR-02 | Gość zakłada konto symulatora (pseudonim, waluta) i dostaje kapitał startowy | Must |
| FR-03 | Użytkownik przegląda i wyszukuje instrumenty, dodaje je do obserwowanych | Must |
| FR-04 | Użytkownik ogląda wykres 1D–MAX; przy krótszej historii widzi cały dostępny okres | Must |
| FR-05 | System pokazuje analizę techniczną z podsumowaniem | Should |
| FR-06 | System pokazuje wskaźniki fundamentalne i ocenę ryzyka | Should |
| FR-07 | Inwestor składa zlecenie i przed potwierdzeniem widzi wszystkie koszty | Must |
| FR-08 | Inwestor przegląda portfel, wynik i historię transakcji | Must |
| FR-09 | System nagradza serię logowań, wyzwania i odznaki | Should |
| FR-10 | Użytkownik przechodzi lekcje zakończone quizem | Could |
| FR-11 | Inwestor restartuje konto, zachowując poziom i odznaki | Should |
| FR-12 | Użytkownik usuwa wszystkie dane z telefonu | Must |
| NFR-01 | Wydajność: notowania buforowane 30 s, wykresy dzienne 10 min | Should |
| NFR-02 | Prywatność: dane użytkownika nie opuszczają telefonu | Must |
| NFR-03 | Niezawodność: stan konta zapisywany po każdej zmianie | Must |
| NFR-04 | Użyteczność: każdy wskaźnik ma objaśnienie | Should |
| NFR-05 | Przenośność: Android 8.0 (API 26) i nowszy | Must |
| NFR-06 | Zgodność prawna: informacja, że to nie porada inwestycyjna | Must |
| NFR-07 | Utrzymywalność: testy logiki uruchamiane automatycznie w CI | Should |

## Diagram przypadków użycia

![Diagram przypadków użycia](diagramy/przypadki_uzycia.png)
