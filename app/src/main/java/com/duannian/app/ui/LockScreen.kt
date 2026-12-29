package com.duannian.app.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** 「放下手机」倒计时进行中时，返回、底栏和页内标签都先经过这里问一句 */
object LockGuard {
    var active by mutableStateOf(false)
        internal set
    internal var pending by mutableStateOf<(() -> Unit)?>(null)

    /** 倒计时中先问，否则直接执行 */
    fun leaveThen(action: () -> Unit) {
        if (active) pending = action else action()
    }
}

/** 放下手机：选好时长就开始倒计时。按真实时间算，息屏或切到后台也不会停 */
@Composable
fun LockScreen(minutes: Int, onExit: () -> Unit) {
    val total = minutes * 60_000L
    var deadline by rememberSaveable { mutableLongStateOf(SystemClock.elapsedRealtime() + total) }
    var left by remember { mutableLongStateOf(secondsLeft(deadline)) }

    LaunchedEffect(deadline) {
        while (true) {
            left = secondsLeft(deadline)
            LockGuard.active = left > 0
            if (left == 0L) {
                LockGuard.pending = null
                break
            }
            delay(250)
        }
    }
    DisposableEffect(Unit) {
        LockGuard.active = left > 0
        onDispose {
            LockGuard.active = false
            LockGuard.pending = null
        }
    }
    BackHandler { LockGuard.leaveThen(onExit) }

    // 底色和整页一样，上面的标签和下面不会断成两块颜色
    val onColor = MaterialTheme.colorScheme.onBackground
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                if (left > 0) "放下手机 $minutes 分钟" else "时间到，做得好",
                style = MaterialTheme.typography.headlineSmall,
                color = onColor
            )
            Spacer(Modifier.height(40.dp))
            Text(
                "%02d:%02d".format(left / 60, left % 60),
                style = MaterialTheme.typography.displayLarge,
                color = onColor,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(40.dp))
            if (left > 0) {
                Text(
                    "把手机放远一点，去喝口水、走一走。\n可以息屏，时间照样在走。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                FilledTonalButton(onClick = { LockGuard.leaveThen(onExit) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("提前结束", style = MaterialTheme.typography.bodyLarge)
                }
            } else {
                Button(onClick = onExit) { Text("好了") }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { deadline = SystemClock.elapsedRealtime() + total }) {
                    Text("再来 $minutes 分钟", color = onColor)
                }
            }
        }
    }

    LockGuard.pending?.let { action ->
        AlertDialog(
            modifier = Modifier.noDialogDim(),
            onDismissRequest = { LockGuard.pending = null },
            title = { Text("再坚持一下？") },
            text = { Text("还剩 ${(left + 59) / 60} 分钟。念头会过去的，现在离开，倒计时就结束了。") },
            confirmButton = { Button(onClick = { LockGuard.pending = null }) { Text("继续坚持") } },
            dismissButton = {
                TextButton(onClick = {
                    LockGuard.pending = null
                    LockGuard.active = false
                    onExit()
                    if (action !== onExit) action()
                }) { Text("还是离开") }
            }
        )
    }
}

private fun secondsLeft(deadline: Long): Long =
    ((deadline - SystemClock.elapsedRealtime() + 999) / 1000).coerceAtLeast(0)
