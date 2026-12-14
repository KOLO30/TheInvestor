package com.example.myapplication.domain.game

import com.example.myapplication.data.model.AssetClass
import com.example.myapplication.data.model.Region
import com.example.myapplication.data.model.TxType
import com.example.myapplication.data.model.UserState
import com.example.myapplication.domain.learn.Academy
import kotlin.random.Random

data class Level(val number: Int, val title: String, val minXp: Int, val nextXp: Int?)

object Levels {
    private val thresholds = listOf(0, 100, 250, 500, 900, 1400, 2100, 3000, 4200, 6000, 8500)
    private val titles = listOf(
        "Debiutant", "Obserwator rynku", "Praktykant", "Młodszy inwestor", "Inwestor",
        "Analityk", "Strateg", "Zarządzający portfelem", "Ekspert rynku", "Rekin finansów", "Legenda giełdy",
    )

    fun of(xp: Int): Level {
        val idx = thresholds.indexOfLast { xp >= it }.coerceAtLeast(0)
        return Level(idx + 1, titles[idx], thresholds[idx], thresholds.getOrNull(idx + 1))
    }
}

enum class AchievementCategory(val label: String) {
    TRADING("Handel"), RESULTS("Wyniki"), HABITS("Systematyczność"), KNOWLEDGE("Wiedza"), PORTFOLIO("Portfel")
}

data class Achievement(
    val id: String,
    val emoji: String,
    val title: String,
    val description: String,
    val category: AchievementCategory,
    val xp: Int,
    val rewardPln: Double,
    val condition: (UserState, Double?) -> Boolean,
)

object Achievements {
    private fun trades(s: UserState) = s.transactions.count { it.type == TxType.BUY || it.type == TxType.SELL }
    private fun bought(s: UserState, cls: AssetClass) =
        s.transactions.any { it.type == TxType.BUY && it.assetClass == cls }

    val all: List<Achievement> = listOf(
        Achievement("first_buy", "🛒", "Pierwszy zakup", "Kup swój pierwszy walor.", AchievementCategory.TRADING, 50, 100.0,
            { s, _ -> s.transactions.any { it.type == TxType.BUY } }),
        Achievement("first_sell", "💸", "Pierwsza sprzedaż", "Sprzedaj walor z portfela.", AchievementCategory.TRADING, 50, 100.0,
            { s, _ -> s.transactions.any { it.type == TxType.SELL } }),
        Achievement("profit_sell", "💰", "Zysk w kieszeni", "Sprzedaj pozycję z zyskiem (po prowizjach).", AchievementCategory.RESULTS, 100, 200.0,
            { s, _ -> s.transactions.any { it.type == TxType.SELL && (it.realizedPnl ?: 0.0) > 0 } }),
        Achievement("ret_1", "📈", "Pierwszy procent", "Osiągnij +1% stopy zwrotu portfela.", AchievementCategory.RESULTS, 75, 250.0,
            { _, r -> (r ?: -1.0) >= 0.01 }),
        Achievement("ret_5", "🚀", "Pięć na plusie", "Osiągnij +5% stopy zwrotu portfela.", AchievementCategory.RESULTS, 150, 750.0,
            { _, r -> (r ?: -1.0) >= 0.05 }),
        Achievement("ret_10", "🏆", "Dwucyfrowy wynik", "Osiągnij +10% stopy zwrotu portfela.", AchievementCategory.RESULTS, 300, 1500.0,
            { _, r -> (r ?: -1.0) >= 0.10 }),
        Achievement("ret_25", "👑", "Ćwierć do przodu", "Osiągnij +25% stopy zwrotu portfela.", AchievementCategory.RESULTS, 600, 3000.0,
            { _, r -> (r ?: -1.0) >= 0.25 }),
        Achievement("diversify_5", "🧺", "Nie wszystkie jajka w jednym koszyku", "Miej jednocześnie 5 różnych walorów.", AchievementCategory.PORTFOLIO, 120, 300.0,
            { s, _ -> s.positions.size >= 5 }),
        Achievement("world", "🌍", "Obywatel świata", "Miej walory z Polski, USA i Europy jednocześnie.", AchievementCategory.PORTFOLIO, 150, 300.0,
            { s, _ ->
                val regions = s.positions.map { Region.of(it.symbol, it.assetClass) }.toSet()
                Region.PL in regions && Region.US in regions && Region.EU in regions
            }),
        Achievement("etf_first", "🧩", "Pasywny inwestor", "Kup pierwszy fundusz ETF.", AchievementCategory.PORTFOLIO, 60, 100.0,
            { s, _ -> bought(s, AssetClass.ETF) }),
        Achievement("crypto_first", "₿", "Kryptoodkrywca", "Kup pierwszą kryptowalutę (uwaga na ryzyko!).", AchievementCategory.PORTFOLIO, 40, 50.0,
            { s, _ -> bought(s, AssetClass.CRYPTO) }),
        Achievement("pl_first", "🇵🇱", "Patriota GPW", "Kup akcje spółki z warszawskiej giełdy.", AchievementCategory.PORTFOLIO, 40, 50.0,
            { s, _ -> s.transactions.any { it.type == TxType.BUY && it.symbol?.endsWith(".WA") == true } }),
        Achievement("trades_10", "⚡", "Aktywny inwestor", "Zawrzyj 10 transakcji.", AchievementCategory.TRADING, 100, 200.0,
            { s, _ -> trades(s) >= 10 }),
        Achievement("trades_50", "🔥", "Weteran parkietu", "Zawrzyj 50 transakcji.", AchievementCategory.TRADING, 250, 500.0,
            { s, _ -> trades(s) >= 50 }),
        Achievement("hold_30", "🐢", "Cierpliwy inwestor", "Trzymaj pozycję przez co najmniej 30 dni.", AchievementCategory.HABITS, 200, 400.0,
            { s, _ -> s.positions.any { System.currentTimeMillis() - it.openedAt >= 30L * 86_400_000 } }),
        Achievement("streak_3", "📅", "Trzy dni z rzędu", "Zaloguj się 3 dni z rzędu.", AchievementCategory.HABITS, 50, 100.0,
            { s, _ -> s.game.streak >= 3 }),
        Achievement("streak_7", "🗓️", "Tydzień systematyczności", "Zaloguj się 7 dni z rzędu.", AchievementCategory.HABITS, 150, 300.0,
            { s, _ -> s.game.streak >= 7 }),
        Achievement("streak_30", "💎", "Żelazna dyscyplina", "Zaloguj się 30 dni z rzędu.", AchievementCategory.HABITS, 500, 1000.0,
            { s, _ -> s.game.streak >= 30 }),
        Achievement("analyst_10", "🔎", "Analityk", "Przeanalizuj 10 różnych walorów.", AchievementCategory.KNOWLEDGE, 80, 100.0,
            { s, _ -> s.game.viewedSymbols.distinct().size >= 10 }),
        Achievement("analyst_30", "🧠", "Łowca okazji", "Przeanalizuj 30 różnych walorów.", AchievementCategory.KNOWLEDGE, 200, 300.0,
            { s, _ -> s.game.viewedSymbols.distinct().size >= 30 }),
        Achievement("watch_10", "👀", "Czujne oko", "Miej 10 walorów na liście obserwowanych.", AchievementCategory.KNOWLEDGE, 40, 50.0,
            { s, _ -> s.watchlist.size >= 10 }),
        Achievement("lesson_first", "📘", "Pilny uczeń", "Ukończ pierwszą lekcję w Akademii.", AchievementCategory.KNOWLEDGE, 50, 100.0,
            { s, _ -> s.game.completedLessons.isNotEmpty() }),
        Achievement("lesson_all", "🎓", "Absolwent Akademii", "Ukończ wszystkie lekcje.", AchievementCategory.KNOWLEDGE, 400, 1000.0,
            { s, _ -> s.game.completedLessons.toSet().containsAll(Academy.lessons.map { it.id }) }),
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }
}

data class Challenge(val id: String, val emoji: String, val title: String, val target: Int, val xp: Int, val rewardPln: Double)

object Challenges {
    val pool = listOf(
        Challenge("view3", "🔎", "Przeanalizuj 3 walory", 3, 25, 50.0),
        Challenge("trade1", "🛒", "Zawrzyj dowolną transakcję", 1, 25, 50.0),
        Challenge("risk1", "🛡️", "Sprawdź profil ryzyka spółki", 1, 20, 40.0),
        Challenge("fin1", "📊", "Zajrzyj do sprawozdań finansowych", 1, 20, 40.0),
        Challenge("tech1", "📐", "Sprawdź analizę techniczną", 1, 20, 40.0),
        Challenge("watch1", "⭐", "Dodaj walor do obserwowanych", 1, 15, 30.0),
        Challenge("lesson1", "📘", "Ukończ lekcję w Akademii", 1, 30, 60.0),
        Challenge("view_pl", "🇵🇱", "Przeanalizuj spółkę z GPW", 1, 15, 30.0),
    )

    fun forDay(day: Long): List<Challenge> = pool.shuffled(Random(day * 31 + 7)).take(3)

    fun byId(id: String) = pool.firstOrNull { it.id == id }
}

object DailyReward {
    /** Rewards start on the 3rd consecutive day and grow until the 7th. */
    const val FIRST_REWARD_DAY = 3

    fun pln(streak: Int) = if (streak < FIRST_REWARD_DAY) 0.0 else 50.0 * streak.coerceAtMost(7)
    fun xp(streak: Int) = if (streak < FIRST_REWARD_DAY) 0 else 10 + 5 * streak.coerceAtMost(7)
}
