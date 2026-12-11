package com.example.myapplication.domain.trading

import com.example.myapplication.data.market.FxRates
import com.example.myapplication.data.model.AssetClass
import com.example.myapplication.data.model.Position
import com.example.myapplication.data.model.Quote
import com.example.myapplication.data.model.Region
import com.example.myapplication.data.model.TxType
import com.example.myapplication.data.model.UserState

data class PositionView(
    val position: Position,
    val quote: Quote?,
    val price: Double,
    val valueInstrument: Double,
    val valueAccount: Double,
    /** Result in account currency including fees and FX effects. */
    val pnlAccount: Double,
    val pnlPct: Double,
    /** Pure price move vs average purchase price (instrument currency). */
    val pricePnlPct: Double,
    val dayChangeAccount: Double,
    val weight: Double,
)

data class AllocationSlice(val label: String, val value: Double, val share: Double)

data class PortfolioSummary(
    val currency: String,
    val cash: Double,
    val positionsValue: Double,
    val equity: Double,
    val contributed: Double,
    val totalPnl: Double,
    val totalReturn: Double,
    val unrealizedPnl: Double,
    val realizedPnl: Double,
    val feesPaid: Double,
    val dayChange: Double,
    val positions: List<PositionView>,
    val byClass: List<AllocationSlice>,
    val byRegion: List<AllocationSlice>,
    val byCurrency: List<AllocationSlice>,
    val pricesComplete: Boolean,
)

object PortfolioValuation {

    fun compute(state: UserState, quotes: Map<String, Quote>, fx: FxRates): PortfolioSummary {
        val ccy = state.currency
        val rows = state.positions.map { p ->
            val q = quotes[p.symbol]
            val price = q?.price ?: p.avgPrice
            val valueInstr = price * p.quantity
            val valueAcc = fx.convert(valueInstr, p.currency, ccy)
            val dayChangeInstr = if (q != null) (q.price - q.previousClose) * p.quantity else 0.0
            PositionView(
                position = p,
                quote = q,
                price = price,
                valueInstrument = valueInstr,
                valueAccount = valueAcc,
                pnlAccount = valueAcc - p.costBase,
                pnlPct = if (p.costBase > 0) valueAcc / p.costBase - 1 else 0.0,
                pricePnlPct = if (p.avgPrice > 0) price / p.avgPrice - 1 else 0.0,
                dayChangeAccount = fx.convert(dayChangeInstr, p.currency, ccy),
                weight = 0.0,
            )
        }
        val positionsValue = rows.sumOf { it.valueAccount }
        val equity = state.cash + positionsValue
        val withWeights = rows.map { it.copy(weight = if (equity > 0) it.valueAccount / equity else 0.0) }
            .sortedByDescending { it.valueAccount }
        val realized = state.transactions.filter { it.type == TxType.SELL }.sumOf { it.realizedPnl ?: 0.0 }
        val fees = state.transactions.sumOf { it.commission + it.fxFee }
        val contributed = state.contributed

        fun slices(groups: Map<String, Double>): List<AllocationSlice> {
            val total = groups.values.sum()
            return groups.filter { it.value > 0.0 }
                .map { AllocationSlice(it.key, it.value, if (total > 0) it.value / total else 0.0) }
                .sortedByDescending { it.value }
        }

        val byClass = withWeights.groupBy { it.position.assetClass.label }
            .mapValues { e -> e.value.sumOf { it.valueAccount } } + ("Gotówka" to state.cash)
        val byRegion = withWeights.groupBy { Region.of(it.position.symbol, it.position.assetClass).label }
            .mapValues { e -> e.value.sumOf { it.valueAccount } }
        val byCurrency = withWeights.groupBy { it.position.currency }
            .mapValues { e -> e.value.sumOf { it.valueAccount } }
            .toMutableMap().also { it[ccy] = (it[ccy] ?: 0.0) + state.cash }

        return PortfolioSummary(
            currency = ccy,
            cash = state.cash,
            positionsValue = positionsValue,
            equity = equity,
            contributed = contributed,
            totalPnl = equity - contributed,
            totalReturn = if (contributed > 0) equity / contributed - 1 else 0.0,
            unrealizedPnl = withWeights.sumOf { it.pnlAccount },
            realizedPnl = realized,
            feesPaid = fees,
            dayChange = withWeights.sumOf { it.dayChangeAccount },
            positions = withWeights,
            byClass = slices(byClass),
            byRegion = slices(byRegion),
            byCurrency = slices(byCurrency),
            pricesComplete = state.positions.all { quotes.containsKey(it.symbol) },
        )
    }

    fun quantityStep(assetClass: AssetClass): Double = when (assetClass) {
        AssetClass.CRYPTO -> 0.0001
        else -> 0.01
    }
}
