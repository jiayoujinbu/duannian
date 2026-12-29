package com.duannian.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.duannian.app.BuildConfig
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
 * 「断念」给冲动来的那一刻用，只有一个大按钮和三个帮手；「回顾」平静时看数据，设置也从那里进。
 */
@Composable
fun DuanNianScreen(
    state: AppState,
    repository: Repository,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var page by rememberSaveable { mutableStateOf<SubPage?>(null) }
    // 打开「换个环境」时刚点过的那次，0 = 没有；选好的场景记到这一次
    var sceneFor by rememberSaveable { mutableLongStateOf(0L) }
    val moment = remember { MomentState() }
    // 从别的页面返回时，回顾页还停在原来的位置
    val keep = rememberSaveableStateHolder()
    val back = { page = null }
    when (page) {
        null -> keep.SaveableStateProvider("home") {
            HomePages(
                state, repository, moment, onOpenSettings,
                onOpen = { page = it },
                onOpenScenes = {
                    sceneFor = it ?: 0L
                    page = SubPage.SCENES
                },
                modifier
            )
        }
        SubPage.FAVORITES -> SayingsPage(SayingsKind.FAVORITES, state, repository, back, modifier)
        SubPage.LINES -> SayingsPage(SayingsKind.LINES, state, repository, back, modifier)
        SubPage.RECORDS -> RecordsPage(state, repository, back, modifier)
        SubPage.THOUGHTS -> ThoughtsPage(state, repository, back, modifier)
        SubPage.SCENES -> ScenePage(
            onDone = { name ->
                val target = sceneFor
                if (target != 0L) SaveScope.launch { repository.setScene(target, name) }
                else {
                    val ts = TapClock.next()
                    SaveScope.launch { repository.add(ts, name) }
                    moment.recent = moment.recent + ts
                    moment.guardWon = false
                }
                page = null
            },
            onBack = back,
            modifier
        )
    }
}

/** 从主页打开的整页 */
internal enum class SubPage { FAVORITES, LINES, RECORDS, THOUGHTS, SCENES }

/** 断念页刚才的操作；打开「换个环境」再回来时还在 */
@Stable
internal class MomentState {
    /** 刚记下的几次，可连点，也可逐次撤销；停手一会儿后清空 */
    var recent by mutableStateOf(emptyList<Long>())
    var guardWon by mutableStateOf(false)

    /** 正在看四个办法 */
    var strong by mutableStateOf(false)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomePages(
    state: AppState,
    repository: Repository,
    moment: MomentState,
    onOpenSettings: () -> Unit,
    onOpen: (SubPage) -> Unit,
    onOpenScenes: (Long?) -> Unit,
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
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(4.dp)
                .selectableGroup()
        ) {
            PageTab("断念", !review, Modifier.weight(1f)) { goTo(0) }
            // 有新版本时只在这里点一个小点，不弹窗打断断念
            PageTab("回顾", review, Modifier.weight(1f), dot = state.update != null && !review) { goTo(1) }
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
            if (page == 1) ReviewPage(state, repository, onOpen, onOpenSettings, Modifier.fillMaxSize())
            else MomentPage(state, repository, moment, onOpenScenes, Modifier.fillMaxSize())
        }
    }
}

@Composable
internal fun PageTab(text: String, selected: Boolean, modifier: Modifier, dot: Boolean = false, onClick: () -> Unit) {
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
        if (dot) NewDot(Modifier.offset(x = 24.dp, y = (-8).dp))
    }
}

// ==================== 断念页：冲动来的那一刻 ====================

@Composable
private fun MomentPage(
    state: AppState,
    repository: Repository,
    moment: MomentState,
    onOpenScenes: (Long?) -> Unit,
    modifier: Modifier
) {
    val scope = SaveScope
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    // 设置里的「点击振动」开关
    fun buzz() {
        if (state.vibrate) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    val config = DuanNianConfigStore.current
    val todayIdx = rememberToday()
    val todayCount = state.records.times.count { Days.index(it) == todayIdx }
    var lineIndex by rememberSaveable { mutableIntStateOf((todayIdx % config.lines.size).toInt()) }

    val last = moment.recent.lastOrNull()

    var breathing by remember { mutableStateOf(false) }
    var writing by remember { mutableStateOf(false) }
    var pickLock by remember { mutableStateOf(false) }
    var lockMinutes by rememberSaveable { mutableIntStateOf(0) }
    val guarding = GuardTimer.left > 0

    // 点一次记一次，留在原页面
    fun record() {
        val ts = TapClock.next()
        buzz()
        scope.launch { repository.add(ts) }
        moment.recent = moment.recent + ts
        moment.guardWon = false
    }

    val finished = GuardTimer.finished
    LaunchedEffect(finished) {
        if (finished > 0L) {
            moment.recent = (moment.recent - finished) + finished
            moment.guardWon = true
            moment.strong = false
            GuardTimer.consumeFinished()
        }
    }
    LaunchedEffect(moment.recent, moment.strong) {
        if (moment.recent.isNotEmpty() && !moment.strong) {
            delay(config.actionSeconds * 1000L)
            moment.recent = emptyList()
            moment.guardWon = false
        }
    }
    BackHandler(enabled = moment.strong && !guarding) { moment.strong = false }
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
                    FilledTonalButton(onClick = { GuardTimer.stop() }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("提前结束", style = MaterialTheme.typography.bodyLarge)
                    }
                }
                last != null && moment.strong -> {
                    Spacer(Modifier.height(1.dp))
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            quoteLines(config.strongTitle),
                            style = MaterialTheme.typography.titleLarge.copy(lineHeight = 34.sp),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { GuardTimer.start(context, repository, last) },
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
                    FilledTonalButton(onClick = { moment.strong = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("好多了", style = MaterialTheme.typography.bodyLarge)
                    }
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
                            GuardTimer.start(context, repository, last)
                        })
                        Spacer(Modifier.height(12.dp))
                        Text(
                            when {
                                moment.guardWon -> config.guardDone
                                todayCount > 0 -> ""
                                else -> config.idleHint
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                        AfterTap(
                            shown = last != null,
                            onMore = { moment.strong = true },
                            onUndo = {
                                if (last != null) scope.launch { repository.remove(last) }
                                moment.recent = moment.recent.dropLast(1)
                                moment.guardWon = false
                            }
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // 刚点过断念（那行小操作还在）就算同一个念头：守念完成、换场景都不再多记一次
                        HelperButton("守 60 秒", Icons.Filled.Timer, Modifier.weight(1f)) {
                            GuardTimer.start(context, repository, last)
                        }
                        HelperButton("跟着呼吸", Icons.Filled.Air, Modifier.weight(1f)) { breathing = true }
                        HelperButton("换个环境", Icons.AutoMirrored.Filled.DirectionsWalk, Modifier.weight(1f)) {
                            onOpenScenes(last)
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
    if (writing) {
        ThoughtDialog(
            draft = state.draft,
            onDraft = { text -> scope.launch { repository.setDraft(text) } },
            onSave = { text ->
                scope.launch {
                    repository.addThought(text)
                    repository.setDraft("")
                }
                writing = false
            },
            onDismiss = { writing = false }
        )
    }
}

/** 点过断念才出现的两行。没点时也占着位置，大按钮不会移动，连点不会点偏 */
@Composable
private fun AfterTap(shown: Boolean, onMore: () -> Unit, onUndo: () -> Unit) {
    Column(
        if (shown) Modifier else Modifier.alpha(0f).clearAndSetSemantics {},
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FilledTonalButton(onClick = onMore, enabled = shown, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("念从空来，还归于空", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        }
        TextButton(onClick = onUndo, enabled = shown, modifier = Modifier.heightIn(min = 48.dp)) { Text("撤销") }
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

/** 和断念按钮一样的橙色圆，60 秒里慢慢变小，像念头慢慢过去 */
@Composable
private fun GuardingContent(left: Int, config: DuanNianConfig) {
    KeepScreenOn()
    val size by animateFloatAsState(
        0.5f + 0.5f * left / GuardTimer.SECONDS,
        tween(1000, easing = LinearEasing),
        label = "guard"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(config.guardTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        Box(Modifier.size(232.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = size
                        scaleY = size
                    }
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(LocalButtonColors.current))
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$left", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Medium, color = Color.White)
                Text("秒", style = MaterialTheme.typography.bodyMedium, color = Color.White)
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            config.guardHint,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/** 写到一半的字会一直留着：点外面不关，返回或关掉后下次接着写 */
@Composable
private fun ThoughtDialog(draft: String, onDraft: (String) -> Unit, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(draft) }
    LaunchedEffect(text) {
        delay(400)
        onDraft(text)
    }
    val close = {
        onDraft(text)
        onDismiss()
    }
    AlertDialog(
        modifier = Modifier.noDialogDim(),
        properties = DialogProperties(dismissOnClickOutside = false),
        onDismissRequest = close,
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
        dismissButton = { TextButton(onClick = close) { Text("先关掉") } }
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
                // 1 分钟只在测试版里有，方便试完整的倒计时
                (if (BuildConfig.DEBUG) listOf(1, 10, 15, 30, 60) else listOf(10, 15, 30, 60)).forEach { m ->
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
