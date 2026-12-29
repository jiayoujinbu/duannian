package com.duannian.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.RemoteViews
import com.duannian.app.MainActivity
import com.duannian.app.R
import com.duannian.app.data.Repository
import com.duannian.app.data.SaveScope
import kotlinx.coroutines.launch

/** 桌面小组件：点圆圈记一次断念，不打开软件；点旁边的文字打开软件 */
class DuanNianWidget : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TAP) return super.onReceive(context, intent)
        background {
            val repository = Repository(context.applicationContext)
            repository.add()
            val state = repository.snapshot()
            show(context, state.todayCount())
            if (state.vibrate) shortVibrate(context)
        }
    }

    /** 刚放到桌面，或系统每半小时更新一次（过了半夜次数会回到 0） */
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        background { show(context, Repository(context.applicationContext).snapshot().todayCount()) }
    }

    private fun background(block: suspend () -> Unit) {
        val pending = goAsync()
        SaveScope.launch {
            try {
                block()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val ACTION_TAP = "com.duannian.app.action.TAP"

        fun show(context: Context, count: Int) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val name = ComponentName(context, DuanNianWidget::class.java)
            if (manager.getAppWidgetIds(name).isEmpty()) return
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val tap = Intent(context, DuanNianWidget::class.java).setAction(ACTION_TAP)
                .addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            val views = RemoteViews(context.packageName, R.layout.widget_duannian).apply {
                setTextViewText(R.id.widget_count, "$count 次")
                setOnClickPendingIntent(R.id.widget_tap, PendingIntent.getBroadcast(context, 0, tap, flags))
                setOnClickPendingIntent(
                    R.id.widget_open,
                    PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), flags)
                )
            }
            manager.updateAppWidget(name, views)
        }
    }
}

internal fun shortVibrate(context: Context) {
    @Suppress("DEPRECATION") // 新接口要求 Android 12
    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
    vibrator.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE))
}
