package com.example.myapplication.ui.screens.markets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.market.Catalog
import com.example.myapplication.data.market.MarketCategory
import com.example.myapplication.data.model.Instrument
import com.example.myapplication.data.model.SearchResult
import com.example.myapplication.di.AppContainer
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MarketsViewModel(private val c: AppContainer) : ViewModel() {

    val quotes = c.market.quotes
    val user = c.users.state
    val fx = c.fx.rates

    private val _category = MutableStateFlow(MarketCategory.POLAND)
    val category: StateFlow<MarketCategory> = _category.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _results = MutableStateFlow<List<SearchResult>?>(null)
    val results: StateFlow<List<SearchResult>?> = _results.asStateFlow()

    private val _searching = MutableStateFlow(false)
    val searching: StateFlow<Boolean> = _searching.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var refreshJob: Job? = null

    init {
        if (c.users.current.watchlist.isNotEmpty()) _category.value = MarketCategory.WATCHLIST
        startRefresh()
        viewModelScope.launch { runCatching { c.market.quotes(Catalog.indices.map { it.symbol }, 120_000) } }
        @OptIn(FlowPreview::class)
        viewModelScope.launch {
            _query.map { it.trim() }.distinctUntilChanged().debounce(350).collect { q ->
                if (q.length < 2) {
                    _results.value = null; return@collect
                }
                _searching.value = true
                _results.value = runCatching { c.market.search(q) }.getOrElse { emptyList() }
                _searching.value = false
            }
        }
    }

    fun instruments(): List<Instrument> = Catalog.forCategory(_category.value, c.users.current.watchlist)

    fun selectCategory(cat: MarketCategory) {
        _category.value = cat
        startRefresh()
    }

    fun setQuery(q: String) {
        _query.value = q
    }

    fun refresh() = startRefresh(force = true)

    private fun startRefresh(force: Boolean = false) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            var first = true
            while (isActive) {
                val symbols = instruments().map { it.symbol }
                if (first) _loading.value = true
                val got = runCatching { c.market.quotes(symbols, if (force && first) 0 else 30_000) }.getOrNull()
                _error.value = if (got.isNullOrEmpty() && symbols.isNotEmpty()) "Nie udało się pobrać notowań. Sprawdź połączenie z internetem." else null
                _loading.value = false
                first = false
                delay(60_000)
            }
        }
    }

    fun toggleWatch(symbol: String) {
        viewModelScope.launch {
            val added = symbol !in c.users.current.watchlist
            c.users.update { s -> s.copy(watchlist = if (added) s.watchlist + symbol else s.watchlist - symbol) }
            if (added) c.game.dispatch(com.example.myapplication.domain.game.GameEvent.WatchlistAdded)
            if (_category.value == MarketCategory.WATCHLIST) startRefresh()
        }
    }
}
