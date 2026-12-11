package com.example.myapplication.domain.trading

import com.example.myapplication.data.market.FxRepository
import com.example.myapplication.data.model.EquityPoint
import com.example.myapplication.data.model.Position
import com.example.myapplication.data.model.Quote
import com.example.myapplication.data.model.Transaction
import com.example.myapplication.data.model.TxType
import com.example.myapplication.data.model.UserState
import com.example.myapplication.data.user.UserRepository
import com.example.myapplication.domain.game.GameEngine
import com.example.myapplication.domain.game.GameEvent
import com.example.myapplication.util.Fmt
import java.time.LocalDate
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToLong

sealed interface TradeResult {
    data class Success(val transaction: Transaction) : TradeResult
    data class Failure(val message: String) : TradeResult
}

class TradingEngine(
    private val users: UserRepository,
    private val fxRepo: FxRepository,
    private val game: GameEngine,
) {

    fun preview(side: Side, quote: Quote, quantity: Double): OrderPreview =
        FeeCalculator.preview(side, quantity, quote.price, quote.currency, users.current.currency, fxRepo.rates.value)

    suspend fun execute(side: Side, quote: Quote, rawQuantity: Double): TradeResult {
        val quantity = (rawQuantity * 1_000_000).roundToLong() / 1_000_000.0
        if (quantity <= 0) return TradeResult.Failure("Podaj ilość większą od zera.")
        if (!quote.assetClass.tradable) return TradeResult.Failure("Indeksu nie można kupić bezpośrednio — wybierz ETF, który go naśladuje.")
        if (quote.price <= 0) return TradeResult.Failure("Brak aktualnej ceny instrumentu.")
        fxRepo.refresh()

        var failure: String? = null
        var created: Transaction? = null
        users.update { s ->
            val preview = FeeCalculator.preview(side, quantity, quote.price, quote.currency, s.currency, fxRepo.rates.value)
            when (side) {
                Side.BUY -> {
                    if (preview.total > s.cash + 1e-6) {
                        failure = "Za mało środków. Potrzebujesz ${Fmt.money(preview.total, s.currency)}, " +
                            "a masz ${Fmt.money(s.cash, s.currency)}."
                        return@update s
                    }
                    val tx = transaction(TxType.BUY, quote, quantity, preview, -preview.total, null)
                    created = tx
                    s.copy(
                        cash = s.cash - preview.total,
                        positions = addToPosition(s.positions, quote, quantity, preview.total),
                        transactions = s.transactions + tx,
                    )
                }

                Side.SELL -> {
                    val pos = s.positions.firstOrNull { it.symbol == quote.symbol }
                    if (pos == null || pos.quantity + 1e-9 < quantity) {
                        failure = "Nie masz tylu jednostek. Posiadasz: ${Fmt.quantity(pos?.quantity ?: 0.0)}."
                        return@update s
                    }
                    val fraction = (quantity / pos.quantity).coerceAtMost(1.0)
                    val costPart = pos.costBase * fraction
                    val realized = preview.total - costPart
                    val tx = transaction(TxType.SELL, quote, quantity, preview, preview.total, realized)
                    created = tx
                    val remainingQty = pos.quantity - quantity
                    val newPositions = if (remainingQty < 1e-9) {
                        s.positions.filterNot { it.symbol == pos.symbol }
                    } else {
                        s.positions.map {
                            if (it.symbol == pos.symbol) it.copy(quantity = remainingQty, costBase = pos.costBase - costPart) else it
                        }
                    }
                    s.copy(
                        cash = s.cash + preview.total,
                        positions = newPositions,
                        transactions = s.transactions + tx,
                    )
                }
            }
        }
        failure?.let { return TradeResult.Failure(it) }
        val tx = created ?: return TradeResult.Failure("Nie udało się wykonać zlecenia.")
        game.dispatch(GameEvent.Traded(tx))
        return TradeResult.Success(tx)
    }

    private fun transaction(
        type: TxType, quote: Quote, quantity: Double, p: OrderPreview, cashChange: Double, realized: Double?,
    ) = Transaction(
        id = UUID.randomUUID().toString(),
        time = System.currentTimeMillis(),
        type = type,
        symbol = quote.symbol,
        name = quote.name,
        assetClass = quote.assetClass,
        quantity = quantity,
        price = quote.price,
        currency = quote.currency,
        fxRate = p.effectiveRate,
        commission = p.commission,
        fxFee = p.fxFee,
        cashChange = cashChange,
        realizedPnl = realized,
    )

    private fun addToPosition(positions: List<Position>, q: Quote, qty: Double, cost: Double): List<Position> {
        val existing = positions.firstOrNull { it.symbol == q.symbol }
        return if (existing == null) {
            positions + Position(
                symbol = q.symbol,
                name = q.name,
                currency = q.currency,
                assetClass = q.assetClass,
                quantity = qty,
                avgPrice = q.price,
                costBase = cost,
                openedAt = System.currentTimeMillis(),
            )
        } else {
            val newQty = existing.quantity + qty
            positions.map {
                if (it.symbol != q.symbol) it else it.copy(
                    quantity = newQty,
                    avgPrice = (existing.quantity * existing.avgPrice + qty * q.price) / newQty,
                    costBase = existing.costBase + cost,
                )
            }
        }
    }

    // ---- Account lifecycle ----

    fun startingCapitalFor(currency: String): Double {
        if (currency == "PLN") return START_CAPITAL_PLN
        val raw = START_CAPITAL_PLN * fxRepo.rates.value.rate("PLN", currency)
        return (raw / 500.0).roundToLong() * 500.0
    }

    suspend fun openAccount(currency: String, nickname: String) {
        fxRepo.refresh()
        val capital = startingCapitalFor(currency)
        val now = System.currentTimeMillis()
        users.update { s ->
            s.copy(
                nickname = nickname.ifBlank { s.nickname },
                accountCurrency = currency,
                startingCapital = capital,
                cash = capital,
                bonusesTotal = 0.0,
                createdAt = now,
                positions = emptyList(),
                transactions = listOf(
                    Transaction(
                        id = UUID.randomUUID().toString(), time = now, type = TxType.START,
                        currency = currency, cashChange = capital, note = "Kapitał startowy",
                    )
                ),
                equityHistory = listOf(EquityPoint(LocalDate.now().toEpochDay(), capital, capital)),
            )
        }
        game.dispatch(GameEvent.AppOpened)
    }

    /** Clears money and positions; keeps nickname, XP, badges and lessons. */
    suspend fun resetAccount() {
        users.update { s ->
            UserState(
                ownerUid = s.ownerUid,
                nickname = s.nickname,
                watchlist = s.watchlist,
                game = s.game,
                resetCount = s.resetCount + 1,
            )
        }
    }

    suspend fun recordEquity(summary: PortfolioSummary) {
        if (!summary.pricesComplete) return
        val today = LocalDate.now().toEpochDay()
        val s = users.current
        val last = s.equityHistory.lastOrNull()
        if (last != null && last.day == today && abs(last.equity - summary.equity) < 0.01) return
        users.update { st ->
            val point = EquityPoint(today, summary.equity, st.contributed)
            val history = st.equityHistory.filterNot { it.day == today } + point
            st.copy(equityHistory = history.sortedBy { it.day })
        }
        game.dispatch(GameEvent.EquityChecked(summary.totalReturn))
    }

    companion object {
        const val START_CAPITAL_PLN = 50_000.0
    }
}
