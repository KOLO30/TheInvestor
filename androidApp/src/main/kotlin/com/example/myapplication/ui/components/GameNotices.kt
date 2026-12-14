package com.example.myapplication.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.domain.game.GameEngine
import com.example.myapplication.domain.game.GameNotice
import com.example.myapplication.ui.theme.AppColors
import com.example.myapplication.util.Fmt
import kotlinx.coroutines.delay

/** Shows celebratory dialogs (daily bonus, level up) and banners (badges, challenges). */
@Composable
fun GameNoticeHost(game: GameEngine) {
    val banners = remember { mutableStateListOf<GameNotice>() }
    val dialogs = remember { mutableStateListOf<GameNotice>() }
    LaunchedEffect(game) {
        game.notices.collect { n ->
            when (n) {
                is GameNotice.DailyBonus, is GameNotice.LevelUp -> dialogs += n
                else -> banners += n
            }
        }
    }

    dialogs.firstOrNull()?.let { n ->
        CelebrationDialog(n) { dialogs.remove(n) }
    }

    var current by remember { mutableStateOf<GameNotice?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(banners.size, current) {
        if (current == null && banners.isNotEmpty()) {
            current = banners.removeAt(0)
            visible = true
            delay(3800)
            visible = false
            delay(350)
            current = null
        }
    }
    Box(Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(visible = visible && current != null, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()) {
            current?.let { Banner(it) { visible = false } }
        }
    }
}

@Composable
private fun Banner(n: GameNotice, onClick: () -> Unit) {
    val (emoji, title, text) = when (n) {
        is GameNotice.AchievementUnlocked -> Triple(n.achievement.emoji, "Nowa odznaka: ${n.achievement.title}", "+${n.achievement.xp} XP • +${Fmt.money(n.amount, n.currency)}")
        is GameNotice.ChallengeDone -> Triple(n.challenge.emoji, "Wyzwanie ukończone!", "${n.challenge.title} • +${n.challenge.xp} XP")
        is GameNotice.LessonReward -> Triple("🎓", "Lekcja zaliczona: ${n.title}", "+${n.xp} XP • +${Fmt.money(n.amount, n.currency)}")
        else -> Triple("⭐", "", "")
    }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        elevation = CardDefaults.cardElevation(8.dp),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.background(AppColors.market.gold.copy(alpha = 0.25f), RoundedCornerShape(12.dp)).padding(8.dp)
            ) { Text(emoji, fontSize = 24.sp) }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f))
            }
        }
    }
}

@Composable
private fun CelebrationDialog(n: GameNotice, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Super!") } },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                when (n) {
                    is GameNotice.DailyBonus -> {
                        Text("🔥", fontSize = 56.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("Dzień ${n.streak} z rzędu!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("Nagroda za codzienne logowanie", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(16.dp))
                        Text("+${Fmt.money(n.amount, n.currency)}", style = MaterialTheme.typography.headlineMedium, color = AppColors.market.gain, fontWeight = FontWeight.Bold)
                        Text("+${n.xp} XP", style = MaterialTheme.typography.titleMedium, color = AppColors.market.gold)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            if (n.streak < 7) "Wróć jutro — nagroda rośnie każdego dnia aż do 7. dnia serii!" else "Maksymalna nagroda dzienna! Utrzymaj serię.",
                            textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is GameNotice.LevelUp -> {
                        Text("🏅", fontSize = 56.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("Nowy poziom: ${n.level.number}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(n.level.title, style = MaterialTheme.typography.titleMedium, color = AppColors.market.gold)
                        Spacer(Modifier.height(12.dp))
                        Text("Tak trzymać! Zdobywaj XP za analizę spółek, lekcje i wyzwania.", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    else -> {}
                }
            }
        },
    )
}
