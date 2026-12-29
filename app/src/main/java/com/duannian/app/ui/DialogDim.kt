package com.duannian.app.ui

import android.view.ViewParent
import android.view.WindowManager
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme

/**
 * 去掉 Dialog 窗口的系统遮罩（默认约 32% 黑），改成只靠卡片阴影浮起。
 *
 * 1) 系统层：Compose 的 Dialog/AlertDialog 都挂在 DialogWindowProvider 上，
 *    直接去掉遮罩，整屏不再被压暗。只把遮罩调成透明还不够：
 *    系统仍当作有遮罩，会把时间和电量变成白色，看不清。
 * 2) 卡片层：小投影加一条细边（与 Material3 AlertDialog 默认的 28dp 圆角一致）。
 *    投影不能大：弹窗的窗口只比卡片大一点，超出的部分会被切断，下面像多了一块白色。
 *
 * 点击外部关闭（dismissOnClickOutside）不受影响。
 */
fun Modifier.noDialogDim(): Modifier = composed {
    val view = LocalView.current
    SideEffect {
        var parent: ViewParent? = view.parent
        var guard = 0
        while (parent != null && guard < 16) {
            if (parent is DialogWindowProvider) {
                parent.window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                return@SideEffect
            }
            parent = parent.parent
            guard++
        }
    }
    val shape = RoundedCornerShape(28.dp)
    this
        .shadow(elevation = 8.dp, shape = shape, clip = false)
        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), shape)
}