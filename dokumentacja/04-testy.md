# Testy

Testy są w `androidApp/src/test/` i używają JUnit 4. Sprawdzają logikę, która nie potrzebuje
sieci ani pamięci telefonu, więc działają szybko i za każdym razem dają ten sam wynik.
Każdy test ma budowę Arrange–Act–Assert.

| Klasa testowa | Poziom | Co sprawdza |
|---|---|---|
| `FeeCalculatorTest` | jednostkowy | prowizja minimalna i procentowa, przewalutowanie, maksymalna ilość do kupienia |
| `IndicatorsTest` | jednostkowy | SMA, EMA, RSI, MACD, wstęgi Bollingera, ATR |
| `GameRulesTest` | jednostkowy | progi poziomów, nagroda za serię logowań, wyzwania dnia |
| `ChartRangeTest` | jednostkowy | dostępne zakresy wykresu i interwał dla MAX |
| `NicknameTest` | jednostkowy | długość pseudonimu (wartości brzegowe), znaki, wulgaryzmy |
| `PortfolioValuationTest` | integracyjny | wycena portfela w dwóch walutach: stan konta, notowania i kursy razem |

Uruchomienie:

```bash
./gradlew :androidApp:testDebugUnitTest
```

Raport HTML: `androidApp/build/reports/tests/testDebugUnitTest/index.html`.
