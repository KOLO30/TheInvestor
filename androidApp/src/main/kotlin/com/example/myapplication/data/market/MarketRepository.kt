package com.example.myapplication.data.market

import com.example.myapplication.data.model.AssetClass
import com.example.myapplication.data.model.Candle
import com.example.myapplication.data.model.ChartRange
import com.example.myapplication.data.model.PriceSeries
import com.example.myapplication.data.model.Quote
import com.example.myapplication.data.model.SearchResult
import com.example.myapplication.data.net.YChartResult
import com.example.myapplication.data.net.YahooApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.ConcurrentHashMap

class MarketRepository(private val yahoo: YahooApi) {

    private val _quotes = MutableStateFlow<Map<String, Quote>>(emptyMap())
    /** Latest known quotes for every symbol fetched so far (shared across screens). */
    val quotes: StateFlow<Map<String, Quote>> = _quotes.asStateFlow()

    private data class Cached<T>(val value: T, val at: Long)

    private val seriesCache = ConcurrentHashMap<String, Cached<PriceSeries>>()
    private val semaphore = Semaphore(6)

    suspend fun quote(symbol: String, maxAgeMs: Long = 30_000): Quote {
        _quotes.value[symbol]?.let { if (System.currentTimeMillis() - it.updatedAt < maxAgeMs) return it }
        val result = semaphore.withPermit { yahoo.chart(symbol, "1d", "5m") }
        val quote = toQuote(result)
        _quotes.update { it + (symbol to quote) }
        return quote
    }

    /** Fetches quotes in parallel; failed symbols are skipped. */
    suspend fun quotes(symbols: Collection<String>, maxAgeMs: Long = 30_000): Map<String, Quote> = coroutineScope {
        symbols.distinct().map { s -> async { runCatching { quote(s, maxAgeMs) }.getOrNull() } }
            .awaitAll()
            .filterNotNull()
            .associateBy { it.symbol }
    }

    suspend fun series(symbol: String, range: ChartRange): PriceSeries =
        cachedSeries("$symbol|${range.name}", if (range.intraday) 60_000 else 10 * 60_000) {
            val firstTrade = _quotes.value[symbol]?.firstTradeTime
            val interval = if (range == ChartRange.MAX) ChartRange.maxIntervalFor(firstTrade) else range.interval
            val primary = runCatching { toSeries(yahoo.chart(symbol, range.range, interval), range.intraday) }
            val ok = primary.getOrNull()?.takeIf { it.candles.size >= MIN_CANDLES }
            when {
                ok != null -> ok
                range.intraday -> primary.getOrThrow()
                // Too little or no data: some indices (e.g. WIG20) only have hourly candles, others are fresh listings.
                else -> hourlyAsDaily(symbol, range.days)
                    ?: runCatching { toSeries(yahoo.chart(symbol, "max", "1d"), intraday = false) }
                        .getOrNull()?.takeIf { it.candles.size >= 2 }
                    ?: primary.getOrThrow()
            }
        }

    /** Daily candles used by analytics (risk, technicals). */
    suspend fun dailyHistory(symbol: String, range: String = "2y"): PriceSeries =
        cachedSeries("$symbol|daily|$range", 30 * 60_000) {
            val daily = toSeries(yahoo.chart(symbol, range, "1d"), intraday = false)
            if (daily.candles.size >= MIN_ANALYTICS_CANDLES) daily
            else hourlyAsDaily(symbol, null)?.takeIf { it.candles.size > daily.candles.size } ?: daily
        }

    /** Yahoo keeps hourly candles for ~2 years; merged into daily ones they replace a missing daily history. */
    private suspend fun hourlyAsDaily(symbol: String, days: Int?): PriceSeries? = runCatching {
        val hourly = toSeries(yahoo.chart(symbol, "2y", "60m"), intraday = false)
        val from = days?.let { System.currentTimeMillis() - it * DAY_MS } ?: 0L
        val candles = hourly.candles.filter { it.time >= from }
            .groupBy { it.time / DAY_MS }
            .values
            .map { day ->
                Candle(
                    time = day.first().time,
                    open = day.first().open,
                    high = day.maxOf { it.high },
                    low = day.minOf { it.low },
                    close = day.last().close,
                    volume = day.sumOf { it.volume },
                )
            }
        hourly.copy(candles = candles)
    }.getOrNull()?.takeIf { it.candles.size >= 2 }

    suspend fun search(query: String): List<SearchResult> =
        yahoo.search(query)
            .filter { it.quoteType in setOf("EQUITY", "ETF", "CRYPTOCURRENCY", "INDEX", "MUTUALFUND") }
            .map {
                SearchResult(
                    symbol = it.symbol,
                    name = it.longname ?: it.shortname ?: it.symbol,
                    exchange = it.exchDisp ?: "",
                    assetClass = AssetClass.fromYahoo(it.quoteType),
                    sector = it.sector,
                )
            }

    private suspend fun cachedSeries(key: String, ttl: Long, load: suspend () -> PriceSeries): PriceSeries {
        seriesCache[key]?.let { if (System.currentTimeMillis() - it.at < ttl) return it.value }
        val value = semaphore.withPermit { load() }
        seriesCache[key] = Cached(value, System.currentTimeMillis())
        return value
    }

    private fun currencyOf(raw: String?): Pair<String, Double> = when (raw) {
        null -> "USD" to 1.0
        "GBp", "GBX" -> "GBP" to 0.01
        "ILA" -> "ILS" to 0.01
        "ZAc" -> "ZAR" to 0.01
        else -> raw.uppercase() to 1.0
    }

    private fun candlesOf(result: YChartResult, factor: Double): List<Candle> {
        val ts = result.timestamp ?: return emptyList()
        val q = result.indicators?.quote?.firstOrNull() ?: return emptyList()
        val out = ArrayList<Candle>(ts.size)
        for (i in ts.indices) {
            val c = q.close?.getOrNull(i) ?: continue
            val o = q.open?.getOrNull(i) ?: c
            val h = q.high?.getOrNull(i) ?: maxOf(o, c)
            val l = q.low?.getOrNull(i) ?: minOf(o, c)
            if (c <= 0.0) continue
            out += Candle(
                time = ts[i] * 1000,
                open = o * factor,
                high = h * factor,
                low = l * factor,
                close = c * factor,
                volume = q.volume?.getOrNull(i) ?: 0.0,
            )
        }
        return out
    }

    private fun toSeries(result: YChartResult, intraday: Boolean): PriceSeries {
        val (currency, factor) = currencyOf(result.meta.currency)
        val candles = candlesOf(result, factor).distinctBy { it.time }.sortedBy { it.time }
        return PriceSeries(result.meta.symbol, currency, candles, intraday, result.meta.firstTradeDate?.times(1000))
    }

    private companion object {
        const val MIN_CANDLES = 8
        const val MIN_ANALYTICS_CANDLES = 30
        const val DAY_MS = 86_400_000L
    }

    private fun toQuote(result: YChartResult): Quote {
        val m = result.meta
        val (currency, factor) = currencyOf(m.currency)
        val candles = candlesOf(result, factor)
        val assetClass = Catalog.find(m.symbol)?.assetClass ?: AssetClass.fromYahoo(m.instrumentType)
        val price = (m.regularMarketPrice?.times(factor)) ?: candles.lastOrNull()?.close ?: 0.0
        val prev = (m.chartPreviousClose ?: m.previousClose)?.times(factor) ?: candles.firstOrNull()?.open ?: price
        val nowSec = System.currentTimeMillis() / 1000
        val period = m.currentTradingPeriod?.regular
        val open = assetClass == AssetClass.CRYPTO ||
            (period != null && nowSec in period.start until period.end)
        val closes = candles.map { it.close }
        val step = (closes.size / 60).coerceAtLeast(1)
        val spark = closes.filterIndexed { idx, _ -> idx % step == 0 || idx == closes.lastIndex }
        return Quote(
            symbol = m.symbol,
            name = Catalog.find(m.symbol)?.name ?: m.longName ?: m.shortName ?: m.symbol,
            currency = currency,
            price = price,
            previousClose = prev,
            dayHigh = m.regularMarketDayHigh?.times(factor),
            dayLow = m.regularMarketDayLow?.times(factor),
            volume = m.regularMarketVolume,
            high52 = m.fiftyTwoWeekHigh?.times(factor),
            low52 = m.fiftyTwoWeekLow?.times(factor),
            exchange = m.fullExchangeName ?: m.exchangeName ?: "",
            assetClass = assetClass,
            marketTime = (m.regularMarketTime ?: nowSec) * 1000,
            isMarketOpen = open,
            spark = if (spark.size >= 2) spark else listOf(prev, price),
            firstTradeTime = m.firstTradeDate?.times(1000),
        )
    }
}
