package com.example.myapplication.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartRangeTest {

    private val now = 1_800_000_000_000L
    private val day = 86_400_000L

    @Test
    fun shortRangesAreAlwaysAvailable() {
        assertTrue(ChartRange.D1.availableFor(now - 2 * day, now))
        assertTrue(ChartRange.M1.availableFor(now - 2 * day, now))
    }

    @Test
    fun longRangeHiddenForYoungListing() {
        assertFalse(ChartRange.Y1.availableFor(now - 100 * day, now))
        assertTrue(ChartRange.Y1.availableFor(now - 400 * day, now))
        assertFalse(ChartRange.Y5.availableFor(now - 400 * day, now))
    }

    @Test
    fun unknownListingDateKeepsEveryRange() {
        ChartRange.entries.forEach { assertTrue(it.availableFor(null, now)) }
    }

    @Test
    fun maxIntervalDependsOnHistoryLength() {
        assertEquals("1mo", ChartRange.maxIntervalFor(null, now))
        assertEquals("1d", ChartRange.maxIntervalFor(now - 365 * day, now))
        assertEquals("1wk", ChartRange.maxIntervalFor(now - 10 * 365 * day, now))
        assertEquals("1mo", ChartRange.maxIntervalFor(now - 30 * 365 * day, now))
    }
}
