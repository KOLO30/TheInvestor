package com.example.myapplication.ui.screens.asset

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.model.Quote
import com.example.myapplication.domain.analytics.Rating
import com.example.myapplication.ui.components.DonutChart
import com.example.myapplication.ui.components.DonutSlice
import com.example.myapplication.ui.components.ErrorBox
import com.example.myapplication.ui.components.InfoIcon
import com.example.myapplication.ui.components.LoadingBox
import com.example.myapplication.ui.components.MetricRow
import com.example.myapplication.ui.components.RatingDot
import com.example.myapplication.ui.components.SectionCard
import com.example.myapplication.ui.components.gainLossColor
import com.example.myapplication.ui.theme.AppColors
import com.example.myapplication.ui.theme.NumberStyle
import com.example.myapplication.util.Fmt

@Composable
fun FundamentalsTab(vm: AssetViewModel) {
    val fund by vm.fundamentals.collectAsState()
    val score by vm.scorecard.collectAsState()
    when {
        fund.loading -> { LoadingBox(text = "Pobieram wskaźniki…"); return }
        fund.data == null -> { ErrorBox(fund.error ?: "Brak danych.", onRetry = vm::loadAnalytics); return }
    }
    val card = score
    if (card == null || card.groups.isEmpty()) {
        ErrorBox("Dla tego waloru nie ma danych fundamentalnych.")
        return
    }
    val f = fund.data!!
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ScoreGauge(card.overall ?: 0)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(card.verdict, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Ocena łączy wycenę, rentowność, kondycję finansową, wzrost i dywidendę. Każdy wskaźnik oceniamy na zielono (dobrze), żółto (przeciętnie) lub czerwono (słabo).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            card.groups.forEach { g ->
                val s = g.score
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(g.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(140.dp))
                    Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                        if (s != null) Box(
                            Modifier.fillMaxWidth(s.toFloat().coerceIn(0.03f, 1f)).height(8.dp).clip(RoundedCornerShape(4.dp))
                                .background(if (s >= 0.6) AppColors.market.gain else if (s >= 0.4) AppColors.market.gold else AppColors.market.loss)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(s?.let { "${(it * 100).toInt()}" } ?: "—", style = MaterialTheme.typography.labelMedium.merge(NumberStyle), modifier = Modifier.width(28.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            com.example.myapplication.ui.components.DisclaimerNote(com.example.myapplication.legal.Legal.FUNDAMENTALS_NOTE)
        }
        card.groups.forEach { g ->
            SectionCard(title = g.title) {
                g.items.forEach { a ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        RatingDot(a.rating)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(a.label, style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.width(6.dp))
                                InfoIcon(a.glossaryKey)
                            }
                            Text(a.comment, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            a.value,
                            style = MaterialTheme.typography.titleSmall.merge(NumberStyle),
                            color = when (a.rating) {
                                Rating.GOOD -> AppColors.market.gain
                                Rating.WEAK -> AppColors.market.loss
                                Rating.FAIR -> AppColors.market.gold
                                Rating.NONE -> MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }
            }
        }
        f.health?.let { h ->
            val cur = f.financialCurrency ?: ""
            SectionCard(title = "Dane finansowe (12 mies.)", subtitle = if (cur.isNotBlank()) "Waluta sprawozdań: $cur" else null) {
                MetricRow("Przychody", Fmt.compact(h.revenue, cur))
                MetricRow("EBITDA", Fmt.compact(h.ebitda, cur))
                MetricRow("Przepływy operacyjne", Fmt.compact(h.operatingCashflow, cur))
                MetricRow("Wolne przepływy (FCF)", Fmt.compact(h.freeCashflow, cur), valueColor = gainLossColor(h.freeCashflow), glossaryKey = "fcf")
                MetricRow("Gotówka", Fmt.compact(h.totalCash, cur))
                MetricRow("Dług całkowity", Fmt.compact(h.totalDebt, cur))
                f.stats?.bookValuePerShare?.let { MetricRow("Wartość księgowa na akcję", Fmt.price(it)) }
                f.stats?.heldByInstitutions?.let { MetricRow("Akcje w rękach instytucji", Fmt.pct(it, 1)) }
                f.stats?.heldByInsiders?.let { MetricRow("Akcje w rękach insiderów", Fmt.pct(it, 1)) }
            }
        }
    }
}

@Composable
fun ScoreGauge(score: Int, size: androidx.compose.ui.unit.Dp = 92.dp) {
    val color = if (score >= 60) AppColors.market.gain else if (score >= 40) AppColors.market.gold else AppColors.market.loss
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = 10.dp.toPx()
            val arc = Size(this.size.width - stroke, this.size.height - stroke)
            val tl = Offset(stroke / 2, stroke / 2)
            drawArc(track, 135f, 270f, false, tl, arc, style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(color, 135f, 270f * score / 100f, false, tl, arc, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$score", style = MaterialTheme.typography.headlineSmall.merge(NumberStyle), fontWeight = FontWeight.Bold, color = color)
            Text("/100", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun FundTab(vm: AssetViewModel, q: Quote) {
    val fund by vm.fundamentals.collectAsState()
    when {
        fund.loading -> { LoadingBox(); return }
        fund.data?.fund == null -> { ErrorBox("Brak szczegółowych danych o funduszu."); return }
    }
    val f = fund.data!!.fund!!
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard(title = "Informacje o funduszu") {
            f.family?.let { MetricRow("Zarządzający", it) }
            f.category?.let { MetricRow("Kategoria", it) }
            MetricRow("Koszty roczne (TER)", Fmt.pct(f.expenseRatio), glossaryKey = "ter",
                valueColor = when {
                    f.expenseRatio == null -> MaterialTheme.colorScheme.onSurface
                    f.expenseRatio <= 0.0025 -> AppColors.market.gain
                    f.expenseRatio <= 0.006 -> AppColors.market.gold
                    else -> AppColors.market.loss
                })
            f.totalAssets?.let { MetricRow("Aktywa funduszu", Fmt.compact(it, q.currency)) }
            f.yield?.let { MetricRow("Stopa dystrybucji", Fmt.pct(it)) }
            f.ytdReturn?.let { MetricRow("Wynik od początku roku", Fmt.signedPct(it), valueColor = gainLossColor(it)) }
            f.threeYearReturn?.let { MetricRow("Śr. roczny wynik 3 lata", Fmt.signedPct(it), valueColor = gainLossColor(it)) }
            f.fiveYearReturn?.let { MetricRow("Śr. roczny wynik 5 lat", Fmt.signedPct(it), valueColor = gainLossColor(it)) }
        }
        if (f.topHoldings.isNotEmpty()) {
            SectionCard(title = "Największe składniki", subtitle = "Udział w aktywach funduszu") {
                val max = f.topHoldings.maxOf { it.second }
                f.topHoldings.forEach { (name, pct) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(130.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                            Box(Modifier.fillMaxWidth((pct / max).toFloat()).height(8.dp).clip(RoundedCornerShape(4.dp)).background(AppColors.market.chartAccent))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(Fmt.pct(pct, 1), style = MaterialTheme.typography.labelMedium.merge(NumberStyle), modifier = Modifier.width(48.dp))
                    }
                }
            }
        }
        if (f.sectors.isNotEmpty()) {
            SectionCard(title = "Struktura sektorowa") {
                val total = f.sectors.sumOf { it.second }
                DonutChart(f.sectors.map { DonutSlice(it.first, it.second, it.second / total) }) {
                    Text("${f.sectors.size}\nsektorów", style = MaterialTheme.typography.labelMedium, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Text(
            "ETF to koszyk wielu walorów — jedną transakcją rozpraszasz ryzyko. Zwróć uwagę na niski TER i dużą wartość aktywów.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
