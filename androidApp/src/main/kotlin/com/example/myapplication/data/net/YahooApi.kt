package com.example.myapplication.data.net

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.HttpUrl.Companion.toHttpUrl

@Serializable
data class YChartResponse(val chart: YChart)

@Serializable
data class YChart(val result: List<YChartResult>? = null, val error: YError? = null)

@Serializable
data class YError(val code: String? = null, val description: String? = null)

@Serializable
data class YChartResult(
    val meta: YMeta,
    val timestamp: List<Long>? = null,
    val indicators: YIndicators? = null,
)

@Serializable
data class YMeta(
    val currency: String? = null,
    val symbol: String,
    val exchangeName: String? = null,
    val fullExchangeName: String? = null,
    val instrumentType: String? = null,
    val regularMarketTime: Long? = null,
    val gmtoffset: Long? = null,
    val exchangeTimezoneName: String? = null,
    val regularMarketPrice: Double? = null,
    val chartPreviousClose: Double? = null,
    val previousClose: Double? = null,
    val regularMarketDayHigh: Double? = null,
    val regularMarketDayLow: Double? = null,
    val regularMarketVolume: Double? = null,
    val fiftyTwoWeekHigh: Double? = null,
    val fiftyTwoWeekLow: Double? = null,
    val longName: String? = null,
    val shortName: String? = null,
    val currentTradingPeriod: YTradingPeriods? = null,
    val firstTradeDate: Long? = null,
    val dataGranularity: String? = null,
)

@Serializable
data class YTradingPeriods(val regular: YPeriod? = null)

@Serializable
data class YPeriod(val start: Long = 0, val end: Long = 0)

@Serializable
data class YIndicators(val quote: List<YQuote> = emptyList())

@Serializable
data class YQuote(
    val open: List<Double?>? = null,
    val high: List<Double?>? = null,
    val low: List<Double?>? = null,
    val close: List<Double?>? = null,
    val volume: List<Double?>? = null,
)

@Serializable
data class YSearchResponse(val quotes: List<YSearchQuote> = emptyList())

@Serializable
data class YSearchQuote(
    val symbol: String,
    val shortname: String? = null,
    val longname: String? = null,
    val exchDisp: String? = null,
    val quoteType: String? = null,
    val typeDisp: String? = null,
    val sector: String? = null,
    val industry: String? = null,
)

/** Accessor for Yahoo quoteSummary objects, where numbers are wrapped as {"raw": .., "fmt": ..}. */
class YObj(val obj: JsonObject?) {
    fun obj(key: String) = YObj(obj?.get(key) as? JsonObject)
    fun arr(key: String): List<YObj> =
        (obj?.get(key) as? JsonArray)?.mapNotNull { (it as? JsonObject)?.let(::YObj) } ?: emptyList()

    fun num(key: String): Double? = when (val e = obj?.get(key)) {
        is JsonObject -> (e["raw"] as? JsonPrimitive)?.doubleOrNull
        is JsonPrimitive -> e.doubleOrNull
        else -> null
    }?.takeIf { !it.isNaN() && !it.isInfinite() }

    fun str(key: String): String? = when (val e = obj?.get(key)) {
        is JsonPrimitive -> e.contentOrNull
        is JsonObject -> (e["fmt"] as? JsonPrimitive)?.contentOrNull
        else -> null
    }?.takeIf { it.isNotBlank() }

    val keys: Set<String> get() = obj?.keys ?: emptySet()
    val isEmpty: Boolean get() = obj == null || obj.isEmpty()
}

class YahooApi(private val http: Http) {

    private val crumbMutex = Mutex()
    private var crumb: String? = null

    suspend fun chart(symbol: String, range: String, interval: String): YChartResult {
        val url = "https://query1.finance.yahoo.com/v8/finance/chart/".toHttpUrl().newBuilder()
            .addPathSegment(symbol)
            .addQueryParameter("range", range)
            .addQueryParameter("interval", interval)
            .addQueryParameter("includePrePost", "false")
            .addQueryParameter("events", "div,split")
            .build()
        val body = http.get(url.toString())
        val response = AppJson.decodeFromString<YChartResponse>(body)
        return response.chart.result?.firstOrNull()
            ?: throw HttpException(404, response.chart.error?.description ?: "Brak danych dla $symbol")
    }

    suspend fun search(query: String): List<YSearchQuote> {
        val url = "https://query2.finance.yahoo.com/v1/finance/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("quotesCount", "15")
            .addQueryParameter("newsCount", "0")
            .addQueryParameter("enableFuzzyQuery", "true")
            .build()
        return AppJson.decodeFromString<YSearchResponse>(http.get(url.toString())).quotes
    }

    private suspend fun obtainCrumb(force: Boolean): String = crumbMutex.withLock {
        crumb?.takeIf { !force }?.let { return it }
        runCatching { http.get("https://fc.yahoo.com", allowErrorBody = true) }
        val value = http.get("https://query1.finance.yahoo.com/v1/test/getcrumb").trim()
        if (value.isEmpty() || value.contains("<")) throw HttpException(401, "Brak crumb")
        crumb = value
        value
    }

    suspend fun quoteSummary(symbol: String, modules: List<String>): YObj {
        suspend fun call(force: Boolean): String {
            val c = obtainCrumb(force)
            val url = "https://query1.finance.yahoo.com/v10/finance/quoteSummary/".toHttpUrl().newBuilder()
                .addPathSegment(symbol)
                .addQueryParameter("modules", modules.joinToString(","))
                .addQueryParameter("crumb", c)
                .build()
            return http.get(url.toString())
        }
        val body = try {
            call(force = false)
        } catch (e: HttpException) {
            if (e.code == 401 || e.code == 403) call(force = true) else throw e
        }
        val root = AppJson.parseToJsonElement(body).jsonObject
        val result = root["quoteSummary"]?.jsonObject?.get("result") as? JsonArray
        return YObj(result?.firstOrNull() as? JsonObject)
    }

    /** Returns map: type -> list of (asOfDate "yyyy-MM-dd", value). */
    suspend fun fundamentalsTimeseries(symbol: String, types: List<String>): Map<String, List<Pair<String, Double>>> {
        val now = System.currentTimeMillis() / 1000
        val url = "https://query1.finance.yahoo.com/ws/fundamentals-timeseries/v1/finance/timeseries/".toHttpUrl()
            .newBuilder()
            .addPathSegment(symbol)
            .addQueryParameter("symbol", symbol)
            .addQueryParameter("type", types.joinToString(","))
            .addQueryParameter("period1", "1420070400")
            .addQueryParameter("period2", now.toString())
            .build()
        val root = AppJson.parseToJsonElement(http.get(url.toString())).jsonObject
        val results = root["timeseries"]?.jsonObject?.get("result") as? JsonArray ?: return emptyMap()
        val out = mutableMapOf<String, List<Pair<String, Double>>>()
        for (item in results) {
            val obj = item as? JsonObject ?: continue
            val type = obj["meta"]?.jsonObject?.get("type")?.jsonArray?.firstOrNull()?.jsonPrimitive?.contentOrNull
                ?: continue
            val values = (obj[type] as? JsonArray)?.mapNotNull { v: JsonElement ->
                val o = v as? JsonObject ?: return@mapNotNull null
                val date = (o["asOfDate"] as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                val raw = (o["reportedValue"] as? JsonObject)?.get("raw") as? JsonPrimitive
                val value = raw?.doubleOrNull ?: raw?.longOrNull?.toDouble() ?: return@mapNotNull null
                date to value
            } ?: emptyList()
            if (values.isNotEmpty()) out[type] = values.sortedBy { it.first }
        }
        return out
    }
}
