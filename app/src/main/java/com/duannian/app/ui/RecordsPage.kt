package com.duannian.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.duannian.app.data.AppState
import com.duannian.app.data.Days
import com.duannian.app.data.DuanNianStats
import com.duannian.app.data.Repository
import com.duannian.app.data.SaveScope
import kotlinx.coroutines.launch

/** 一行断念记录里的文字，例如「躺床上 ×2」 */
internal fun tapText(tap: DuanNianStats.Tap): String =
    (tap.scene ?: "断念") + if (tap.count > 1) " ×${tap.count}" else ""

/** 全部断念记录，按天分开，从新到旧；删除只在这里 */
@Composable
internal fun RecordsPage(state: AppState, repository: Repository, onBack: () -> Unit, modifier: Modifier) {
    BackHandler(onBack = onBack)
    var deleting by remember { mutableStateOf<DuanNianStats.Tap?>(null) }
    val days = remember(state.records.times, state.records.scenes) {
        DuanNianStats.mergeTaps(state.records.times, state.records.scenes)
            .groupBy { Days.index(it.time) }
            .toList()
    }
    Column(modifier.fillMaxSize()) {
        PageHeader("全部记录", onBack)
        if (days.isEmpty()) Note("还没有记录。", Modifier.padding(20.dp))
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 8.dp, bottom = 24.dp)) {
            days.forEach { (day, taps) ->
                item(key = "day$day") {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 4.dp, end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            dayTitle(day),
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Note("${taps.sumOf { it.count }} 次")
                    }
                }
                items(taps, key = { it.time }) { tap ->
                    HorizontalDivider(Modifier.padding(end = 12.dp))
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Note(formatTimeHM(tap.time), Modifier.padding(end = 20.dp))
                        Text(tapText(tap), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        TextButton(onClick = { deleting = tap }) {
                            Text("删除", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
    deleting?.let { tap ->
        fun delete(times: List<Long>) {
            SaveScope.launch { repository.remove(times) }
            deleting = null
        }
        val danger = MaterialTheme.colorScheme.error
        AlertDialog(
            modifier = Modifier.noDialogDim(),
            onDismissRequest = { deleting = null },
            title = { Text("删除这条记录？") },
            text = {
                Text(
                    formatDateShort(tap.time) + " " + formatTimeHM(tap.time) + "  " + tapText(tap) +
                        "\n删除后不能恢复，断念次数会相应减少。"
                )
            },
            confirmButton = {
                Row {
                    if (tap.count > 1) {
                        TextButton(onClick = { delete(tap.times.take(1)) }) { Text("删 1 次", color = danger) }
                        TextButton(onClick = { delete(tap.times) }) { Text("全部 ${tap.count} 次", color = danger) }
                    } else {
                        TextButton(onClick = { delete(tap.times) }) { Text("删除", color = danger) }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("取消") } }
        )
    }
}
