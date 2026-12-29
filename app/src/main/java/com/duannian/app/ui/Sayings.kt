package com.duannian.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duannian.app.data.AppState
import com.duannian.app.data.Days
import com.duannian.app.data.DuanNianConfigStore
import com.duannian.app.data.Repository
import com.duannian.app.data.SaveScope
import kotlinx.coroutines.launch

enum class SayingsKind { FAVORITES, LINES }

/** 回顾页里的「口诀和收藏」：平时只放一句大字，其余的各进自己的页面 */
@Composable
internal fun SayingsCard(state: AppState, repository: Repository, onOpen: (SayingsKind) -> Unit) {
    val config = DuanNianConfigStore.current
    val favorites = state.records.favorites
    // 先排软件自带的，再接带进来的旧句子；点收藏不会改变顺序
    val pool = (config.seals + favorites).distinct()
    var current by rememberSaveable { mutableStateOf(pool[(Days.today() % pool.size).toInt()]) }
    val fav = current in favorites
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)) {
            Text("口诀和收藏", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                quoteLines(current),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 32.sp),
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 12.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.Center) {
                TextButton(onClick = { SaveScope.launch { repository.toggleFavorite(current) } }) {
                    Icon(if (fav) Icons.Filled.Star else Icons.Filled.StarBorder, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (fav) "已收藏" else "收藏")
                }
                Spacer(Modifier.width(12.dp))
                TextButton(onClick = { current = pool[(pool.indexOf(current) + 1) % pool.size] }) {
                    Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("换一句")
                }
            }
            HorizontalDivider()
            EntryRow("我的收藏", "${favorites.size} 句") { onOpen(SayingsKind.FAVORITES) }
            HorizontalDivider()
            EntryRow("全部口诀", "${config.lines.size} 条") { onOpen(SayingsKind.LINES) }
        }
    }
}

@Composable
private fun EntryRow(title: String, count: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(
            count,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 「我的收藏」和「全部口诀」的整页 */
@Composable
internal fun SayingsPage(
    kind: SayingsKind,
    state: AppState,
    repository: Repository,
    onBack: () -> Unit,
    modifier: Modifier
) {
    BackHandler(onBack = onBack)
    val scroll = rememberScrollState()
    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") }
            Text(
                if (kind == SayingsKind.FAVORITES) "我的收藏" else "全部口诀",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        Column(
            Modifier
                .weight(1f)
                .fadeTop(scroll)
                .verticalScroll(scroll)
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
        ) {
            when (kind) {
                SayingsKind.FAVORITES -> Favorites(state, repository)
                SayingsKind.LINES -> Lines()
            }
        }
    }
}

@Composable
private fun Favorites(state: AppState, repository: Repository) {
    // 点掉星星后这一行先留着，点错了可以马上点回来；离开页面才不见
    val shown by rememberSaveable { mutableStateOf(ArrayList(state.records.favorites)) }
    if (shown.isEmpty()) {
        Text(
            "还没有收藏。\n回到上一页，看到喜欢的句子就点「收藏」。",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 64.dp)
        )
        return
    }
    Card(Modifier.fillMaxWidth()) {
        shown.forEachIndexed { i, text ->
            if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            val fav = text in state.records.favorites
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text, Modifier.weight(1f).padding(vertical = 8.dp), style = MaterialTheme.typography.bodyLarge)
                IconButton(onClick = { SaveScope.launch { repository.toggleFavorite(text) } }) {
                    Icon(
                        if (fav) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = if (fav) "取消收藏" else "收藏这句话",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun Lines() {
    Card(Modifier.fillMaxWidth()) {
        DuanNianConfigStore.current.lines.forEachIndexed { i, (line, desc) ->
            if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(line, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    desc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
