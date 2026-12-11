package com.example.myapplication.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object Fmt {
    private val locale = Locale.forLanguageTag("pl-PL")
    private val symbols = DecimalFormatSymbols(locale).apply {
        groupingSeparator = '\u00A0'
        decimalSeparator = ','
    }

    private fun df(pattern: String) = DecimalFormat(pattern, symbols)

    private val d0 = df("#,##0")
    private val d2 = df("#,##0.00")
    private val d4 = df("#,##0.0000")
    private val d1 = df("#,##0.0")
    private val qty = df("#,##0.######")

    fun currencySymbol(code: String): String = when (code.uppercase()) {
        "PLN" -> "zł"
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        "CHF" -> "CHF"
        else -> code
    }

    fun num(v: Double?, decimals: Int = 2): String {
        if (v == null || v.isNaN()) return "—"
        return when (decimals) {
            0 -> d0.format(v)
            1 -> d1.format(v)
            4 -> d4.format(v)
            else -> d2.format(v)
        }
    }

    fun price(v: Double?): String {
        if (v == null || v.isNaN()) return "—"
        return if (abs(v) < 1.0) d4.format(v) else d2.format(v)
    }

    fun money(v: Double?, currency: String): String {
        if (v == null || v.isNaN()) return "—"
        val s = currencySymbol(currency)
        return when (currency.uppercase()) {
            "USD", "GBP" -> (if (v < 0) "-" else "") + s + d2.format(abs(v))
            else -> d2.format(v) + "\u00A0" + s
        }
    }

    fun signedMoney(v: Double?, currency: String): String {
        if (v == null || v.isNaN()) return "—"
        return (if (v > 0) "+" else "") + money(v, currency)
    }

    fun priceIn(v: Double?, currency: String): String {
        if (v == null || v.isNaN()) return "—"
        return price(v) + "\u00A0" + currency.uppercase()
    }

    /** Ratio 0.0523 -> "5,23%". */
    fun pct(ratio: Double?, decimals: Int = 2): String {
        if (ratio == null || ratio.isNaN() || ratio.isInfinite()) return "—"
        return num(ratio * 100, decimals) + "%"
    }

    fun signedPct(ratio: Double?, decimals: Int = 2): String {
        if (ratio == null || ratio.isNaN() || ratio.isInfinite()) return "—"
        return (if (ratio > 0) "+" else "") + pct(ratio, decimals)
    }

    /** Value already in percent (5.23 -> "+5,23%"). */
    fun signedPctPoints(points: Double?): String = signedPct(points?.div(100))

    fun quantity(v: Double): String = qty.format(v)

    fun compact(v: Double?, currency: String? = null): String {
        if (v == null || v.isNaN()) return "—"
        val a = abs(v)
        val (div, suffix) = when {
            a >= 1e12 -> 1e12 to " bln"
            a >= 1e9 -> 1e9 to " mld"
            a >= 1e6 -> 1e6 to " mln"
            a >= 1e3 -> 1e3 to " tys."
            else -> 1.0 to ""
        }
        val text = (if (div == 1.0) d0.format(v) else d1.format(v / div)) + suffix
        return if (currency != null && currency.isNotBlank()) "$text ${currencySymbol(currency)}" else text
    }

    fun ratio(v: Double?, decimals: Int = 2): String = if (v == null || v.isNaN()) "—" else num(v, decimals)

    private val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
    private val dateTimeFmt = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", locale)
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", locale)
    private val shortDateFmt = DateTimeFormatter.ofPattern("d MMM", locale)
    private val monthYearFmt = DateTimeFormatter.ofPattern("MMM yy", locale)

    private fun zoned(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())

    fun date(ms: Long): String = dateFmt.format(zoned(ms))
    fun dateTime(ms: Long): String = dateTimeFmt.format(zoned(ms))
    fun time(ms: Long): String = timeFmt.format(zoned(ms))
    fun shortDate(ms: Long): String = shortDateFmt.format(zoned(ms))
    fun monthYear(ms: Long): String = monthYearFmt.format(zoned(ms))

    /** Parses user input like "1 234,5" or "1234.5". */
    fun parse(input: String): Double? =
        input.replace("\u00A0", "").replace(" ", "").replace(',', '.').toDoubleOrNull()
}
