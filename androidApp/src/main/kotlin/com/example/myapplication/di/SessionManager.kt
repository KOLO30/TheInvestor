package com.example.myapplication.di

import com.example.myapplication.data.model.UserState
import com.example.myapplication.domain.game.GameEvent
import com.example.myapplication.domain.trading.PortfolioValuation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Coordinates startup and periodic portfolio valuation. */
class SessionManager(private val c: AppContainer) {

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    fun start() {
        c.appScope.launch {
            c.users.load()
            launch { c.fx.init() }
            _ready.value = true
        }
    }

    /** Called periodically while the UI is visible. */
    suspend fun refreshPortfolio() {
        val state = c.users.current
        if (!state.isOnboarded) return
        c.fx.refresh()
        val quotes = c.market.quotes(state.positions.map { it.symbol }, maxAgeMs = 45_000)
        val all = c.market.quotes.value + quotes
        val summary = PortfolioValuation.compute(c.users.current, all, c.fx.rates.value)
        c.trading.recordEquity(summary)
    }

    suspend fun onAppForeground() {
        c.game.dispatch(GameEvent.AppOpened)
    }

    /** Removes every piece of local data and returns the app to its first-run state. */
    suspend fun deleteAllData() {
        c.users.replace(UserState())
        c.settings.clearAll()
    }
}
