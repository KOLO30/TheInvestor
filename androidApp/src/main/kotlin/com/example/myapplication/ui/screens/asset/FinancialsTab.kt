package com.example.myapplication.ui.screens.asset

import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.model.Financials
import com.example.myapplication.data.model.StatementLine
import com.example.myapplication.ui.components.BarChart
import com.example.myapplication.ui.components.Divider
import com.example.myapplication.ui.components.ErrorBox
import com.example.myapplication.ui.components.InfoIcon
import com.example.myapplication.ui.components.LoadingBox
import com.example.myapplication.ui.components.PillTabs
import com.example.myapplication.ui.components.SectionCard
import com.example.myapplication.ui.components.gainLossColor
import com.example.myapplication.ui.theme.AppColors
import com.example.myapplication.ui.theme.NumberStyle
import com.example.myapplication.util.Fmt

@Composable
fun FinancialsTab(vm: AssetViewModel) {
    val fund by vm.fundamentals.collectAsState()
    when {
        fund.loading -> { LoadingBox(text = "Pobieram sprawozdania…"); return }
    }
    val fin = fund.data?.financials
    if (fin == null || fin.isEmpty) {
        ErrorBox("Brak sprawozdań finansowych dla tego waloru.")
        return
    }
    var part by remember { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PillTabs(listOf("Bilans", "Wyniki", "Przepływy", "Wskaźniki"), part, { part = it })
        val cur = fin.currency
        when (part) {
            0 -> {
                BalanceStructure(fin)
                Statement("Bilans (stan na koniec roku)", fin.balance, fin.years, cur)
            }
            1 -> Statement("Rachunek zysków i strat", fin.income, fin.years, cur)
            2 -> Statement("Przepływy pieniężne", fin.cashflow, fin.years, cur)
            else -> DerivedRatios(fin)
        }
        Text(
            "Dane roczne ze sprawozdań${if (cur.isNotBlank()) " w walucie $cur" else ""}. Najnowszy rok wyróżniony mocniejszym kolorem.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun BalanceStructure(fin: Financials) {
    val assets = fin.line("TotalAssets")?.values?.lastOrNull() ?: return
    val liabilities = fin.line("TotalLiabilitiesNetMinorityInterest")?.values?.lastOrNull()
    val equity = fin.line("StockholdersEquity")?.values?.lastOrNull()
    if (liabilities == null || equity == null || assets <= 0) return
    val cur = fin.currency
    SectionCard(title = "Struktura bilansu ${fin.years.lastOrNull().orEmpty()}", subtitle = "Aktywa = Zobowiązania + Kapitał własny") {
        val cash = fin.line("CashAndCashEquivalents")?.values?.lastOrNull() ?: 0.0
        val current = fin.line("CurrentAssets")?.values?.lastOrNull() ?: 0.0
        Text("Aktywa · ${Fmt.compact(assets, cur)}", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(4.dp))
        StackedBar(
            listOf(
                "Gotówka" to cash,
                "Inne obrotowe" to (current - cash).coerceAtLeast(0.0),
                "Trwałe" to (assets - current).coerceAtLeast(0.0),
            ),
            listOf(AppColors.market.gain, AppColors.market.chartAccent, AppColors.market.palette[3]),
        )
        Spacer(Modifier.height(12.dp))
        Text("Pasywa · ${Fmt.compact(liabilities + equity, cur)}", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(4.dp))
        StackedBar(
            listOf("Zobowiązania" to liabilities, "Kapitał własny" to equity),
            listOf(AppColors.market.loss, AppColors.market.gold),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Kapitał własny finansuje ${Fmt.pct(equity / assets, 0)} majątku firmy. " +
                if (equity / assets < 0.25) "To niski udział — firma w dużej mierze działa na długu." else "To bezpieczny poziom.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StackedBar(parts: List<Pair<String, Double>>, colors: List<Color>) {
    val total = parts.sumOf { it.second }.takeIf { it > 0 } ?: return
    Row(Modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(6.dp))) {
        parts.forEachIndexed { i, (_, v) ->
            val w = (v / total).toFloat()
            if (w > 0.001f) Box(Modifier.weight(w).height(22.dp).background(colors[i % colors.size]))
        }
    }
    Spacer(Modifier.height(4.dp))
    Row {
        parts.forEachIndexed { i, (label, v) ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 10.dp)) {
                Box(Modifier.width(8.dp).height(8.dp).clip(RoundedCornerShape(2.dp)).background(colors[i % colors.size]))
                Spacer(Modifier.width(4.dp))
                Text("$label ${Fmt.pct(v / total, 0)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Statement(title: String, lines: List<StatementLine>, years: List<String>, cur: String) {
    if (lines.isEmpty()) {
        ErrorBox("Brak danych w tej sekcji.")
        return
    }
    lines.filter { it.highlight }.forEach { line ->
        SectionCard(title = line.label, subtitle = trend(line)) {
            BarChart(line.values, years, color = if (line.key.contains("Liabilit") || line.key.contains("Debt")) AppColors.market.loss else AppColors.market.chartAccent)
        }
    }
    SectionCard(title = title, subtitle = if (cur.isNotBlank()) "Waluta: $cur" else null) {
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
            Spacer(Modifier.weight(1.6f))
            years.forEach { y ->
                Text(y, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
            }
        }
        Divider()
        lines.forEach { line ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    line.label,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (line.highlight) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.weight(1.6f),
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                line.values.forEach { v ->
                    Text(
                        if (line.key == "DilutedEPS") Fmt.price(v) else Fmt.compact(v),
                        style = MaterialTheme.typography.labelSmall.merge(NumberStyle),
                        color = if (v != null && v < 0) AppColors.market.loss else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End,
                        maxLines = 1,
                    )
                }
            }
            Divider()
        }
    }
}

private fun trend(line: StatementLine): String? {
    val vals = line.values.filterNotNull()
    if (vals.size < 2) return null
    val first = vals.first()
    val last = vals.last()
    val prev = vals[vals.size - 2]
    val yoy = if (prev != 0.0) (last - prev) / kotlin.math.abs(prev) else null
    val years = vals.size - 1
    val cagr = if (first > 0 && last > 0) Math.pow(last / first, 1.0 / years) - 1 else null
    return listOfNotNull(
        yoy?.let { "r/r ${Fmt.signedPct(it, 1)}" },
        cagr?.let { "średnio ${Fmt.signedPct(it, 1)} rocznie" },
    ).joinToString(" · ").ifBlank { null }
}

@Composable
private fun DerivedRatios(fin: Financials) {
    fun series(num: String, den: String): List<Double?> {
        val n = fin.line(num)?.values ?: return emptyList()
        val d = fin.line(den)?.values ?: return emptyList()
        return n.indices.map { i -> val a = n[i]; val b = d.getOrNull(i); if (a != null && b != null && b != 0.0) a / b else null }
    }
    val rows = listOf(
        Triple("Marża netto", series("NetIncome", "TotalRevenue"), "net_margin"),
        Triple("Marża operacyjna", series("OperatingIncome", "TotalRevenue"), "operating_margin"),
        Triple("ROE", series("NetIncome", "StockholdersEquity"), "roe"),
        Triple("ROA", series("NetIncome", "TotalAssets"), "roa"),
        Triple("Płynność bieżąca", series("CurrentAssets", "CurrentLiabilities"), "current_ratio"),
        Triple("Dług / kapitał", series("TotalDebt", "StockholdersEquity"), "debt_equity"),
        Triple("Zobowiązania / aktywa", series("TotalLiabilitiesNetMinorityInterest", "TotalAssets"), null),
        Triple("FCF / przychody", series("FreeCashFlow", "TotalRevenue"), "fcf"),
    ).filter { r -> r.second.any { it != null } }
    if (rows.isEmpty()) {
        ErrorBox("Za mało danych do policzenia wskaźników.")
        return
    }
    SectionCard(title = "Wskaźniki w czasie", subtitle = "Policzone ze sprawozdań rocznych") {
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
            Spacer(Modifier.weight(1.6f))
            fin.years.forEach { y ->
                Text(y, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
            }
        }
        Divider()
        rows.forEach { (label, values, key) ->
            val isRatio = label.startsWith("Płynność") || label.startsWith("Dług")
            Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1.6f), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                    Spacer(Modifier.width(4.dp))
                    InfoIcon(key)
                }
                values.forEach { v ->
                    Text(
                        if (isRatio) Fmt.ratio(v) else Fmt.pct(v, 1),
                        style = MaterialTheme.typography.labelSmall.merge(NumberStyle),
                        color = if (!isRatio) gainLossColor(v) else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End,
                        maxLines = 1,
                    )
                }
            }
            Divider()
        }
    }
}
