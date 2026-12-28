package com.example.myapplication.domain.analytics

import com.example.myapplication.data.model.Candle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IndicatorsTest {

    private val eps = 1e-9

    @Test
    fun smaAveragesLastNValues() {
        assertEquals(listOf(null, null, 2.0, 3.0, 4.0), Indicators.sma(listOf(1.0, 2.0, 3.0, 4.0, 5.0), 3))
    }

    @Test
    fun emaOfConstantSeriesIsConstant() {
        val ema = Indicators.ema(List(30) { 7.0 }, 10)
        assertNull(ema[8])
        ema.drop(9).forEach { assertEquals(7.0, it!!, eps) }
    }

    @Test
    fun rsiIsHundredWhenPriceOnlyRises() {
        val rsi = Indicators.rsi(List(20) { 100.0 + it }, 14)
        assertNull(rsi[13])
        rsi.drop(14).forEach { assertEquals(100.0, it!!, eps) }
    }

    @Test
    fun rsiIsZeroWhenPriceOnlyFalls() {
        val rsi = Indicators.rsi(List(20) { 100.0 - it }, 14)
        rsi.drop(14).forEach { assertEquals(0.0, it!!, eps) }
    }

    @Test
    fun bollingerBandsCollapseForFlatPrice() {
        val b = Indicators.bollinger(List(25) { 50.0 })
        assertEquals(50.0, b.upper.last()!!, eps)
        assertEquals(50.0, b.lower.last()!!, eps)
    }

    @Test
    fun atrEqualsConstantDailyRange() {
        val candles = List(20) { Candle(it.toLong(), 100.0, 102.0, 98.0, 100.0, 0.0) }
        assertEquals(4.0, Indicators.atr(candles)!!, eps)
    }

    @Test
    fun atrNeedsEnoughCandles() {
        assertNull(Indicators.atr(List(5) { Candle(it.toLong(), 1.0, 1.0, 1.0, 1.0, 0.0) }))
    }

    @Test
    fun macdIsZeroForFlatPrice() {
        val m = Indicators.macd(List(60) { 10.0 })
        assertEquals(0.0, m.macd.last()!!, eps)
        assertEquals(0.0, m.hist.last()!!, eps)
    }
}
