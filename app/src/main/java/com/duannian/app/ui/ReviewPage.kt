package com.duannian.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.duannian.app.data.AppState
import com.duannian.app.data.Days
import com.duannian.app.data.DuanNianStats
import com.duannian.app.data.Repository
import com.duannian.app.data.SaveScope
import kotlinx.coroutines.launch

@Composable
private fun ReviewCard(title: String, note: String = "", content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (note.isNotEmpty()) Muted(note)
            }
            content()
        }
    }
}

@Composable
private fun Muted(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun ReviewPage(
    state: AppState,
    repository: Repository,
    onOpenSayings: (SayingsKind) -> Unit,
    modifier: Modifier
) {
    val now = System.currentTimeMillis()
    val times = state.records.times
    val scroll = rememberScrollState()
    Column(
        modifier
            .fillMaxWidth()
            .fadeTop(scroll)
            .verticalScroll(scroll)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SayingsCard(state, repository, onOpenSayings)

        val daily = DuanNianStats.daily30(times, now)
        ReviewCard("近 30 天") {
            if (daily.sum() == 0) {
                Muted("近 30 天还没有记录。念头起来时点一次断念，这里就会开始统计。")
            } else {
                Text(
                    "${daily.count { it > 0 }} 天起念，断念 ${daily.sum()} 次",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                DayGrid(daily, now)
                Muted("颜色越深，当天断念越多；最后一格是今天。次数多只说明那天念头多，不是成绩。")
            }
        }

        val hours = DuanNianStats.hourly(times)
        ReviewCard("最容易起念的时间") {
            if (times.size < 3) {
                Muted("记满 3 次后，这里会算出你最容易起念的钟点。")
            } else {
                val top = hours.indices.maxBy { hours[it] }
                Text(
                    "$top:00–${top + 1}:00",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                HourBars(hours, top)
                Text(
                    "到这个时间之前，先把手机放到够不着的地方。",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        val scenes = DuanNianStats.byScene(times, state.records.scenes)
        ReviewCard("常见场景") {
            if (scenes.isEmpty()) {
                Muted("断念后顺手选一下场景，这里会告诉你常在哪里起念。")
            } else {
                val max = scenes.first().second
                scenes.forEach { (name, count) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(name, Modifier.width(64.dp), style = MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(
                            progress = { count / max.toFloat() },
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Text(
                            "$count 次",
                            Modifier.width(56.dp),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.End
                        )
                    }
                }
                val unknown = times.size - scenes.sumOf { it.second }
                if (unknown > 0) Muted("另有 $unknown 次未记录场景。")
            }
        }

        RecordsCard(state, repository)
    }
}

/** 近 30 天，一行 10 天，行首标这一行第一天的日期，今天那格加框 */
@Composable
private fun DayGrid(daily: List<Int>, now: Long) {
    val primary = MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        daily.chunked(10).forEachIndexed { r, row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                val first = Days.date(now).minusDays((daily.size - 1 - r * 10).toLong())
                Muted("${first.monthValue}/${first.dayOfMonth}", Modifier.width(38.dp))
                row.forEachIndexed { c, n ->
                    val alpha = when {
                        n <= 0 -> 0.10f
                        n == 1 -> 0.35f
                        n == 2 -> 0.6f
                        else -> 0.9f
                    }
                    val today = r * 10 + c == daily.lastIndex
                    Box(
                        Modifier
                            .weight(1f)
                            .height(22.dp)
                            .then(if (today) Modifier.border(2.dp, primary, RoundedCornerShape(5.dp)) else Modifier)
                            .padding(if (today) 3.dp else 0.dp)
                            .clip(RoundedCornerShape(if (today) 3.dp else 5.dp))
                            .background(primary.copy(alpha = alpha))
                    )
                }
            }
        }
        Muted("加框的是今天", Modifier.align(Alignment.End))
    }
}

@Composable
private fun HourBars(hours: List<Int>, top: Int) {
    val max = hours.max().coerceAtLeast(1)
    Column {
        Row(
            Modifier.fillMaxWidth().height(64.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            hours.forEachIndexed { h, c ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight((c / max.toFloat()).coerceAtLeast(0.04f))
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = if (h == top) 1f else 0.4f))
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("0 点", "6 点", "12 点", "18 点", "24 点").forEach { Muted(it) }
        }
    }
}

/** 记录列表的一行：断念行 taps 为各次时间；写下的念头 thoughtId 为冲动记录 id */
private class RecordRow(val time: Long, val text: String, val taps: List<Long>, val thoughtId: Long? = null)

@Composable
private fun RecordsCard(state: AppState, repository: Repository) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<RecordRow?>(null) }
    val records = remember(state.records.times, state.records.scenes, state.records.thoughts) {
        val taps = DuanNianStats.mergeTaps(state.records.times, state.records.scenes).map { t ->
            RecordRow(t.time, "断念" + (t.scene?.let { " · $it" } ?: "") + (if (t.count > 1) " ×${t.count}" else ""), t.times)
        }
        val thoughts = state.records.thoughts.map { RecordRow(it.time, "写下：" + it.text, emptyList(), it.id) }
        (taps + thoughts).sortedByDescending { it.time }
    }
    ReviewCard("断念记录", if (records.isNotEmpty()) "点一条可删除" else "") {
        if (records.isEmpty()) Muted("还没有记录。")
        records.take(if (expanded) 50 else 5).forEach { row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClickLabel = "删除") { deleting = row }
                    .heightIn(min = 40.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Muted(formatDateShort(row.time) + " " + formatTimeHM(row.time), Modifier.width(112.dp))
                Text(row.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (records.size > 5) {
            TextButton(onClick = { expanded = !expanded }) {
                Text(if (expanded) "收起" else if (records.size > 50) "查看最近 50 条" else "查看全部 ${records.size} 条")
            }
        }
    }
    deleting?.let { row ->
        fun delete(times: List<Long>) {
            SaveScope.launch { repository.remove(times) }
            deleting = null
        }
        fun deleteThought(id: Long) {
            SaveScope.launch { repository.removeThought(id) }
            deleting = null
        }
        val danger = MaterialTheme.colorScheme.error
        AlertDialog(
            modifier = Modifier.noDialogDim(),
            onDismissRequest = { deleting = null },
            title = { Text("删除这条记录？") },
            text = {
                Text(
                    formatDateShort(row.time) + " " + formatTimeHM(row.time) + "  " + row.text + "\n" +
                        if (row.thoughtId != null) "删除后不能恢复。"
                        else "删除后不能恢复，断念次数会相应减少。"
                )
            },
            confirmButton = {
                Row {
                    val thoughtId = row.thoughtId
                    if (thoughtId != null) {
                        TextButton(onClick = { deleteThought(thoughtId) }) { Text("删除", color = danger) }
                    } else if (row.taps.size > 1) {
                        TextButton(onClick = { delete(row.taps.take(1)) }) { Text("删 1 次", color = danger) }
                        TextButton(onClick = { delete(row.taps) }) { Text("全部 ${row.taps.size} 次", color = danger) }
                    } else {
                        TextButton(onClick = { delete(row.taps) }) { Text("删除", color = danger) }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("取消") } }
        )
    }
}
