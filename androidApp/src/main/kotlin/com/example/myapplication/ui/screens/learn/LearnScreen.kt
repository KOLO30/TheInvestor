package com.example.myapplication.ui.screens.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.domain.game.GameEvent
import com.example.myapplication.domain.learn.Academy
import com.example.myapplication.domain.learn.Glossary
import com.example.myapplication.domain.learn.Lesson
import com.example.myapplication.ui.LocalContainer
import com.example.myapplication.ui.components.PillTabs
import com.example.myapplication.ui.components.SectionCard
import com.example.myapplication.ui.components.XpBar
import com.example.myapplication.ui.theme.AppColors
import com.example.myapplication.util.Fmt
import kotlinx.coroutines.launch

@Composable
fun LearnScreen(onOpenLesson: (String) -> Unit) {
    val c = LocalContainer.current
    val user by c.users.state.collectAsState()
    val fx by c.fx.rates.collectAsState()
    val s = user ?: return
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    val done = s.game.completedLessons.toSet()

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text("Akademia inwestora", style = MaterialTheme.typography.headlineSmall) }
        item {
            SectionCard {
                Text("Ukończone lekcje: ${done.size} z ${Academy.lessons.size}", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                XpBar(done.size.toFloat() / Academy.lessons.size, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Każda lekcja kończy się krótkim quizem. Zalicz go (min. 2 z 3 poprawnych), aby zdobyć XP i wirtualną gotówkę na inwestycje.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item { PillTabs(listOf("Lekcje", "Słowniczek"), tab, { tab = it }) }
        if (tab == 0) {
            items(Academy.lessons, key = { it.id }) { l ->
                LessonRow(l, l.id in done, Fmt.money(l.rewardPln * fx.rate("PLN", s.currency), s.currency)) { onOpenLesson(l.id) }
            }
        } else {
            item {
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    placeholder = { Text("Szukaj pojęcia, np. Sharpe, C/Z, RSI") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
            }
            val list = Glossary.entries.values.filter {
                query.isBlank() || it.term.contains(query, true) || it.definition.contains(query, true)
            }.sortedBy { it.term.lowercase() }
            items(list, key = { it.term }) { e ->
                SectionCard(title = e.term) {
                    Text(e.definition, style = MaterialTheme.typography.bodyMedium)
                    e.howToRead?.let {
                        Spacer(Modifier.height(6.dp))
                        Text("Jak czytać: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonRow(l: Lesson, done: Boolean, reward: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) { Text(l.emoji, fontSize = 24.sp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(l.title, style = MaterialTheme.typography.titleSmall)
            Text(l.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                if (done) "Ukończona ✔" else "${l.minutes} min · +${l.xp} XP · +$reward",
                style = MaterialTheme.typography.labelSmall,
                color = if (done) AppColors.market.gain else AppColors.market.gold,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonScreen(lessonId: String, onBack: () -> Unit) {
    val c = LocalContainer.current
    val lesson = Academy.byId(lessonId) ?: run { onBack(); return }
    val user by c.users.state.collectAsState()
    val alreadyDone = remember { user?.game?.completedLessons?.contains(lessonId) == true }
    val scope = rememberCoroutineScope()
    val answers = remember { mutableStateListOf<Int?>().apply { repeat(lesson.quiz.size) { add(null) } } }
    var submitted by remember { mutableStateOf(false) }
    val correct = lesson.quiz.indices.count { answers[it] == lesson.quiz[it].correct }
    val passed = correct >= 2

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(lesson.title) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Wstecz") } },
            )
        }
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(lesson.emoji, fontSize = 40.sp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(lesson.subtitle, style = MaterialTheme.typography.titleMedium)
                        Text("${lesson.minutes} min czytania", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(lesson.sections) { (title, body) ->
                SectionCard(title = title) { Text(body, style = MaterialTheme.typography.bodyLarge) }
            }
            item {
                Text("Quiz", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
            }
            items(lesson.quiz.size) { qi ->
                val q = lesson.quiz[qi]
                SectionCard(title = "${qi + 1}. ${q.question}") {
                    q.options.forEachIndexed { oi, opt ->
                        val selected = answers[qi] == oi
                        val border = when {
                            submitted && oi == q.correct -> AppColors.market.gain
                            submitted && selected -> AppColors.market.loss
                            selected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.5.dp, border, RoundedCornerShape(12.dp))
                                .background(if (selected) border.copy(alpha = 0.12f) else Color.Transparent)
                                .clickable(enabled = !submitted) { answers[qi] = oi }
                                .padding(12.dp)
                        ) { Text(opt, style = MaterialTheme.typography.bodyMedium) }
                    }
                    if (submitted) {
                        Spacer(Modifier.height(6.dp))
                        Text(q.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                if (!submitted) {
                    Button(
                        onClick = {
                            submitted = true
                            scope.launch { c.game.dispatch(GameEvent.LessonCompleted(lessonId, passed)) }
                        },
                        enabled = answers.all { it != null },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) { Text("Sprawdź odpowiedzi", fontWeight = FontWeight.Bold) }
                } else {
                    SectionCard {
                        Text(
                            if (passed) "🎉 Zaliczone! $correct/${lesson.quiz.size} poprawnych." else "😅 $correct/${lesson.quiz.size} poprawnych. Spróbuj jeszcze raz!",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (passed && alreadyDone) {
                            Text("Nagroda za tę lekcję została już odebrana wcześniej.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!passed) {
                                OutlinedButton(onClick = {
                                    submitted = false
                                    for (i in answers.indices) answers[i] = null
                                }) { Text("Powtórz quiz") }
                            }
                            Button(onClick = onBack) { Text("Wróć do Akademii") }
                        }
                    }
                }
            }
        }
    }
}
