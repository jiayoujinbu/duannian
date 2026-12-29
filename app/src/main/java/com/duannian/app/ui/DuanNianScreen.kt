package com.duannian.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.duannian.app.data.AppState
import com.duannian.app.data.Days
import com.duannian.app.data.DuanNianConfig
import com.duannian.app.data.DuanNianConfigStore
import com.duannian.app.data.Repository
import com.duannian.app.data.SaveScope
import com.duannian.app.data.TapClock
import com.duannian.app.ui.theme.LocalButtonColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 主页，按使用时刻分成两页：
 * 「断念」给冲动来的那一刻用，只有一个大按钮和三个帮手；「回顾」平静时看数据。
 */
@Composable
fun DuanNianScreen(
    state: AppState,
    repository: Repository,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sayings by rememberSaveable { mutableStateOf<SayingsKind?>(null) }
    // 从口诀页返回时，回顾页还停在原来的位置
    val keep = rememberSaveableStateHolder()
    val kind = sayings
    if (kind != null) SayingsPage(kind, state, repository, onBack = { sayings = null }, modifier)
    else keep.SaveableStateProvider("home") {
        HomePages(state, repository, onOpenSettings, onOpenSayings = { sayings = it }, modifier)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomePages(
    state: AppState,
    repository: Repository,
    onOpenSettings: () -> Unit,
    onOpenSayings: (SayingsKind) -> Unit,
    modifier: Modifier
) {
    // 左右滑动或点上面的标签都能切换
    val pager = rememberPagerState(pageCount = { 2 })
    val pagerScope = rememberCoroutineScope()
    val review = pager.currentPage == 1
    val goTo: (Int) -> Unit = { page ->
        // 「放下手机」倒计时中先问一句
        if (page != pager.currentPage) LockGuard.leaveThen { pagerScope.launch { pager.animateScrollToPage(page) } }
    }
    BackHandler(enabled = review) { goTo(0) }
    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp)
                    .selectableGroup()
            ) {
                PageTab("断念", !review, Modifier.weight(1f)) { goTo(0) }
                PageTab("回顾", review, Modifier.weight(1f)) { goTo(1) }
            }
            IconButton(onClick = { LockGuard.leaveThen(onOpenSettings) }) {
                // 有新版本时只在这里点一个小点，不弹窗打断断念
                BadgedBox(badge = {
                    // 往里移一点，免得被圆形按钮的边切掉
                    if (state.update != null) Badge(Modifier.offset((-5).dp, 5.dp), containerColor = MaterialTheme.colorScheme.primary)
                }) {
                    Icon(
                        Icons.Outlined.Settings,
                        if (state.update != null) "设置，有新版本" else "设置",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        HorizontalPager(
            state = pager,
            // 滑一点就切换；默认要滑过半个屏幕
            flingBehavior = PagerDefaults.flingBehavior(pager, snapPositionalThreshold = 0.08f),
            // 和上面的标签留一点空，滑上来的内容不会贴住它
            modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp),
            // 守念和「放下手机」时不能左右滑走，免得误碰
            userScrollEnabled = !LockGuard.active && GuardTimer.left <= 0,
            verticalAlignment = Alignment.Top
        ) { page ->
            if (page == 1) ReviewPage(state, repository, onOpenSayings, Modifier.fillMaxSize())
            else MomentPage(state, repository, Modifier.fillMaxSize())
        }
    }
}

@Composable
internal fun PageTab(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .heightIn(min = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ==================== 断念页：冲动来的那一刻 ====================

@Composable
private fun MomentPage(state: AppState, repository: Repository, modifier: Modifier) {
    val scope = SaveScope
    val haptic = LocalHapticFeedback.current
    // 设置里的「点击振动」开关
    fun buzz() {
        if (state.vibrate) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    val config = DuanNianConfigStore.current
    val todayIdx = rememberToday()
    val todayCount = state.records.times.count { Days.index(it) == todayIdx }
    var lineIndex by rememberSaveable { mutableIntStateOf((todayIdx % config.lines.size).toInt()) }

    // 刚记下的几次，可连点，也可逐次撤销；停手一会儿后清空
    var recent by remember { mutableStateOf(emptyList<Long>()) }
    val last = recent.lastOrNull()
    var guardWon by remember { mutableStateOf(false) }
    var strong by remember { mutableStateOf(false) }

    var breathing by remember { mutableStateOf(false) }
    var showScenes by remember { mutableStateOf(false) }
    // 打开「换个环境」时刚点过的那次；窗口里看做法可能超过停留时间，所以打开时就记住
    var scenesTarget by remember { mutableStateOf<Long?>(null) }
    // 给哪一次断念补场景；null = 没在选
    var sceneFor by remember { mutableStateOf<Long?>(null) }
    var writing by remember { mutableStateOf(false) }
    var pickLock by remember { mutableStateOf(false) }
    var lockMinutes by rememberSaveable { mutableIntStateOf(0) }
    val guarding = GuardTimer.left > 0

    // 点一次记一次，留在原页面
    fun record(scene: String? = null) {
        val ts = TapClock.next()
        buzz()
        scope.launch { repository.add(ts, scene) }
        recent = recent + ts
        guardWon = false
    }

    val finished = GuardTimer.finished
    LaunchedEffect(finished) {
        if (finished > 0L) {
            buzz()
            recent = (recent - finished) + finished
            guardWon = true
            strong = false
            GuardTimer.consumeFinished()
        }
    }
    LaunchedEffect(recent, strong, sceneFor, showScenes) {
        if (recent.isNotEmpty() && !strong && sceneFor == null && !showScenes) {
            delay(config.actionSeconds * 1000L)
            recent = emptyList()
            guardWon = false
        }
    }
    BackHandler(enabled = strong && !guarding) { strong = false }
    // 守念时返回等于「提前结束」，回到断念页，不会退出软件
    BackHandler(enabled = guarding) { GuardTimer.stop() }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (lockMinutes > 0) {
            LockScreen(minutes = lockMinutes, onExit = { lockMinutes = 0 })
            return@BoxWithConstraints
        }
        // 正常一屏放下；小屏或大字体时整页可滚动，不会裁掉按钮
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            when {
                guarding -> {
                    Spacer(Modifier.height(1.dp))
                    GuardingContent(GuardTimer.left, config)
                    OutlinedButton(
                        onClick = { GuardTimer.stop() },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("提前结束") }
                }
                last != null && strong -> {
                    Spacer(Modifier.height(1.dp))
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(config.strongTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { GuardTimer.start(repository, last) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        ) { Text("守 60 秒") }
                        OutlinedButton(
                            onClick = { breathing = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        ) { Text("跟着呼吸") }
                        OutlinedButton(
                            onClick = { writing = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        ) { Text("把念头写下来") }
                        OutlinedButton(
                            onClick = { pickLock = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        ) { Text("放下手机") }
                    }
                    TextButton(onClick = { strong = false }) { Text("好多了") }
                }
                else -> {
                    val (line, desc) = config.lines[lineIndex % config.lines.size]
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClickLabel = "换一句") {
                                lineIndex = (lineIndex + 1) % config.lines.size
                            }
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(line, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            desc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BigButton(config, todayCount, onClick = { record() }, onLongClick = {
                            buzz()
                            GuardTimer.start(repository, last)
                        })
                        Spacer(Modifier.height(12.dp))
                        Text(
                            when {
                                guardWon -> config.guardDone
                                todayCount > 0 -> ""
                                else -> config.idleHint
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                        // 高度固定，出现和收起时大按钮不会移位，连点不会点偏
                        Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (last != null) {
                                val slim = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                TextButton(
                                    onClick = {
                                        scope.launch { repository.remove(last) }
                                        recent = recent.dropLast(1)
                                        guardWon = false
                                    },
                                    contentPadding = slim
                                ) { Text("撤销", maxLines = 1) }
                                TextButton(onClick = { sceneFor = last }, contentPadding = slim) {
                                    Text("补记场景", maxLines = 1)
                                }
                                TextButton(onClick = { strong = true }, contentPadding = slim) {
                                    Text("还是很强烈", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // 刚点过断念（那行小操作还在）就算同一个念头：守念完成、换场景都不再多记一次
                        HelperButton("守 60 秒", Icons.Filled.Timer, Modifier.weight(1f)) {
                            GuardTimer.start(repository, last)
                        }
                        HelperButton("跟着呼吸", Icons.Filled.Air, Modifier.weight(1f)) { breathing = true }
                        HelperButton("换个环境", Icons.AutoMirrored.Filled.DirectionsWalk, Modifier.weight(1f)) {
                            scenesTarget = last
                            showScenes = true
                        }
                    }
                }
            }
        }
    }

    if (breathing) Breath478Dialog(onClose = { breathing = false })
    if (pickLock) {
        LockDurationDialog(onPick = { m ->
            pickLock = false
            lockMinutes = m
        }, onDismiss = { pickLock = false })
    }
    if (showScenes) {
        ScenesDialog(
            onDone = { name ->
                showScenes = false
                val ts = scenesTarget
                if (ts == null) record(name) else scope.launch { repository.setScene(ts, name) }
            },
            onDismiss = { showScenes = false }
        )
    }
    sceneFor?.let { ts ->
        ScenesDialog(
            confirmText = "记下场景",
            onDone = { name ->
                scope.launch { repository.setScene(ts, name) }
                sceneFor = null
            },
            onDismiss = { sceneFor = null }
        )
    }
    if (writing) {
        ThoughtDialog(
            onSave = { text ->
                scope.launch { repository.addThought(text) }
                writing = false
            },
            onDismiss = { writing = false }
        )
    }
}

/** 渐变实心大按钮，圆里写今天的次数 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BigButton(config: DuanNianConfig, todayCount: Int, onClick: () -> Unit, onLongClick: () -> Unit) {
    // 按下缩小一点，松手弹回，看得出点到了
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, label = "press")
    // 字体调得特别大时按钮才跟着变大，免得把下面的按钮挤出去
    val grow = (LocalDensity.current.fontScale / 1.5f).coerceIn(1f, 1.3f)
    Column(
        Modifier
            .size(config.buttonSize.dp * grow)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(Brush.verticalGradient(LocalButtonColors.current))
            .combinedClickable(
                interactionSource = press,
                indication = LocalIndication.current,
                role = Role.Button,
                onClickLabel = "记一次断念",
                onLongClickLabel = "守念 60 秒",
                onLongClick = onLongClick,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            config.buttonText,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            color = Color.White
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "今天 $todayCount 次",
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            color = Color.White,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
}
/** 次要按钮的底色：主色的浅色版，整页只用一个色系 */
@Composable
private fun softPrimary(): Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)

@Composable
private fun HelperButton(text: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(softPrimary())
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 68.dp)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
    }
}

/** 在界面上时保持屏幕常亮，离开即恢复系统设置 */
@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
private fun GuardingContent(left: Int, config: DuanNianConfig) {
    KeepScreenOn()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(config.guardTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(212.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { left / GuardTimer.SECONDS.toFloat() },
                modifier = Modifier.fillMaxSize(),
                strokeWidth = 10.dp,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "$left",
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("秒", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            config.guardHint,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SceneGrid(picked: String?, onPick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DuanNianConfigStore.current.scenes.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (name, _) ->
                    val on = name == picked
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (on) MaterialTheme.colorScheme.primary
                                else softPrimary()
                            )
                            .selectable(selected = on, role = Role.Button) { onPick(name) }
                            .heightIn(min = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            name,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (on) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

/** 换个环境：先选自己在哪，再照着做；做到了记一次断念并带上场景 */
@Composable
private fun ScenesDialog(confirmText: String = "做到了", onDone: (String) -> Unit, onDismiss: () -> Unit) {
    var picked by remember { mutableStateOf<String?>(null) }
    val tips = DuanNianConfigStore.current.scenes.firstOrNull { it.first == picked }?.second
    AlertDialog(
        modifier = Modifier.noDialogDim(),
        onDismissRequest = onDismiss,
        title = { Text(if (picked == null) "你现在在哪种场景？" else "先做一件") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SceneGrid(picked) { picked = it }
                tips?.forEachIndexed { i, tip ->
                    Text("${i + 1}. $tip", style = MaterialTheme.typography.bodyLarge)
                }
            }
        },
        confirmButton = {
            picked?.let { name -> TextButton(onClick = { onDone(name) }) { Text(confirmText) } }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("关闭") } }
    )
}

@Composable
private fun ThoughtDialog(onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        modifier = Modifier.noDialogDim(),
        onDismissRequest = onDismiss,
        title = { Text("把念头写下来") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("此刻脑子里冒出了什么？") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text.trim()) }, enabled = text.isNotBlank()) { Text("记下并放下") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

/** 4-7-8 呼吸：吸气 4 秒圆环放大、屏息 7 秒保持、呼气 8 秒缩回，共 3 轮，随时可结束 */
@Composable
private fun Breath478Dialog(onClose: () -> Unit) {
    var phase by remember { mutableIntStateOf(0) }
    var left by remember { mutableIntStateOf(4) }
    var round by remember { mutableIntStateOf(1) }
    // 做完 3 轮停在完成页；「再来 3 轮」让 run 加一重新开始
    var done by remember { mutableStateOf(false) }
    var run by remember { mutableIntStateOf(0) }
    // 从缩小状态开始，第一轮吸气才看得到放大
    val scale = remember { Animatable(0.62f) }
    LaunchedEffect(run) {
        done = false
        scale.snapTo(0.62f)
        val seconds = listOf(4, 7, 8)
        for (r in 1..3) {
            round = r
            for (p in 0..2) {
                phase = p
                if (p != 1) launch { scale.animateTo(if (p == 0) 1f else 0.62f, tween(seconds[p] * 1000)) }
                for (s in seconds[p] downTo 1) {
                    left = s
                    delay(1000)
                }
            }
        }
        done = true
    }
    AlertDialog(
        modifier = Modifier.noDialogDim(),
        // 点外面不关，免得呼吸到一半误触中断
        properties = DialogProperties(dismissOnClickOutside = false),
        onDismissRequest = onClose,
        title = { Text(if (done) "做完 3 轮了" else "跟着圆环呼吸") },
        text = {
            KeepScreenOn()
            if (done) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "感觉一下，身体比刚才松了一点吗",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }
                return@AlertDialog
            }
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.size(208.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale.value
                                scaleY = scale.value
                            }
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            listOf("吸气", "屏息", "呼气")[phase],
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("$left 秒", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("第 $round / 3 轮", style = MaterialTheme.typography.bodyMedium)
            }
        },
        dismissButton = if (done) {
            { TextButton(onClick = { run++ }) { Text("再来 3 轮") } }
        } else null,
        confirmButton = {
            if (done) Button(onClick = onClose) { Text("好了") }
            else TextButton(onClick = onClose) { Text("结束") }
        }
    )
}

@Composable
private fun LockDurationDialog(onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        modifier = Modifier.noDialogDim(),
        onDismissRequest = onDismiss,
        title = { Text("放下手机多久？") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(10, 15, 30, 60).forEach { m ->
                    Button(
                        onClick = { onPick(m) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("$m 分钟") }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
