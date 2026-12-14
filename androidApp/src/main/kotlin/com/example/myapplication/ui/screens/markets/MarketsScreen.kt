package com.example.myapplication.ui.screens.markets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.market.Catalog
import com.example.myapplication.data.market.MarketCategory
import com.example.myapplication.data.model.Instrument
import com.example.myapplication.data.model.Quote
import com.example.myapplication.data.model.SearchResult
import com.example.myapplication.domain.trading.PortfolioValuation
import com.example.myapplication.ui.appViewModel
import com.example.myapplication.ui.components.AssetAvatar
import com.example.myapplication.ui.components.ChangeBadge
import com.example.myapplication.ui.components.EmptyState
import com.example.myapplication.ui.components.ErrorBox
import com.example.myapplication.ui.components.Sparkline
import com.example.myapplication.ui.components.gainLossColor
import com.example.myapplication.ui.theme.AppColors
import com.example.myapplication.ui.theme.NumberStyle
import com.example.myapplication.util.Fmt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketsScreen(onOpenAsset: (String) -> Unit) {
    val vm = appViewModel { MarketsViewModel(it) }
    val quotes by vm.quotes.collectAsState()
    val category by vm.category.collectAsState()
    val query by vm.query.collectAsState()
    val results by vm.results.collectAsState()
    val searching by vm.searching.collectAsState()
    val loading by vm.loading.collectAsState()
    val error by vm.error.collectAsState()
    val user by vm.user.collectAsState()
    val fx by vm.fx.collectAsState()
    val watchlist = user?.watchlist.orEmpty()

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        // Header with account value
        if (com.example.myapplication.ui.LocalBrowseOnly.current) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text("Rynki 👀", style = MaterialTheme.typography.titleMedium)
                Text("Tryb przeglądania — notowania i analizy bez symulatora", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else user?.let { s ->
            val summary = PortfolioValuation.compute(s, quotes, fx)
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Cześć, ${s.nickname.ifBlank { "Inwestorze" }} 👋", style = MaterialTheme.typography.titleMedium)
                    Text("Wartość konta", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(Fmt.money(summary.equity, summary.currency), style = MaterialTheme.typography.titleLarge.merge(NumberStyle))
                    Text(
                        "${Fmt.signedMoney(summary.totalPnl, summary.currency)} (${Fmt.signedPct(summary.totalReturn)})",
                        style = MaterialTheme.typography.bodySmall.merge(NumberStyle),
                        color = gainLossColor(summary.totalPnl),
                    )
                }
            }
        }

        // Search
        TextField(
            value = query,
            onValueChange = vm::setQuery,
            placeholder = { Text("Szukaj spółki, ETF, kryptowaluty…") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { vm.setQuery("") }) { Icon(Icons.Default.Close, "Wyczyść") }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )

        if (results != null || searching) {
            if (searching) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp))
            SearchResults(results.orEmpty(), watchlist, onOpenAsset, vm::toggleWatch)
            return@Column
        }

        IndexStrip(quotes, onOpenAsset)

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 6.dp),
        ) {
            items(MarketCategory.entries.filter { it != MarketCategory.INDICES }) { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { vm.selectCategory(cat) },
                    label = { Text(if (cat == MarketCategory.WATCHLIST) "⭐ ${cat.label}" else cat.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    border = null,
                )
            }
        }

        val instruments = remember(category, watchlist) { vm.instruments() }
        PullToRefreshBox(isRefreshing = loading, onRefresh = vm::refresh, modifier = Modifier.fillMaxSize()) {
            when {
                category == MarketCategory.WATCHLIST && instruments.isEmpty() ->
                    EmptyState("⭐", "Brak obserwowanych", "Otwórz kartę dowolnego waloru i dotknij gwiazdki, aby dodać go tutaj.")
                error != null && instruments.none { quotes.containsKey(it.symbol) } ->
                    ErrorBox(error!!, onRetry = vm::refresh)
                else -> LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
                    items(instruments, key = { it.symbol }) { inst ->
                        InstrumentRow(inst, quotes[inst.symbol], inst.symbol in watchlist, onClick = { onOpenAsset(inst.symbol) })
                    }
                    item {
                        Text(
                            "Dane: Yahoo Finance (mogą być opóźnione do 15 min). Kursy walut: NBP, tabela A.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IndexStrip(quotes: Map<String, Quote>, onOpen: (String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 10.dp),
    ) {
        items(Catalog.indices) { inst ->
            val q = quotes[inst.symbol]
            Column(
                Modifier
                    .width(132.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable { onOpen(inst.symbol) }
                    .padding(10.dp)
            ) {
                Text(inst.name, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(Fmt.price(q?.price), style = MaterialTheme.typography.titleSmall.merge(NumberStyle))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        Fmt.signedPctPoints(q?.changePct),
                        style = MaterialTheme.typography.labelSmall.merge(NumberStyle),
                        color = gainLossColor(q?.changePct),
                        modifier = Modifier.weight(1f),
                    )
                    q?.let { Sparkline(it.spark, Modifier.width(44.dp).height(18.dp), baseline = it.previousClose) }
                }
            }
        }
    }
}

@Composable
private fun InstrumentRow(inst: Instrument, q: Quote?, watched: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AssetAvatar(inst.symbol, q?.assetClass ?: inst.assetClass)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (inst.name == inst.symbol) (q?.name ?: inst.symbol) else inst.name,
                    style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (watched) {
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.Star, null, tint = AppColors.market.gold, modifier = Modifier.size(14.dp))
                }
            }
            Text(
                "${inst.symbol} · ${inst.region.flag} ${q?.exchange ?: inst.region.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (q != null) {
            Sparkline(q.spark, Modifier.width(64.dp).height(30.dp).padding(horizontal = 6.dp), baseline = q.previousClose)
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.width(98.dp)) {
                Text(Fmt.priceIn(q.price, q.currency), style = MaterialTheme.typography.titleSmall.merge(NumberStyle), fontWeight = FontWeight.SemiBold, maxLines = 1)
                Spacer(Modifier.height(2.dp))
                ChangeBadge(q.changePct)
            }
        } else {
            Box(Modifier.width(98.dp).height(36.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh))
        }
    }
}

@Composable
private fun SearchResults(results: List<SearchResult>, watchlist: List<String>, onOpen: (String) -> Unit, onToggle: (String) -> Unit) {
    if (results.isEmpty()) {
        EmptyState("🔍", "Brak wyników", "Spróbuj wpisać nazwę spółki (np. „Orlen”, „Apple”) lub symbol (np. „CDR.WA”).")
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp)) {
        items(results, key = { it.symbol }) { r ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable { onOpen(r.symbol) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AssetAvatar(r.symbol, r.assetClass)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(r.symbol, r.exchange.ifBlank { null }, r.assetClass.label, r.sector).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = { onToggle(r.symbol) }) {
                    val w = r.symbol in watchlist
                    Icon(if (w) Icons.Filled.Star else Icons.Outlined.StarOutline, "Obserwuj", tint = if (w) AppColors.market.gold else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
