package com.duannian.app.data

import java.util.Calendar

/** 断念回顾的统计：只回答「哪几天、什么时候、什么场景」，不把次数当成绩 */
object DuanNianStats {

    /** 近 30 天每天的次数，从早到晚，最后一个是今天 */
    fun daily30(times: List<Long>, now: Long): List<Int> {
        val todayIdx = Days.index(now)
        val counts = times.groupingBy { Days.index(it) }.eachCount()
        return (29 downTo 0).map { counts[todayIdx - it] ?: 0 }
    }

    /** 24 个钟点各有多少次 */
    fun hourly(times: List<Long>): List<Int> {
        val hist = IntArray(24)
        val c = Calendar.getInstance()
        times.forEach {
            c.timeInMillis = it
            hist[c.get(Calendar.HOUR_OF_DAY)]++
        }
        return hist.toList()
    }

    /** 记录列表里的一行：times 从新到旧，time 为最近一次的时间 */
    data class Tap(val times: List<Long>, val scene: String?) {
        val time: Long get() = times.first()
        val count: Int get() = times.size
    }

    /** 一分钟内连点、场景相同的合并成一行，从新到旧；只影响显示，不改次数 */
    fun mergeTaps(times: List<Long>, scenes: Map<Long, String>): List<Tap> {
        val rows = mutableListOf<Tap>()
        times.sortedDescending().forEach { t ->
            val last = rows.lastOrNull()
            if (last != null && last.scene == scenes[t] && last.time - t < 60_000L) {
                rows[rows.lastIndex] = last.copy(times = last.times + t)
            } else {
                rows += Tap(listOf(t), scenes[t])
            }
        }
        return rows
    }

    /** 各场景次数，从多到少；只统计选过场景的记录 */
    fun byScene(times: List<Long>, scenes: Map<Long, String>): List<Pair<String, Int>> =
        times.mapNotNull { scenes[it] }
            .groupingBy { it }.eachCount()
            .toList().sortedByDescending { it.second }
}
