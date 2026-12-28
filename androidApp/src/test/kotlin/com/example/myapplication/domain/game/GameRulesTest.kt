package com.example.myapplication.domain.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GameRulesTest {

    @Test
    fun levelThresholds() {
        assertEquals(1, Levels.of(0).number)
        assertEquals(100, Levels.of(0).nextXp)
        assertEquals(1, Levels.of(99).number)
        assertEquals(2, Levels.of(100).number)
    }

    @Test
    fun lastLevelHasNoNextThreshold() {
        val top = Levels.of(1_000_000)
        assertEquals(11, top.number)
        assertNull(top.nextXp)
    }

    @Test
    fun dailyRewardStartsOnThirdDayAndCapsAtSeventh() {
        assertEquals(0.0, DailyReward.pln(2), 0.0)
        assertEquals(150.0, DailyReward.pln(3), 0.0)
        assertEquals(350.0, DailyReward.pln(7), 0.0)
        assertEquals(350.0, DailyReward.pln(30), 0.0)
        assertEquals(0, DailyReward.xp(1))
        assertEquals(25, DailyReward.xp(3))
    }

    @Test
    fun dailyChallengesAreStableForTheSameDay() {
        val a = Challenges.forDay(20_000)
        assertEquals(3, a.size)
        assertEquals(a, Challenges.forDay(20_000))
        assertEquals(3, a.map { it.id }.distinct().size)
    }
}
