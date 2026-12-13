package com.example.myapplication.domain.analytics

import com.example.myapplication.data.model.Candle
import java.time.Instant
import java.time.ZoneOffset
import kotlin.math.pow
import kotlin.math.sqrt

data class RiskReport(
    val observations: Int,
    val periodLabel: String,
    val totalReturn: Double,
    val annualReturn: Double,
    val volatility: Double,
    val downsideDeviation: Double,
    val sharpe: Double?,
    val sortino: Double?,
    val maxDrawdown: Double,
    val maxDrawdownPeakTime: Long?,
    val maxDrawdownTroughTime: Long?,
    val currentDrawdown: Double,
    val var95: Double,
    val cvar95: Double,
    val beta: Double?,
    val correlation: Double?,
    val alpha: Double?,
    val benchmarkName: String?,
    val benchmarkReturn: Double?,
    val srri: Int,
    val bestDay: Double,
    val worstDay: Double,
    val positiveDays: Double,
    val drawdownCurve: List<Pair<Long, Double>>,
    val histogram: List<Pair<Double, Int>>,
) {
    val riskLabel: String
        get() = when (srri) {
            1 -> "Bardzo niskie"
            2 -> "Niskie"
            3 -> "Umiarkowanie niskie"
            4 -> "Umiarkowane"
            5 -> "Podwyższone"
            6 -> "Wysokie"
            else -> "Bardzo wysokie"
        }
}

object RiskAnalytics {

    const val RISK_FREE = 0.04

    fun srri(volatility: Double): Int = when {
        volatility < 0.005 -> 1
        volatility < 0.02 -> 2
        volatility < 0.05 -> 3
        volatility < 0.10 -> 4
        volatility < 0.15 -> 5
        volatility < 0.25 -> 6
        else -> 7
    }

    private fun day(ms: Long) = Instant.ofEpochMilli(ms).atOffset(ZoneOffset.UTC).toLocalDate().toEpochDay()

    fun returns(closes: List<Double>): List<Double> =
        closes.zipWithNext { a, b -> if (a > 0) b / a - 1 else 0.0 }

    fun mean(x: List<Double>) = if (x.isEmpty()) 0.0 else x.sum() / x.size

    fun stdev(x: List<Double>): Double {
        if (x.size < 2) return 0.0
        val m = mean(x)
        return sqrt(x.sumOf { (it - m).pow(2) } / (x.size - 1))
    }

    /**
     * @param candles daily candles (oldest first), ideally >= 1 year.
     * @param lookbackDays trading days used for the statistics (252 for equities, 365 for crypto).
     */
    fun compute(
        candles: List<Candle>,
        benchmark: List<Candle>?,
        benchmarkName: String?,
        periodsPerYear: Int,
        lookbackDays: Int = periodsPerYear,
    ): RiskReport? {
        val window = candles.takeLast(lookbackDays + 1)
        if (window.size < 30) return null
        val closes = window.map { it.close }
        val r = returns(closes)
        val ppy = periodsPerYear.toDouble()

        val totalReturn = closes.last() / closes.first() - 1
        val years = r.size / ppy
        val annualReturn = if (years > 0) (1 + totalReturn).pow(1 / years) - 1 else totalReturn
        val vol = stdev(r) * sqrt(ppy)
        val dailyRf = (1 + RISK_FREE).pow(1 / ppy) - 1
        val downside = r.map { minOf(it - dailyRf, 0.0) }
        val downsideDev = sqrt(downside.sumOf { it * it } / downside.size) * sqrt(ppy)
        val sharpe = if (vol > 0) (annualReturn - RISK_FREE) / vol else null
        val sortino = if (downsideDev > 0) (annualReturn - RISK_FREE) / downsideDev else null

        // drawdown
        var peak = closes.first()
        var peakTime = window.first().time
        var maxDd = 0.0
        var ddPeak: Long? = null
        var ddTrough: Long? = null
        val curve = ArrayList<Pair<Long, Double>>(window.size)
        window.forEach { c ->
            if (c.close > peak) {
                peak = c.close; peakTime = c.time
            }
            val dd = c.close / peak - 1
            curve += c.time to dd
            if (dd < maxDd) {
                maxDd = dd; ddPeak = peakTime; ddTrough = c.time
            }
        }

        val sorted = r.sorted()
        val idx = ((sorted.size) * 0.05).toInt().coerceIn(0, sorted.lastIndex)
        val var95 = -sorted[idx]
        val tail = sorted.take(idx + 1)
        val cvar95 = -mean(tail)

        // beta vs benchmark on common dates
        var beta: Double? = null
        var corr: Double? = null
        var alpha: Double? = null
        var benchReturn: Double? = null
        if (benchmark != null && benchmark.size > 30) {
            val bMap = benchmark.associate { day(it.time) to it.close }
            val common = window.mapNotNull { c -> bMap[day(c.time)]?.let { Triple(day(c.time), c.close, it) } }
            if (common.size > 30) {
                val ra = returns(common.map { it.second })
                val rb = returns(common.map { it.third })
                val ma = mean(ra)
                val mb = mean(rb)
                var cov = 0.0
                var varB = 0.0
                var varA = 0.0
                for (i in ra.indices) {
                    cov += (ra[i] - ma) * (rb[i] - mb)
                    varB += (rb[i] - mb).pow(2)
                    varA += (ra[i] - ma).pow(2)
                }
                if (varB > 0) beta = cov / varB
                if (varA > 0 && varB > 0) corr = cov / sqrt(varA * varB)
                val bTotal = common.last().third / common.first().third - 1
                val bYears = rb.size / 252.0
                val bAnnual = if (bYears > 0) (1 + bTotal).pow(1 / bYears) - 1 else bTotal
                benchReturn = bTotal
                beta?.let { b -> alpha = annualReturn - (RISK_FREE + b * (bAnnual - RISK_FREE)) }
            }
        }

        // histogram of daily returns in 1% bins, clamped to ±8%
        val bins = (-8..8).associateWith { 0 }.toMutableMap()
        r.forEach { v -> val b = Math.round(v * 100).toInt().coerceIn(-8, 8); bins[b] = (bins[b] ?: 0) + 1 }

        return RiskReport(
            observations = r.size,
            periodLabel = if (lookbackDays >= periodsPerYear) "ostatnie 12 mies." else "$lookbackDays sesji",
            totalReturn = totalReturn,
            annualReturn = annualReturn,
            volatility = vol,
            downsideDeviation = downsideDev,
            sharpe = sharpe,
            sortino = sortino,
            maxDrawdown = maxDd,
            maxDrawdownPeakTime = ddPeak,
            maxDrawdownTroughTime = ddTrough,
            currentDrawdown = curve.last().second,
            var95 = var95,
            cvar95 = cvar95,
            beta = beta,
            correlation = corr,
            alpha = alpha,
            benchmarkName = benchmarkName,
            benchmarkReturn = benchReturn,
            srri = srri(vol),
            bestDay = r.maxOrNull() ?: 0.0,
            worstDay = r.minOrNull() ?: 0.0,
            positiveDays = r.count { it > 0 }.toDouble() / r.size,
            drawdownCurve = curve,
            histogram = bins.entries.sortedBy { it.key }.map { it.key / 100.0 to it.value },
        )
    }
}
