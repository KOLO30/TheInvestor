package com.example.myapplication.data.model

data class CompanyProfile(
    val sector: String?,
    val industry: String?,
    val country: String?,
    val city: String?,
    val website: String?,
    val employees: Long?,
    val summary: String?,
)

data class KeyStats(
    val marketCap: Double?,
    val enterpriseValue: Double?,
    val trailingPE: Double?,
    val forwardPE: Double?,
    val priceToBook: Double?,
    val priceToSales: Double?,
    val peg: Double?,
    val evToEbitda: Double?,
    val eps: Double?,
    val forwardEps: Double?,
    val bookValuePerShare: Double?,
    val dividendYield: Double?,
    val dividendRate: Double?,
    val payoutRatio: Double?,
    val beta: Double?,
    val sharesOutstanding: Double?,
    val averageVolume: Double?,
    val fiftyDayAverage: Double?,
    val twoHundredDayAverage: Double?,
    val change52w: Double?,
    val heldByInsiders: Double?,
    val heldByInstitutions: Double?,
)

data class FinancialHealth(
    val revenue: Double?,
    val ebitda: Double?,
    val grossMargin: Double?,
    val operatingMargin: Double?,
    val ebitdaMargin: Double?,
    val profitMargin: Double?,
    val roe: Double?,
    val roa: Double?,
    val currentRatio: Double?,
    val quickRatio: Double?,
    /** As a ratio (1.0 = debt equal to equity). */
    val debtToEquity: Double?,
    val totalCash: Double?,
    val totalDebt: Double?,
    val operatingCashflow: Double?,
    val freeCashflow: Double?,
    val revenueGrowth: Double?,
    val earningsGrowth: Double?,
)

data class AnalystView(
    val targetMean: Double?,
    val targetHigh: Double?,
    val targetLow: Double?,
    /** 1 = strong buy ... 5 = sell. */
    val recommendationMean: Double?,
    val analysts: Int?,
)

data class FundInfo(
    val category: String?,
    val family: String?,
    val expenseRatio: Double?,
    val totalAssets: Double?,
    val yield: Double?,
    val ytdReturn: Double?,
    val threeYearReturn: Double?,
    val fiveYearReturn: Double?,
    val topHoldings: List<Pair<String, Double>>,
    val sectors: List<Pair<String, Double>>,
)

data class StatementLine(
    val key: String,
    val label: String,
    val values: List<Double?>,
    val highlight: Boolean = false,
)

data class Financials(
    val years: List<String>,
    val currency: String,
    val balance: List<StatementLine>,
    val income: List<StatementLine>,
    val cashflow: List<StatementLine>,
) {
    fun line(key: String): StatementLine? =
        (balance + income + cashflow).firstOrNull { it.key == key }

    val isEmpty: Boolean get() = years.isEmpty()
}

data class Fundamentals(
    val profile: CompanyProfile?,
    val stats: KeyStats?,
    val health: FinancialHealth?,
    val analyst: AnalystView?,
    val fund: FundInfo?,
    val financials: Financials?,
    val financialCurrency: String?,
)

data class NewsItem(
    val time: Long,
    val headline: String,
    val summary: String,
    val source: String,
    val url: String,
)

data class RecommendationTrend(
    val period: String,
    val strongBuy: Int,
    val buy: Int,
    val hold: Int,
    val sell: Int,
    val strongSell: Int,
) {
    val total: Int get() = strongBuy + buy + hold + sell + strongSell
}
