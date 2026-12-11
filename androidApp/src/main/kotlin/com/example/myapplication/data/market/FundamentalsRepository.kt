package com.example.myapplication.data.market

import com.example.myapplication.data.model.AnalystView
import com.example.myapplication.data.model.AssetClass
import com.example.myapplication.data.model.CompanyProfile
import com.example.myapplication.data.model.FinancialHealth
import com.example.myapplication.data.model.Financials
import com.example.myapplication.data.model.FundInfo
import com.example.myapplication.data.model.Fundamentals
import com.example.myapplication.data.model.KeyStats
import com.example.myapplication.data.model.NewsItem
import com.example.myapplication.data.model.RecommendationTrend
import com.example.myapplication.data.model.StatementLine
import com.example.myapplication.data.net.FinnhubApi
import com.example.myapplication.data.net.YObj
import com.example.myapplication.data.net.YahooApi
import com.example.myapplication.data.settings.SettingsStore
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import java.util.concurrent.ConcurrentHashMap

class FundamentalsRepository(
    private val yahoo: YahooApi,
    private val finnhub: FinnhubApi,
    private val settings: SettingsStore,
) {
    private data class Cached<T>(val value: T, val at: Long)

    private val cache = ConcurrentHashMap<String, Cached<Fundamentals>>()

    suspend fun fundamentals(symbol: String, assetClass: AssetClass): Fundamentals {
        cache[symbol]?.let { if (System.currentTimeMillis() - it.at < 60 * 60_000) return it.value }
        val value = coroutineScope {
            val modules = when (assetClass) {
                AssetClass.ETF -> listOf("summaryDetail", "defaultKeyStatistics", "fundProfile", "topHoldings")
                AssetClass.CRYPTO, AssetClass.INDEX -> listOf("summaryDetail")
                else -> listOf("assetProfile", "summaryDetail", "defaultKeyStatistics", "financialData")
            }
            val summaryJob = async { runCatching { yahoo.quoteSummary(symbol, modules) }.getOrNull() }
            val seriesJob = async {
                if (assetClass == AssetClass.STOCK || assetClass == AssetClass.OTHER) {
                    runCatching { yahoo.fundamentalsTimeseries(symbol, STATEMENT_TYPES) }.getOrNull()
                } else null
            }
            build(summaryJob.await(), seriesJob.await())
        }
        cache[symbol] = Cached(value, System.currentTimeMillis())
        return value
    }

    /** Finnhub key: user setting first, then BuildConfig default. Free plan covers US listings. */
    suspend fun finnhubKey(): String? = settings.finnhubKey.first()?.takeIf { it.isNotBlank() }

    fun supportsFinnhub(symbol: String) = !symbol.contains('.') && !symbol.contains('-') && !symbol.startsWith("^")

    suspend fun news(symbol: String): List<NewsItem>? {
        val key = finnhubKey() ?: return null
        if (!supportsFinnhub(symbol)) return null
        return runCatching {
            finnhub.companyNews(symbol, key).map {
                NewsItem(it.datetime * 1000, it.headline, it.summary, it.source, it.url)
            }
        }.getOrNull()
    }

    suspend fun recommendations(symbol: String): List<RecommendationTrend>? {
        val key = finnhubKey() ?: return null
        if (!supportsFinnhub(symbol)) return null
        return runCatching {
            finnhub.recommendations(symbol, key).take(6).map {
                RecommendationTrend(it.period, it.strongBuy, it.buy, it.hold, it.sell, it.strongSell)
            }
        }.getOrNull()
    }

    suspend fun validateFinnhubKey(key: String) = finnhub.ping(key)

    private fun build(summary: YObj?, series: Map<String, List<Pair<String, Double>>>?): Fundamentals {
        val profile = summary?.obj("assetProfile")?.takeIf { !it.isEmpty }?.let {
            CompanyProfile(
                sector = it.str("sectorDisp") ?: it.str("sector"),
                industry = it.str("industryDisp") ?: it.str("industry"),
                country = it.str("country"),
                city = it.str("city"),
                website = it.str("website"),
                employees = it.num("fullTimeEmployees")?.toLong(),
                summary = it.str("longBusinessSummary"),
            )
        }
        val sd = summary?.obj("summaryDetail") ?: YObj(null)
        val ks = summary?.obj("defaultKeyStatistics") ?: YObj(null)
        val fd = summary?.obj("financialData") ?: YObj(null)

        val stats = if (sd.isEmpty && ks.isEmpty) null else KeyStats(
            marketCap = sd.num("marketCap"),
            enterpriseValue = ks.num("enterpriseValue"),
            trailingPE = sd.num("trailingPE"),
            forwardPE = sd.num("forwardPE") ?: ks.num("forwardPE"),
            priceToBook = ks.num("priceToBook"),
            priceToSales = sd.num("priceToSalesTrailing12Months"),
            peg = ks.num("pegRatio"),
            evToEbitda = ks.num("enterpriseToEbitda"),
            eps = ks.num("trailingEps"),
            forwardEps = ks.num("forwardEps"),
            bookValuePerShare = ks.num("bookValue"),
            dividendYield = sd.num("dividendYield") ?: sd.num("yield"),
            dividendRate = sd.num("dividendRate"),
            payoutRatio = sd.num("payoutRatio"),
            beta = sd.num("beta") ?: ks.num("beta"),
            sharesOutstanding = ks.num("sharesOutstanding"),
            averageVolume = sd.num("averageVolume"),
            fiftyDayAverage = sd.num("fiftyDayAverage"),
            twoHundredDayAverage = sd.num("twoHundredDayAverage"),
            change52w = ks.num("52WeekChange"),
            heldByInsiders = ks.num("heldPercentInsiders"),
            heldByInstitutions = ks.num("heldPercentInstitutions"),
        )

        val health = if (fd.isEmpty) null else FinancialHealth(
            revenue = fd.num("totalRevenue"),
            ebitda = fd.num("ebitda"),
            grossMargin = fd.num("grossMargins"),
            operatingMargin = fd.num("operatingMargins"),
            ebitdaMargin = fd.num("ebitdaMargins"),
            profitMargin = fd.num("profitMargins"),
            roe = fd.num("returnOnEquity"),
            roa = fd.num("returnOnAssets"),
            currentRatio = fd.num("currentRatio"),
            quickRatio = fd.num("quickRatio"),
            debtToEquity = fd.num("debtToEquity")?.div(100.0),
            totalCash = fd.num("totalCash"),
            totalDebt = fd.num("totalDebt"),
            operatingCashflow = fd.num("operatingCashflow"),
            freeCashflow = fd.num("freeCashflow"),
            revenueGrowth = fd.num("revenueGrowth"),
            earningsGrowth = fd.num("earningsGrowth"),
        )

        val analyst = if (fd.isEmpty) null else AnalystView(
            targetMean = fd.num("targetMeanPrice"),
            targetHigh = fd.num("targetHighPrice"),
            targetLow = fd.num("targetLowPrice"),
            recommendationMean = fd.num("recommendationMean"),
            analysts = fd.num("numberOfAnalystOpinions")?.toInt(),
        ).takeIf { it.analysts != null && it.analysts > 0 }

        val fp = summary?.obj("fundProfile") ?: YObj(null)
        val th = summary?.obj("topHoldings") ?: YObj(null)
        val fund = if (fp.isEmpty && th.isEmpty) null else FundInfo(
            category = fp.str("categoryName"),
            family = fp.str("family"),
            expenseRatio = fp.obj("feesExpensesInvestment").num("annualReportExpenseRatio")
                ?: ks.num("annualReportExpenseRatio"),
            totalAssets = sd.num("totalAssets") ?: ks.num("totalAssets"),
            yield = sd.num("yield"),
            ytdReturn = ks.num("ytdReturn"),
            threeYearReturn = ks.num("threeYearAverageReturn"),
            fiveYearReturn = ks.num("fiveYearAverageReturn"),
            topHoldings = th.arr("holdings").mapNotNull { h ->
                val name = h.str("holdingName") ?: h.str("symbol") ?: return@mapNotNull null
                val pct = h.num("holdingPercent") ?: return@mapNotNull null
                name to pct
            },
            sectors = th.arr("sectorWeightings").flatMap { w ->
                w.keys.mapNotNull { k -> w.num(k)?.let { (SECTOR_NAMES[k] ?: k) to it } }
            }.filter { it.second > 0 }.sortedByDescending { it.second },
        )

        val financials = series?.takeIf { it.isNotEmpty() }?.let { buildFinancials(it, fd.str("financialCurrency")) }

        return Fundamentals(
            profile = profile,
            stats = stats,
            health = health,
            analyst = analyst,
            fund = fund,
            financials = financials,
            financialCurrency = fd.str("financialCurrency"),
        )
    }

    private fun buildFinancials(series: Map<String, List<Pair<String, Double>>>, currency: String?): Financials {
        val dates = series.values.flatten().map { it.first }.distinct().sorted().takeLast(5)
        fun lines(defs: List<Triple<String, String, Boolean>>) = defs.mapNotNull { (type, label, hl) ->
            val data = series[type]?.toMap() ?: return@mapNotNull null
            val values = dates.map { data[it] }
            if (values.all { it == null }) null else StatementLine(type.removePrefix("annual"), label, values, hl)
        }
        return Financials(
            years = dates.map { it.take(4) },
            currency = currency ?: "",
            balance = lines(BALANCE),
            income = lines(INCOME),
            cashflow = lines(CASHFLOW),
        )
    }

    companion object {
        private val BALANCE = listOf(
            Triple("annualTotalAssets", "Aktywa razem", true),
            Triple("annualCurrentAssets", "Aktywa obrotowe", false),
            Triple("annualCashAndCashEquivalents", "Gotówka i ekwiwalenty", false),
            Triple("annualTotalLiabilitiesNetMinorityInterest", "Zobowiązania razem", true),
            Triple("annualCurrentLiabilities", "Zobowiązania krótkoterminowe", false),
            Triple("annualLongTermDebt", "Dług długoterminowy", false),
            Triple("annualTotalDebt", "Dług całkowity", false),
            Triple("annualNetDebt", "Dług netto", false),
            Triple("annualStockholdersEquity", "Kapitał własny", true),
            Triple("annualWorkingCapital", "Kapitał obrotowy", false),
        )
        private val INCOME = listOf(
            Triple("annualTotalRevenue", "Przychody", true),
            Triple("annualGrossProfit", "Zysk brutto ze sprzedaży", false),
            Triple("annualOperatingIncome", "Zysk operacyjny (EBIT)", false),
            Triple("annualEBITDA", "EBITDA", false),
            Triple("annualNetIncome", "Zysk netto", true),
            Triple("annualDilutedEPS", "Zysk na akcję (EPS)", false),
        )
        private val CASHFLOW = listOf(
            Triple("annualOperatingCashFlow", "Przepływy operacyjne", true),
            Triple("annualCapitalExpenditure", "Nakłady inwestycyjne (CAPEX)", false),
            Triple("annualFreeCashFlow", "Wolne przepływy pieniężne (FCF)", true),
            Triple("annualCashDividendsPaid", "Wypłacone dywidendy", false),
            Triple("annualRepurchaseOfCapitalStock", "Skup akcji własnych", false),
        )
        val STATEMENT_TYPES = (BALANCE + INCOME + CASHFLOW).map { it.first }

        private val SECTOR_NAMES = mapOf(
            "realestate" to "Nieruchomości",
            "consumer_cyclical" to "Dobra cykliczne",
            "basic_materials" to "Surowce",
            "consumer_defensive" to "Dobra podstawowe",
            "technology" to "Technologia",
            "communication_services" to "Komunikacja",
            "financial_services" to "Finanse",
            "utilities" to "Użyteczność publiczna",
            "industrials" to "Przemysł",
            "energy" to "Energia",
            "healthcare" to "Ochrona zdrowia",
        )
    }
}
