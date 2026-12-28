package com.example.myapplication.ui.screens.asset

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.model.Quote
import com.example.myapplication.domain.analytics.Verdict
import com.example.myapplication.ui.LocalContainer
import com.example.myapplication.legal.Legal
import com.example.myapplication.ui.components.DisclaimerNote
import com.example.myapplication.ui.components.EmptyState
import com.example.myapplication.ui.components.ErrorBox
import com.example.myapplication.ui.components.InfoIcon
import com.example.myapplication.ui.components.LegendDot
import com.example.myapplication.ui.components.LoadingBox
import com.example.myapplication.ui.components.MacdChart
import com.example.myapplication.ui.components.MetricRow
import com.example.myapplication.ui.components.OscillatorChart
import com.example.myapplication.ui.components.SectionCard
import com.example.myapplication.ui.components.VerdictChip
import com.example.myapplication.ui.components.gainLossColor
import com.example.myapplication.ui.theme.AppColors
import com.example.myapplication.util.Fmt
import kotlinx.coroutines.launch

@Composable
fun TechnicalTab(vm: AssetViewModel, q: Quote) {
    val state by vm.technical.collectAsState()
    when {
        state.loading -> { LoadingBox(text = "Liczę wskaźniki techniczne…"); return }
        state.data == null -> { ErrorBox(state.error ?: "Brak danych."); return }
    }
    val t = state.data!!
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard(title = "Podsumowanie techniczne", subtitle = "Na podstawie ${t.signals.size} wskaźników (dane dzienne)") {
            val total = (t.buyCount + t.sellCount + t.neutralCount).coerceAtLeast(1)
            Text(
                "${t.summary.emoji} ${t.summary.headline}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                color = when (t.summary) { Verdict.BUY -> AppColors.market.gain; Verdict.SELL -> AppColors.market.loss; else -> AppColors.market.neutral },
            )
            Text(
                "🚀 ${t.buyCount} pozytywne · ⚖️ ${t.neutralCount} neutralne · 🤿 ${t.sellCount} negatywne",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))) {
                if (t.sellCount > 0) Box(Modifier.weight(t.sellCount.toFloat() / total).height(10.dp).background(AppColors.market.loss))
                if (t.neutralCount > 0) Box(Modifier.weight(t.neutralCount.toFloat() / total).height(10.dp).background(AppColors.market.neutral))
                if (t.buyCount > 0) Box(Modifier.weight(t.buyCount.toFloat() / total).height(10.dp).background(AppColors.market.gain))
            }
            Spacer(Modifier.height(10.dp))
            DisclaimerNote(Legal.SIGNALS_NOTE)
        }

        SectionCard(title = "Sygnały") {
            t.signals.forEach { s ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(s.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(6.dp))
                            InfoIcon(s.glossaryKey)
                            Spacer(Modifier.width(6.dp))
                            Text(s.value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(s.comment, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    VerdictChip(s.verdict)
                }
            }
        }

        SectionCard(title = "RSI (14)", subtitle = "Ostatnie ${t.rsiSeries.size} sesji") {
            OscillatorChart(t.rsiSeries)
            Row(Modifier.padding(top = 4.dp)) {
                LegendDot(AppColors.market.loss, "> 70 wykupienie")
                LegendDot(AppColors.market.gain, "< 30 wyprzedanie")
            }
        }
        SectionCard(title = "MACD (12, 26, 9)") {
            MacdChart(t.macdSeries, t.macdSignalSeries, t.macdHistSeries)
            Row(Modifier.padding(top = 4.dp)) {
                LegendDot(AppColors.market.chartAccent, "MACD")
                LegendDot(AppColors.market.gold, "Sygnał")
                LegendDot(AppColors.market.gain, "Histogram")
            }
        }
        SectionCard(title = "Poziomy i wyniki") {
            MetricRow("SMA 20", Fmt.priceIn(t.sma20, q.currency), glossaryKey = "sma")
            MetricRow("SMA 50", Fmt.priceIn(t.sma50, q.currency))
            MetricRow("SMA 200", Fmt.priceIn(t.sma200, q.currency))
            MetricRow("Górna wstęga Bollingera", Fmt.priceIn(t.bbUpper, q.currency), glossaryKey = "bollinger")
            MetricRow("Dolna wstęga Bollingera", Fmt.priceIn(t.bbLower, q.currency))
            MetricRow("ATR (14)", Fmt.priceIn(t.atr14, q.currency), glossaryKey = "atr",
                hint = t.atr14?.let { "≈ ${Fmt.pct(it / t.price, 1)} ceny dziennie" })
            MetricRow("Zmiana 1 mies.", Fmt.signedPct(t.change1m), valueColor = gainLossColor(t.change1m))
            MetricRow("Zmiana 3 mies.", Fmt.signedPct(t.change3m), valueColor = gainLossColor(t.change3m))
            MetricRow("Zmiana 6 mies.", Fmt.signedPct(t.change6m), valueColor = gainLossColor(t.change6m))
            MetricRow("Zmiana 12 mies.", Fmt.signedPct(t.change1y), valueColor = gainLossColor(t.change1y))
        }
    }
}

