package com.example.myapplication.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.legal.Legal
import com.example.myapplication.ui.LocalContainer
import com.example.myapplication.ui.components.PillTabs
import com.example.myapplication.ui.components.SectionCard
import kotlinx.coroutines.launch

@Composable
fun AuthScreen() {
    val c = LocalContainer.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableIntStateOf(0) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }

    fun run(block: suspend () -> Result<Unit>) {
        scope.launch {
            busy = true; error = null; info = null
            block().onFailure { error = it.message }
            busy = false
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))
        androidx.compose.foundation.Image(
            androidx.compose.ui.res.painterResource(com.example.myapplication.R.drawable.ic_splash),
            contentDescription = null,
            modifier = Modifier.size(96.dp),
        )
        Text(Legal.APP_NAME, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            "Ucz się inwestowania na prawdziwych danych giełdowych — za wirtualne pieniądze.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))

        SectionCard {
            PillTabs(listOf("Logowanie", "Nowe konto"), mode, { mode = it; error = null })
            Spacer(Modifier.height(16.dp))
            if (mode == 1) {
                OutlinedTextField(
                    value = nickname, onValueChange = { nickname = it.take(20) },
                    label = { Text("Pseudonim (widoczny w rankingu)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    supportingText = { Text("Nie podawaj imienia i nazwiska.") },
                )
                Spacer(Modifier.height(8.dp))
            }
            OutlinedTextField(
                value = email, onValueChange = { email = it },
                label = { Text("E-mail") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = password, onValueChange = { password = it },
                label = { Text("Hasło") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = "Pokaż hasło")
                    }
                },
            )
            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            info?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    if (mode == 0) run { c.cloud.signIn(email, password) }
                    else run {
                        val nickError = com.example.myapplication.legal.Nickname.validate(nickname)
                        if (nickError != null) Result.failure(IllegalArgumentException(nickError))
                        else c.cloud.register(email, password, nickname.trim()).onSuccess {
                            c.users.update { it.copy(nickname = nickname.trim()) }
                        }
                    }
                },
                enabled = !busy && email.isNotBlank() && password.length >= 6,
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Text(if (mode == 0) "Zaloguj się" else "Załóż konto", fontWeight = FontWeight.Bold)
            }
            if (mode == 0) {
                TextButton(
                    onClick = {
                        scope.launch {
                            busy = true
                            c.cloud.resetPassword(email)
                                .onSuccess { info = "Wysłaliśmy link do zmiany hasła na $email." }
                                .onFailure { error = it.message }
                            busy = false
                        }
                    },
                    enabled = email.isNotBlank() && !busy,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) { Text("Nie pamiętam hasła") }
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Text("lub", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = {
                scope.launch {
                    busy = true
                    val r = c.cloud.signInAnonymously()
                    if (r.isFailure) c.settings.setLocalGuest(true)
                    busy = false
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) { Text("Graj jako gość") }
        TextButton(onClick = { scope.launch { c.settings.setLocalGuest(true) } }) {
            Text("Tryb offline (bez rankingu)")
        }
        TextButton(onClick = { scope.launch { c.settings.setBrowseOnly(true) } }) {
            Text("👀 Tylko przeglądaj spółki i analizy")
        }
        Spacer(Modifier.height(16.dp))
        Text(
            Legal.SHORT_DISCLAIMER + " " + Legal.DATA_NOTE,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
