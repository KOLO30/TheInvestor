package com.example.myapplication.ui.screens.asset

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.model.Quote
import com.example.myapplication.domain.analytics.RiskAnalytics
import com.example.myapplication.ui.components.AreaChart
import com.example.myapplication.ui.components.ErrorBox
import com.example.myapplication.ui.components.Histogram
import com.example.myapplication.ui.components.InfoIcon
import com.example.myapplication.ui.components.LoadingBox
import com.example.myapplication.ui.components.MetricRow
import com.example.myapplication.ui.components.RiskScale
import com.example.myapplication.ui.components.SectionCard
import com.example.myapplication.ui.components.gainLossColor
import com.example.myapplication.ui.components.riskColor
import com.example.myapplication.ui.theme.AppColors
import com.example.myapplication.util.Fmt
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun RiskTab(vm: AssetViewModel, q: Quote) {
    val state by vm.risk.collectAsState()
    val user by vm.user.collectAsState()
    val fx by vm.fx.collectAsState()
    val r = state.data
    when {
        state.loading -> { LoadingBox(text = "Liczę statystyki ryzyka…"); return }
        r == null -> { ErrorBox(state.error ?: "Brak danych."); return }
    }
    r!!
    val ccy = user?.currency ?: "PLN"
    val example = if (ccy == "PLN") 1000.0 else Math.round(1000 * fx.rate("PLN", ccy) / 50.0) * 50.0

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionCard(title = "Wskaźnik ryzyka", subtitle = "Skala SRRI (UE) na podstawie zmienności · ${r.periodLabel}") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${r.srri}/7 · ${r.riskLabel}", style = MaterialTheme.typography.headlineSmall, color = riskColor(r.srri), fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                InfoIcon("srri")
            }
            Spacer(Modifier.height(12.dp))
            RiskScale(r.srri)
            Spacer(Modifier.height(14.dp))
            Text("Co to oznacza w praktyce?", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "Gdybyś zainwestował ${Fmt.money(example, ccy)}: w typowym złym dniu (1 na 20 sesji) wartość mogła spaść o ponad " +
                    "${Fmt.money(example * r.var95, ccy)}. W najgorszym momencie badanego okresu Twoje ${Fmt.money(example, ccy)} " +
                    "byłoby warte ok. ${Fmt.money(example * (1 + r.maxDrawdown), ccy)}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            com.example.myapplication.ui.components.DisclaimerNote(com.example.myapplication.legal.Legal.RISK_NOTE)
        }

        SectionCard(title = "Zmienność i wynik") {
            MetricRow("Stopa zwrotu (okres)", Fmt.signedPct(r.totalReturn), valueColor = gainLossColor(r.totalReturn))
            MetricRow("Zmienność roczna", Fmt.pct(r.volatility), glossaryKey = "volatility",
                hint = when {
                    r.volatility < 0.15 -> "niska"
                    r.volatility < 0.30 -> "średnia"
                    r.volatility < 0.45 -> "wysoka"
                    else -> "bardzo wysoka"
                })
            MetricRow("Wskaźnik Sharpe’a", Fmt.ratio(r.sharpe), glossaryKey = "sharpe", valueColor = gainLossColor(r.sharpe),
                hint = "stopa wolna od ryzyka: ${Fmt.pct(RiskAnalytics.RISK_FREE, 1)}")
            MetricRow("Wskaźnik Sortino", Fmt.ratio(r.sortino), glossaryKey = "sortino", valueColor = gainLossColor(r.sortino))
            MetricRow("Najlepsza sesja", Fmt.signedPct(r.bestDay), valueColor = AppColors.market.gain)
            MetricRow("Najgorsza sesja", Fmt.signedPct(r.worstDay), valueColor = AppColors.market.loss)
            MetricRow("Sesje wzrostowe", Fmt.pct(r.positiveDays, 0))
        }

        SectionCard(title = "Obsunięcie kapitału", subtitle = "Spadek od ostatniego szczytu w czasie") {
            MetricRow("Maksymalne obsunięcie", Fmt.pct(r.maxDrawdown), glossaryKey = "max_dd", valueColor = AppColors.market.loss,
                hint = if (r.maxDrawdownPeakTime != null && r.maxDrawdownTroughTime != null)
                    "od ${Fmt.date(r.maxDrawdownPeakTime)} do ${Fmt.date(r.maxDrawdownTroughTime)}" else null)
            MetricRow("Obecnie poniżej szczytu", Fmt.pct(r.currentDrawdown), valueColor = gainLossColor(r.currentDrawdown))
            Spacer(Modifier.height(8.dp))
            AreaChart(r.drawdownCurve, color = AppColors.market.loss, format = { Fmt.pct(it, 0) }, height = 130.dp, fromZero = true)
        }

        SectionCard(title = "Ryzyko dziennej straty") {
            MetricRow("VaR 95% (1 dzień)", Fmt.pct(r.var95), glossaryKey = "var", valueColor = AppColors.market.loss)
            MetricRow("CVaR 95% (1 dzień)", Fmt.pct(r.cvar95), glossaryKey = "cvar", valueColor = AppColors.market.loss)
            Spacer(Modifier.height(8.dp))
            Text("Rozkład dziennych zmian ceny", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Histogram(r.histogram)
        }

        if (r.beta != null) {
            SectionCard(title = "Na tle rynku", subtitle = "Indeks odniesienia: ${r.benchmarkName}") {
                MetricRow("Beta", Fmt.ratio(r.beta), glossaryKey = "beta",
                    hint = when {
                        r.beta > 1.2 -> "walor wyraźnie mocniej reaguje na ruchy rynku"
                        r.beta > 0.8 -> "zachowuje się podobnie do rynku"
                        r.beta > 0.3 -> "spokojniejszy od rynku"
                        else -> "słabo związany z rynkiem"
                    })
                MetricRow("Korelacja", Fmt.ratio(r.correlation), glossaryKey = "correlation")
                MetricRow("Alfa (roczna)", Fmt.signedPct(r.alpha), glossaryKey = "alpha", valueColor = gainLossColor(r.alpha))
                r.benchmarkReturn?.let {
                    MetricRow("Wynik indeksu w tym okresie", Fmt.signedPct(it), valueColor = gainLossColor(it))
                }
            }
        }
        Text(
            "Statystyki liczone z ${r.observations} dziennych notowań w walucie ${q.currency}. Przeszłe wyniki nie gwarantują przyszłych.",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
