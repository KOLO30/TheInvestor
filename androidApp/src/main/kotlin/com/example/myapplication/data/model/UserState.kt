package com.example.myapplication.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class TxType { START, BUY, SELL, BONUS }

@Serializable
data class Position(
    val symbol: String,
    val name: String,
    val currency: String,
    val assetClass: AssetClass,
    val quantity: Double,
    /** Average purchase price in the instrument currency, excluding fees. */
    val avgPrice: Double,
    /** Total amount paid in account currency (incl. FX fee and commission) for the open quantity. */
    val costBase: Double,
    val openedAt: Long,
)

@Serializable
data class Transaction(
    val id: String,
    val time: Long,
    val type: TxType,
    val symbol: String? = null,
    val name: String? = null,
    val assetClass: AssetClass? = null,
    val quantity: Double = 0.0,
    val price: Double = 0.0,
    val currency: String = "",
    /** Effective rate used: 1 unit of instrument currency = fxRate account currency. */
    val fxRate: Double = 1.0,
    val commission: Double = 0.0,
    val fxFee: Double = 0.0,
    /** Cash impact in account currency (negative for buys). */
    val cashChange: Double = 0.0,
    val realizedPnl: Double? = null,
    val note: String = "",
)

@Serializable
data class EquityPoint(val day: Long, val equity: Double, val contributed: Double)

@Serializable
data class GameState(
    val xp: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val lastLoginDay: Long = -1,
    val loginDays: Int = 0,
    val achievements: Map<String, Long> = emptyMap(),
    val viewedSymbols: List<String> = emptyList(),
    val completedLessons: List<String> = emptyList(),
    val challengeDay: Long = -1,
    val challengeProgress: Map<String, Int> = emptyMap(),
    val claimedChallenges: List<String> = emptyList(),
)

@Serializable
data class UserState(
    val schemaVersion: Int = 1,
    val ownerUid: String? = null,
    val nickname: String = "",
    val accountCurrency: String? = null,
    val startingCapital: Double = 0.0,
    val cash: Double = 0.0,
    /** Sum of game rewards credited to cash; excluded from investment return. */
    val bonusesTotal: Double = 0.0,
    val createdAt: Long = 0,
    val positions: List<Position> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val watchlist: List<String> = listOf("AAPL", "PKN.WA", "CDR.WA", "BTC-USD", "SPY"),
    val equityHistory: List<EquityPoint> = emptyList(),
    val game: GameState = GameState(),
    val resetCount: Int = 0,
    val updatedAt: Long = 0,
) {
    val isOnboarded: Boolean get() = accountCurrency != null
    val contributed: Double get() = startingCapital + bonusesTotal
    val currency: String get() = accountCurrency ?: "PLN"
}
