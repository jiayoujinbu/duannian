package com.duannian.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bed
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duannian.app.data.DuanNianConfigStore

private const val NO_SELF =
    "不要在念头中寻找自己。一切念头都只是因缘而生，一切念头的产生皆是因缘，这里面根本就没有一个我。"

// 场景的名字能在网上改；不认识的名字用一个通用图标
private fun sceneIcon(name: String): ImageVector = when (name) {
    "躺床上" -> Icons.Outlined.Bed
    "深夜" -> Icons.Outlined.DarkMode
    "一个人" -> Icons.Outlined.Person
    "刷手机" -> Icons.Outlined.Smartphone
    else -> Icons.Outlined.Place
}

/** 换个环境：选场景，下面马上是三条做法；点「做到了」才记下，返回什么都不记 */
@Composable
internal fun ScenePage(onDone: (String) -> Unit, onBack: () -> Unit, modifier: Modifier) {
    BackHandler(onBack = onBack)
    val scenes = DuanNianConfigStore.current.scenes
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    val tips = scenes.firstOrNull { it.first == picked }?.second
    val scroll = rememberScrollState()
    Column(modifier.fillMaxSize()) {
        PageHeader("念从何处起？", onBack)
        Column(
            Modifier
                .weight(1f)
                .fadeTop(scroll)
                .verticalScroll(scroll)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                scenes.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { (name, _) ->
                            SceneTile(name, name == picked, Modifier.weight(1f)) { picked = name }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            if (tips != null) Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                tips.forEachIndexed { i, tip ->
                    if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("${i + 1}", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                        Text(tip, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            Text(
                NO_SELF,
                Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 25.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Button(
            onClick = { picked?.let(onDone) },
            enabled = tips != null,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp)
                .heightIn(min = 52.dp)
        ) { Text("做到了", style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun SceneTile(name: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (on) colors.primary else colors.primary.copy(alpha = 0.12f))
            .selectable(selected = on, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 84.dp)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
    ) {
        Icon(sceneIcon(name), null, Modifier.size(28.dp), tint = if (on) colors.onPrimary else colors.primary)
        Text(name, style = MaterialTheme.typography.bodyLarge, color = if (on) colors.onPrimary else colors.onSurface)
    }
}
