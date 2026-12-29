package com.duannian.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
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

/** 回顾页最上面的一句话：右边收藏和换一句，下面进「我的收藏」和「全部口诀」 */
@Composable
internal fun SayingsCard(state: AppState, repository: Repository, onOpen: (SayingsKind) -> Unit) {
    val config = DuanNianConfigStore.current
    val favorites = state.records.favorites
    // 先排软件自带的，再接带进来的旧句子；点收藏不会改变顺序
    val pool = (config.seals + favorites).distinct()
    var current by rememberSaveable { mutableStateOf(pool[(Days.today() % pool.size).toInt()]) }
    val fav = current in favorites
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    quoteLines(current),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, lineHeight = 27.sp),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoundButton(
                        if (fav) Icons.Filled.Star else Icons.Filled.StarBorder,
                        if (fav) "取消收藏" else "收藏",
                        filled = fav
                    ) { SaveScope.launch { repository.toggleFavorite(current) } }
                    RoundButton(Icons.Filled.Refresh, "换一句") {
                        current = pool[(pool.indexOf(current) + 1) % pool.size]
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EntryButton("我的收藏", favorites.size, Modifier.weight(1f)) { onOpen(SayingsKind.FAVORITES) }
                EntryButton("全部口诀", config.lines.size, Modifier.weight(1f)) { onOpen(SayingsKind.LINES) }
            }
        }
    }
}

@Composable
private fun RoundButton(icon: ImageVector, label: String, filled: Boolean = false, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (filled) colors.primary else colors.background,
        contentColor = if (filled) colors.onPrimary else colors.primary,
        modifier = Modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, label, Modifier.size(22.dp)) }
    }
}

@Composable
private fun EntryButton(title: String, count: Int, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = colors.background,
        contentColor = colors.onBackground,
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text("$count", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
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
                SayingsKind.LINES -> Lines(state, repository)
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
                StarButton(fav) { SaveScope.launch { repository.toggleFavorite(text) } }
            }
        }
    }
}

@Composable
private fun StarButton(fav: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            if (fav) Icons.Filled.Star else Icons.Filled.StarBorder,
            contentDescription = if (fav) "取消收藏" else "收藏这句话",
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun Lines(state: AppState, repository: Repository) {
    Card(Modifier.fillMaxWidth()) {
        DuanNianConfigStore.current.lines.forEachIndexed { i, (line, desc) ->
            if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            // 和「一签」里的写法一样，两边收藏的才算同一句
            val text = "$line。$desc"
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(line, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        desc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StarButton(text in state.records.favorites) { SaveScope.launch { repository.toggleFavorite(text) } }
            }
        }
    }
}
