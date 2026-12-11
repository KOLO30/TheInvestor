package com.example.myapplication.data.net

import kotlinx.serialization.Serializable
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.time.LocalDate

@Serializable
data class FinnhubNews(
    val id: Long = 0,
    val datetime: Long = 0,
    val headline: String = "",
    val summary: String = "",
    val source: String = "",
    val url: String = "",
    val image: String = "",
)

@Serializable
data class FinnhubRecommendation(
    val period: String = "",
    val strongBuy: Int = 0,
    val buy: Int = 0,
    val hold: Int = 0,
    val sell: Int = 0,
    val strongSell: Int = 0,
)

/** Optional source (free key from finnhub.io). Free plan covers mainly US companies. */
class FinnhubApi(private val http: Http) {

    private fun url(path: String, key: String, vararg params: Pair<String, String>) =
        "https://finnhub.io/api/v1/$path".toHttpUrl().newBuilder().apply {
            params.forEach { (k, v) -> addQueryParameter(k, v) }
            addQueryParameter("token", key)
        }.build().toString()

    suspend fun companyNews(symbol: String, key: String): List<FinnhubNews> {
        val to = LocalDate.now()
        val from = to.minusDays(21)
        val body = http.get(url("company-news", key, "symbol" to symbol, "from" to from.toString(), "to" to to.toString()))
        return AppJson.decodeFromString<List<FinnhubNews>>(body).take(15)
    }

    suspend fun recommendations(symbol: String, key: String): List<FinnhubRecommendation> =
        AppJson.decodeFromString(http.get(url("stock/recommendation", key, "symbol" to symbol)))

    /** Cheap call used to validate the key in settings. */
    suspend fun ping(key: String): Boolean = runCatching {
        http.get(url("quote", key, "symbol" to "AAPL")).contains("\"c\"")
    }.getOrDefault(false)
}
