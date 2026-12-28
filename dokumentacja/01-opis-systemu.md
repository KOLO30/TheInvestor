# Opis systemu

## Problem i cel

Młodzi ludzie, którzy chcą zacząć inwestować, uczą się zwykle na prawdziwych pieniądzach
albo z teorii. The Investor pozwala ćwiczyć na wirtualnym kapitale, ale na rzeczywistych
notowaniach i z kosztami zbliżonymi do prawdziwego brokera (prowizja, przewalutowanie).

## Zakres

W zakresie:

- przegląd rynków (Polska, USA, Europa, ETF-y, kryptowaluty, indeksy) i wyszukiwarka,
- karta instrumentu: wykres, analiza techniczna, fundamentalna i ryzyka,
- zlecenia kupna i sprzedaży z prowizją i opłatą za przewalutowanie,
- portfel, historia transakcji, wartość konta w czasie,
- nagrody, odznaki, wyzwania dnia, lekcje z quizami,
- tryb przeglądania bez zakładania konta symulatora.

Poza zakresem: prawdziwe pieniądze i płatności, konta w chmurze, ranking graczy,
wiadomości giełdowe, wersja na iOS.

## Aktorzy

| Aktor | Rodzaj | Rola |
|---|---|---|
| Gość | główny | przegląda rynki, analizy i lekcje bez konta symulatora |
| Inwestor | główny | ma konto symulatora, składa zlecenia, odbiera nagrody |
| Yahoo Finance | wspierający, system | dostarcza notowania, historię cen i dane spółek |
| NBP API | wspierający, system | dostarcza średnie kursy walut |

## Moduły i funkcjonalności

| Moduł | Funkcjonalności |
|---|---|
| Rynki | przegląd kategorii, wyszukiwanie, lista obserwowanych |
| Instrument | wykres 1D–MAX, analiza techniczna, fundamenty, ryzyko |
| Handel | założenie konta symulatora, zlecenie z kosztami, reset konta |
| Portfel | wartość konta, pozycje, historia, struktura portfela |
| Grywalizacja | nagroda za serię logowań, wyzwania dnia, odznaki, poziomy |
| Akademia | lekcje z quizem, słowniczek pojęć |
| Ustawienia i prawo | regulamin, zastrzeżenia, motyw, usunięcie danych |
