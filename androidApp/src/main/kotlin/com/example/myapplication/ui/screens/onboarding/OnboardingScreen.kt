package com.example.myapplication.ui.screens.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.domain.trading.FeeSchedule
import com.example.myapplication.ui.LocalContainer
import com.example.myapplication.ui.theme.AppColors
import com.example.myapplication.util.Fmt
import kotlinx.coroutines.launch

private val intro = listOf(
    Triple("📊", "Prawdziwe dane z giełd", "Notowania spółek z GPW, USA i Europy, ETF-y i kryptowaluty — z wykresami, bilansami i analizą ryzyka."),
    Triple("🎮", "Inwestuj bez ryzyka", "Dostajesz wirtualny kapitał bez wartości pieniężnej. Ćwicz symulowane transakcje z prowizjami i kursami walut — jak u prawdziwego brokera."),
    Triple("🏆", "Zdobywaj nagrody", "Codzienne logowanie, wyzwania, odznaki za wyniki i lekcje w Akademii dają XP i dodatkową gotówkę."),
)

@Composable
fun OnboardingScreen() {
    val c = LocalContainer.current
    val state by c.users.state.collectAsState()
    val fx by c.fx.rates.collectAsState()
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(if ((state?.resetCount ?: 0) > 0) 1 else 0) }
    var nickname by remember { mutableStateOf(state?.nickname.orEmpty()) }
    var currency by remember { mutableStateOf("PLN") }
    val nickError = com.example.myapplication.legal.Nickname.validate(nickname)
    var busy by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 12.dp)) {
            repeat(2) { i ->
                Box(
                    Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                        .background(if (i <= step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                )
            }
        }
        AnimatedContent(step, label = "onboarding") { s ->
            Column {
                if (s == 0) {
                    Text("Witaj w ${com.example.myapplication.legal.Legal.APP_NAME}!", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Naucz się inwestować, zanim zaryzykujesz prawdziwe pieniądze.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(20.dp))
                    intro.forEach { (emoji, title, text) ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        ) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                                    Text(emoji, fontSize = 26.sp)
                                }
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(title, style = MaterialTheme.typography.titleMedium)
                                    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    OutlinedTextField(
                        value = nickname, onValueChange = { nickname = it.take(20) },
                        label = { Text("Twój pseudonim") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        isError = nickError != null && nickname.isNotEmpty(),
                        supportingText = { Text(nickError?.takeIf { nickname.isNotEmpty() } ?: "Widoczny w rankingu. Nie używaj prawdziwego nazwiska.") },
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { step = 1 }, enabled = nickError == null, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text("Dalej", fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = { scope.launch { c.settings.setBrowseOnly(true) } },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) { Text("👀 Na razie tylko przeglądam spółki") }
                } else {
                    Text(if ((state?.resetCount ?: 0) > 0) "Nowy start" else "Wybierz walutę konta", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "W tej walucie będzie prowadzone Twoje konto. Kupując walory w innej walucie, zapłacisz przewalutowanie (kurs średni NBP + ${Fmt.pct(FeeSchedule.FX_FEE_RATE, 1)}).",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(20.dp))
                    listOf(
                        Triple("PLN", "🇵🇱", "Złoty polski"),
                        Triple("USD", "🇺🇸", "Dolar amerykański"),
                        Triple("EUR", "🇪🇺", "Euro"),
                    ).forEach { (code, flag, name) ->
                        val selected = currency == code
                        val capital = c.trading.startingCapitalFor(code)
                        Card(
                            onClick = { currency = code },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            ),
                            border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        ) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(flag, fontSize = 30.sp)
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("$code — $name", style = MaterialTheme.typography.titleMedium)
                                    if (code != "PLN") {
                                        Text(
                                            "1 $code = ${Fmt.num(fx.rate(code, "PLN"), 4)} PLN (NBP ${fx.date})",
                                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Kapitał startowy", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(Fmt.money(capital, code), style = MaterialTheme.typography.titleMedium, color = AppColors.market.gain)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Opłaty w symulatorze: prowizja ${Fmt.pct(FeeSchedule.COMMISSION_RATE)} wartości zlecenia (min. ${Fmt.money(FeeSchedule.MIN_COMMISSION_PLN, "PLN")} lub równowartość) oraz ${Fmt.pct(FeeSchedule.FX_FEE_RATE, 1)} za przewalutowanie.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                busy = true
                                c.trading.openAccount(currency, nickname.trim())
                                busy = false
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) {
                        if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Text("Rozpocznij z ${Fmt.money(c.trading.startingCapitalFor(currency), currency)}", fontWeight = FontWeight.Bold)
                    }
                    if ((state?.resetCount ?: 0) == 0) {
                        TextButton(onClick = { step = 0 }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Wstecz") }
                    }
                    Text(
                        "Kwoty w USD i EUR to zaokrąglona równowartość 50 000 zł po bieżącym kursie NBP.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
