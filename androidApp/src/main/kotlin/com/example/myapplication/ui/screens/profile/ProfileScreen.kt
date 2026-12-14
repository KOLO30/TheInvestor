package com.example.myapplication.ui.screens.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.myapplication.domain.game.Levels
import com.example.myapplication.domain.trading.FeeSchedule
import com.example.myapplication.domain.trading.PortfolioValuation
import com.example.myapplication.legal.Legal
import com.example.myapplication.legal.Nickname
import com.example.myapplication.ui.LocalBrowseOnly
import com.example.myapplication.ui.LocalContainer
import com.example.myapplication.ui.components.DisclaimerNote
import com.example.myapplication.ui.components.MetricRow
import com.example.myapplication.ui.components.PillTabs
import com.example.myapplication.ui.components.SectionCard
import com.example.myapplication.ui.components.gainLossColor
import com.example.myapplication.ui.theme.AppColors
import com.example.myapplication.ui.theme.ThemeMode
import com.example.myapplication.util.Fmt
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(onOpenLegal: (String) -> Unit) {
    val c = LocalContainer.current
    val browseOnly = LocalBrowseOnly.current
    val acceptedAt by c.settings.termsAcceptedAt.collectAsState(initial = null)
    var confirmDelete by remember { mutableStateOf(false) }
    val user by c.users.state.collectAsState()
    val cloudUser by c.cloud.user.collectAsState()
    val syncing by c.session.syncing.collectAsState()
    val fx by c.fx.rates.collectAsState()
    val quotes by c.market.quotes.collectAsState()
    val theme by c.settings.themeMode.collectAsState(initial = ThemeMode.DARK)
    val explanations by c.settings.showExplanations.collectAsState(initial = true)
    val scope = rememberCoroutineScope()
    val s = user ?: return

    var editNick by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }
    var showRegister by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { runCatching { c.fx.refresh() } }

    val summary = PortfolioValuation.compute(s, quotes, fx)
    val level = Levels.of(s.game.xp)
    val isGuest = cloudUser == null || cloudUser?.isAnonymous == true

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Profil", style = MaterialTheme.typography.headlineSmall)

        if (browseOnly) {
            SectionCard(title = "👀 Tryb przeglądania", subtitle = "Notowania, wykresy i analizy bez konta") {
                Text(
                    "Chcesz poćwiczyć inwestowanie? Załóż konto symulatora — dostaniesz ok. 50 000 zł wirtualnego kapitału, wyzwania, odznaki i ranking.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { scope.launch { c.settings.setBrowseOnly(false) } }) { Text("Zacznij inwestować wirtualnie") }
            }
        } else {
        SectionCard(title = s.nickname.ifBlank { "Inwestor" }, subtitle = "Poziom ${level.number} · ${level.title}", action = {
            TextButton(onClick = { editNick = true }) { Text("Zmień") }
        }) {
            MetricRow("Waluta konta", s.currency)
            MetricRow("Kapitał startowy", Fmt.money(s.startingCapital, s.currency))
            MetricRow("Wartość konta", Fmt.money(summary.equity, s.currency))
            MetricRow("Stopa zwrotu", Fmt.signedPct(summary.totalReturn), valueColor = gainLossColor(summary.totalReturn))
            MetricRow("Konto założone", Fmt.date(s.createdAt))
            if (s.resetCount > 0) MetricRow("Liczba restartów", "${s.resetCount}")
        }

        SectionCard(title = "Konto w chmurze") {
            when {
                !c.cloud.available -> Text(
                    "Logowanie nie jest skonfigurowane w tej wersji aplikacji — postęp zapisywany jest tylko na tym urządzeniu.",
                    style = MaterialTheme.typography.bodySmall,
                )
                cloudUser == null -> Text("Grasz offline. Załóż konto, aby zapisać postęp w chmurze i trafić do rankingu.", style = MaterialTheme.typography.bodySmall)
                cloudUser?.isAnonymous == true -> Text("Grasz jako gość. Połącz konto z e-mailem, aby nie stracić postępów przy zmianie telefonu.", style = MaterialTheme.typography.bodySmall)
                else -> {
                    MetricRow("E-mail", cloudUser?.email.orEmpty())
                    MetricRow("Synchronizacja", if (syncing) "W toku…" else "Aktualna ✔", valueColor = AppColors.market.gain)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.cloud.available && isGuest) Button(onClick = { showRegister = true }) { Text("Załóż / połącz konto") }
                OutlinedButton(onClick = { confirmSignOut = true }) { Text(if (isGuest) "Wyjdź" else "Wyloguj") }
            }
        }
        }

        SectionCard(title = "Wygląd i nauka") {
            Text("Motyw", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            val modes = listOf(ThemeMode.DARK, ThemeMode.LIGHT, ThemeMode.SYSTEM)
            PillTabs(listOf("Ciemny", "Jasny", "Systemowy"), modes.indexOf(theme), { scope.launch { c.settings.setThemeMode(modes[it]) } })
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Podpowiedzi edukacyjne", style = MaterialTheme.typography.bodyMedium)
                    Text("Wyjaśnienia wskaźników przy analizach", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = explanations, onCheckedChange = { v -> scope.launch { c.settings.setShowExplanations(v) } })
            }
        }

        SectionCard(
            title = "Kursy walut NBP",
            subtitle = if (fx.isFallback) "Kursy przybliżone (brak połączenia z NBP)" else "Tabela A ${fx.tableNo} z ${fx.date}",
        ) {
            listOf("USD", "EUR", "GBP", "CHF", "DKK", "SEK").filter { it != s.currency }.forEach { code ->
                MetricRow("1 $code", "${Fmt.num(fx.rate(code, s.currency), 4)} ${s.currency}")
            }
            if (s.currency != "PLN") MetricRow("1 PLN", "${Fmt.num(fx.rate("PLN", s.currency), 4)} ${s.currency}")
        }

        SectionCard(title = "Opłaty w symulatorze", subtitle = "Zbliżone do realnych opłat maklerskich") {
            MetricRow("Prowizja od transakcji", Fmt.pct(FeeSchedule.COMMISSION_RATE), glossaryKey = "commission")
            MetricRow("Prowizja minimalna", Fmt.money(FeeSchedule.minCommission(s.currency, fx), s.currency))
            MetricRow("Przewalutowanie", Fmt.pct(FeeSchedule.FX_FEE_RATE, 1), glossaryKey = "fx_fee")
            Text(
                "Przewalutowanie naliczane jest tylko, gdy waluta waloru różni się od waluty konta. Opłaty są widoczne przed każdą transakcją.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (!browseOnly) {
            SectionCard(title = "Restart konta") {
                Text(
                    "Zaczniesz od nowa z kapitałem ok. 50 000 zł (możesz wybrać inną walutę). Zachowasz poziom, XP, odznaki, ukończone lekcje i listę obserwowanych.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { confirmReset = true }) { Text("Restartuj konto") }
            }
        }

        SectionCard(title = "Dokumenty i informacje prawne") {
            Legal.all.forEach { doc ->
                TextButton(onClick = { onOpenLegal(doc.id) }) { Text(doc.title) }
            }
            acceptedAt?.let {
                Text(
                    "Zaakceptowano wersję ${Legal.TERMS_VERSION} dnia ${Fmt.dateTime(it)}.",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text("Kontakt: ${Legal.CONTACT_EMAIL}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        SectionCard(title = if (cloudUser != null) "Usuń konto i dane" else "Usuń wszystkie dane") {
            Text(
                if (cloudUser != null) "Trwale usuwa konto logowania, zapis gry w chmurze, wpis w rankingu i wszystkie dane na tym urządzeniu. Tej operacji nie można cofnąć."
                else "Trwale usuwa wszystkie dane aplikacji z tego urządzenia (portfel, postępy, ustawienia, klucz API).",
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { confirmDelete = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) { Text(if (cloudUser != null) "Usuń konto" else "Usuń dane") }
        }

        DisclaimerNote("${Legal.SHORT_DISCLAIMER} ${Legal.DATA_NOTE}", Modifier.padding(vertical = 8.dp))
    }

    if (confirmDelete) {
        DeleteAccountDialog(needsPassword = cloudUser?.isAnonymous == false, onDismiss = { confirmDelete = false })
    }

    if (editNick) {
        var nick by remember { mutableStateOf(s.nickname) }
        AlertDialog(
            onDismissRequest = { editNick = false },
            title = { Text("Twój pseudonim") },
            text = {
                val err = Nickname.validate(nick)
                OutlinedTextField(nick, { nick = it.take(20) }, singleLine = true, label = { Text("Widoczny w rankingu") },
                    isError = err != null, supportingText = { err?.let { Text(it) } })
            },
            confirmButton = {
                TextButton(enabled = Nickname.validate(nick) == null, onClick = {
                    scope.launch { c.users.update { it.copy(nickname = nick.trim()) } }; editNick = false
                }) { Text("Zapisz") }
            },
            dismissButton = { TextButton(onClick = { editNick = false }) { Text("Anuluj") } },
        )
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Restartować konto?") },
            text = { Text("Wszystkie pozycje, gotówka i historia transakcji zostaną usunięte. Tej operacji nie można cofnąć.") },
            confirmButton = {
                TextButton(onClick = { scope.launch { c.trading.resetAccount() }; confirmReset = false }) {
                    Text("Restartuj", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Anuluj") } },
        )
    }
    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text(if (isGuest) "Wyjść z konta gościa?" else "Wylogować się?") },
            text = {
                Text(
                    if (isGuest) "Konto gościa nie jest połączone z e-mailem — po wyjściu postęp zostanie utracony."
                    else "Twój postęp jest zapisany w chmurze. Po ponownym zalogowaniu wszystko wróci."
                )
            },
            confirmButton = {
                TextButton(onClick = { scope.launch { c.session.signOut() }; confirmSignOut = false }) {
                    Text(if (isGuest) "Wyjdź" else "Wyloguj", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text("Anuluj") } },
        )
    }
    if (showRegister) RegisterDialog(defaultNick = s.nickname, onDismiss = { showRegister = false })
}

@Composable
private fun DeleteAccountDialog(needsPassword: Boolean, onDismiss: () -> Unit) {
    val c = LocalContainer.current
    val scope = rememberCoroutineScope()
    var password by remember { mutableStateOf("") }
    var confirmText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Usunąć wszystko na zawsze?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Stracisz portfel, historię, poziom, odznaki i miejsce w rankingu. Wpisz USUŃ, aby potwierdzić.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(confirmText, { confirmText = it }, label = { Text("Wpisz USUŃ") }, singleLine = true)
                if (needsPassword) {
                    OutlinedTextField(password, { password = it }, label = { Text("Hasło do konta") }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy && confirmText.trim().uppercase() in setOf("USUŃ", "USUN") && (!needsPassword || password.isNotEmpty()),
                onClick = {
                    scope.launch {
                        busy = true
                        c.session.deleteAccount(password.takeIf { needsPassword })
                            .onSuccess { onDismiss() }
                            .onFailure { error = it.message ?: "Nie udało się usunąć konta." }
                        busy = false
                    }
                },
            ) { Text(if (busy) "Usuwam…" else "Usuń na zawsze", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("Anuluj") } },
    )
}

@Composable
private fun RegisterDialog(defaultNick: String, onDismiss: () -> Unit) {
    val c = LocalContainer.current
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var nick by remember { mutableStateOf(defaultNick) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Połącz konto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Twój obecny postęp zostanie zachowany.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(nick, { nick = it.take(20) }, label = { Text("Pseudonim") }, singleLine = true)
                OutlinedTextField(email, { email = it.trim() }, label = { Text("E-mail") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                OutlinedTextField(password, { password = it }, label = { Text("Hasło (min. 6 znaków)") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && email.contains('@') && password.length >= 6 && Nickname.validate(nick) == null, onClick = {
                scope.launch {
                    busy = true
                    c.users.update { it.copy(nickname = nick.trim()) }
                    c.cloud.register(email, password, nick.trim())
                        .onSuccess { c.settings.setLocalGuest(false); onDismiss() }
                        .onFailure { error = it.message ?: "Nie udało się założyć konta." }
                    busy = false
                }
            }) { Text(if (busy) "Czekaj…" else "Załóż konto") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Anuluj") } },
    )
}
