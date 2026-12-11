package com.example.myapplication.domain.trading

import com.example.myapplication.data.market.FxRates
import kotlin.math.max

enum class Side { BUY, SELL }

/** Educational fee schedule: always visible, so users learn how costs eat returns. */
object FeeSchedule {
    const val COMMISSION_RATE = 0.0029
    const val MIN_COMMISSION_PLN = 5.0
    const val FX_FEE_RATE = 0.005

    fun minCommission(accountCurrency: String, fx: FxRates) =
        MIN_COMMISSION_PLN * fx.rate("PLN", accountCurrency)
}

data class OrderPreview(
    val side: Side,
    val quantity: Double,
    val price: Double,
    val instrumentCurrency: String,
    val accountCurrency: String,
    /** NBP mid: 1 unit of instrument currency in account currency. */
    val midRate: Double,
    /** Rate after FX spread applied to this order. */
    val effectiveRate: Double,
    val grossInstrument: Double,
    val grossAccount: Double,
    val fxFee: Double,
    val commission: Double,
    val commissionIsMinimum: Boolean,
    /** BUY: cash taken from account. SELL: cash credited to account. */
    val total: Double,
) {
    val needsConversion: Boolean get() = !instrumentCurrency.equals(accountCurrency, ignoreCase = true)
    val totalCosts: Double get() = fxFee + commission
    /** How much the price has to move just to cover costs of this order (as ratio). */
    val costRatio: Double get() = if (grossAccount > 0) totalCosts / grossAccount else 0.0
}

object FeeCalculator {
    fun preview(
        side: Side,
        quantity: Double,
        price: Double,
        instrumentCurrency: String,
        accountCurrency: String,
        fx: FxRates,
    ): OrderPreview {
        val mid = fx.rate(instrumentCurrency, accountCurrency)
        val conversion = !instrumentCurrency.equals(accountCurrency, ignoreCase = true)
        val grossInstrument = quantity * price
        val grossAccount = grossInstrument * mid
        val fxFee = if (conversion) grossAccount * FeeSchedule.FX_FEE_RATE else 0.0
        val pctCommission = grossAccount * FeeSchedule.COMMISSION_RATE
        val minCommission = FeeSchedule.minCommission(accountCurrency, fx)
        val commission = if (quantity > 0) max(pctCommission, minCommission) else 0.0
        val effective = when {
            !conversion -> 1.0
            side == Side.BUY -> mid * (1 + FeeSchedule.FX_FEE_RATE)
            else -> mid * (1 - FeeSchedule.FX_FEE_RATE)
        }
        val total = when (side) {
            Side.BUY -> grossAccount + fxFee + commission
            Side.SELL -> grossAccount - fxFee - commission
        }
        return OrderPreview(
            side = side,
            quantity = quantity,
            price = price,
            instrumentCurrency = instrumentCurrency,
            accountCurrency = accountCurrency,
            midRate = mid,
            effectiveRate = effective,
            grossInstrument = grossInstrument,
            grossAccount = grossAccount,
            fxFee = fxFee,
            commission = commission,
            commissionIsMinimum = quantity > 0 && minCommission > pctCommission,
            total = total,
        )
    }

    /** Largest quantity (with given step) affordable with [cash], fees included. */
    fun maxAffordable(
        cash: Double,
        price: Double,
        instrumentCurrency: String,
        accountCurrency: String,
        fx: FxRates,
        step: Double,
    ): Double {
        if (price <= 0 || cash <= 0) return 0.0
        val mid = fx.rate(instrumentCurrency, accountCurrency)
        val conv = !instrumentCurrency.equals(accountCurrency, ignoreCase = true)
        val factor = 1 + FeeSchedule.COMMISSION_RATE + if (conv) FeeSchedule.FX_FEE_RATE else 0.0
        var q = kotlin.math.floor(cash / (price * mid * factor) / step) * step
        while (q > 0 && preview(Side.BUY, q, price, instrumentCurrency, accountCurrency, fx).total > cash) q -= step
        return max(q, 0.0)
    }
}
