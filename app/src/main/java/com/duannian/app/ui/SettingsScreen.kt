package com.duannian.app.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(state: AppState, repository: Repository, onBack: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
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
                ImportStep.Done("备份保存好了", "一共 ${describe(records)}。文件没有加密，请放在安全的地方。")
            } catch (_: Exception) {
                ImportStep.Done("没有保存成功", "请换一个位置再试一次。软件里的记录没有改变。")
            }
        }
    }

    val scroll = rememberScrollState()
    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回") }
            Text("设置", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Column(
            Modifier.weight(1f).fadeTop(scroll).verticalScroll(scroll).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(Modifier.fillMaxWidth()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .toggleable(state.vibrate, role = Role.Switch) { SaveScope.launch { repository.setVibrate(it) } }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("点击振动", style = MaterialTheme.typography.titleSmall)
                        Note("点断念、守念完成时轻轻振动")
                    }
                    Switch(checked = state.vibrate, onCheckedChange = null)
                }
                HorizontalDivider()
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("颜色", style = MaterialTheme.typography.titleSmall)
                    FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Palettes.forEach { (name, palette) ->
                            val on = name == state.theme
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .selectable(on, role = Role.RadioButton) { SaveScope.launch { repository.setTheme(name) } }
                                    .semantics { contentDescription = palette.label },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    Modifier
                                        .size(36.dp)
                                        .then(if (on) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                                        .padding(4.dp)
                                        .clip(CircleShape)
                                        .background(palette.light),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (on) Icon(Icons.Filled.Check, null, Modifier.size(18.dp), tint = androidx.compose.ui.graphics.Color.White)
                                }
                            }
                        }
                    }
                }
                HorizontalDivider()
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("深色", style = MaterialTheme.typography.titleSmall)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(4.dp)
                            .selectableGroup()
                    ) {
                        DarkMode.entries.forEach { mode ->
                            PageTab(mode.label, mode == state.darkMode, Modifier.weight(1f)) {
                                SaveScope.launch { repository.setDarkMode(mode) }
                            }
                        }
                    }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("带入旧记录", style = MaterialTheme.typography.titleSmall)
                    Note("先在「觉察断念」的设置里导出数据，再到这里选那个文件。只读取断念的内容，现有的记录不会少。")
                    Button(onClick = { open.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("选择文件")
                    }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                ActionRow("保存一份备份", "现在有 ${describe(state.records)}") {
                    save.launch("断念备份_" + SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date()) + ".json")
                }
                HorizontalDivider()
                ActionRow("从备份恢复", "把备份里的记录加进来，不会重复") { open.launch(arrayOf("*/*")) }
            }
            UpdateCard(state, repository)
            Note("记录只保存在这台手机里。卸载软件会一起删除，请先保存备份。")
            Note("断念 ${BuildConfig.VERSION_NAME}")
        }
    }

    step?.let { now ->
        ImportDialog(
            step = now,
            onClose = { step = null },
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

private sealed interface ImportStep {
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
    onPassword: (ByteArray, String) -> Unit,
    onConfirm: (Records) -> Unit
) {
    when (step) {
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
                        label = { Text("在「觉察断念」里设置的密码") },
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

@Composable
internal fun ActionRow(title: String, note: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Note(note)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
