package com.duannian.app.ui

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import com.duannian.app.data.Repository
import com.duannian.app.data.SaveScope
import com.duannian.app.data.TapClock
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 60 秒守念计时。放在页面之外，切到别的页面再回来仍在继续。
 * 按系统时钟算剩余时间，界面卡顿或短暂退到后台也不会走慢。
 */
internal object GuardTimer {
    const val SECONDS = 60

    /** 剩余秒数，0 = 没有在守念 */
    var left by mutableIntStateOf(0)
        private set

    /** 刚完成的守念对应的断念时间，页面展示后调用 [consumeFinished]；0 = 没有 */
    var finished by mutableLongStateOf(0L)
        private set

    private var job: Job? = null

    /** recordedAt：这次念头已经记过的时间，完成后不重复计数；null = 完成时记一次 */
    fun start(context: Context, repository: Repository, recordedAt: Long?) {
        val app = context.applicationContext
        job?.cancel()
        finished = 0L
        left = SECONDS
        val end = SystemClock.elapsedRealtime() + SECONDS * 1000L
        job = SaveScope.launch {
            while (true) {
                val ms = end - SystemClock.elapsedRealtime()
                if (ms <= 0) break
                left = ((ms + 999) / 1000).toInt()
                delay(200)
            }
            val ts = recordedAt ?: TapClock.next()
            if (recordedAt == null) SaveScope.launch { repository.add(ts) }
            SaveScope.launch { if (repository.snapshot().guardVibrate) Buzz.light(app) }
            left = 0
            finished = ts
        }
    }

    fun stop() {
        job?.cancel()
        left = 0
    }

    fun consumeFinished() {
        finished = 0L
    }
}
