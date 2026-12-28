package com.example.myapplication.ui.screens.asset

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.model.AssetClass
import com.example.myapplication.data.model.Candle
import com.example.myapplication.data.model.ChartRange
import com.example.myapplication.data.model.Quote
import com.example.myapplication.domain.trading.PortfolioValuation
import com.example.myapplication.domain.trading.Side
import com.example.myapplication.legal.Legal
import com.example.myapplication.ui.LocalBrowseOnly
import com.example.myapplication.ui.LocalContainer
import com.example.myapplication.ui.appViewModel
import com.example.myapplication.ui.components.DisclaimerNote
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.myapplication.ui.components.AssetAvatar
import com.example.myapplication.ui.components.ChartType
import com.example.myapplication.ui.components.ErrorBox
import com.example.myapplication.ui.components.LegendDot
import com.example.myapplication.ui.components.LoadingBox
import com.example.myapplication.ui.components.MetricRow
import com.example.myapplication.ui.components.PillTabs
import com.example.myapplication.ui.components.PriceChart
import com.example.myapplication.ui.components.SectionCard
import com.example.myapplication.ui.components.gainLossColor
import com.example.myapplication.ui.theme.AppColors
import com.example.myapplication.ui.theme.NumberStyle
import com.example.myapplication.util.Fmt

private data class AssetTab(val key: String, val label: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetScreen(symbol: String, onBack: () -> Unit) {
    val vm = appViewModel(key = "asset-$symbol") { AssetViewModel(it, symbol) }
    val quote by vm.quote.collectAsState()
    val quoteError by vm.quoteError.collectAsState()
    val user by vm.user.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var orderSide by remember { mutableStateOf<Side?>(null) }
    val browseOnly = LocalBrowseOnly.current
    val container = LocalContainer.current
    val scope = rememberCoroutineScope()

    val position = user?.positions?.firstOrNull { it.symbol == symbol }
    val watched = user?.watchlist?.contains(symbol) == true
    val cls = quote?.assetClass ?: AssetClass.STOCK

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(symbol, style = MaterialTheme.typography.titleMedium)
                        quote?.let {
                            Text(it.exchange, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Wróć") } },
                actions = {
                    IconButton(onClick = vm::toggleWatch) {
                        Icon(
                            if (watched) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            "Obserwuj", tint = if (watched) AppColors.market.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            if (browseOnly && quote != null) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, tonalElevation = 3.dp) {
                    OutlinedButton(
                        onClick = { scope.launch { container.settings.setBrowseOnly(false) } },
                        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp).height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) { Text("🎮 Chcesz poćwiczyć inwestowanie? Załóż konto symulatora") }
                }
            } else if (quote != null && cls.tradable) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, tonalElevation = 3.dp) {
                    Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { orderSide = Side.SELL },
                            enabled = position != null,
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.market.loss),
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) { Text("SPRZEDAJ", fontWeight = FontWeight.Bold) }
                        Button(
                            onClick = { orderSide = Side.BUY },
                            colors = ButtonDefaults.buttonColors(containerColor = AppColors.market.gain),
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) { Text("KUP", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        },
    ) { padding ->
        val q = quote
        if (q == null) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                if (quoteError != null) ErrorBox(quoteError!!, onRetry = vm::loadSeries) else LoadingBox(text = "Pobieram notowania…")
            }
            return@Scaffold
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChartSection(vm, q)

            if (position != null) {
                val fx by vm.fx.collectAsState()
                val summary = PortfolioValuation.compute(user!!, mapOf(symbol to q), fx)
                summary.positions.firstOrNull { it.position.symbol == symbol }?.let { pv ->
                    SectionCard(title = "Twoja pozycja") {
                        val ccy = user!!.currency
                        MetricRow("Ilość", Fmt.quantity(pv.position.quantity))
                        MetricRow("Średnia cena zakupu", Fmt.priceIn(pv.position.avgPrice, pv.position.currency))
                        MetricRow("Zmiana ceny od zakupu", Fmt.signedPct(pv.pricePnlPct), valueColor = gainLossColor(pv.pricePnlPct))
                        MetricRow("Koszt zakupu (z opłatami)", Fmt.money(pv.position.costBase, ccy))
                        MetricRow("Wartość obecna", Fmt.money(pv.valueAccount, ccy))
                        MetricRow(
                            "Wynik (po opłatach i walucie)",
                            "${Fmt.signedMoney(pv.pnlAccount, ccy)} (${Fmt.signedPct(pv.pnlPct)})",
                            valueColor = gainLossColor(pv.pnlAccount),
                        )
                    }
                }
            }

            val tabs = buildList {
                add(AssetTab("overview", "Przegląd"))
                add(AssetTab("risk", "Ryzyko"))
                when (cls) {
                    AssetClass.STOCK, AssetClass.OTHER -> {
                        add(AssetTab("fundamentals", "Fundamenty"))
                        add(AssetTab("financials", "Finanse"))
                    }
                    AssetClass.ETF -> add(AssetTab("fund", "Fundusz"))
                    else -> {}
                }
                add(AssetTab("technical", "Technika"))
            }
            var tab by rememberSaveable { mutableIntStateOf(0) }
            val current = tabs.getOrElse(tab) { tabs.first() }
            LaunchedEffect(current.key) { vm.onTabOpened(current.key) }
            PrimaryScrollableTabRow(
                selectedTabIndex = tabs.indexOf(current),
                containerColor = MaterialTheme.colorScheme.background,
                edgePadding = 0.dp,
                divider = {},
            ) {
                tabs.forEachIndexed { i, t ->
                    Tab(selected = current == t, onClick = { tab = i }, text = { Text(t.label, fontWeight = FontWeight.SemiBold) })
                }
            }
            when (current.key) {
                "overview" -> OverviewTab(vm, q)
                "risk" -> RiskTab(vm, q)
                "fundamentals" -> FundamentalsTab(vm)
                "financials" -> FinancialsTab(vm)
                "fund" -> FundTab(vm, q)
                "technical" -> TechnicalTab(vm, q)
            }
            DisclaimerNote(
                "${Legal.SHORT_DISCLAIMER} ${Legal.DATA_NOTE} Źródła: Yahoo Finance, NBP.",
                Modifier.padding(vertical = 12.dp),
            )
        }
    }

    orderSide?.let { side ->
        OrderSheet(vm = vm, initialSide = side, onDismiss = { orderSide = null }, snackbar = snackbar)
    }
}

@Composable
private fun ChartSection(vm: AssetViewModel, q: Quote) {
    val series by vm.series.collectAsState()
    val range by vm.range.collectAsState()
    val type by vm.chartType.collectAsState()
    val overlays by vm.overlays.collectAsState()
    val ranges by vm.availableRanges.collectAsState()
    val firstTrade by vm.firstTradeTime.collectAsState()
    var hover by remember { mutableStateOf<Candle?>(null) }

    val candles = series.data?.candles.orEmpty()
    val first = candles.firstOrNull()
    val shortHistory = !range.intraday && first != null && range.days?.let { d ->
        first.time > System.currentTimeMillis() - d * 86_400_000L * 0.9
    } == true
    val baseline = if (range == ChartRange.D1) q.previousClose else first?.open
    val shownPrice = hover?.close ?: q.price
    val change = if (range == ChartRange.D1) q.change else (baseline?.let { q.price - it } ?: q.change)
    val changePct = if (range == ChartRange.D1) q.changePct / 100 else (baseline?.let { if (it > 0) q.price / it - 1 else null })

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AssetAvatar(q.symbol, q.assetClass, 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(q.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(if (q.isMarketOpen) AppColors.market.gain else AppColors.market.neutral))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        (if (q.isMarketOpen) "Rynek otwarty" else "Rynek zamknięty") + " · ${Fmt.dateTime(q.marketTime)}",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(Fmt.price(shownPrice), style = MaterialTheme.typography.displaySmall.merge(NumberStyle))
            Spacer(Modifier.width(6.dp))
            Text(q.currency, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
        }
        val h = hover
        if (h != null) {
            Text(
                "${if (series.data?.intraday == true) Fmt.dateTime(h.time) else Fmt.date(h.time)} · O ${Fmt.price(h.open)}  H ${Fmt.price(h.high)}  L ${Fmt.price(h.low)}  Z ${Fmt.price(h.close)}",
                style = MaterialTheme.typography.bodySmall.merge(NumberStyle),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                "${Fmt.signedPct(changePct)}  (${if (change > 0) "+" else ""}${Fmt.price(change)})  " + when {
                    range == ChartRange.D1 -> "dziś"
                    (range == ChartRange.MAX || shortHistory) && first != null -> "od ${Fmt.date(first.time)}"
                    else -> range.label
                },
                style = MaterialTheme.typography.titleSmall.merge(NumberStyle),
                color = gainLossColor(change),
            )
        }
        Spacer(Modifier.height(10.dp))

        Box(Modifier.fillMaxWidth().height(290.dp)) {
            when {
                series.loading && candles.isEmpty() -> LoadingBox()
                series.error != null && candles.isEmpty() -> ErrorBox(series.error!!, onRetry = vm::loadSeries)
                candles.size < 2 -> ErrorBox("Brak danych dla wybranego zakresu.")
                else -> PriceChart(
                    candles = candles,
                    type = type,
                    overlays = overlays,
                    intraday = series.data?.intraday == true,
                    baseline = if (range == ChartRange.D1) q.previousClose else null,
                    onHover = { hover = it },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        PillTabs(ranges.map { it.label }, ranges.indexOf(range), { vm.setRange(ranges[it]) })
        val hidden = ChartRange.entries.size - ranges.size
        val note = when {
            hidden > 0 && firstTrade != null ->
                "Notowania od ${Fmt.date(firstTrade!!)}. Dłuższe zakresy są ukryte, a MAX pokazuje całą dostępną historię."
            shortHistory -> "Dane dostępne od ${Fmt.date(first!!.time)}. Wykres pokazuje cały dostępny okres."
            else -> null
        }
        note?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = overlays.sma50, onClick = { vm.setOverlays(overlays.copy(sma50 = !overlays.sma50)) }, label = { Text("SMA50") })
                FilterChip(selected = overlays.sma200, onClick = { vm.setOverlays(overlays.copy(sma200 = !overlays.sma200)) }, label = { Text("SMA200") })
                FilterChip(selected = overlays.bollinger, onClick = { vm.setOverlays(overlays.copy(bollinger = !overlays.bollinger)) }, label = { Text("Bollinger") })
                FilterChip(selected = overlays.volume, onClick = { vm.setOverlays(overlays.copy(volume = !overlays.volume)) }, label = { Text("Wolumen") })
            }
            IconToggleButton(checked = type == ChartType.LINE, onCheckedChange = { vm.setChartType(ChartType.LINE) }) {
                Icon(Icons.AutoMirrored.Filled.ShowChart, "Wykres liniowy", tint = if (type == ChartType.LINE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconToggleButton(checked = type == ChartType.CANDLES, onCheckedChange = { vm.setChartType(ChartType.CANDLES) }) {
                Icon(Icons.Filled.CandlestickChart, "Świece", tint = if (type == ChartType.CANDLES) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (overlays.sma50 || overlays.sma200 || overlays.bollinger) {
            Row(Modifier.padding(top = 4.dp)) {
                if (overlays.sma50) LegendDot(AppColors.market.sma50, "SMA50")
                if (overlays.sma200) LegendDot(AppColors.market.sma200, "SMA200")
                if (overlays.bollinger) LegendDot(AppColors.market.bands, "Wstęgi Bollingera (20, 2)")
            }
            if (candles.size < 200 && overlays.sma200) {
                Text("SMA200 wymaga min. 200 świec — wybierz dłuższy zakres (np. ${if (ChartRange.Y5 in ranges) "5L" else "MAX"}).", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            "Przesuń palcem po wykresie, aby zobaczyć ceny z danego momentu.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
