package com.example.myapplication.data.model

enum class AssetClass(val label: String, val tradable: Boolean = true) {
    STOCK("Akcje"),
    ETF("ETF"),
    CRYPTO("Kryptowaluty"),
    INDEX("Indeks", tradable = false),
    OTHER("Inne");

    companion object {
        fun fromYahoo(type: String?): AssetClass = when (type?.uppercase()) {
            "EQUITY" -> STOCK
            "ETF", "MUTUALFUND" -> ETF
            "CRYPTOCURRENCY" -> CRYPTO
            "INDEX" -> INDEX
            null -> OTHER
            else -> OTHER
        }
    }
}

enum class Region(val label: String, val flag: String) {
    PL("Polska", "🇵🇱"),
    US("USA", "🇺🇸"),
    EU("Europa", "🇪🇺"),
    GLOBAL("Świat", "🌍"),
    CRYPTO("Krypto", "₿");

    companion object {
        private val euSuffixes = setOf(
            "DE", "F", "PA", "AS", "MI", "MC", "SW", "L", "BR", "LS", "HE", "ST", "CO", "OL", "VI", "IR", "PR", "BD"
        )

        fun of(symbol: String, assetClass: AssetClass? = null): Region {
            if (assetClass == AssetClass.CRYPTO || symbol.endsWith("-USD") || symbol.endsWith("-EUR")) return CRYPTO
            val suffix = symbol.substringAfterLast('.', "")
            return when {
                symbol == "WIG20.WA" || suffix == "WA" -> PL
                suffix in euSuffixes || symbol == "^STOXX50E" || symbol == "^GDAXI" -> EU
                suffix.isEmpty() -> US
                else -> GLOBAL
            }
        }
    }
}

data class Instrument(
    val symbol: String,
    val name: String,
    val assetClass: AssetClass,
    val region: Region = Region.of(symbol, assetClass),
    val exchange: String? = null,
)

data class Quote(
    val symbol: String,
    val name: String,
    val currency: String,
    val price: Double,
    val previousClose: Double,
    val dayHigh: Double?,
    val dayLow: Double?,
    val volume: Double?,
    val high52: Double?,
    val low52: Double?,
    val exchange: String,
    val assetClass: AssetClass,
    val marketTime: Long,
    val isMarketOpen: Boolean,
    val spark: List<Double>,
    /** First day with quotes (IPO / listing), epoch millis; null when the source does not say. */
    val firstTradeTime: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val change: Double get() = price - previousClose
    val changePct: Double get() = if (previousClose > 0) (price / previousClose - 1.0) * 100.0 else 0.0
    val region: Region get() = Region.of(symbol, assetClass)
}

data class Candle(
    val time: Long, // epoch millis
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double,
)

data class PriceSeries(
    val symbol: String,
    val currency: String,
    val candles: List<Candle>,
    val intraday: Boolean,
    val firstTradeTime: Long? = null,
)

/** [days] is the span the range covers; null for MAX (whole history). */
enum class ChartRange(val label: String, val range: String, val interval: String, val intraday: Boolean, val days: Int?) {
    D1("1D", "1d", "5m", true, 1),
    D5("5D", "5d", "15m", true, 5),
    M1("1M", "1mo", "60m", true, 30),
    M6("6M", "6mo", "1d", false, 182),
    Y1("1R", "1y", "1d", false, 365),
    Y5("5L", "5y", "1wk", false, 1826),
    MAX("MAX", "max", "1mo", false, null);

    /**
     * A range is offered only if the instrument has (almost) that much history; otherwise it would
     * show the same data as MAX. Unknown listing date keeps every range.
     */
    fun availableFor(firstTradeTime: Long?, now: Long = System.currentTimeMillis()): Boolean {
        val d = days ?: return true
        if (d <= 30 || firstTradeTime == null) return true
        val ageDays = (now - firstTradeTime) / 86_400_000.0
        return ageDays >= d * 0.85
    }

    companion object {
        /** Interval for the whole history, so young listings get daily candles and old ones stay light. */
        fun maxIntervalFor(firstTradeTime: Long?, now: Long = System.currentTimeMillis()): String {
            val years = firstTradeTime?.let { (now - it) / (365.25 * 86_400_000) } ?: return "1mo"
            return when {
                years <= 3 -> "1d"
                years <= 15 -> "1wk"
                else -> "1mo"
            }
        }
    }
}

data class SearchResult(
    val symbol: String,
    val name: String,
    val exchange: String,
    val assetClass: AssetClass,
    val sector: String?,
)
