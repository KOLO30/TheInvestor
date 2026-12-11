package com.example.myapplication.data.market

import com.example.myapplication.data.model.AssetClass
import com.example.myapplication.data.model.AssetClass.CRYPTO
import com.example.myapplication.data.model.AssetClass.ETF
import com.example.myapplication.data.model.AssetClass.INDEX
import com.example.myapplication.data.model.AssetClass.STOCK
import com.example.myapplication.data.model.Instrument

enum class MarketCategory(val label: String) {
    WATCHLIST("Obserwowane"),
    POLAND("Polska"),
    USA("USA"),
    EUROPE("Europa"),
    ETF("ETF"),
    CRYPTO("Krypto"),
    INDICES("Indeksy"),
}

object Catalog {

    private fun i(symbol: String, name: String, cls: AssetClass) = Instrument(symbol, name, cls)

    val poland = listOf(
        i("PKO.WA", "PKO Bank Polski", STOCK),
        i("PKN.WA", "Orlen", STOCK),
        i("PZU.WA", "PZU", STOCK),
        i("PEO.WA", "Bank Pekao", STOCK),
        i("KGH.WA", "KGHM Polska Miedź", STOCK),
        i("CDR.WA", "CD Projekt", STOCK),
        i("ALE.WA", "Allegro.eu", STOCK),
        i("LPP.WA", "LPP", STOCK),
        i("DNP.WA", "Dino Polska", STOCK),
        i("ZAB.WA", "Żabka Group", STOCK),
        i("OPL.WA", "Orange Polska", STOCK),
        i("PGE.WA", "PGE", STOCK),
        i("TXT.WA", "Text S.A.", STOCK),
        i("11B.WA", "11 bit studios", STOCK),
    )

    val usa = listOf(
        i("AAPL", "Apple", STOCK),
        i("MSFT", "Microsoft", STOCK),
        i("NVDA", "NVIDIA", STOCK),
        i("GOOGL", "Alphabet (Google)", STOCK),
        i("AMZN", "Amazon", STOCK),
        i("META", "Meta Platforms", STOCK),
        i("TSLA", "Tesla", STOCK),
        i("NFLX", "Netflix", STOCK),
        i("AMD", "AMD", STOCK),
        i("JPM", "JPMorgan Chase", STOCK),
        i("V", "Visa", STOCK),
        i("KO", "Coca-Cola", STOCK),
        i("MCD", "McDonald's", STOCK),
        i("DIS", "Walt Disney", STOCK),
        i("NKE", "Nike", STOCK),
    )

    val europe = listOf(
        i("ASML.AS", "ASML Holding", STOCK),
        i("SAP.DE", "SAP", STOCK),
        i("MC.PA", "LVMH", STOCK),
        i("SIE.DE", "Siemens", STOCK),
        i("NESN.SW", "Nestlé", STOCK),
        i("NOVO-B.CO", "Novo Nordisk", STOCK),
        i("AIR.PA", "Airbus", STOCK),
        i("RACE.MI", "Ferrari", STOCK),
        i("ADS.DE", "Adidas", STOCK),
        i("VOW3.DE", "Volkswagen", STOCK),
        i("SHEL.L", "Shell", STOCK),
    )

    val etfs = listOf(
        i("SPY", "SPDR S&P 500 ETF", ETF),
        i("QQQ", "Invesco QQQ (Nasdaq 100)", ETF),
        i("VWCE.DE", "Vanguard FTSE All-World", ETF),
        i("IWDA.AS", "iShares Core MSCI World", ETF),
        i("SXR8.DE", "iShares Core S&P 500 (EUR)", ETF),
        i("IS3N.DE", "iShares MSCI EM IMI", ETF),
        i("ETFBW20TR.WA", "Beta ETF WIG20TR", ETF),
        i("ETFBSPXPL.WA", "Beta ETF S&P 500 PLN-Hedged", ETF),
    )

    val crypto = listOf(
        i("BTC-USD", "Bitcoin", CRYPTO),
        i("ETH-USD", "Ethereum", CRYPTO),
        i("SOL-USD", "Solana", CRYPTO),
        i("BNB-USD", "BNB", CRYPTO),
        i("XRP-USD", "XRP", CRYPTO),
        i("ADA-USD", "Cardano", CRYPTO),
        i("DOGE-USD", "Dogecoin", CRYPTO),
    )

    val indices = listOf(
        i("WIG20.WA", "WIG20", INDEX),
        i("^GSPC", "S&P 500", INDEX),
        i("^IXIC", "Nasdaq Composite", INDEX),
        i("^DJI", "Dow Jones", INDEX),
        i("^GDAXI", "DAX", INDEX),
        i("^STOXX50E", "Euro Stoxx 50", INDEX),
    )

    val all: List<Instrument> = (poland + usa + europe + etfs + crypto + indices).distinctBy { it.symbol }

    fun find(symbol: String): Instrument? = all.firstOrNull { it.symbol == symbol }

    fun forCategory(category: MarketCategory, watchlist: List<String>): List<Instrument> = when (category) {
        MarketCategory.WATCHLIST -> watchlist.map { s -> find(s) ?: Instrument(s, s, AssetClass.OTHER) }
        MarketCategory.POLAND -> poland
        MarketCategory.USA -> usa
        MarketCategory.EUROPE -> europe
        MarketCategory.ETF -> etfs
        MarketCategory.CRYPTO -> crypto
        MarketCategory.INDICES -> indices
    }

    /** Benchmark index used for beta / correlation. */
    fun benchmarkFor(symbol: String): Pair<String, String> {
        val suffix = symbol.substringAfterLast('.', "")
        return when {
            suffix == "WA" -> "WIG20.WA" to "WIG20"
            suffix in setOf("DE", "PA", "AS", "MI", "MC", "SW", "CO", "BR", "L", "F", "HE", "ST", "VI", "LS", "OL") ->
                "^STOXX50E" to "Euro Stoxx 50"
            else -> "^GSPC" to "S&P 500"
        }
    }
}
