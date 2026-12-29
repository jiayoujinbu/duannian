package com.duannian.app.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** 各个整页最上面的一行：返回和标题 */
@Composable
internal fun PageHeader(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") }
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun Note(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** 向右的小箭头：点了会打开别的页面 */
@Composable
internal fun Arrow() {
    Icon(
        Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        modifier = Modifier.size(20.dp),
        tint = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** 设置里的一行：图标、名字，右边放别的内容 */
@Composable
internal fun SettingRow(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    note: String = "",
    // 右边的内容很宽时用：名字保持一行，剩下的地方都给右边
    wideEnd: Boolean = false,
    end: @Composable RowScope.() -> Unit
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 54.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
        Column(if (wideEnd) Modifier else Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (note.isNotEmpty()) Note(note)
        }
        if (wideEnd) Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { this@Row.end() } else end()
    }
}

@Composable
internal fun LinkRow(icon: ImageVector, title: String, value: String = "", onClick: () -> Unit) {
    SettingRow(icon, title, Modifier.clickable(role = Role.Button, onClick = onClick)) {
        if (value.isNotEmpty()) Note(value)
        Arrow()
    }
}

/** 整行都能点的开关 */
@Composable
internal fun SwitchRow(icon: ImageVector, title: String, on: Boolean, note: String = "", onChange: (Boolean) -> Unit) {
    SettingRow(icon, title, Modifier.toggleable(on, role = Role.Switch, onValueChange = onChange), note) { Pill(on) }
}

/** 简单的胶囊开关：没有边框，圆点大小不变 */
@Composable
private fun Pill(on: Boolean) {
    val colors = MaterialTheme.colorScheme
    val x by animateDpAsState(if (on) 23.dp else 3.dp, label = "pill")
    Box(
        Modifier
            .size(width = 46.dp, height = 26.dp)
            .clip(CircleShape)
            .background(if (on) colors.primary else colors.outline.copy(alpha = 0.6f)),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier
                .offset(x = x)
                .size(20.dp)
                .clip(CircleShape)
                .background(if (on) colors.onPrimary else colors.background)
        )
    }
}
