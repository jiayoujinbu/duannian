package com.duannian.app.ui

import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.duannian.app.BuildConfig
import com.duannian.app.data.AppState
import com.duannian.app.data.BackupCrypto
import com.duannian.app.data.BackupFile
import com.duannian.app.data.DarkMode
import com.duannian.app.data.Records
import com.duannian.app.data.Repository
import com.duannian.app.data.SaveScope
import com.duannian.app.ui.theme.Palettes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(state: AppState, repository: Repository, onBack: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf<ImportStep?>(null) }

    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            step = ImportStep.Busy("正在读取文件")
            step = try {
                val data = withContext(Dispatchers.IO) { BackupFile.read(context, uri) }
                if (BackupCrypto.isBackup(data)) ImportStep.Password(data, wrong = false)
                else preview(data.toString(Charsets.UTF_8), repository)
            } catch (_: Exception) {
                ImportStep.Done("没有读取成功", "打不开这个文件，请换一个试试。现有的记录没有改变。")
            }
        }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) SaveScope.launch {
            step = ImportStep.Busy("正在保存")
            step = try {
                val records = repository.snapshot().records
                withContext(Dispatchers.IO) { BackupFile.write(context, uri, records) }
                repository.setBackedUp()
                ImportStep.Done("备份保存好了", "一共 ${describe(records)}。文件没有加密，请放在安全的地方。")
            } catch (_: Exception) {
                ImportStep.Done("没有保存成功", "请换一个位置再试一次。软件里的记录没有改变。")
            }
        }
    }
    fun send(password: String?) {
        scope.launch {
            step = ImportStep.Busy("正在准备备份")
            step = try {
                val records = repository.snapshot().records
                val file = withContext(Dispatchers.IO) { BackupFile.prepareShare(context, records, password) }
                context.startActivity(BackupFile.shareIntent(context, file))
                null
            } catch (_: Exception) {
                ImportStep.Done("没有准备好", "请再试一次，或者先存到手机。软件里的记录没有改变。")
            }
        }
    }

    val scroll = rememberScrollState()
    Column(modifier.fillMaxSize()) {
        PageHeader("设置", onBack)
        Column(
            Modifier.weight(1f).fadeTop(scroll).verticalScroll(scroll).padding(start = 16.dp, end = 16.dp, bottom = 20.dp)
        ) {
            Group("记录") {
                LinkRow(Icons.Outlined.Save, "保存备份", daysAgo(state.lastBackup)) {
                    step = if (state.records.isEmpty) ImportStep.Done("还没有记录", "有了记录以后再来保存。") else ImportStep.Save
                }
                Line()
                LinkRow(Icons.Outlined.FolderOpen, "恢复或带入记录") { open.launch(arrayOf("*/*")) }
            }
            Group("样子") {
                SettingRow(Icons.Outlined.Palette, "颜色", wideEnd = true) { ColorDots(state.theme) { SaveScope.launch { repository.setTheme(it) } } }
                Line()
                SettingRow(Icons.Outlined.DarkMode, "深色", wideEnd = true) { DarkChoice(state.darkMode) { SaveScope.launch { repository.setDarkMode(it) } } }
            }
            Group("其他") {
                SwitchRow(Icons.Outlined.Vibration, "点击振动", state.vibrate) { on ->
                    if (on) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    SaveScope.launch { repository.setVibrate(on) }
                }
                Line()
                SwitchRow(Icons.Outlined.Timer, "守完 60 秒振动", state.guardVibrate) { on ->
                    if (on) Buzz.light(context)
                    SaveScope.launch { repository.setGuardVibrate(on) }
                }
                Line()
                UpdateRows(state, repository)
            }
            Note(
                "断念 ${BuildConfig.VERSION_NAME}　记录只保存在这台手机里",
                Modifier.align(Alignment.CenterHorizontally).padding(top = 16.dp)
            )
        }
    }

    step?.let { now ->
        ImportDialog(
            step = now,
            onClose = { step = null },
            onSaveHere = {
                step = null
                save.launch(BackupFile.name())
            },
            onChooseSend = { step = ImportStep.Send },
            onSend = ::send,
            onPassword = { data, password ->
                scope.launch {
                    step = ImportStep.Busy("正在打开备份")
                    val text = withContext(Dispatchers.Default) { BackupCrypto.decrypt(data, password) }
                    step = if (text == null) ImportStep.Password(data, wrong = true) else preview(text, repository)
                }
            },
            onConfirm = { records ->
                SaveScope.launch {
                    repository.merge(records)
                    step = ImportStep.Done("带入好了", "现在一共 ${describe(repository.snapshot().records)}。")
                }
            }
        )
    }
}

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Note(title, Modifier.padding(start = 4.dp, top = 12.dp, bottom = 6.dp))
    Card(Modifier.fillMaxWidth(), content = content)
}

@Composable
internal fun Line() = HorizontalDivider(Modifier.padding(horizontal = 16.dp))

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorDots(theme: String, onPick: (String) -> Unit) {
    FlowRow(Modifier.selectableGroup()) {
        Palettes.forEach { (name, palette) ->
            val on = name == theme
            Box(
                Modifier
                    .size(width = 34.dp, height = 44.dp)
                    .clip(CircleShape)
                    .selectable(on, role = Role.RadioButton) { onPick(name) }
                    .semantics { contentDescription = palette.label },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(30.dp)
                        .then(if (on) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(palette.light)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DarkChoice(mode: DarkMode, onPick: (DarkMode) -> Unit) {
    val colors = MaterialTheme.colorScheme
    FlowRow(
        Modifier.clip(RoundedCornerShape(11.dp)).background(colors.background).padding(3.dp).selectableGroup()
    ) {
        DarkMode.entries.forEach { item ->
            val on = item == mode
            Box(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (on) colors.primary else colors.background)
                    .selectable(on, role = Role.RadioButton) { onPick(item) }
                    .heightIn(min = 38.dp)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    item.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (on) colors.onPrimary else colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SaveDialog(onSaveHere: () -> Unit, onSend: () -> Unit, onClose: () -> Unit) {
    AlertDialog(
        modifier = Modifier.noDialogDim(),
        onDismissRequest = onClose,
        title = { Text("保存备份") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("卸载软件会一起删除记录。换手机时，可以发给自己，再到新手机上恢复。")
                Button(onClick = onSend, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) { Text("发送") }
                OutlinedButton(onClick = onSaveHere, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) { Text("存到手机") }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("取消") } }
    )
}

/** 发送前可以加密码，也可以不加 */
@Composable
private fun SendDialog(onSend: (String?) -> Unit, onClose: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    val short = password.length < BackupCrypto.MIN_PASSWORD
    AlertDialog(
        modifier = Modifier.noDialogDim(),
        onDismissRequest = onClose,
        title = { Text("要加密码吗？") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("加了密码，别人拿到文件也看不懂。密码忘了就再也打不开，请记好。")
                PasswordField(password, "密码，至少 ${BackupCrypto.MIN_PASSWORD} 位", "") { password = it }
                PasswordField(again, "再输入一遍", if (again.isNotEmpty() && again != password) "两次不一样" else "") { again = it }
                Button(
                    onClick = { onSend(password) },
                    enabled = !short && again == password,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                ) { Text("加密码发送") }
                TextButton(onClick = { onSend(null) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("不加，直接发送", textAlign = TextAlign.Center)
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun PasswordField(value: String, label: String, error: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        isError = error.isNotEmpty(),
        supportingText = if (error.isEmpty()) null else {
            { Text(error) }
        },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth()
    )
}
private sealed interface ImportStep {
    /** 选存到手机还是发送 */
    data object Save : ImportStep
    data object Send : ImportStep
    data class Busy(val text: String) : ImportStep
    class Password(val data: ByteArray, val wrong: Boolean) : ImportStep
    class Confirm(val records: Records, val text: String) : ImportStep
    data class Done(val title: String, val text: String) : ImportStep
}

/** 先算出会多出多少条，给用户看过再写入 */
private suspend fun preview(text: String, repository: Repository): ImportStep {
    val incoming = withContext(Dispatchers.Default) { runCatching { Records.parse(text) }.getOrNull() }
        ?: return ImportStep.Done("没有读取成功", "这不是备份文件，或者文件坏了。现有的记录没有改变。")
    if (incoming.isEmpty) return ImportStep.Done("没有断念记录", "这个文件里没有断念的内容，没有带入任何东西。")
    val now = repository.snapshot().records
    val merged = now.merge(incoming)
    val times = merged.times.size - now.times.size
    val thoughts = merged.thoughts.size - now.thoughts.size
    val favorites = merged.favorites.size - now.favorites.size
    if (merged.times.size == now.times.size && thoughts == 0 && favorites == 0 && merged.scenes == now.scenes) {
        return ImportStep.Done("不用再带入", "这个文件里的记录，这里都已经有了。")
    }
    return ImportStep.Confirm(
        incoming,
        "会多出：\n断念 $times 次\n写下的念头 $thoughts 条\n收藏的句子 $favorites 句\n\n已经有的记录不会重复，也不会减少。"
    )
}

private fun describe(r: Records) = "断念 ${r.times.size} 次、念头 ${r.thoughts.size} 条、收藏 ${r.favorites.size} 句"

@Composable
private fun ImportDialog(
    step: ImportStep,
    onClose: () -> Unit,
    onSaveHere: () -> Unit,
    onChooseSend: () -> Unit,
    onSend: (String?) -> Unit,
    onPassword: (ByteArray, String) -> Unit,
    onConfirm: (Records) -> Unit
) {
    when (step) {
        ImportStep.Save -> SaveDialog(onSaveHere, onChooseSend, onClose)
        ImportStep.Send -> SendDialog(onSend, onClose)
        is ImportStep.Busy -> AlertDialog(
            modifier = Modifier.noDialogDim(),
            onDismissRequest = {},
            title = { Text(step.text) },
            text = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() } },
            confirmButton = {}
        )
        is ImportStep.Password -> {
            var password by remember(step) { mutableStateOf("") }
            AlertDialog(
                modifier = Modifier.noDialogDim(),
                onDismissRequest = onClose,
                title = { Text("输入备份密码") },
                text = {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("当时设置的密码") },
                        isError = step.wrong && password.isEmpty(),
                        supportingText = if (step.wrong) {
                            { Text("密码不对，或者文件坏了，请再试一次") }
                        } else null,
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    TextButton(onClick = { onPassword(step.data, password) }, enabled = password.isNotEmpty()) { Text("打开") }
                },
                dismissButton = { TextButton(onClick = onClose) { Text("取消") } }
            )
        }
        is ImportStep.Confirm -> AlertDialog(
            modifier = Modifier.noDialogDim(),
            onDismissRequest = onClose,
            title = { Text("带入这些记录？") },
            text = { Text(step.text) },
            confirmButton = { Button(onClick = { onConfirm(step.records) }) { Text("带入") } },
            dismissButton = { TextButton(onClick = onClose) { Text("取消") } }
        )
        is ImportStep.Done -> AlertDialog(
            modifier = Modifier.noDialogDim(),
            onDismissRequest = onClose,
            title = { Text(step.title) },
            text = { Text(step.text) },
            confirmButton = { TextButton(onClick = onClose) { Text("好了") } }
        )
    }
}
