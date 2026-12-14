package com.example.myapplication.ui.screens.asset

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.model.AssetClass
import com.example.myapplication.data.model.Quote
import com.example.myapplication.domain.analytics.Verdict
import com.example.myapplication.ui.components.MetricRow
import com.example.myapplication.ui.components.SectionCard
import com.example.myapplication.ui.components.StatGrid
import com.example.myapplication.ui.components.StatTile
import com.example.myapplication.ui.components.gainLossColor
import com.example.myapplication.ui.components.riskColor
import com.example.myapplication.ui.theme.AppColors
import com.example.myapplication.ui.theme.NumberStyle
import com.example.myapplication.util.Fmt

@Composable
fun OverviewTab(vm: AssetViewModel, q: Quote) {
    val risk by vm.risk.collectAsState()
    val tech by vm.technical.collectAsState()
    val fund by vm.fundamentals.collectAsState()
    val score by vm.scorecard.collectAsState()
    val f = fund.data

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard(title = "Karta waloru w skrócie", subtitle = "Automatyczne podsumowanie na podstawie danych") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryTile(
                    "Ryzyko",
                    risk.data?.let { "${it.srri}/7" } ?: if (risk.loading) "…" else "—",
                    risk.data?.riskLabel ?: "",
                    risk.data?.let { riskColor(it.srri) } ?: MaterialTheme.colorScheme.onSurface,
                    Modifier.weight(1f),
                )
                if (q.assetClass == AssetClass.STOCK || q.assetClass == AssetClass.OTHER) {
                    val o = score?.overall
                    SummaryTile(
                        "Fundamenty",
                        o?.let { "$it/100" } ?: if (fund.loading) "…" else "—",
                        score?.verdict ?: "",
                        when {
                            o == null -> MaterialTheme.colorScheme.onSurface
                            o >= 60 -> AppColors.market.gain
                            o >= 40 -> AppColors.market.gold
                            else -> AppColors.market.loss
                        },
                        Modifier.weight(1f),
                    )
                }
                val t = tech.data
                SummaryTile(
                    "Technika",
                    t?.summary?.short ?: if (tech.loading) "…" else "—",
                    t?.let { "${it.buyCount}↑ ${it.neutralCount}• ${it.sellCount}↓" } ?: "",
                    when (t?.summary) {
                        Verdict.BUY -> AppColors.market.gain
                        Verdict.SELL -> AppColors.market.loss
                        else -> AppColors.market.neutral
                    },
                    Modifier.weight(1f),
                )
            }
            risk.data?.let { r ->
                Spacer(Modifier.height(12.dp))
                Text(
                    "W ciągu ${r.periodLabel} kurs zmienił się o ${Fmt.signedPct(r.totalReturn)}" +
                        (r.benchmarkReturn?.let { " (${r.benchmarkName}: ${Fmt.signedPct(it)})" } ?: "") +
                        ". Największy spadek od szczytu wyniósł ${Fmt.pct(r.maxDrawdown)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SectionCard(title = "Kluczowe dane") {
            val s = f?.stats
            StatGrid(
                buildList {
                    add { m -> StatTile("Kurs odniesienia", Fmt.price(q.previousClose), m) }
                    add { m -> StatTile("Zakres dnia", "${Fmt.price(q.dayLow)} – ${Fmt.price(q.dayHigh)}", m) }
                    add { m -> StatTile("Wolumen", Fmt.compact(q.volume), m) }
                    s?.averageVolume?.let { v -> add { m -> StatTile("Śr. wolumen (3M)", Fmt.compact(v), m) } }
                    s?.marketCap?.let { v -> add { m -> StatTile("Kapitalizacja", Fmt.compact(v, q.currency), m, glossaryKey = "market_cap") } }
                    s?.trailingPE?.let { v -> add { m -> StatTile("C/Z", Fmt.ratio(v), m, glossaryKey = "pe") } }
                    s?.eps?.let { v -> add { m -> StatTile("EPS", Fmt.price(v), m, glossaryKey = "eps") } }
                    s?.dividendYield?.takeIf { it > 0 }?.let { v -> add { m -> StatTile("Stopa dywidendy", Fmt.pct(v), m, glossaryKey = "dividend_yield") } }
                    s?.beta?.let { v -> add { m -> StatTile("Beta (5 lat)", Fmt.ratio(v), m, glossaryKey = "beta") } }
                    s?.change52w?.let { v -> add { m -> StatTile("Zmiana 52 tyg.", Fmt.signedPct(v), m, valueColor = gainLossColor(v)) } }
                }
            )
            if (q.low52 != null && q.high52 != null) {
                Spacer(Modifier.height(16.dp))
                Text("Zakres 52 tygodni", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                RangeBar(q.low52, q.high52, q.price)
            }
        }

        f?.analyst?.let { a ->
            SectionCard(title = "Nastawienie analityków zewnętrznych", subtitle = "${a.analysts ?: 0} analityków · horyzont 12 mies. · źródło: Yahoo Finance") {
                a.targetMean?.let { t ->
                    val upside = t / q.price - 1
                    MetricRow("Średnia cena docelowa", Fmt.priceIn(t, q.currency), glossaryKey = "target")
                    MetricRow("Potencjał", Fmt.signedPct(upside), valueColor = gainLossColor(upside))
                    if (a.targetLow != null && a.targetHigh != null) {
                        Spacer(Modifier.height(8.dp))
                        RangeBar(a.targetLow, a.targetHigh, q.price, leftLabel = "Min. cel", rightLabel = "Maks. cel")
                    }
                }
                a.recommendationMean?.let { r ->
                    Spacer(Modifier.height(16.dp))
                    RecommendationScale(r)
                }
                Spacer(Modifier.height(10.dp))
                com.example.myapplication.ui.components.DisclaimerNote(com.example.myapplication.legal.Legal.THIRD_PARTY_NOTE)
            }
        }

        f?.profile?.let { p ->
            SectionCard(title = "O firmie") {
                p.sector?.let { MetricRow("Sektor", it) }
                p.industry?.let { MetricRow("Branża", it) }
                listOfNotNull(p.city, p.country).takeIf { it.isNotEmpty() }?.let { MetricRow("Siedziba", it.joinToString(", ")) }
                p.employees?.let { MetricRow("Pracownicy", Fmt.num(it.toDouble(), 0)) }
                p.website?.let { url ->
                    val uri = LocalUriHandler.current
                    MetricRow("Strona", url.removePrefix("https://").removePrefix("http://"), valueColor = MaterialTheme.colorScheme.primary,
                        trailing = { TextButton(onClick = { runCatching { uri.openUri(url) } }) { Text("Otwórz") } })
                }
                p.summary?.let { s ->
                    var expanded by remember { mutableStateOf(false) }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        s,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (expanded) Int.MAX_VALUE else 4,
                        modifier = Modifier.animateContentSize(),
                    )
                    TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Zwiń" else "Czytaj więcej (EN)") }
                }
            }
        }
        if (fund.loading) {
            Text("Ładuję dane fundamentalne…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SummaryTile(label: String, value: String, sub: String, color: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleMedium.merge(NumberStyle), color = color, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 2)
    }
}

@Composable
fun RangeBar(low: Double, high: Double, current: Double, leftLabel: String = "Min.", rightLabel: String = "Maks.", showLabels: Boolean = true) {
    val pos = if (high > low) ((current - low) / (high - low)).toFloat().coerceIn(0f, 1f) else 0.5f
    Column {
        BoxWithConstraints(Modifier.fillMaxWidth().height(16.dp)) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Brush.horizontalGradient(listOf(AppColors.market.loss, AppColors.market.gold, AppColors.market.gain)))
            )
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (maxWidth - 14.dp) * pos)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface)
            )
        }
        if (!showLabels) return@Column
        Spacer(Modifier.height(4.dp))
        Row {
            Text("$leftLabel ${Fmt.price(low)}", style = MaterialTheme.typography.labelSmall.merge(NumberStyle), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text("Teraz ${Fmt.price(current)}", style = MaterialTheme.typography.labelSmall.merge(NumberStyle), fontWeight = FontWeight.Bold)
            Text("$rightLabel ${Fmt.price(high)}", style = MaterialTheme.typography.labelSmall.merge(NumberStyle), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }
    }
}

@Composable
private fun RecommendationScale(mean: Double) {
    val labels = listOf("Bardzo pozytywne", "Pozytywne", "Neutralne", "Negatywne", "Bardzo negatywne")
    val verdict = when {
        mean < 1.5 -> labels[0]
        mean < 2.5 -> labels[1]
        mean < 3.5 -> labels[2]
        mean < 4.5 -> labels[3]
        else -> labels[4]
    }.replace("\n", " ")
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Nastawienie:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(6.dp))
            Text(verdict, style = MaterialTheme.typography.titleSmall, color = if (mean < 2.5) AppColors.market.gain else if (mean < 3.5) AppColors.market.gold else AppColors.market.loss)
            Spacer(Modifier.width(6.dp))
            Text("(${Fmt.num(mean, 2)} w skali 1–5)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        RangeBar(-5.0, -1.0, -mean, showLabels = false)
        Spacer(Modifier.height(4.dp))
        Row {
            Text("🤿 Negatywne", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text("Neutralne", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Pozytywne 🚀", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }
    }
}
