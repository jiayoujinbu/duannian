package com.duannian.app.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** 守完 60 秒的提醒：轻轻振一次 */
internal object Buzz {
    fun light(context: Context) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            context.getSystemService(Vibrator::class.java)
        } ?: return
        val strength = if (vibrator.hasAmplitudeControl()) 110 else VibrationEffect.DEFAULT_AMPLITUDE
        runCatching { vibrator.vibrate(VibrationEffect.createOneShot(120L, strength)) }
    }
}
