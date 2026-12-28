package com.example.myapplication.domain.trading

import com.example.myapplication.data.market.FxRates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeeCalculatorTest {

    private val fx = FxRates(mapOf("USD" to 4.0), date = "2026-12-28")
    private val eps = 1e-9

    @Test
    fun smallOrderPaysMinimumCommission() {
        // Arrange
        val quantity = 10.0
        val price = 100.0
        // Act
        val p = FeeCalculator.preview(Side.BUY, quantity, price, "PLN", "PLN", fx)
        // Assert
        assertEquals(1000.0, p.grossAccount, eps)
        assertEquals(5.0, p.commission, eps)
        assertTrue(p.commissionIsMinimum)
        assertEquals(0.0, p.fxFee, eps)
        assertEquals(1005.0, p.total, eps)
    }

    @Test
    fun largeOrderPaysPercentCommission() {
        val p = FeeCalculator.preview(Side.BUY, 100.0, 100.0, "PLN", "PLN", fx)
        assertEquals(29.0, p.commission, eps)
        assertFalse(p.commissionIsMinimum)
        assertEquals(10_029.0, p.total, eps)
    }

    @Test
    fun foreignBuyAddsCurrencyConversionFee() {
        val p = FeeCalculator.preview(Side.BUY, 10.0, 100.0, "USD", "PLN", fx)
        assertTrue(p.needsConversion)
        assertEquals(4000.0, p.grossAccount, eps)
        assertEquals(20.0, p.fxFee, eps)
        assertEquals(11.6, p.commission, eps)
        assertEquals(4031.6, p.total, eps)
        assertEquals(4.02, p.effectiveRate, eps)
    }

    @Test
    fun foreignSellSubtractsFees() {
        val p = FeeCalculator.preview(Side.SELL, 10.0, 100.0, "USD", "PLN", fx)
        assertEquals(3968.4, p.total, eps)
        assertEquals(3.98, p.effectiveRate, eps)
    }

    @Test
    fun minimumCommissionIsConvertedToAccountCurrency() {
        assertEquals(1.25, FeeSchedule.minCommission("USD", fx), eps)
    }

    @Test
    fun maxAffordableNeverExceedsCash() {
        val q = FeeCalculator.maxAffordable(1005.0, 100.0, "PLN", "PLN", fx, step = 1.0)
        assertEquals(10.0, q, eps)
        assertTrue(FeeCalculator.preview(Side.BUY, q, 100.0, "PLN", "PLN", fx).total <= 1005.0)
        assertTrue(FeeCalculator.preview(Side.BUY, q + 1, 100.0, "PLN", "PLN", fx).total > 1005.0)
    }

    @Test
    fun maxAffordableIsZeroWithoutCash() {
        assertEquals(0.0, FeeCalculator.maxAffordable(0.0, 100.0, "PLN", "PLN", fx, step = 1.0), eps)
    }
}
