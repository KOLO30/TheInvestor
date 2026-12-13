package com.example.myapplication.domain.analytics

import com.example.myapplication.data.model.Candle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

/** Describes the direction of indicator readings — deliberately not phrased as a buy/sell instruction. */
enum class Verdict(val label: String, val emoji: String, val headline: String) {
    BUY("Pozytywny", "🚀", "Rakieta — przewaga sygnałów pozytywnych"),
    NEUTRAL("Neutralny", "⚖️", "Równowaga sygnałów"),
    SELL("Negatywny", "🤿", "Nurkowanie — przewaga sygnałów negatywnych");

    val short: String get() = "$emoji $label"
}

data class Signal(val name: String, val value: String, val verdict: Verdict, val comment: String, val glossaryKey: String?)

data class TechnicalReport(
    val price: Double,
    val sma20: Double?,
    val sma50: Double?,
    val sma200: Double?,
    val rsi14: Double?,
    val macd: Double?,
    val macdSignal: Double?,
    val macdHist: Double?,
    val bbUpper: Double?,
    val bbLower: Double?,
    val atr14: Double?,
    val change1m: Double?,
    val change3m: Double?,
    val change6m: Double?,
    val change1y: Double?,
    val signals: List<Signal>,
    val buyCount: Int,
    val sellCount: Int,
    val neutralCount: Int,
    val summary: Verdict,
    val rsiSeries: List<Double?>,
    val macdSeries: List<Double?>,
    val macdSignalSeries: List<Double?>,
    val macdHistSeries: List<Double?>,
    val times: List<Long>,
)

object Indicators {

    fun sma(values: List<Double>, n: Int): List<Double?> {
        val out = ArrayList<Double?>(values.size)
        var sum = 0.0
        for (i in values.indices) {
            sum += values[i]
            if (i >= n) sum -= values[i - n]
            out += if (i >= n - 1) sum / n else null
        }
        return out
    }

    fun ema(values: List<Double>, n: Int): List<Double?> {
        val out = ArrayList<Double?>(values.size)
        if (values.size < n) return values.map { null }
        val k = 2.0 / (n + 1)
        var prev = values.take(n).average()
        for (i in values.indices) {
            when {
                i < n - 1 -> out += null
                i == n - 1 -> out += prev
                else -> {
                    prev = values[i] * k + prev * (1 - k); out += prev
                }
            }
        }
        return out
    }

    fun rsi(values: List<Double>, n: Int = 14): List<Double?> {
        val out = MutableList<Double?>(values.size) { null }
        if (values.size <= n) return out
        var gain = 0.0
        var loss = 0.0
        for (i in 1..n) {
            val d = values[i] - values[i - 1]
            if (d > 0) gain += d else loss -= d
        }
        gain /= n; loss /= n
        out[n] = if (loss == 0.0) 100.0 else 100 - 100 / (1 + gain / loss)
        for (i in n + 1 until values.size) {
            val d = values[i] - values[i - 1]
            gain = (gain * (n - 1) + max(d, 0.0)) / n
            loss = (loss * (n - 1) + max(-d, 0.0)) / n
            out[i] = if (loss == 0.0) 100.0 else 100 - 100 / (1 + gain / loss)
        }
        return out
    }

    data class Macd(val macd: List<Double?>, val signal: List<Double?>, val hist: List<Double?>)

    fun macd(values: List<Double>, fast: Int = 12, slow: Int = 26, sig: Int = 9): Macd {
        val ef = ema(values, fast)
        val es = ema(values, slow)
        val line = values.indices.map { i -> val a = ef[i]; val b = es[i]; if (a != null && b != null) a - b else null }
        val firstIdx = line.indexOfFirst { it != null }
        val signal = MutableList<Double?>(values.size) { null }
        if (firstIdx >= 0) {
            val sub = line.drop(firstIdx).map { it ?: 0.0 }
            ema(sub, sig).forEachIndexed { j, v -> signal[firstIdx + j] = v }
        }
        val hist = values.indices.map { i -> val m = line[i]; val s = signal[i]; if (m != null && s != null) m - s else null }
        return Macd(line, signal, hist)
    }

    data class Bands(val middle: List<Double?>, val upper: List<Double?>, val lower: List<Double?>)

    fun bollinger(values: List<Double>, n: Int = 20, k: Double = 2.0): Bands {
        val mid = sma(values, n)
        val up = ArrayList<Double?>(values.size)
        val lo = ArrayList<Double?>(values.size)
        for (i in values.indices) {
            val m = mid[i]
            if (m == null) {
                up += null; lo += null; continue
            }
            val window = values.subList(i - n + 1, i + 1)
            val sd = sqrt(window.sumOf { (it - m).pow(2) } / n)
            up += m + k * sd; lo += m - k * sd
        }
        return Bands(mid, up, lo)
    }

    fun atr(candles: List<Candle>, n: Int = 14): Double? {
        if (candles.size <= n) return null
        val tr = candles.zipWithNext { prev, c ->
            maxOf(c.high - c.low, abs(c.high - prev.close), abs(c.low - prev.close))
        }
        var atr = tr.take(n).average()
        for (i in n until tr.size) atr = (atr * (n - 1) + tr[i]) / n
        return atr
    }
}

object TechnicalAnalysis {

    private fun change(closes: List<Double>, back: Int): Double? =
        if (closes.size > back) closes.last() / closes[closes.size - 1 - back] - 1 else null

    fun compute(candles: List<Candle>): TechnicalReport? {
        if (candles.size < 30) return null
        val closes = candles.map { it.close }
        val price = closes.last()
        val sma20 = Indicators.sma(closes, 20).last()
        val sma50 = Indicators.sma(closes, 50).last()
        val sma200 = Indicators.sma(closes, 200).last()
        val sma50Series = Indicators.sma(closes, 50)
        val sma200Series = Indicators.sma(closes, 200)
        val rsiSeries = Indicators.rsi(closes)
        val rsi = rsiSeries.last()
        val m = Indicators.macd(closes)
        val bb = Indicators.bollinger(closes)
        val atr = Indicators.atr(candles)

        val signals = mutableListOf<Signal>()
        fun fmt(v: Double) = com.example.myapplication.util.Fmt.price(v)

        sma20?.let {
            signals += Signal(
                "Cena vs SMA20", fmt(it),
                if (price > it) Verdict.BUY else Verdict.SELL,
                if (price > it) "Cena powyżej średniej z 20 sesji — krótkoterminowy trend wzrostowy." else "Cena poniżej średniej z 20 sesji — krótkoterminowa słabość.",
                "sma",
            )
        }
        sma50?.let {
            signals += Signal(
                "Cena vs SMA50", fmt(it),
                if (price > it) Verdict.BUY else Verdict.SELL,
                if (price > it) "Średnioterminowy trend wzrostowy." else "Średnioterminowy trend spadkowy.",
                "sma",
            )
        }
        sma200?.let {
            signals += Signal(
                "Cena vs SMA200", fmt(it),
                if (price > it) Verdict.BUY else Verdict.SELL,
                if (price > it) "Długoterminowy trend wzrostowy (hossa dla tego waloru)." else "Długoterminowy trend spadkowy (bessa dla tego waloru).",
                "sma",
            )
        }
        if (sma50 != null && sma200 != null) {
            val prev50 = sma50Series.getOrNull(sma50Series.size - 6)
            val prev200 = sma200Series.getOrNull(sma200Series.size - 6)
            val cross = when {
                prev50 != null && prev200 != null && prev50 < prev200 && sma50 > sma200 -> "Świeży „złoty krzyż” — silny sygnał wzrostowy."
                prev50 != null && prev200 != null && prev50 > prev200 && sma50 < sma200 -> "Świeży „krzyż śmierci” — silny sygnał spadkowy."
                sma50 > sma200 -> "SMA50 nad SMA200 — układ wzrostowy."
                else -> "SMA50 pod SMA200 — układ spadkowy."
            }
            signals += Signal("SMA50 vs SMA200", if (sma50 > sma200) "nad" else "pod", if (sma50 > sma200) Verdict.BUY else Verdict.SELL, cross, "sma")
        }
        rsi?.let {
            val v = when {
                it > 70 -> Verdict.SELL
                it < 30 -> Verdict.BUY
                else -> Verdict.NEUTRAL
            }
            val c = when {
                it > 70 -> "Walor wykupiony — po silnych wzrostach możliwa korekta."
                it < 30 -> "Walor wyprzedany — po silnych spadkach możliwe odbicie."
                it > 55 -> "Przewaga kupujących, bez wykupienia."
                it < 45 -> "Przewaga sprzedających, bez wyprzedania."
                else -> "Równowaga między kupującymi a sprzedającymi."
            }
            signals += Signal("RSI (14)", com.example.myapplication.util.Fmt.num(it, 1), v, c, "rsi")
        }
        val macdNow = m.macd.last()
        val sigNow = m.signal.last()
        if (macdNow != null && sigNow != null) {
            signals += Signal(
                "MACD (12,26,9)", com.example.myapplication.util.Fmt.num(macdNow - sigNow),
                if (macdNow > sigNow) Verdict.BUY else Verdict.SELL,
                if (macdNow > sigNow) "Linia MACD nad linią sygnału — rosnący impet." else "Linia MACD pod linią sygnału — słabnący impet.",
                "macd",
            )
        }
        val up = bb.upper.last()
        val lo = bb.lower.last()
        if (up != null && lo != null) {
            val pos = if (up > lo) (price - lo) / (up - lo) else 0.5
            val v = when {
                pos > 1.0 -> Verdict.SELL
                pos < 0.0 -> Verdict.BUY
                else -> Verdict.NEUTRAL
            }
            val c = when {
                pos > 1.0 -> "Cena powyżej górnej wstęgi — ruch nietypowo silny, możliwe schłodzenie."
                pos < 0.0 -> "Cena poniżej dolnej wstęgi — ruch nietypowo słaby, możliwe odbicie."
                pos > 0.8 -> "Cena przy górnej wstędze."
                pos < 0.2 -> "Cena przy dolnej wstędze."
                else -> "Cena w środku wstęg — brak skrajności."
            }
            signals += Signal("Wstęgi Bollingera", com.example.myapplication.util.Fmt.pct(pos, 0), v, c, "bollinger")
        }
        val c3m = change(closes, 63)
        c3m?.let {
            signals += Signal(
                "Momentum 3M", com.example.myapplication.util.Fmt.signedPct(it),
                when {
                    it > 0.05 -> Verdict.BUY
                    it < -0.05 -> Verdict.SELL
                    else -> Verdict.NEUTRAL
                },
                "Zmiana ceny w ostatnich ~3 miesiącach.", null,
            )
        }

        val buys = signals.count { it.verdict == Verdict.BUY }
        val sells = signals.count { it.verdict == Verdict.SELL }
        val neutrals = signals.size - buys - sells
        val score = buys - sells
        val summary = when {
            score >= 2 -> Verdict.BUY
            score <= -2 -> Verdict.SELL
            else -> Verdict.NEUTRAL
        }

        val tail = 120
        fun <T> last(list: List<T>) = list.takeLast(tail)
        return TechnicalReport(
            price = price,
            sma20 = sma20, sma50 = sma50, sma200 = sma200,
            rsi14 = rsi,
            macd = macdNow, macdSignal = sigNow, macdHist = m.hist.last(),
            bbUpper = up, bbLower = lo,
            atr14 = atr,
            change1m = change(closes, 21),
            change3m = c3m,
            change6m = change(closes, 126),
            change1y = change(closes, 252),
            signals = signals,
            buyCount = buys, sellCount = sells, neutralCount = neutrals,
            summary = summary,
            rsiSeries = last(rsiSeries),
            macdSeries = last(m.macd),
            macdSignalSeries = last(m.signal),
            macdHistSeries = last(m.hist),
            times = last(candles.map { it.time }),
        )
    }
}
