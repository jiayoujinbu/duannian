package com.duannian.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.duannian.app.data.AppState
import com.duannian.app.data.Days
import com.duannian.app.data.DuanNianStats
import com.duannian.app.data.Repository

@Composable
internal fun ReviewPage(
    state: AppState,
    repository: Repository,
    onOpen: (SubPage) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier
) {
    val today = rememberToday()
    val scroll = rememberScrollState()
    Column(
        modifier
            .fillMaxWidth()
            .fadeTop(scroll)
            .verticalScroll(scroll)
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                dateWithWeek(today),
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button, onClick = onOpenSettings)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val primary = MaterialTheme.colorScheme.primary
                Icon(Icons.Outlined.Settings, null, Modifier.size(20.dp), tint = primary)
                Text("设置", style = MaterialTheme.typography.bodyLarge, color = primary)
                if (state.update != null) NewDot()
            }
        }
        SayingsCard(state, repository) {
            onOpen(if (it == SayingsKind.FAVORITES) SubPage.FAVORITES else SubPage.LINES)
        }
        StatsCard(state, today, onOpenAll = { onOpen(SubPage.RECORDS) })

        val thoughts = state.records.thoughts.size
        if (thoughts > 0) Card(Modifier.fillMaxWidth()) {
            LinkRow(Icons.Outlined.Edit, "写下的念头", "$thoughts") { onOpen(SubPage.THOUGHTS) }
        }
    }
}

/** 有新版本的小点 */
@Composable
internal fun NewDot(modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .semantics { contentDescription = "有新版本" }
    )
}

/** 近 30 天的次数和格子，点一格看那一天；下面是最常的时间和场景，点开看大图 */
@Composable
private fun StatsCard(state: AppState, today: Long, onOpenAll: () -> Unit) {
    val times = state.records.times
    val scenes = state.records.scenes
    val daily = remember(times, today) { DuanNianStats.daily30(times, System.currentTimeMillis()) }
    val first = today - daily.lastIndex
    var picked by rememberSaveable { mutableLongStateOf(-1L) }
    val day = if (picked in first..today) picked else today
    // 1 = 时间，2 = 场景，0 = 都收着
    var detail by rememberSaveable { mutableIntStateOf(0) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Note("近 30 天")
                    Text(
                        "断念 ${daily.sum()} 次",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (times.isNotEmpty()) Row(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onOpenAll)
                        .heightIn(min = 48.dp)
                        .padding(start = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Note("全部记录")
                    Arrow()
                }
            }
            if (times.isEmpty()) {
                Note("还没有记录。念头起来时点一次断念，这里就会开始统计。")
                return@Column
            }
            DayGrid(daily, first, day) { picked = it }
            DayDetail(state, day, today, daily[(day - first).toInt()], onOpenAll)
            Note("颜色越深，当天断念越多。次数多只说明念头多，不是成绩。")

            val hours = remember(times) { DuanNianStats.hourly(times) }
            val top = hours.indices.maxBy { hours[it] }
            val enough = times.size >= 3
            val byScene = remember(times, scenes) { DuanNianStats.byScene(times, scenes) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniBox("最常时间", if (enough) "$top 点" else "还不知道", detail == 1, Modifier.weight(1f)) {
                    detail = if (detail == 1) 0 else 1
                }
                MiniBox("最常场景", byScene.firstOrNull()?.first ?: "还不知道", detail == 2, Modifier.weight(1f)) {
                    detail = if (detail == 2) 0 else 2
                }
            }
            when (detail) {
                1 -> if (enough) {
                    HourBars(hours, top)
                    Text("$top 点之前，先把手机放到够不着的地方。", style = MaterialTheme.typography.bodyMedium)
                } else Note("记满 3 次后，这里会算出你最容易起念的钟点。")
                2 -> if (byScene.isEmpty()) {
                    Note("断念后点「换个环境」选一个，这里会告诉你常在什么时候起念。")
                } else {
                    SceneBars(byScene)
                    val unknown = times.size - byScene.sumOf { it.second }
                    if (unknown > 0) Note("另有 $unknown 次没有选场景。")
                }
            }
        }
    }
}

/** 一行 10 天，最后一格是今天；选中的那天加框 */
@Composable
private fun DayGrid(daily: List<Int>, first: Long, picked: Long, onPick: (Long) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        daily.chunked(10).forEachIndexed { r, row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                row.forEachIndexed { c, n ->
                    val day = first + r * 10 + c
                    val on = day == picked
                    val alpha = when {
                        n <= 0 -> 0.10f
                        n == 1 -> 0.35f
                        n == 2 -> 0.6f
                        else -> 0.9f
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(32.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .selectable(selected = on, role = Role.RadioButton) { onPick(day) }
                            .semantics { contentDescription = "${dayTitle(day)}，$n 次" }
                            .then(if (on) Modifier.border(2.dp, colors.onSurface, RoundedCornerShape(7.dp)) else Modifier)
                            .padding(if (on) 4.dp else 0.dp)
                            .clip(RoundedCornerShape(if (on) 4.dp else 7.dp))
                            .background(colors.primary.copy(alpha = alpha))
                    )
                }
            }
        }
    }
}

@Composable
private fun DayDetail(state: AppState, day: Long, today: Long, count: Int, onOpenAll: () -> Unit) {
    val taps = remember(state.records.times, state.records.scenes, day) {
        DuanNianStats.mergeTaps(state.records.times.filter { Days.index(it) == day }, state.records.scenes)
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                dayTitle(day, today),
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Note("$count 次")
        }
        if (taps.isEmpty()) Note("这一天没有记录。")
        taps.take(5).forEach { tap ->
            Row {
                Note(formatTimeHM(tap.time), Modifier.weight(1f))
                Text(tapText(tap), style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (taps.size > 5) Note(
            "还有 ${taps.size - 5} 条，在全部记录里看",
            Modifier.clickable(role = Role.Button, onClick = onOpenAll).padding(vertical = 6.dp)
        )
    }
}

@Composable
private fun MiniBox(title: String, value: String, open: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.background)
            .then(if (open) Modifier.border(1.5.dp, colors.primary, RoundedCornerShape(12.dp)) else Modifier)
            .clickable(onClickLabel = if (open) "收起" else "看大图", role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Note(title)
        // 名字长就小一点，不断成两行
        Text(
            value,
            style = if (value.length > 4) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = colors.primary,
            maxLines = 1
        )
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
            listOf("0 点", "6 点", "12 点", "18 点", "24 点").forEach { Note(it) }
        }
    }
}

@Composable
private fun SceneBars(scenes: List<Pair<String, Int>>) {
    val max = scenes.first().second
    val primary = MaterialTheme.colorScheme.primary
    scenes.forEach { (name, count) ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, Modifier.width(72.dp), style = MaterialTheme.typography.bodyMedium)
            Box(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(primary.copy(alpha = 0.15f))) {
                Box(Modifier.fillMaxWidth(count / max.toFloat()).fillMaxHeight().clip(CircleShape).background(primary))
            }
            Note("$count 次", Modifier.width(52.dp).padding(start = 8.dp))
        }
    }
}
