package com.duannian.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.duannian.app.data.Days
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

fun formatDateShort(ts: Long): String = SimpleDateFormat("M月d日", Locale.CHINA).format(Date(ts))

fun formatTimeHM(ts: Long): String = SimpleDateFormat("HH:mm", Locale.CHINA).format(Date(ts))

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
