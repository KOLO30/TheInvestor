package com.example.myapplication.ui.screens.legal

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.myapplication.legal.Legal
import com.example.myapplication.legal.LegalDoc
import com.example.myapplication.ui.LocalContainer
import com.example.myapplication.ui.components.SectionCard
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalScreen(docId: String, onBack: () -> Unit) {
    val doc = Legal.byId(docId) ?: Legal.disclaimer
    BackHandler(onBack = onBack)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(doc.title, maxLines = 1) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Wstecz") } },
            )
        }
    ) { pad ->
        LegalDocList(doc, Modifier.padding(pad))
    }
}

@Composable
private fun LegalDocList(doc: LegalDoc, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(doc.sections) { (title, body) ->
            SectionCard(title = title) { Text(body, style = MaterialTheme.typography.bodyMedium) }
        }
        item {
            Text(
                "Obowiązuje od ${Legal.EFFECTIVE_DATE} · wersja ${Legal.TERMS_VERSION} · kontakt: ${Legal.CONTACT_EMAIL}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Shown before anything else until the current [Legal.TERMS_VERSION] is accepted. */
@Composable
fun ConsentScreen() {
    val c = LocalContainer.current
    val scope = rememberCoroutineScope()
    var openDoc by remember { mutableStateOf<String?>(null) }
    var age by remember { mutableStateOf(false) }
    var edu by remember { mutableStateOf(false) }
    var terms by remember { mutableStateOf(false) }

    openDoc?.let { id ->
        LegalScreen(id) { openDoc = null }
        return
    }

    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(16.dp))
        androidx.compose.foundation.Image(
            androidx.compose.ui.res.painterResource(com.example.myapplication.R.drawable.ic_splash),
            contentDescription = null,
            modifier = Modifier.size(96.dp),
        )
        Text(Legal.APP_NAME, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Zanim zaczniesz — kilka ważnych informacji",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        SectionCard(title = "🎓 To jest gra edukacyjna") {
            Bullet("Wszystkie pieniądze, transakcje i nagrody są wirtualne — nie da się ich wypłacić.")
            Bullet("Nie kupujesz prawdziwych akcji ani kryptowalut.")
            Bullet("Wykresy, sygnały 🚀 / 🤿 i oceny są wyliczane automatycznie i nie są poradą inwestycyjną ani rekomendacją.")
            Bullet("Dane rynkowe pochodzą od podmiotów trzecich i mogą być opóźnione.")
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = { openDoc = Legal.terms.id }) { Text("Regulamin") }
            TextButton(onClick = { openDoc = Legal.privacy.id }) { Text("Prywatność") }
            TextButton(onClick = { openDoc = Legal.disclaimer.id }) { Text("Zastrzeżenia") }
        }
        Spacer(Modifier.height(4.dp))
        SectionCard(contentPadding = 8.dp) {
            CheckRow(age, { age = it }, "Mam ukończone ${Legal.MIN_AGE} lat. Jeśli mam mniej niż 16 lat, korzystam z aplikacji za wiedzą rodzica lub opiekuna.")
            CheckRow(edu, { edu = it }, "Rozumiem, że aplikacja służy wyłącznie do nauki i nie udziela porad inwestycyjnych.")
            CheckRow(terms, { terms = it }, "Akceptuję Regulamin i zapoznałem/am się z Polityką prywatności.")
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { scope.launch { c.settings.acceptTerms(Legal.TERMS_VERSION) } },
            enabled = age && edu && terms,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text("Rozumiem i akceptuję", fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun Bullet(text: String) {
    Row(Modifier.padding(vertical = 3.dp)) {
        Text("•  ", style = MaterialTheme.typography.bodyMedium)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun CheckRow(checked: Boolean, onChange: (Boolean) -> Unit, text: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onChange(!checked) }
            .padding(end = 8.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.padding(12.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}
