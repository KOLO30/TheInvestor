package com.example.myapplication.ui.screens.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.cloud.LeaderboardEntry
import com.example.myapplication.data.model.UserState
import com.example.myapplication.domain.game.Achievement
import com.example.myapplication.domain.game.AchievementCategory
import com.example.myapplication.domain.game.Achievements
import com.example.myapplication.domain.game.Challenges
import com.example.myapplication.domain.game.DailyReward
import com.example.myapplication.domain.game.Levels
import com.example.myapplication.domain.trading.PortfolioValuation
import com.example.myapplication.ui.LocalContainer
import com.example.myapplication.ui.components.LoadingBox
import com.example.myapplication.ui.components.PillTabs
import com.example.myapplication.ui.components.SectionCard
import com.example.myapplication.ui.components.XpBar
import com.example.myapplication.ui.components.gainLossColor
import com.example.myapplication.ui.theme.AppColors
import com.example.myapplication.ui.theme.NumberStyle
import com.example.myapplication.util.Fmt
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun ProgressScreen(onOpenLearn: () -> Unit) {
    val c = LocalContainer.current
    val user by c.users.state.collectAsState()
    val s = user ?: return
    var tab by rememberSaveable { mutableIntStateOf(0) }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("Wyzwania i nagrody", style = MaterialTheme.typography.headlineSmall) }
        item { LevelCard(s) }
        item { StreakCard(s) }
        item { DailyChallenges(s, onOpenLearn) }
        item {
            PillTabs(
                listOf("Odznaki (${s.game.achievements.size}/${Achievements.all.size})", "Ranking"),
                tab, { tab = it },
            )
        }
        if (tab == 0) {
            AchievementCategory.entries.forEach { cat ->
                val list = Achievements.all.filter { it.category == cat }
                item(key = cat.name) { AchievementGroup(cat.label, list, s) }
            }
        } else {
            item { Leaderboard(s) }
        }
    }
}

@Composable
private fun LevelCard(s: UserState) {
    val level = Levels.of(s.game.xp)
    val next = level.nextXp
    val progress = if (next == null) 1f else (s.game.xp - level.minXp).toFloat() / (next - level.minXp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(AppColors.market.gold.copy(alpha = 0.35f), MaterialTheme.colorScheme.surfaceContainerHigh)))
            .padding(18.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(56.dp).clip(CircleShape).background(AppColors.market.gold),
                    contentAlignment = Alignment.Center,
                ) { Text("${level.number}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.surface) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Poziom ${level.number}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(level.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${s.game.xp} XP", style = MaterialTheme.typography.bodySmall.merge(NumberStyle))
                }
            }
            Spacer(Modifier.height(12.dp))
            XpBar(progress)
            Spacer(Modifier.height(4.dp))
            Text(
                if (next == null) "Maksymalny poziom — jesteś legendą!" else "Do kolejnego poziomu: ${next - s.game.xp} XP",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StreakCard(s: UserState) {
    val g = s.game
    SectionCard(title = "🔥 Seria logowań: ${g.streak} ${if (g.streak == 1) "dzień" else "dni"}", subtitle = "Rekord: ${g.bestStreak} · łącznie ${g.loginDays} dni") {
        val reached = g.streak.coerceAtMost(7)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            (1..7).forEach { d ->
                val done = d <= reached
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (done) AppColors.market.gold.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val rewarded = d >= DailyReward.FIRST_REWARD_DAY
                    Text(if (done) "✅" else if (rewarded) "🎁" else "🔒", fontSize = 16.sp)
                    Text("D$d", style = MaterialTheme.typography.labelSmall)
                    Text(
                        if (rewarded) Fmt.compact(DailyReward.pln(d)) else "—",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Loguj się codziennie, aby budować serię. Pierwsza nagroda czeka na ${DailyReward.FIRST_REWARD_DAY}. dzień z rzędu, a potem rośnie z każdym dniem (do ${Fmt.money(DailyReward.pln(7), "PLN")} od 7. dnia). Opuszczony dzień zeruje serię.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DailyChallenges(s: UserState, onOpenLearn: () -> Unit) {
    val c = LocalContainer.current
    val fx by c.fx.rates.collectAsState()
    val scope = rememberCoroutineScope()
    val today = LocalDate.now().toEpochDay()
    val g = s.game
    val active = g.challengeDay == today
    SectionCard(title = "Wyzwania dnia", subtitle = "Odnawiają się codziennie o północy") {
        Challenges.forDay(today).forEach { ch ->
            val progress = if (active) g.challengeProgress[ch.id] ?: 0 else 0
            val claimed = active && ch.id in g.claimedChallenges
            val done = progress >= ch.target
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(ch.emoji, fontSize = 24.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(ch.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "+${ch.xp} XP · +${Fmt.money(ch.rewardPln * fx.rate("PLN", s.currency), s.currency)}",
                        style = MaterialTheme.typography.labelSmall, color = AppColors.market.gold,
                    )
                    Spacer(Modifier.height(4.dp))
                    XpBar((progress.toFloat() / ch.target).coerceAtMost(1f), height = 6.dp, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.width(12.dp))
                when {
                    claimed -> Text("Odebrano ✔", style = MaterialTheme.typography.labelMedium, color = AppColors.market.gain)
                    done -> Button(onClick = { scope.launch { c.game.claimChallenge(ch.id) } }) { Text("Odbierz") }
                    ch.id == "lesson1" -> Button(onClick = onOpenLearn) { Text("Start") }
                    else -> Text("${progress.coerceAtMost(ch.target)}/${ch.target}", style = MaterialTheme.typography.labelLarge.merge(NumberStyle))
                }
            }
        }
    }
}

@Composable
private fun AchievementGroup(title: String, list: List<Achievement>, s: UserState) {
    val c = LocalContainer.current
    val fx by c.fx.rates.collectAsState()
    SectionCard(title = title) {
        list.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                row.forEach { a ->
                    val unlockedAt = s.game.achievements[a.id]
                    val unlocked = unlockedAt != null
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (unlocked) AppColors.market.gold.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(1.dp, if (unlocked) AppColors.market.gold else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(a.emoji, fontSize = 26.sp, modifier = Modifier.alpha(if (unlocked) 1f else 0.35f))
                        Text(a.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(a.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (unlocked) Fmt.date(unlockedAt!!) else "+${Fmt.compact(a.rewardPln * fx.rate("PLN", s.currency))} ${s.currency}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (unlocked) AppColors.market.gain else AppColors.market.gold,
                        )
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Leaderboard(s: UserState) {
    val c = LocalContainer.current
    val cloudUser by c.cloud.user.collectAsState()
    var entries by remember { mutableStateOf<List<LeaderboardEntry>?>(null) }
    val quotes by c.market.quotes.collectAsState()
    val fx by c.fx.rates.collectAsState()
    val myReturn = PortfolioValuation.compute(s, quotes, fx).totalReturn

    if (!c.cloud.available) {
        SectionCard(title = "Ranking niedostępny") {
            Text(
                "Ranking działa po skonfigurowaniu Firebase (plik google-services.json). Twój aktualny wynik: ${Fmt.signedPct(myReturn)}.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        return
    }
    LaunchedEffect(cloudUser?.uid) { entries = c.cloud.leaderboard(100) }
    SectionCard(title = "Ranking inwestorów", subtitle = "Według stopy zwrotu (bez nagród)") {
        val list = entries
        when {
            list == null -> LoadingBox()
            list.isEmpty() -> Text("Brak wpisów w rankingu — bądź pierwszy!", style = MaterialTheme.typography.bodySmall)
            else -> list.forEachIndexed { i, e ->
                val me = e.uid == cloudUser?.uid
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (me) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        when (i) { 0 -> "🥇"; 1 -> "🥈"; 2 -> "🥉"; else -> "${i + 1}." },
                        modifier = Modifier.width(36.dp), style = MaterialTheme.typography.titleSmall,
                    )
                    Column(Modifier.weight(1f)) {
                        Text(e.nickname + if (me) " (Ty)" else "", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Poziom ${e.level} · ${e.badges} odznak · ${e.currency}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(Fmt.signedPct(e.returnPct), style = MaterialTheme.typography.titleSmall.merge(NumberStyle), color = gainLossColor(e.returnPct))
                }
            }
        }
    }
}
