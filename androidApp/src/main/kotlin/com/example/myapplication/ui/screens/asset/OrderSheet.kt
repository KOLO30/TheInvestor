package com.example.myapplication.ui.screens.asset

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.myapplication.domain.trading.FeeSchedule
import com.example.myapplication.domain.trading.PortfolioValuation
import com.example.myapplication.domain.trading.Side
import com.example.myapplication.domain.trading.TradeResult
import com.example.myapplication.ui.components.Divider
import com.example.myapplication.ui.components.MetricRow
import com.example.myapplication.ui.components.PillTabs
import com.example.myapplication.ui.theme.AppColors
import com.example.myapplication.ui.theme.NumberStyle
import com.example.myapplication.util.Fmt
import kotlinx.coroutines.launch
import kotlin.math.floor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderSheet(vm: AssetViewModel, initialSide: Side, onDismiss: () -> Unit, snackbar: SnackbarHostState) {
    val quote by vm.quote.collectAsState()
    val user by vm.user.collectAsState()
    val fx by vm.fx.collectAsState()
    val q = quote ?: return
    val s = user ?: return
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var side by remember { mutableStateOf(initialSide) }
    var byAmount by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val step = PortfolioValuation.quantityStep(q.assetClass)
    val position = s.positions.firstOrNull { it.symbol == q.symbol }
    val ccy = s.currency
    val rate = fx.rate(q.currency, ccy)

    fun roundStep(v: Double) = floor(v / step + 1e-9) * step
    val parsed = Fmt.parse(input) ?: 0.0
    val quantity = when (byAmount) {
        0 -> roundStep(parsed)
        else -> {
            // amount in account currency incl. costs -> quantity
            val factor = 1 + FeeSchedule.COMMISSION_RATE + if (q.currency != ccy) FeeSchedule.FX_FEE_RATE else 0.0
            roundStep(parsed / (q.price * rate * (if (side == Side.BUY) factor else 1.0)))
        }
    }
    val preview = if (quantity > 0) vm.preview(side, quantity) else null
    val maxBuy = vm.maxBuyQuantity(step)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 4.dp),
        ) {
            Text("${if (side == Side.BUY) "Kupno" else "Sprzedaż"} · ${q.name}", style = MaterialTheme.typography.titleLarge)
            Text(
                "Kurs: ${Fmt.priceIn(q.price, q.currency)} · Dostępne: ${Fmt.money(s.cash, ccy)}",
                style = MaterialTheme.typography.bodySmall.merge(NumberStyle),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            PillTabs(listOf("Kup", "Sprzedaj"), if (side == Side.BUY) 0 else 1, { side = if (it == 0) Side.BUY else Side.SELL; error = null })
            Spacer(Modifier.height(12.dp))
            PillTabs(listOf("Ilość jednostek", "Kwota w $ccy"), byAmount, { byAmount = it; input = "" })
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = input,
                onValueChange = { v -> input = v.filter { it.isDigit() || it == ',' || it == '.' }.take(14); error = null },
                label = { Text(if (byAmount == 0) "Ilość (krok ${Fmt.quantity(step)})" else "Kwota ($ccy)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                supportingText = {
                    if (byAmount == 1 && quantity > 0) Text("≈ ${Fmt.quantity(quantity)} jedn.")
                    else if (side == Side.SELL && position != null) Text("Posiadasz: ${Fmt.quantity(position.quantity)}")
                    else if (side == Side.BUY) Text("Maks. do kupienia: ${Fmt.quantity(maxBuy)}")
                },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.25, 0.5, 1.0).forEach { f ->
                    AssistChip(
                        onClick = {
                            val qty = if (side == Side.BUY) roundStep(maxBuy * f) else roundStep((position?.quantity ?: 0.0) * f).let { if (f == 1.0) position?.quantity ?: 0.0 else it }
                            byAmount = 0
                            input = Fmt.quantity(qty).replace("\u00A0", "")
                        },
                        label = { Text(if (f == 1.0) "Maks." else Fmt.pct(f, 0)) },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            if (preview != null) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(14.dp)
                ) {
                    MetricRow("Wartość (${q.currency})", Fmt.money(preview.grossInstrument, q.currency))
                    if (preview.needsConversion) {
                        MetricRow("Kurs średni NBP", "1 ${q.currency} = ${Fmt.num(preview.midRate, 4)} $ccy")
                        MetricRow("Kurs z przewalutowaniem", "${Fmt.num(preview.effectiveRate, 4)} $ccy", glossaryKey = "fx_fee")
                        MetricRow("Wartość w $ccy", Fmt.money(preview.grossAccount, ccy))
                        MetricRow("Opłata za przewalutowanie (${Fmt.pct(FeeSchedule.FX_FEE_RATE, 1)})", Fmt.money(preview.fxFee, ccy), valueColor = AppColors.market.loss)
                    }
                    MetricRow(
                        "Prowizja (${Fmt.pct(FeeSchedule.COMMISSION_RATE)}${if (preview.commissionIsMinimum) ", minimalna" else ""})",
                        Fmt.money(preview.commission, ccy), valueColor = AppColors.market.loss, glossaryKey = "commission",
                    )
                    Divider()
                    MetricRow(
                        if (side == Side.BUY) "Do zapłaty" else "Otrzymasz",
                        Fmt.money(preview.total, ccy),
                        valueColor = MaterialTheme.colorScheme.onSurface,
                    )
                    val cashAfter = if (side == Side.BUY) s.cash - preview.total else s.cash + preview.total
                    MetricRow("Gotówka po transakcji", Fmt.money(cashAfter, ccy), valueColor = if (cashAfter < 0) AppColors.market.loss else MaterialTheme.colorScheme.onSurface)
                    if (side == Side.SELL && position != null) {
                        val fraction = (quantity / position.quantity).coerceAtMost(1.0)
                        val realized = preview.total - position.costBase * fraction
                        MetricRow("Szacowany wynik", Fmt.signedMoney(realized, ccy), valueColor = if (realized >= 0) AppColors.market.gain else AppColors.market.loss)
                    }
                }
                if (preview.costRatio > 0.01) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "💡 Koszty stanowią ${Fmt.pct(preview.costRatio)} wartości zlecenia. Przy małych kwotach minimalna prowizja jest dotkliwa — rozważ większe, rzadsze transakcje.",
                        style = MaterialTheme.typography.bodySmall, color = AppColors.market.gold,
                    )
                } else if (side == Side.BUY && preview.needsConversion) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "💡 Kupno + sprzedaż tego waloru kosztuje ok. ${Fmt.pct(2 * (FeeSchedule.COMMISSION_RATE + FeeSchedule.FX_FEE_RATE), 1)} — tyle cena musi wzrosnąć, abyś wyszedł na zero.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!q.isMarketOpen) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Rynek jest teraz zamknięty. W symulatorze zlecenie zostanie wykonane po ostatnim dostępnym kursie.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(10.dp))
            com.example.myapplication.ui.components.DisclaimerNote(com.example.myapplication.legal.Legal.ORDER_NOTE)
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        when (val r = vm.submit(side, quantity)) {
                            is TradeResult.Success -> {
                                sheet.hide(); onDismiss()
                                snackbar.showSnackbar(
                                    "${if (side == Side.BUY) "Kupiono" else "Sprzedano"} ${Fmt.quantity(r.transaction.quantity)} × ${q.symbol} po ${Fmt.priceIn(r.transaction.price, q.currency)}"
                                )
                            }
                            is TradeResult.Failure -> error = r.message
                        }
                        busy = false
                    }
                },
                enabled = !busy && quantity > 0 && (side == Side.BUY || position != null),
                colors = ButtonDefaults.buttonColors(containerColor = if (side == Side.BUY) AppColors.market.gain else AppColors.market.loss),
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Text(
                    if (side == Side.BUY) "Potwierdź kupno" else "Potwierdź sprzedaż",
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
