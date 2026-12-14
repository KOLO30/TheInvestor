package com.example.myapplication.domain.learn

data class QuizQuestion(val question: String, val options: List<String>, val correct: Int, val explanation: String)

data class Lesson(
    val id: String,
    val emoji: String,
    val title: String,
    val subtitle: String,
    val minutes: Int,
    val sections: List<Pair<String, String>>,
    val quiz: List<QuizQuestion>,
    val xp: Int = 40,
    val rewardPln: Double = 100.0,
)

object Academy {
    val lessons = listOf(
        Lesson(
            id = "basics", emoji = "🏛️", title = "Giełda i akcje", subtitle = "Co właściwie kupujesz?", minutes = 4,
            sections = listOf(
                "Czym jest akcja?" to "Akcja to mały kawałek firmy. Gdy kupujesz akcję np. CD Projektu, stajesz się współwłaścicielem tej spółki. Jeśli firma rośnie i zarabia coraz więcej, rośnie zwykle także wartość Twojego kawałka.",
                "Czym jest giełda?" to "Giełda (np. GPW w Warszawie czy NASDAQ w Nowym Jorku) to miejsce, gdzie kupujący spotykają się ze sprzedającymi. Cena akcji wynika z popytu i podaży — jeśli więcej osób chce kupić niż sprzedać, cena rośnie.",
                "Jak się zarabia?" to "Na dwa sposoby: (1) wzrost ceny — kupujesz taniej, sprzedajesz drożej, (2) dywidendy — część zysku, którą spółka wypłaca akcjonariuszom.",
                "Ryzyko" to "Cena może też spaść — nawet mocno. Dlatego inwestuje się pieniądze, których nie potrzebujesz w najbliższym czasie, i nie wkłada się wszystkiego w jedną spółkę.",
            ),
            quiz = listOf(
                QuizQuestion("Kupując akcję, stajesz się…", listOf("Pożyczkodawcą firmy", "Współwłaścicielem firmy", "Pracownikiem firmy"), 1, "Akcja to udział we własności spółki."),
                QuizQuestion("Dywidenda to…", listOf("Opłata za zakup akcji", "Część zysku wypłacana akcjonariuszom", "Podatek giełdowy"), 1, "Spółki dzielą się zyskiem z właścicielami w formie dywidendy."),
                QuizQuestion("Co najczęściej powoduje wzrost ceny akcji?", listOf("Większy popyt niż podaż", "Decyzja giełdy", "Pora dnia"), 0, "Cena rośnie, gdy chętnych do kupna jest więcej niż do sprzedaży."),
            ),
        ),
        Lesson(
            id = "charts", emoji = "🕯️", title = "Jak czytać wykres", subtitle = "Linie, świece i wolumen", minutes = 5,
            sections = listOf(
                "Wykres liniowy" to "Łączy ceny zamknięcia z kolejnych okresów. Świetny, by szybko zobaczyć trend: rosnący, malejący lub boczny.",
                "Świece japońskie" to "Każda świeca pokazuje 4 ceny: otwarcia, zamknięcia, najwyższą i najniższą. Zielona świeca: zamknięcie wyżej niż otwarcie (wzrost). Czerwona: spadek. Cienkie „knoty” pokazują skrajne ceny.",
                "Wolumen" to "Słupki pod wykresem pokazują, ile akcji zmieniło właściciela. Duży ruch ceny przy dużym wolumenie jest bardziej „wiarygodny” niż przy małym.",
                "Interwał" to "Ten sam walor może wyglądać inaczej na wykresie 1-dniowym i 5-letnim. Długi termin pokazuje kierunek, krótki — szum. Zawsze patrz na kilka zakresów.",
            ),
            quiz = listOf(
                QuizQuestion("Zielona świeca oznacza, że…", listOf("Cena zamknięcia > cena otwarcia", "Wolumen był duży", "Spółka wypłaciła dywidendę"), 0, "Zielona (wzrostowa) świeca zamyka się wyżej, niż się otworzyła."),
                QuizQuestion("Co pokazuje knot świecy?", listOf("Prowizję", "Najwyższą i najniższą cenę w okresie", "Liczbę transakcji"), 1, "Knoty to skrajne ceny w danym okresie."),
                QuizQuestion("Wolumen to…", listOf("Liczba akcji, które zmieniły właściciela", "Wartość spółki", "Zmienność ceny"), 0, "Wolumen mierzy aktywność handlu."),
            ),
        ),
        Lesson(
            id = "risk", emoji = "🛡️", title = "Ryzyko i zmienność", subtitle = "Zmienność, beta, obsunięcie", minutes = 6,
            sections = listOf(
                "Zmienność" to "Zmienność (odchylenie standardowe) mówi, jak mocno cena „skacze”. Spółka ze zmiennością 40% rocznie jest dużo bardziej ryzykowna niż taka z 15%.",
                "Maksymalne obsunięcie" to "Max drawdown to największy spadek od szczytu do dołka. Jeśli wynosi -60%, ktoś, kto kupił na szczycie, w pewnym momencie stracił 60%. To bardzo obrazowa miara bólu inwestora.",
                "Beta" to "Beta porównuje walor z całym rynkiem (indeksem). Beta 1,5 oznacza, że gdy rynek spada o 10%, ten walor zwykle spada ok. 15%. Beta poniżej 1 — walor bardziej „spokojny” od rynku.",
                "Skala ryzyka 1–7" to "W Unii Europejskiej fundusze opisuje się skalą SRRI od 1 (bardzo niskie ryzyko) do 7 (bardzo wysokie), liczoną na podstawie zmienności. W aplikacji liczymy ją dla każdego waloru.",
                "Wskaźnik Sharpe’a" to "Pokazuje, ile zysku dostajesz za każdą jednostkę ryzyka. Powyżej 1 — dobrze, powyżej 2 — bardzo dobrze, poniżej 0 — inwestycja przegrywała z bezpieczną lokatą.",
            ),
            quiz = listOf(
                QuizQuestion("Beta = 2 oznacza, że walor…", listOf("Rusza się zwykle 2× mocniej niż rynek", "Jest 2× tańszy", "Wypłaca 2% dywidendy"), 0, "Beta mierzy wrażliwość na ruchy rynku."),
                QuizQuestion("Max drawdown -50% oznacza…", listOf("Spółka straciła połowę klientów", "Największy spadek od szczytu wyniósł 50%", "Połowa dni była spadkowa"), 1, "To największe obsunięcie wartości od szczytu."),
                QuizQuestion("Który walor jest bardziej ryzykowny?", listOf("Zmienność 12%", "Zmienność 45%", "Nie da się ocenić"), 1, "Wyższa zmienność = większe wahania = wyższe ryzyko."),
            ),
        ),
        Lesson(
            id = "diversification", emoji = "🧺", title = "Dywersyfikacja i ETF", subtitle = "Jak nie stracić wszystkiego", minutes = 4,
            sections = listOf(
                "Nie wszystkie jajka w jednym koszyku" to "Jeśli masz jedną spółkę, a ta zbankrutuje — tracisz wszystko. Jeśli masz 20 spółek z różnych branż i krajów, problem jednej zabolał tylko trochę.",
                "Korelacja" to "Walory, które poruszają się podobnie (wysoka korelacja), słabo się nawzajem chronią. Najlepiej łączyć walory o różnym zachowaniu, np. akcje z różnych krajów.",
                "ETF" to "ETF to fundusz notowany na giełdzie, który kupuje cały koszyk spółek — np. 500 największych firm z USA (S&P 500). Jedną transakcją dywersyfikujesz portfel.",
                "TER" to "Roczny koszt ETF-u (TER) to zwykle 0,05–0,5%. Niskie koszty mają ogromne znaczenie w długim terminie.",
            ),
            quiz = listOf(
                QuizQuestion("ETF na S&P 500 to…", listOf("Jedna spółka z USA", "Koszyk 500 dużych spółek z USA", "Kryptowaluta"), 1, "ETF odwzorowuje indeks złożony z wielu spółek."),
                QuizQuestion("Dywersyfikacja służy do…", listOf("Zwiększania prowizji", "Zmniejszania ryzyka", "Gwarantowania zysku"), 1, "Rozproszenie zmniejsza ryzyko pojedynczej spółki, ale nie gwarantuje zysku."),
                QuizQuestion("TER oznacza…", listOf("Roczny koszt funduszu", "Podatek od zysków", "Cenę jednostki"), 0, "Total Expense Ratio to roczne koszty zarządzania funduszem."),
            ),
        ),
        Lesson(
            id = "valuation", emoji = "🏷️", title = "Czy spółka jest droga?", subtitle = "C/Z, C/WK, EV/EBITDA", minutes = 6,
            sections = listOf(
                "C/Z (P/E)" to "Cena / zysk na akcję. Mówi, ile lat zysków (przy obecnym poziomie) płacisz za spółkę. C/Z = 10 — relatywnie tanio, C/Z = 50 — rynek oczekuje dużego wzrostu.",
                "C/WK (P/B)" to "Cena / wartość księgowa. Porównuje cenę z majątkiem netto firmy. Banki często mają C/WK ok. 1, spółki technologiczne dużo więcej.",
                "EV/EBITDA" to "Wartość firmy łącznie z długiem podzielona przez zysk operacyjny przed amortyzacją. Lepiej porównuje firmy o różnym zadłużeniu.",
                "Porównuj w branży" to "Wskaźniki mają sens tylko w porównaniu: z historią spółki i z konkurentami z tej samej branży. C/Z 25 może być tanie dla firmy technologicznej i drogie dla banku.",
            ),
            quiz = listOf(
                QuizQuestion("C/Z = 8 przy średniej w branży 20 sugeruje, że spółka jest…", listOf("Relatywnie tania", "Relatywnie droga", "Bankrutem"), 0, "Niski C/Z w porównaniu z branżą sugeruje niską wycenę (ale sprawdź, dlaczego!)."),
                QuizQuestion("C/WK porównuje cenę z…", listOf("Przychodami", "Majątkiem netto (kapitałem własnym)", "Dywidendą"), 1, "Wartość księgowa to aktywa minus zobowiązania."),
                QuizQuestion("Wskaźniki wyceny najlepiej…", listOf("Porównywać w obrębie branży", "Porównywać między dowolnymi spółkami", "Ignorować"), 0, "Różne branże mają różne typowe poziomy wskaźników."),
            ),
        ),
        Lesson(
            id = "balance", emoji = "⚖️", title = "Bilans i wyniki", subtitle = "Aktywa, zobowiązania, zysk", minutes = 6,
            sections = listOf(
                "Bilans" to "Pokazuje, co firma ma (aktywa) i skąd to ma (zobowiązania + kapitał własny). Zawsze: Aktywa = Zobowiązania + Kapitał własny.",
                "Płynność" to "Wskaźnik bieżącej płynności = aktywa obrotowe / zobowiązania krótkoterminowe. Powyżej 1,2–1,5 zwykle oznacza, że firma spokojnie spłaci bieżące rachunki.",
                "Zadłużenie" to "Dług / kapitał własny powyżej 2 to sygnał ostrzegawczy (poza bankami, które działają inaczej). Wysoki dług zwiększa ryzyko w trudnych czasach.",
                "Rachunek zysków i strat" to "Przychody → zysk brutto → zysk operacyjny → zysk netto. Marża netto mówi, ile groszy zysku zostaje z każdej złotówki sprzedaży.",
                "Przepływy pieniężne" to "Zysk księgowy to nie gotówka! Wolne przepływy pieniężne (FCF) = gotówka z działalności minus inwestycje. To z FCF firma płaci dywidendy i spłaca dług.",
            ),
            quiz = listOf(
                QuizQuestion("Aktywa = ?", listOf("Przychody − koszty", "Zobowiązania + kapitał własny", "Zysk × 10"), 1, "To podstawowe równanie bilansu."),
                QuizQuestion("Bieżąca płynność 0,6 oznacza, że…", listOf("Firma może mieć problem ze spłatą bieżących zobowiązań", "Firma ma dużo gotówki", "Firma nie ma długu"), 0, "Aktywa obrotowe nie pokrywają zobowiązań krótkoterminowych."),
                QuizQuestion("FCF to…", listOf("Zysk netto", "Gotówka operacyjna minus nakłady inwestycyjne", "Kapitalizacja"), 1, "Wolne przepływy to realna gotówka dostępna dla właścicieli."),
            ),
        ),
        Lesson(
            id = "costs", emoji = "🧾", title = "Prowizje i waluty", subtitle = "Ukryte koszty inwestowania", minutes = 4,
            sections = listOf(
                "Prowizja" to "W aplikacji każda transakcja kosztuje 0,29% wartości (min. 5 zł). Przy zleceniu na 500 zł minimalna prowizja to aż 1% — dlatego zbyt małe zlecenia się nie opłacają.",
                "Przewalutowanie" to "Kupując akcje Apple za złotówki, bank/dom maklerski wymienia PLN na USD. Kurs jest gorszy od średniego kursu NBP o 0,5%. Płacisz to przy kupnie i przy sprzedaży.",
                "Ryzyko walutowe" to "Jeśli akcja w USD stoi w miejscu, a dolar osłabi się wobec złotego o 5%, Ty w złotówkach tracisz 5%. Waluta to dodatkowe źródło zysku albo straty.",
                "Próg rentowności" to "Kupno + sprzedaż akcji z USA za PLN to ok. 1,6% kosztów. Cena musi wzrosnąć o tyle, byś wyszedł „na zero”. Częste handlowanie bardzo obniża wynik.",
            ),
            quiz = listOf(
                QuizQuestion("Kupujesz akcje za 1000 zł. Prowizja 0,29% (min. 5 zł) wyniesie…", listOf("2,90 zł", "5,00 zł", "29 zł"), 1, "0,29% z 1000 zł to 2,90 zł, ale obowiązuje minimum 5 zł."),
                QuizQuestion("Akcja w USD bez zmian, dolar −5% wobec PLN. Twój wynik w PLN:", listOf("0%", "Ok. −5%", "Ok. +5%"), 1, "Słabszy dolar = mniej złotówek za te same dolary."),
                QuizQuestion("Częste kupowanie i sprzedawanie…", listOf("Zwiększa koszty prowizji", "Jest darmowe", "Gwarantuje zysk"), 0, "Każda transakcja kosztuje — to obniża wynik."),
            ),
        ),
        Lesson(
            id = "technical", emoji = "📐", title = "Analiza techniczna", subtitle = "Średnie, RSI, MACD", minutes = 6,
            sections = listOf(
                "Średnie kroczące" to "SMA50 i SMA200 to średnie ceny z 50 i 200 sesji. Cena powyżej SMA200 = długoterminowy trend wzrostowy. Przecięcie SMA50 nad SMA200 nazywa się „złotym krzyżem”.",
                "RSI" to "Wskaźnik siły względnej (0–100). Powyżej 70 — walor może być „wykupiony” (dużo urósł w krótkim czasie), poniżej 30 — „wyprzedany”.",
                "MACD" to "Różnica dwóch średnich wykładniczych. Gdy linia MACD przecina linię sygnału od dołu — sygnał kupna, od góry — sprzedaży.",
                "Wstęgi Bollingera" to "Średnia ± 2 odchylenia standardowe. Cena przy górnej wstędze — drogo względem ostatnich tygodni, przy dolnej — tanio.",
                "Uwaga" to "Analiza techniczna nie przewiduje przyszłości z pewnością. To narzędzie do oceny nastrojów — łącz ją z analizą fundamentalną i zarządzaniem ryzykiem.",
            ),
            quiz = listOf(
                QuizQuestion("RSI = 82 sugeruje, że walor jest…", listOf("Wyprzedany", "Wykupiony", "Neutralny"), 1, "RSI powyżej 70 sugeruje wykupienie."),
                QuizQuestion("Złoty krzyż to…", listOf("SMA50 przecina SMA200 od dołu", "Cena spada o 50%", "Wypłata dywidendy"), 0, "To klasyczny sygnał zmiany trendu na wzrostowy."),
                QuizQuestion("Analiza techniczna…", listOf("Gwarantuje zysk", "Jest jednym z wielu narzędzi", "Jest zabroniona"), 1, "Żadne narzędzie nie gwarantuje zysku."),
            ),
        ),
        Lesson(
            id = "psychology", emoji = "🧠", title = "Psychologia inwestora", subtitle = "Emocje to Twój wróg", minutes = 4,
            sections = listOf(
                "FOMO" to "Strach przed tym, że coś Cię ominie, każe kupować to, co już mocno urosło. Często to moment tuż przed korektą.",
                "Panika" to "Gdy rynek spada, chce się sprzedać wszystko. Historycznie najlepsze okazje pojawiały się właśnie w czasie paniki.",
                "Plan" to "Zanim kupisz — zapisz, dlaczego kupujesz i kiedy sprzedasz (cel zysku, maksymalna strata). Trzymaj się planu.",
                "Wielkość pozycji" to "Zasada wielu profesjonalistów: nie więcej niż 5–10% portfela w jednej spółce i ryzykuj tylko tyle, ile możesz spokojnie stracić.",
            ),
            quiz = listOf(
                QuizQuestion("FOMO to…", listOf("Strach przed przegapieniem okazji", "Rodzaj zlecenia", "Wskaźnik techniczny"), 0, "Fear Of Missing Out."),
                QuizQuestion("Rozsądny maksymalny udział jednej spółki w portfelu to zwykle…", listOf("5–10%", "50%", "100%"), 0, "Mniejsze pozycje ograniczają ryzyko."),
                QuizQuestion("Najlepiej przed zakupem…", listOf("Zapisać plan i powody zakupu", "Kupić jak najszybciej", "Zapytać kolegę"), 0, "Plan chroni przed emocjami."),
            ),
        ),
        Lesson(
            id = "compound", emoji = "⏳", title = "Procent składany", subtitle = "Czas to Twój największy atut", minutes = 3,
            sections = listOf(
                "Magia procentu składanego" to "Zysk zarabia na kolejny zysk. 1000 zł przy 8% rocznie to po 10 latach ok. 2159 zł, po 30 latach — ponad 10 000 zł.",
                "Zacznij wcześnie" to "Osoba, która zacznie inwestować w wieku 15 lat, ma ogromną przewagę nad kimś, kto zacznie w wieku 35 lat — nawet jeśli odkłada mniej.",
                "Regularność" to "Regularne wpłaty (np. co miesiąc) uśredniają cenę zakupu i budują nawyk. To strategia DCA — Dollar Cost Averaging.",
            ),
            quiz = listOf(
                QuizQuestion("Procent składany polega na…", listOf("Zarabianiu odsetek od odsetek", "Płaceniu podwójnej prowizji", "Dzieleniu akcji"), 0, "Zyski są reinwestowane i same zarabiają."),
                QuizQuestion("Co ma największy wpływ na efekt procentu składanego?", listOf("Czas", "Kolor wykresu", "Nazwa spółki"), 0, "Im dłużej, tym silniejszy efekt."),
                QuizQuestion("DCA to…", listOf("Regularne inwestowanie stałej kwoty", "Kupno za cały kapitał naraz", "Rodzaj kryptowaluty"), 0, "Uśrednianie ceny zakupu przez regularne wpłaty."),
            ),
        ),
    )

    fun byId(id: String) = lessons.firstOrNull { it.id == id }
}

data class GlossaryEntry(val term: String, val definition: String, val howToRead: String? = null)

object Glossary {
    val entries: Map<String, GlossaryEntry> = linkedMapOf(
        "market_cap" to GlossaryEntry("Kapitalizacja", "Wartość wszystkich akcji spółki: cena × liczba akcji.", "Duże spółki (> 10 mld USD) są zwykle stabilniejsze od małych."),
        "pe" to GlossaryEntry("C/Z (P/E)", "Cena akcji podzielona przez roczny zysk na akcję.", "Poniżej 10 — tanio, 10–25 — typowo, powyżej 25 — rynek oczekuje szybkiego wzrostu. Porównuj w branży."),
        "forward_pe" to GlossaryEntry("Prognozowane C/Z", "C/Z liczone na podstawie prognoz zysku analityków na kolejny rok.", "Niższe od bieżącego C/Z oznacza oczekiwany wzrost zysków."),
        "pb" to GlossaryEntry("C/WK (P/B)", "Cena akcji podzielona przez wartość księgową (kapitał własny) na akcję.", "Poniżej 1 — rynek wycenia spółkę poniżej majątku netto."),
        "ps" to GlossaryEntry("C/P (P/S)", "Kapitalizacja podzielona przez roczne przychody.", "Przydatne dla spółek, które jeszcze nie mają zysku."),
        "peg" to GlossaryEntry("PEG", "C/Z podzielone przez tempo wzrostu zysków.", "Około 1 — wycena adekwatna do wzrostu, poniżej 1 — potencjalnie tanio."),
        "ev_ebitda" to GlossaryEntry("EV/EBITDA", "Wartość przedsiębiorstwa (z długiem) / zysk operacyjny przed amortyzacją.", "Poniżej 8 — zwykle tanio, powyżej 15 — drogo."),
        "eps" to GlossaryEntry("EPS", "Zysk netto przypadający na jedną akcję.", "Rosnący EPS przez lata to bardzo dobry znak."),
        "dividend_yield" to GlossaryEntry("Stopa dywidendy", "Roczna dywidenda jako % ceny akcji.", "2–6% to typowy przedział dla spółek dywidendowych."),
        "payout" to GlossaryEntry("Wskaźnik wypłaty", "Jaka część zysku idzie na dywidendę.", "Powyżej 100% — spółka płaci więcej, niż zarabia (to nie może trwać wiecznie)."),
        "roe" to GlossaryEntry("ROE", "Zwrot z kapitału własnego: zysk netto / kapitał własny.", "Powyżej 15% — bardzo dobrze, poniżej 5% — słabo."),
        "roa" to GlossaryEntry("ROA", "Zwrot z aktywów: zysk netto / aktywa.", "Powyżej 5% — dobrze (banki mają naturalnie ok. 1%)."),
        "gross_margin" to GlossaryEntry("Marża brutto", "Jaka część przychodów zostaje po kosztach wytworzenia.", "Wysoka marża brutto świadczy o sile marki lub technologii."),
        "operating_margin" to GlossaryEntry("Marża operacyjna", "Zysk operacyjny / przychody.", "Powyżej 15% — bardzo dobrze."),
        "net_margin" to GlossaryEntry("Marża netto", "Zysk netto / przychody — ile groszy zysku z każdej złotówki sprzedaży.", "Powyżej 10% — bardzo dobrze."),
        "current_ratio" to GlossaryEntry("Płynność bieżąca", "Aktywa obrotowe / zobowiązania krótkoterminowe.", "1,2–2 — zdrowo, poniżej 1 — możliwe problemy z płatnościami."),
        "quick_ratio" to GlossaryEntry("Płynność szybka", "Jak płynność bieżąca, ale bez zapasów.", "Powyżej 1 — bezpiecznie."),
        "debt_equity" to GlossaryEntry("Dług / kapitał", "Zadłużenie odsetkowe podzielone przez kapitał własny.", "Poniżej 0,5 — niskie zadłużenie, powyżej 2 — wysokie (nie dotyczy banków)."),
        "fcf" to GlossaryEntry("Wolne przepływy (FCF)", "Gotówka z działalności operacyjnej minus inwestycje (CAPEX).", "Dodatnie i rosnące FCF to fundament dywidend."),
        "revenue_growth" to GlossaryEntry("Dynamika przychodów", "Zmiana przychodów rok do roku.", "Powyżej 10% — szybki wzrost."),
        "volatility" to GlossaryEntry("Zmienność", "Roczne odchylenie standardowe dziennych stóp zwrotu.", "Poniżej 15% — niska, 15–30% — średnia, powyżej 40% — bardzo wysoka."),
        "beta" to GlossaryEntry("Beta", "Wrażliwość waloru na ruchy rynku (indeksu odniesienia).", "1 — jak rynek, >1 — mocniejsze wahania, <1 — spokojniej od rynku."),
        "sharpe" to GlossaryEntry("Wskaźnik Sharpe’a", "(Stopa zwrotu − stopa wolna od ryzyka) / zmienność.", "Powyżej 1 — dobrze, powyżej 2 — bardzo dobrze, poniżej 0 — słabo."),
        "sortino" to GlossaryEntry("Wskaźnik Sortino", "Jak Sharpe, ale karze tylko za spadki (zmienność „w dół”).", "Powyżej 1,5 — dobrze."),
        "max_dd" to GlossaryEntry("Maksymalne obsunięcie", "Największy spadek wartości od szczytu do dołka w badanym okresie.", "Pokazuje, ile w najgorszym momencie straciłby inwestor."),
        "var" to GlossaryEntry("VaR 95%", "Wartość zagrożona: dzienna strata, która w 95% dni nie zostanie przekroczona.", "VaR 3% oznacza, że średnio raz na 20 sesji strata będzie większa niż 3%."),
        "cvar" to GlossaryEntry("CVaR 95%", "Średnia strata w najgorszych 5% dni.", "Pokazuje, jak bolesne są złe dni."),
        "correlation" to GlossaryEntry("Korelacja", "Jak bardzo walor porusza się razem z rynkiem (−1 do 1).", "Blisko 1 — porusza się jak rynek, blisko 0 — niezależnie."),
        "alpha" to GlossaryEntry("Alfa (Jensena)", "Nadwyżka zwrotu ponad to, czego oczekiwano przy danej becie.", "Dodatnia alfa — walor radził sobie lepiej niż wynikałoby z ryzyka rynkowego."),
        "srri" to GlossaryEntry("Wskaźnik ryzyka 1–7", "Skala ryzyka używana w UE (SRRI), liczona na podstawie zmienności.", "1–2 niskie, 3–4 średnie, 5–7 wysokie ryzyko."),
        "rsi" to GlossaryEntry("RSI (14)", "Wskaźnik siły względnej z 14 sesji (0–100).", "Powyżej 70 — wykupienie, poniżej 30 — wyprzedanie."),
        "macd" to GlossaryEntry("MACD", "Różnica średnich wykładniczych EMA12 i EMA26 oraz jej średnia (sygnał).", "MACD nad sygnałem — przewaga kupujących."),
        "sma" to GlossaryEntry("Średnia krocząca (SMA)", "Średnia cena z ostatnich N sesji.", "Cena nad SMA200 — długoterminowy trend wzrostowy."),
        "bollinger" to GlossaryEntry("Wstęgi Bollingera", "Średnia 20 sesji ± 2 odchylenia standardowe.", "Wyjście poza wstęgę to ruch nietypowo silny."),
        "atr" to GlossaryEntry("ATR (14)", "Średni dzienny zakres ruchu ceny.", "Pomaga ustalić rozsądny poziom zlecenia obronnego (stop loss)."),
        "ter" to GlossaryEntry("TER", "Roczne koszty funduszu ETF jako % aktywów.", "Poniżej 0,25% — tanio."),
        "commission" to GlossaryEntry("Prowizja", "Opłata za wykonanie zlecenia: 0,29% wartości, minimum 5 zł (lub równowartość).", null),
        "fx_fee" to GlossaryEntry("Opłata za przewalutowanie", "Gdy waluta waloru różni się od waluty konta, kurs NBP jest korygowany o 0,5%.", null),
        "target" to GlossaryEntry("Cena docelowa", "Średnia z wycen analityków na najbliższe 12 miesięcy.", "To tylko prognoza — analitycy często się mylą."),
    )
}
