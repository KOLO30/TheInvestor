package com.example.myapplication.domain.game

import com.example.myapplication.data.market.FxRepository
import com.example.myapplication.data.model.Region
import com.example.myapplication.data.model.Transaction
import com.example.myapplication.data.model.TxType
import com.example.myapplication.data.model.UserState
import com.example.myapplication.data.user.UserRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.time.LocalDate
import java.util.UUID
import kotlin.math.round

sealed interface GameEvent {
    data object AppOpened : GameEvent
    data class AssetViewed(val symbol: String) : GameEvent
    data class TabOpened(val tab: String) : GameEvent
    data class Traded(val tx: Transaction) : GameEvent
    data object WatchlistAdded : GameEvent
    data class LessonCompleted(val lessonId: String, val passed: Boolean) : GameEvent
    data class EquityChecked(val totalReturn: Double) : GameEvent
}

sealed interface GameNotice {
    data class DailyBonus(val streak: Int, val amount: Double, val currency: String, val xp: Int) : GameNotice
    data class AchievementUnlocked(val achievement: Achievement, val amount: Double, val currency: String) : GameNotice
    data class LevelUp(val level: Level) : GameNotice
    data class ChallengeDone(val challenge: Challenge) : GameNotice
    data class LessonReward(val title: String, val xp: Int, val amount: Double, val currency: String) : GameNotice
}

class GameEngine(
    private val users: UserRepository,
    private val fx: FxRepository,
) {
    private val _notices = MutableSharedFlow<GameNotice>(extraBufferCapacity = 32)
    val notices: SharedFlow<GameNotice> = _notices.asSharedFlow()

    private var lastReturn: Double? = null

    private fun today() = LocalDate.now().toEpochDay()

    private fun plnToAccount(pln: Double, currency: String): Double =
        round(pln * fx.rates.value.rate("PLN", currency) * 100) / 100

    suspend fun dispatch(event: GameEvent) {
        if (event is GameEvent.EquityChecked) lastReturn = event.totalReturn
        val out = mutableListOf<GameNotice>()
        users.update { s0 ->
            if (!s0.isOnboarded) return@update s0
            val levelBefore = Levels.of(s0.game.xp)
            var s = rollChallenges(s0)
            s = when (event) {
                GameEvent.AppOpened -> dailyLogin(s, out)
                is GameEvent.AssetViewed -> {
                    val g = s.game
                    var st = s.copy(game = g.copy(viewedSymbols = (g.viewedSymbols - event.symbol) + event.symbol))
                    st = progress(st, "view3")
                    if (Region.of(event.symbol) == Region.PL) st = progress(st, "view_pl")
                    st
                }
                is GameEvent.TabOpened -> when (event.tab) {
                    "risk" -> progress(s, "risk1")
                    "financials" -> progress(s, "fin1")
                    "technical" -> progress(s, "tech1")
                    else -> s
                }
                is GameEvent.Traded -> progress(s, "trade1")
                GameEvent.WatchlistAdded -> progress(s, "watch1")
                is GameEvent.LessonCompleted -> lesson(s, event, out)
                is GameEvent.EquityChecked -> s
            }
            s = unlockAchievements(s, out)
            val levelAfter = Levels.of(s.game.xp)
            if (levelAfter.number > levelBefore.number) out += GameNotice.LevelUp(levelAfter)
            s
        }
        out.forEach { _notices.emit(it) }
    }

    /** Claims reward for a completed daily challenge. */
    suspend fun claimChallenge(id: String) {
        val challenge = Challenges.byId(id) ?: return
        val out = mutableListOf<GameNotice>()
        users.update { s ->
            val g = s.game
            val done = (g.challengeProgress[id] ?: 0) >= challenge.target
            if (!done || id in g.claimedChallenges || g.challengeDay != today()) return@update s
            out += GameNotice.ChallengeDone(challenge)
            val levelBefore = Levels.of(g.xp)
            var st = credit(s, challenge.rewardPln, "Wyzwanie dnia: ${challenge.title}")
            st = st.copy(game = st.game.copy(xp = st.game.xp + challenge.xp, claimedChallenges = g.claimedChallenges + id))
            val levelAfter = Levels.of(st.game.xp)
            if (levelAfter.number > levelBefore.number) out += GameNotice.LevelUp(levelAfter)
            st
        }
        out.forEach { _notices.emit(it) }
    }

    private fun rollChallenges(s: UserState): UserState {
        val day = today()
        if (s.game.challengeDay == day) return s
        return s.copy(game = s.game.copy(challengeDay = day, challengeProgress = emptyMap(), claimedChallenges = emptyList()))
    }

    private fun progress(s: UserState, id: String): UserState {
        val active = Challenges.forDay(s.game.challengeDay).any { it.id == id }
        if (!active) return s
        val current = s.game.challengeProgress[id] ?: 0
        return s.copy(game = s.game.copy(challengeProgress = s.game.challengeProgress + (id to current + 1)))
    }

    private fun credit(s: UserState, pln: Double, note: String): UserState {
        val amount = plnToAccount(pln, s.currency)
        if (amount <= 0) return s
        val tx = Transaction(
            id = UUID.randomUUID().toString(),
            time = System.currentTimeMillis(),
            type = TxType.BONUS,
            currency = s.currency,
            cashChange = amount,
            note = note,
        )
        return s.copy(cash = s.cash + amount, bonusesTotal = s.bonusesTotal + amount, transactions = s.transactions + tx)
    }

    private fun dailyLogin(s: UserState, out: MutableList<GameNotice>): UserState {
        val day = today()
        val g = s.game
        if (g.lastLoginDay == day) return s
        val streak = if (g.lastLoginDay == day - 1) g.streak + 1 else 1
        val xp = DailyReward.xp(streak)
        val pln = DailyReward.pln(streak)
        val st = if (pln > 0) {
            out += GameNotice.DailyBonus(streak, plnToAccount(pln, s.currency), s.currency, xp)
            credit(s, pln, "Nagroda za logowanie (dzień $streak z rzędu)")
        } else s
        return st.copy(
            game = st.game.copy(
                streak = streak,
                bestStreak = maxOf(g.bestStreak, streak),
                lastLoginDay = day,
                loginDays = g.loginDays + 1,
                xp = g.xp + xp,
            )
        )
    }

    private fun lesson(s: UserState, e: GameEvent.LessonCompleted, out: MutableList<GameNotice>): UserState {
        if (!e.passed || e.lessonId in s.game.completedLessons) return s
        val lesson = com.example.myapplication.domain.learn.Academy.byId(e.lessonId) ?: return s
        var st = credit(s, lesson.rewardPln, "Akademia: ${lesson.title}")
        st = st.copy(game = st.game.copy(xp = st.game.xp + lesson.xp, completedLessons = st.game.completedLessons + e.lessonId))
        out += GameNotice.LessonReward(lesson.title, lesson.xp, plnToAccount(lesson.rewardPln, s.currency), s.currency)
        return progress(st, "lesson1")
    }

    private fun unlockAchievements(s: UserState, out: MutableList<GameNotice>): UserState {
        var st = s
        for (a in Achievements.all) {
            if (a.id in st.game.achievements) continue
            if (!a.condition(st, lastReturn)) continue
            st = credit(st, a.rewardPln, "Odznaka: ${a.title}")
            st = st.copy(
                game = st.game.copy(
                    xp = st.game.xp + a.xp,
                    achievements = st.game.achievements + (a.id to System.currentTimeMillis()),
                )
            )
            out += GameNotice.AchievementUnlocked(a, plnToAccount(a.rewardPln, s.currency), s.currency)
        }
        return st
    }
}
