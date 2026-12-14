package com.example.myapplication.ui.screens.portfolio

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.model.Transaction
import com.example.myapplication.data.model.TxType
import com.example.myapplication.domain.trading.PortfolioSummary
import com.example.myapplication.domain.trading.PortfolioValuation
import com.example.myapplication.domain.trading.PositionView
import com.example.myapplication.ui.LocalContainer
import com.example.myapplication.ui.components.AreaChart
import com.example.myapplication.ui.components.AssetAvatar
import com.example.myapplication.ui.components.ChangeBadge
import com.example.myapplication.ui.components.DonutChart
import com.example.myapplication.ui.components.DonutSlice
import com.example.myapplication.ui.components.EmptyState
import com.example.myapplication.ui.components.LegendDot
import com.example.myapplication.ui.components.MetricRow
import com.example.myapplication.ui.components.PillTabs
import com.example.myapplication.ui.components.SectionCard
import com.example.myapplication.ui.components.gainLossColor
import com.example.myapplication.ui.theme.AppColors
import com.example.myapplication.ui.theme.NumberStyle
import com.example.myapplication.util.Fmt
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun PortfolioScreen(onOpenAsset: (String) -> Unit, onGoToMarkets: () -> Unit) {
    val c = LocalContainer.current
    val user by c.users.state.collectAsState()
    val quotes by c.market.quotes.collectAsState()
    val fx by c.fx.rates.collectAsState()
    val s = user ?: return
    LaunchedEffect(s.positions.map { it.symbol }) {
        runCatching { c.market.quotes(s.positions.map { it.symbol }) }
    }
    val summary = PortfolioValuation.compute(s, quotes, fx)
    var tab by rememberSaveable { mutableIntStateOf(0) }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("Mój portfel", style = MaterialTheme.typography.headlineSmall) }
        item { SummaryCard(summary) }
        if (s.equityHistory.size >= 2) {
            item {
                SectionCard(title = "Wartość konta w czasie") {
                    val zone = ZoneId.systemDefault()
                    fun t(day: Long) = LocalDate.ofEpochDay(day).atStartOfDay(zone).toInstant().toEpochMilli()
                    AreaChart(
                        s.equityHistory.map { t(it.day) to it.equity },
                        secondary = s.equityHistory.map { t(it.day) to it.contributed },
                        color = gainLossColor(summary.totalPnl),
                        format = { Fmt.compact(it) },
                        height = 170.dp,
                    )
                    Row(Modifier.padding(top = 6.dp)) {
                        LegendDot(gainLossColor(summary.totalPnl), "Wartość konta")
                        LegendDot(AppColors.market.neutral, "Kapitał + nagrody")
                    }
                }
            }
        }
        item { PillTabs(listOf("Pozycje (${s.positions.size})", "Historia", "Struktura"), tab, { tab = it }) }
        when (tab) {
            0 -> if (summary.positions.isEmpty()) {
                item {
                    EmptyState(
                        "🧺", "Nie masz jeszcze walorów",
                        "Przejdź do zakładki Rynki, wybierz spółkę, przeanalizuj ją i kup pierwsze akcje.",
                        actionLabel = "Przeglądaj rynki", onAction = onGoToMarkets,
                    )
                }
            } else {
                items(summary.positions, key = { it.position.symbol }) { pv -> PositionRow(pv, summary.currency) { onOpenAsset(pv.position.symbol) } }
            }
            1 -> {
                val tx = s.transactions.reversed()
                items(tx, key = { it.id }) { t -> TransactionRow(t, s.currency) { t.symbol?.let(onOpenAsset) } }
            }
            else -> {
                item { StructureSection(summary) }
                item { StatsSection(summary, s.transactions) }
            }
        }
    }
}

@Composable
private fun SummaryCard(s: PortfolioSummary) {
    val positive = s.totalPnl >= 0
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surfaceContainerHigh)
                )
            )
            .padding(18.dp)
    ) {
        Column {
            Text("Wartość konta", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(Fmt.money(s.equity, s.currency), style = MaterialTheme.typography.headlineLarge.merge(NumberStyle))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${Fmt.signedMoney(s.totalPnl, s.currency)} ",
                    style = MaterialTheme.typography.titleMedium.merge(NumberStyle),
                    color = if (positive) AppColors.market.gain else AppColors.market.loss,
                )
                ChangeBadge(s.totalReturn, isRatio = true)
                Spacer(Modifier.width(6.dp))
                Text("łącznie", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(14.dp))
            Row {
                Mini("Gotówka", Fmt.money(s.cash, s.currency), Modifier.weight(1f))
                Mini("W walorach", Fmt.money(s.positionsValue, s.currency), Modifier.weight(1f))
                Mini("Dziś", Fmt.signedMoney(s.dayChange, s.currency), Modifier.weight(1f), gainLossColor(s.dayChange))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Wynik liczony względem kapitału startowego i otrzymanych nagród (${Fmt.money(s.contributed, s.currency)}), więc bonusy nie zawyżają stopy zwrotu.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Mini(label: String, value: String, modifier: Modifier, color: Color = MaterialTheme.colorScheme.onSurface) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium.merge(NumberStyle), fontWeight = FontWeight.SemiBold, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PositionRow(pv: PositionView, ccy: String, onClick: () -> Unit) {
    val p = pv.position
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AssetAvatar(p.symbol, p.assetClass)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${Fmt.quantity(p.quantity)} × ${Fmt.priceIn(pv.price, p.currency)}",
                style = MaterialTheme.typography.bodySmall.merge(NumberStyle),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "śr. ${Fmt.price(p.avgPrice)} · udział ${Fmt.pct(pv.weight, 1)}",
                style = MaterialTheme.typography.labelSmall.merge(NumberStyle),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(Fmt.money(pv.valueAccount, ccy), style = MaterialTheme.typography.titleSmall.merge(NumberStyle))
            Text(Fmt.signedMoney(pv.pnlAccount, ccy), style = MaterialTheme.typography.bodySmall.merge(NumberStyle), color = gainLossColor(pv.pnlAccount))
            ChangeBadge(pv.pnlPct, isRatio = true)
        }
    }
}

@Composable
private fun TransactionRow(t: Transaction, ccy: String, onClick: () -> Unit) {
    val (emoji, title, color) = when (t.type) {
        TxType.BUY -> Triple("🟢", "Kupno ${t.symbol}", AppColors.market.gain)
        TxType.SELL -> Triple("🔴", "Sprzedaż ${t.symbol}", AppColors.market.loss)
        TxType.BONUS -> Triple("🎁", t.note.ifBlank { "Nagroda" }, AppColors.market.gold)
        TxType.START -> Triple("🏁", t.note.ifBlank { "Start konta" }, MaterialTheme.colorScheme.primary)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(enabled = t.symbol != null, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
            Text(emoji, fontSize = 16.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (t.type == TxType.BUY || t.type == TxType.SELL) {
                Text(
                    "${Fmt.quantity(t.quantity)} × ${Fmt.priceIn(t.price, t.currency)}" +
                        (if (t.currency != ccy) " · kurs ${Fmt.num(t.fxRate, 4)}" else ""),
                    style = MaterialTheme.typography.labelSmall.merge(NumberStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Prowizja ${Fmt.money(t.commission, ccy)}" + (if (t.fxFee > 0) " · przewalutowanie ${Fmt.money(t.fxFee, ccy)}" else ""),
                    style = MaterialTheme.typography.labelSmall.merge(NumberStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(Fmt.dateTime(t.time), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(Fmt.signedMoney(t.cashChange, ccy), style = MaterialTheme.typography.bodyMedium.merge(NumberStyle), fontWeight = FontWeight.SemiBold)
            t.realizedPnl?.let {
                Text("wynik ${Fmt.signedMoney(it, ccy)}", style = MaterialTheme.typography.labelSmall.merge(NumberStyle), color = gainLossColor(it))
            }
        }
    }
}

@Composable
private fun StructureSection(s: PortfolioSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard(title = "Rodzaje aktywów") {
            DonutChart(s.byClass.map { DonutSlice(it.label, it.value, it.share) }) {
                Text("${s.positions.size}\nwalorów", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (s.byRegion.isNotEmpty()) {
            SectionCard(title = "Regiony") { DonutChart(s.byRegion.map { DonutSlice(it.label, it.value, it.share) }) }
        }
        SectionCard(title = "Ekspozycja walutowa", subtitle = "Udział wartości w danej walucie (z gotówką)") {
            DonutChart(s.byCurrency.map { DonutSlice(it.label, it.value, it.share) })
            val foreign = s.byCurrency.filter { it.label != s.currency }.sumOf { it.share }
            if (foreign > 0) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "${Fmt.pct(foreign, 0)} portfela jest w walutach obcych — zmiany kursów wpływają na Twój wynik.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val top = s.positions.maxByOrNull { it.weight }
        if (top != null && top.weight > 0.3) {
            SectionCard(title = "⚠️ Koncentracja") {
                Text(
                    "${top.position.name} to ${Fmt.pct(top.weight, 0)} Twojego konta. Profesjonaliści rzadko przekraczają 10–20% w jednym walorze — rozważ dywersyfikację.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun StatsSection(s: PortfolioSummary, txs: List<Transaction>) {
    val sells = txs.filter { it.type == TxType.SELL }
    val wins = sells.count { (it.realizedPnl ?: 0.0) > 0 }
    SectionCard(title = "Statystyki") {
        MetricRow("Kapitał startowy + nagrody", Fmt.money(s.contributed, s.currency))
        MetricRow("Zysk/strata zrealizowana", Fmt.signedMoney(s.realizedPnl, s.currency), valueColor = gainLossColor(s.realizedPnl))
        MetricRow("Zysk/strata niezrealizowana", Fmt.signedMoney(s.unrealizedPnl, s.currency), valueColor = gainLossColor(s.unrealizedPnl))
        MetricRow("Zapłacone prowizje i przewalutowania", Fmt.money(s.feesPaid, s.currency), valueColor = AppColors.market.loss, glossaryKey = "commission")
        MetricRow("Liczba transakcji", "${txs.count { it.type == TxType.BUY || it.type == TxType.SELL }}")
        if (sells.isNotEmpty()) MetricRow("Skuteczność sprzedaży", "${Fmt.pct(wins.toDouble() / sells.size, 0)} ($wins z ${sells.size})")
        MetricRow("Otrzymane nagrody", Fmt.money(txs.filter { it.type == TxType.BONUS }.sumOf { it.cashChange }, s.currency), valueColor = AppColors.market.gold)
    }
}
