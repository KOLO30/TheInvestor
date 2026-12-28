package com.example.myapplication.domain.trading

import com.example.myapplication.data.market.FxRates
import com.example.myapplication.data.model.AssetClass
import com.example.myapplication.data.model.Position
import com.example.myapplication.data.model.Quote
import com.example.myapplication.data.model.UserState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Valuation of a whole account: state, quotes and FX rates working together. */
class PortfolioValuationTest {

    private val fx = FxRates(mapOf("USD" to 4.0), date = "2026-12-28")
    private val eps = 1e-6

    private fun position(symbol: String, currency: String, qty: Double, avg: Double, cost: Double) =
        Position(symbol, symbol, currency, AssetClass.STOCK, qty, avg, cost, openedAt = 0)

    private fun quote(symbol: String, currency: String, price: Double, prev: Double) = Quote(
        symbol = symbol, name = symbol, currency = currency, price = price, previousClose = prev,
        dayHigh = null, dayLow = null, volume = null, high52 = null, low52 = null,
        exchange = "", assetClass = AssetClass.STOCK, marketTime = 0, isMarketOpen = true, spark = emptyList(),
    )

    private val account = UserState(
        accountCurrency = "PLN",
        startingCapital = 20_000.0,
        cash = 9_951.0,
        positions = listOf(
            position("AAPL", "USD", qty = 10.0, avg = 100.0, cost = 4_031.6),
            position("PKN.WA", "PLN", qty = 100.0, avg = 60.0, cost = 6_017.4),
        ),
    )

    @Test
    fun valuesPositionsInAccountCurrency() {
        // Arrange
        val quotes = mapOf(
            "AAPL" to quote("AAPL", "USD", price = 110.0, prev = 100.0),
            "PKN.WA" to quote("PKN.WA", "PLN", price = 60.0, prev = 60.0),
        )
        // Act
        val s = PortfolioValuation.compute(account, quotes, fx)
        // Assert
        assertEquals(10_400.0, s.positionsValue, eps)
        assertEquals(20_351.0, s.equity, eps)
        assertEquals(351.0, s.totalPnl, eps)
        assertEquals(400.0, s.dayChange, eps)
        assertTrue(s.pricesComplete)
    }

    @Test
    fun missingQuoteFallsBackToPurchasePrice() {
        val quotes = mapOf("PKN.WA" to quote("PKN.WA", "PLN", price = 60.0, prev = 60.0))

        val s = PortfolioValuation.compute(account, quotes, fx)

        assertFalse(s.pricesComplete)
        assertEquals(4_000.0, s.positions.first { it.position.symbol == "AAPL" }.valueAccount, eps)
    }
}
