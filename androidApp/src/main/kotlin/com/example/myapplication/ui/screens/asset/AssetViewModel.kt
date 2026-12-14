package com.example.myapplication.ui.screens.asset

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.market.Catalog
import com.example.myapplication.data.model.AssetClass
import com.example.myapplication.data.model.ChartRange
import com.example.myapplication.data.model.Fundamentals
import com.example.myapplication.data.model.NewsItem
import com.example.myapplication.data.model.PriceSeries
import com.example.myapplication.data.model.Quote
import com.example.myapplication.data.model.RecommendationTrend
import com.example.myapplication.di.AppContainer
import com.example.myapplication.domain.analytics.FundamentalAnalysis
import com.example.myapplication.domain.analytics.FundamentalScorecard
import com.example.myapplication.domain.analytics.RiskAnalytics
import com.example.myapplication.domain.analytics.RiskReport
import com.example.myapplication.domain.analytics.TechnicalAnalysis
import com.example.myapplication.domain.analytics.TechnicalReport
import com.example.myapplication.domain.game.GameEvent
import com.example.myapplication.domain.trading.OrderPreview
import com.example.myapplication.domain.trading.Side
import com.example.myapplication.domain.trading.TradeResult
import com.example.myapplication.ui.components.ChartOverlays
import com.example.myapplication.ui.components.ChartType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class Loadable<T>(val data: T? = null, val loading: Boolean = true, val error: String? = null)

class AssetViewModel(private val c: AppContainer, val symbol: String) : ViewModel() {

    val quote: StateFlow<Quote?> = c.market.quotes.map { it[symbol] }
        .stateIn(viewModelScope, SharingStarted.Eagerly, c.market.quotes.value[symbol])
    val user = c.users.state
    val fx = c.fx.rates

    private val _quoteError = MutableStateFlow<String?>(null)
    val quoteError: StateFlow<String?> = _quoteError.asStateFlow()

    private val _range = MutableStateFlow(ChartRange.D1)
    val range: StateFlow<ChartRange> = _range.asStateFlow()

    private val _chartType = MutableStateFlow(ChartType.LINE)
    val chartType: StateFlow<ChartType> = _chartType.asStateFlow()

    private val _overlays = MutableStateFlow(ChartOverlays())
    val overlays: StateFlow<ChartOverlays> = _overlays.asStateFlow()

    private val _series = MutableStateFlow(Loadable<PriceSeries>())
    val series: StateFlow<Loadable<PriceSeries>> = _series.asStateFlow()

    /** Listing date known from quotes or loaded series. */
    val firstTradeTime: StateFlow<Long?> = combine(quote, _series) { q, s -> q?.firstTradeTime ?: s.data?.firstTradeTime }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Ranges longer than the available history are hidden — MAX already shows everything since listing. */
    val availableRanges: StateFlow<List<ChartRange>> = firstTradeTime
        .map { ft -> ChartRange.entries.filter { it.availableFor(ft) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ChartRange.entries)

    private val _risk = MutableStateFlow(Loadable<RiskReport>())
    val risk: StateFlow<Loadable<RiskReport>> = _risk.asStateFlow()

    private val _technical = MutableStateFlow(Loadable<TechnicalReport>())
    val technical: StateFlow<Loadable<TechnicalReport>> = _technical.asStateFlow()

    private val _fundamentals = MutableStateFlow(Loadable<Fundamentals>())
    val fundamentals: StateFlow<Loadable<Fundamentals>> = _fundamentals.asStateFlow()

    private val _scorecard = MutableStateFlow<FundamentalScorecard?>(null)
    val scorecard: StateFlow<FundamentalScorecard?> = _scorecard.asStateFlow()

    private val _news = MutableStateFlow<Loadable<List<NewsItem>>>(Loadable(loading = false))
    val news: StateFlow<Loadable<List<NewsItem>>> = _news.asStateFlow()

    private val _recs = MutableStateFlow<List<RecommendationTrend>?>(null)
    val recs: StateFlow<List<RecommendationTrend>?> = _recs.asStateFlow()

    val hasFinnhubKey: StateFlow<Boolean> = c.settings.finnhubKey.map { !it.isNullOrBlank() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val supportsNews: Boolean get() = c.fundamentals.supportsFinnhub(symbol)
    val benchmarkName: String = Catalog.benchmarkFor(symbol).second

    private var seriesJob: Job? = null

    init {
        viewModelScope.launch {
            while (isActive) {
                runCatching { c.market.quote(symbol, maxAgeMs = 20_000) }
                    .onSuccess { _quoteError.value = null }
                    .onFailure { if (quote.value == null) _quoteError.value = "Nie znaleziono notowań dla $symbol." }
                delay(30_000)
            }
        }
        loadSeries()
        loadAnalytics()
        viewModelScope.launch { c.game.dispatch(GameEvent.AssetViewed(symbol)) }
    }

    private fun assetClass(): AssetClass =
        quote.value?.assetClass ?: Catalog.find(symbol)?.assetClass ?: AssetClass.STOCK

    fun setRange(r: ChartRange) {
        _range.value = r; loadSeries()
    }

    fun setChartType(t: ChartType) {
        _chartType.value = t
    }

    fun setOverlays(o: ChartOverlays) {
        _overlays.value = o
    }

    fun loadSeries() {
        seriesJob?.cancel()
        seriesJob = viewModelScope.launch {
            _series.value = _series.value.copy(loading = true, error = null)
            _series.value = runCatching { c.market.series(symbol, _range.value) }
                .fold({ Loadable(it, false) }, { Loadable(null, false, "Nie udało się pobrać wykresu.") })
        }
    }

    fun loadAnalytics() {
        viewModelScope.launch {
            _risk.value = Loadable(); _technical.value = Loadable()
            val (benchSymbol, benchName) = Catalog.benchmarkFor(symbol)
            val historyJob = async { runCatching { c.market.dailyHistory(symbol, "2y") }.getOrNull() }
            val benchJob = async { runCatching { c.market.dailyHistory(benchSymbol, "2y") }.getOrNull() }
            val history = historyJob.await()
            if (history == null || history.candles.size < 30) {
                val msg = "Za mało danych historycznych do analizy (potrzeba min. 30 sesji)."
                _risk.value = Loadable(null, false, msg); _technical.value = Loadable(null, false, msg)
                return@launch
            }
            val bench = if (benchSymbol == symbol) null else benchJob.await()
            val crypto = assetClass() == AssetClass.CRYPTO
            val ppy = if (crypto) 365 else 252
            val (risk, tech) = withContext(Dispatchers.Default) {
                RiskAnalytics.compute(history.candles, bench?.candles, benchName, ppy) to TechnicalAnalysis.compute(history.candles)
            }
            _risk.value = Loadable(risk, false, if (risk == null) "Brak wystarczających danych." else null)
            _technical.value = Loadable(tech, false, if (tech == null) "Brak wystarczających danych." else null)
        }
        viewModelScope.launch {
            delay(150)
            val cls = assetClass()
            _fundamentals.value = Loadable()
            val f = runCatching { c.fundamentals.fundamentals(symbol, cls) }.getOrNull()
            _fundamentals.value = Loadable(f, false, if (f == null) "Nie udało się pobrać danych fundamentalnych." else null)
            if (f != null && (cls == AssetClass.STOCK || cls == AssetClass.OTHER)) {
                val financialSector = f.profile?.sector?.contains("Financial", ignoreCase = true) == true
                _scorecard.value = FundamentalAnalysis.scorecard(f, financialSector)
            }
        }
        viewModelScope.launch {
            if (!supportsNews) return@launch
            _news.value = Loadable(loading = true)
            _news.value = Loadable(c.fundamentals.news(symbol), false)
            _recs.value = c.fundamentals.recommendations(symbol)
        }
    }

    fun onTabOpened(tab: String) {
        viewModelScope.launch { c.game.dispatch(GameEvent.TabOpened(tab)) }
    }

    fun toggleWatch() {
        viewModelScope.launch {
            val added = symbol !in c.users.current.watchlist
            c.users.update { s -> s.copy(watchlist = if (added) s.watchlist + symbol else s.watchlist - symbol) }
            if (added) c.game.dispatch(GameEvent.WatchlistAdded)
        }
    }

    fun preview(side: Side, quantity: Double): OrderPreview? = quote.value?.let { c.trading.preview(side, it, quantity) }

    fun maxBuyQuantity(step: Double): Double {
        val q = quote.value ?: return 0.0
        return com.example.myapplication.domain.trading.FeeCalculator.maxAffordable(
            c.users.current.cash, q.price, q.currency, c.users.current.currency, c.fx.rates.value, step,
        )
    }

    suspend fun submit(side: Side, quantity: Double): TradeResult {
        val q = runCatching { c.market.quote(symbol, maxAgeMs = 10_000) }.getOrNull() ?: quote.value
            ?: return TradeResult.Failure("Brak aktualnego kursu.")
        return c.trading.execute(side, q, quantity)
    }
}
