package com.duannian.app.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** 内容往上滑时，在顶部慢慢变淡，不会被一条直线切断；没滑动时不变淡 */
internal fun Modifier.fadeTop(scroll: ScrollState): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val height = minOf(28.dp.toPx(), scroll.value.toFloat())
        if (height > 0f) {
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = 0f, endY = height),
                size = Size(size.width, height),
                blendMode = BlendMode.DstIn
            )
        }
    }
