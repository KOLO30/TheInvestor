package com.example.myapplication.domain.analytics

import com.example.myapplication.data.model.Fundamentals
import com.example.myapplication.util.Fmt

enum class Rating { GOOD, FAIR, WEAK, NONE }

data class Assessment(
    val label: String,
    val value: String,
    val rating: Rating,
    val comment: String,
    val glossaryKey: String?,
)

data class AssessmentGroup(val title: String, val items: List<Assessment>) {
    val score: Double?
        get() {
            val rated = items.filter { it.rating != Rating.NONE }
            if (rated.isEmpty()) return null
            return rated.sumOf {
                when (it.rating) {
                    Rating.GOOD -> 1.0; Rating.FAIR -> 0.5; else -> 0.0
                }
            } / rated.size
        }
}

data class FundamentalScorecard(val groups: List<AssessmentGroup>) {
    /** 0..100 */
    val overall: Int?
        get() {
            val scores = groups.mapNotNull { it.score }
            return if (scores.isEmpty()) null else (scores.average() * 100).toInt()
        }

    val verdict: String
        get() {
            val o = overall ?: return "Brak danych"
            return when {
                o >= 70 -> "Silne fundamenty"
                o >= 50 -> "Przyzwoite fundamenty"
                o >= 30 -> "Mieszane fundamenty"
                else -> "Słabe fundamenty"
            }
        }
}

object FundamentalAnalysis {

    private fun rate(v: Double?, good: (Double) -> Boolean, weak: (Double) -> Boolean) = when {
        v == null -> Rating.NONE
        good(v) -> Rating.GOOD
        weak(v) -> Rating.WEAK
        else -> Rating.FAIR
    }

    fun scorecard(f: Fundamentals, isFinancialSector: Boolean): FundamentalScorecard {
        val s = f.stats
        val h = f.health
        val groups = mutableListOf<AssessmentGroup>()

        // Valuation
        val pe = s?.trailingPE
        val valuation = listOf(
            Assessment(
                "C/Z", Fmt.ratio(pe),
                when {
                    pe == null -> Rating.NONE
                    pe <= 0 -> Rating.WEAK
                    pe < 15 -> Rating.GOOD
                    pe < 30 -> Rating.FAIR
                    else -> Rating.WEAK
                },
                when {
                    pe == null -> "Brak danych (spółka może nie mieć zysku)."
                    pe < 15 -> "Wycena niska względem zysków."
                    pe < 30 -> "Wycena umiarkowana."
                    else -> "Wycena wysoka — rynek oczekuje dużego wzrostu."
                }, "pe",
            ),
            Assessment(
                "Prognozowane C/Z", Fmt.ratio(s?.forwardPE),
                rate(s?.forwardPE, { it in 0.0..15.0 }, { it > 30 || it <= 0 }),
                if (s?.forwardPE != null && pe != null && s.forwardPE < pe) "Analitycy oczekują wzrostu zysków." else "Porównaj z bieżącym C/Z.",
                "forward_pe",
            ),
            Assessment("C/WK", Fmt.ratio(s?.priceToBook), rate(s?.priceToBook, { it in 0.0..1.5 }, { it > 5 || it < 0 }),
                "Cena względem majątku netto spółki.", "pb"),
            Assessment("EV/EBITDA", Fmt.ratio(s?.evToEbitda), rate(s?.evToEbitda, { it in 0.0..8.0 }, { it > 15 || it < 0 }),
                "Wycena łącznie z długiem.", "ev_ebitda"),
            Assessment("PEG", Fmt.ratio(s?.peg), rate(s?.peg, { it in 0.0..1.0 }, { it > 2 || it < 0 }),
                "Wycena w relacji do tempa wzrostu zysków.", "peg"),
        )
        groups += AssessmentGroup("Wycena", valuation)

        val profitability = listOf(
            Assessment("ROE", Fmt.pct(h?.roe), rate(h?.roe, { it >= 0.15 }, { it < 0.05 }), "Zwrot z kapitału właścicieli.", "roe"),
            Assessment("ROA", Fmt.pct(h?.roa),
                if (isFinancialSector) rate(h?.roa, { it >= 0.012 }, { it < 0.005 }) else rate(h?.roa, { it >= 0.07 }, { it < 0.02 }),
                if (isFinancialSector) "Dla banków typowe ROA to ok. 1%." else "Efektywność wykorzystania majątku.", "roa"),
            Assessment("Marża brutto", Fmt.pct(h?.grossMargin), rate(h?.grossMargin, { it >= 0.4 }, { it < 0.15 }), "Siła cenowa produktów.", "gross_margin"),
            Assessment("Marża operacyjna", Fmt.pct(h?.operatingMargin), rate(h?.operatingMargin, { it >= 0.15 }, { it < 0.05 }), "Rentowność podstawowej działalności.", "operating_margin"),
            Assessment("Marża netto", Fmt.pct(h?.profitMargin), rate(h?.profitMargin, { it >= 0.10 }, { it < 0.03 }), "Ile zysku zostaje z każdej złotówki sprzedaży.", "net_margin"),
        )
        groups += AssessmentGroup("Rentowność", profitability)

        val health = if (isFinancialSector) listOf(
            Assessment("Dług / kapitał", Fmt.ratio(h?.debtToEquity), Rating.NONE,
                "Dla banków i ubezpieczycieli zadłużenie ocenia się innymi miarami (współczynniki kapitałowe).", "debt_equity"),
        ) else listOf(
            Assessment("Płynność bieżąca", Fmt.ratio(h?.currentRatio), rate(h?.currentRatio, { it >= 1.5 }, { it < 1.0 }),
                "Zdolność do regulowania bieżących zobowiązań.", "current_ratio"),
            Assessment("Płynność szybka", Fmt.ratio(h?.quickRatio), rate(h?.quickRatio, { it >= 1.0 }, { it < 0.6 }),
                "Płynność bez zapasów.", "quick_ratio"),
            Assessment("Dług / kapitał", Fmt.ratio(h?.debtToEquity), rate(h?.debtToEquity, { it < 0.5 }, { it > 2.0 }),
                "Poziom zadłużenia względem kapitału.", "debt_equity"),
            Assessment("Wolne przepływy (FCF)", Fmt.compact(h?.freeCashflow), rate(h?.freeCashflow, { it > 0 }, { it < 0 }),
                "Dodatnie FCF = firma generuje gotówkę.", "fcf"),
        )
        groups += AssessmentGroup("Kondycja finansowa", health)

        val growth = listOf(
            Assessment("Dynamika przychodów r/r", Fmt.signedPct(h?.revenueGrowth), rate(h?.revenueGrowth, { it >= 0.10 }, { it < 0 }),
                "Zmiana przychodów rok do roku.", "revenue_growth"),
            Assessment("Dynamika zysków r/r", Fmt.signedPct(h?.earningsGrowth), rate(h?.earningsGrowth, { it >= 0.10 }, { it < 0 }),
                "Zmiana zysków rok do roku.", "eps"),
        )
        groups += AssessmentGroup("Wzrost", growth)

        val dy = s?.dividendYield
        val payout = s?.payoutRatio
        val dividend = listOf(
            Assessment("Stopa dywidendy", Fmt.pct(dy), if (dy == null || dy == 0.0) Rating.NONE else rate(dy, { it in 0.02..0.08 }, { it > 0.12 }),
                if (dy == null || dy == 0.0) "Spółka nie wypłaca dywidendy (reinwestuje zysk)." else "Roczna dywidenda względem ceny.", "dividend_yield"),
            Assessment("Wskaźnik wypłaty", Fmt.pct(payout), if (payout == null || payout == 0.0) Rating.NONE else rate(payout, { it in 0.0..0.7 }, { it > 1.0 }),
                if ((payout ?: 0.0) > 1.0) "Dywidenda wyższa niż zysk — może być nie do utrzymania." else "Część zysku przeznaczana na dywidendę.", "payout"),
        )
        groups += AssessmentGroup("Dywidenda", dividend)

        return FundamentalScorecard(groups.filter { g -> g.items.any { it.value != "—" } })
    }
}
