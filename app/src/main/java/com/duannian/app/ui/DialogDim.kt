package com.duannian.app.ui

import android.view.ViewParent
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider

/**
 * 去掉 Dialog 窗口的系统遮罩（默认约 32% 黑），改成只靠卡片阴影浮起。
 *
 * 1) 系统层：Compose 的 Dialog/AlertDialog 都挂在 DialogWindowProvider 上，
 *    把 dimAmount 设为 0，整屏不再被压暗。
 * 2) 卡片层：补一层 22dp 投影（与 Material3 AlertDialog 默认的 28dp 圆角一致），
 *    没有遮罩时也能看清弹窗和背景的前后关系。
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
                parent.window.setDimAmount(0f)
                return@SideEffect
            }
            parent = parent.parent
            guard++
        }
    }
    this.shadow(
        elevation = 30.dp,
        shape = RoundedCornerShape(28.dp),
        clip = false
    )
}