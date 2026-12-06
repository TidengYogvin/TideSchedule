package com.tideng.schedule.data

import org.junit.Assert.assertEquals
import org.junit.Test

class WeekPrefetchOrderTest {

    private val weeks = listOf("1", "2", "3", "4", "5", "6")

    @Test
    fun middleWeekFetchesPreviousAndNextFirst() {
        assertEquals(
            listOf("3", "2", "4", "5", "6", "1"),
            prefetchWeekOrder("3", weeks)
        )
    }

    @Test
    fun firstWeekFetchesForwardOnly() {
        assertEquals(
            listOf("1", "2", "3", "4", "5", "6"),
            prefetchWeekOrder("1", weeks)
        )
    }

    @Test
    fun lastWeekFetchesBackwardOnly() {
        assertEquals(
            listOf("6", "5", "4", "3", "2", "1"),
            prefetchWeekOrder("6", weeks)
        )
    }

    @Test
    fun unknownCurrentWeekKeepsSchoolOrder() {
        assertEquals(weeks, prefetchWeekOrder("99", weeks))
    }

    @Test
    fun blankAndDuplicateValuesAreRemoved() {
        assertEquals(
            listOf("2", "1", "3"),
            prefetchWeekOrder("2", listOf("", "1", "2", "3", "2"))
        )
    }
}
