package com.duannian.app.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class DuanNianStatsTest {

    private fun t(day: Int, hour: Int): Long = Calendar.getInstance().apply {
        clear()
        set(2026, Calendar.DECEMBER, day, hour, 0)
    }.timeInMillis

    private val now = t(16, 22)

    @Test
    fun daily_lastIsToday() {
        val d = DuanNianStats.daily30(listOf(t(16, 1), t(16, 2), t(15, 3)), now)
        assertEquals(30, d.size)
        assertEquals(listOf(1, 2), d.takeLast(2))
    }

    @Test
    fun hourly_countsEachHour() {
        val h = DuanNianStats.hourly(listOf(t(16, 23), t(15, 23), t(15, 0)))
        assertEquals(2, h[23])
        assertEquals(1, h[0])
        assertEquals(3, h.sum())
    }

    @Test
    fun byScene_skipsOldRecordsWithoutScene() {
        val times = listOf(1L, 2L, 3L, 4L)
        val scenes = mapOf(1L to "深夜", 2L to "刷手机", 3L to "刷手机", 99L to "深夜")
        assertEquals(listOf("刷手机" to 2, "深夜" to 1), DuanNianStats.byScene(times, scenes))
    }

    @Test
    fun mergeTaps_mergesWithinOneMinuteAndSameScene() {
        val m = 1_000_000L
        val times = listOf(m, m + 1_000, m + 2_000, m + 3_000, m + 61_500, m + 500_000)
        val rows = DuanNianStats.mergeTaps(times, mapOf(m + 3_000 to "深夜"))
        assertEquals(
            listOf(
                DuanNianStats.Tap(listOf(m + 500_000), null),
                DuanNianStats.Tap(listOf(m + 61_500), null),
                DuanNianStats.Tap(listOf(m + 3_000), "深夜"),
                DuanNianStats.Tap(listOf(m + 2_000, m + 1_000, m), null)
            ),
            rows
        )
        assertEquals(times.size, rows.sumOf { it.count })
    }
}
