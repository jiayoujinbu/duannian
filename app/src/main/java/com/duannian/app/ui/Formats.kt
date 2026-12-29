package com.duannian.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.duannian.app.data.Days
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

fun formatDateShort(ts: Long): String = SimpleDateFormat("M月d日", Locale.CHINA).format(Date(ts))

fun formatTimeHM(ts: Long): String = SimpleDateFormat("HH:mm", Locale.CHINA).format(Date(ts))

/** 「12月29日」；今天的后面加上「（今天）」，不是今年的前面加上年份 */
fun dayTitle(day: Long, today: Long = Days.today()): String {
    val d = LocalDate.ofEpochDay(day)
    val year = if (d.year == LocalDate.ofEpochDay(today).year) "" else "${d.year}年"
    return "$year${d.monthValue}月${d.dayOfMonth}日" + if (day == today) "（今天）" else ""
}

/** 「12 月 29 日　周二」 */
fun dateWithWeek(day: Long): String =
    LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("M 月 d 日　EEE", Locale.CHINA))

/** 「今天」或「12 天前」；0 = 还没有 */
fun daysAgo(ts: Long, today: Long = Days.today()): String {
    if (ts == 0L) return "还没有"
    val days = today - Days.index(ts)
    return if (days <= 0) "今天" else "$days 天前"
}

/** 大字句子在句号处换行；只有一句话时在第一个逗号后换行，读起来不断词 */
fun quoteLines(text: String): String {
    val stop = text.indexOf('。')
    val at = if (stop in 0 until text.lastIndex) stop else text.indexOf('，')
    return if (at in 0 until text.lastIndex) text.substring(0, at + 1) + "\n" + text.substring(at + 1) else text
}

/** 今天是哪一天；页面一直开着时，过了半夜也会自己更新 */
@Composable
fun rememberToday(): Long {
    var today by remember { mutableLongStateOf(Days.today()) }
    LaunchedEffect(Unit) {
        while (true) {
            today = Days.today()
            delay(20_000)
        }
    }
    return today
}
