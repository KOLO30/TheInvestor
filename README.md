# The Investor

Edukacyjny symulator inwestowania na Androida. Dostajesz ok. 50 000 zł wirtualnego kapitału i handlujesz
na prawdziwych notowaniach akcji, ETF-ów i kryptowalut. Aplikacja uczy, jak czytać wykresy, wskaźniki
i sprawozdania finansowe oraz ile kosztują prowizje i przewalutowanie.

> **To nie jest porada inwestycyjna.** Pieniądze w aplikacji są wirtualne. Żadne treści, sygnały ani oceny
> nie są rekomendacją kupna lub sprzedaży instrumentów finansowych.

Projekt na przedmiot Inżynieria oprogramowania. Aplikacja nie jest publikowana w sklepie.

## Funkcje

- **Rynki:** spółki z Polski, USA i Europy, ETF-y, kryptowaluty i indeksy; wyszukiwarka i lista obserwowanych.
- **Karta waloru:** wykres liniowy lub świecowy (1D–MAX), przegląd, ryzyko (zmienność, Sharpe, beta, maks. obsunięcie),
  analiza fundamentalna i techniczna (SMA, RSI, MACD, wstęgi Bollingera, ATR), sprawozdania finansowe.
- **Handel:** zlecenia kupna i sprzedaży z prowizją 0,29% (min. 5 zł) i opłatą za przewalutowanie 0,5%,
  widocznymi przed potwierdzeniem.
- **Portfel:** wartość konta w czasie, zysk/strata, podział według klasy aktywów, regionu i waluty.
- **Grywalizacja:** poziomy i XP, seria logowań z nagrodami, wyzwania dnia, odznaki.
- **Nauka:** lekcje z quizami i słowniczek pojęć.
- **Tryb przeglądania:** notowania i analizy bez zakładania portfela.
- Motyw ciemny, jasny lub systemowy; kursy walut NBP.

Wszystkie dane użytkownika są zapisywane tylko na telefonie (DataStore). Aplikacja nie ma kont ani serwera.

## Źródła danych

| Źródło | Do czego |
|---|---|
| Yahoo Finance | notowania, wykresy, dane fundamentalne, opinie analityków |
| NBP (tabela A) | kursy walut do przeliczeń |

API Yahoo Finance jest nieoficjalne, więc dane mogą być opóźnione, a format odpowiedzi może się zmienić.
Żadne klucze API nie są potrzebne.

## Technologie

Kotlin, Jetpack Compose (Material 3), Navigation Compose, Coroutines i Flow, OkHttp, kotlinx.serialization,
DataStore. Wykresy są rysowane własnym kodem na `Canvas`. Zależności są składane ręcznie w `AppContainer`.

## Struktura

```
androidApp/src/main/kotlin/com/example/myapplication/
  data/      sieć (Yahoo, NBP), repozytoria, modele, ustawienia
  domain/    handel i opłaty, analizy (ryzyko, technika, fundamenty), grywalizacja, lekcje
  di/        AppContainer, SessionManager
  legal/     regulamin, polityka prywatności, zastrzeżenia, walidacja pseudonimu
  ui/        ekrany, komponenty, motyw
androidApp/src/test/   testy jednostkowe
docs/                  regulamin i polityka prywatności w HTML
```

## Uruchomienie

Wymagania: Android Studio (lub JDK 17+) i Android SDK. Minimalny Android: 8.0 (API 26).

```bash
./gradlew :androidApp:assembleDebug        # APK: androidApp/build/outputs/apk/debug/
./gradlew :androidApp:installDebug         # instalacja na podłączonym telefonie lub emulatorze
```

Na Windows użyj `gradlew.bat`. Można też otworzyć projekt w Android Studio i uruchomić konfigurację `androidApp`.

## Testy

```bash
./gradlew :androidApp:testDebugUnitTest
```

Testy jednostkowe (JUnit 4) sprawdzają prowizje i maksymalną liczbę jednostek do kupienia, wskaźniki techniczne,
poziomy i nagrody dzienne, dostępność zakresów wykresu oraz walidację pseudonimu. Test integracyjny
`PortfolioValuationTest` sprawdza wycenę całego portfela w dwóch walutach.

## Dokumentacja

Dokumentacja techniczna jest w katalogu `dokumentacja/` (Markdown, MkDocs), a diagramy UML jako kod PlantUML
w `dokumentacja/diagramy/`.

```bash
pip install mkdocs
mkdocs serve           # podgląd na http://127.0.0.1:8000
mkdocs build --strict  # strona w katalogu site/
```

## CI

GitHub Actions (`.github/workflows/ci.yml`) przy każdym wysłaniu zmian do `main` i przy każdym pull requeście
uruchamia testy jednostkowe i buduje dokumentację. Raport z testów i zbudowana strona są dostępne jako artefakty.

## Licencja i dane

Kod jest projektem studenckim. Dane rynkowe należą do ich dostawców i są używane wyłącznie w celach edukacyjnych.
