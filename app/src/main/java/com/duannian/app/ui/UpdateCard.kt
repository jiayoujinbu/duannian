package com.duannian.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.duannian.app.BuildConfig
import com.duannian.app.data.AppState
import com.duannian.app.data.CheckResult
import com.duannian.app.data.Repository
import com.duannian.app.data.SaveScope
import com.duannian.app.data.Updates
import kotlinx.coroutines.launch

/** 设置里的「自动检查更新」开关和手动检查 */
@Composable
internal fun UpdateCard(state: AppState, repository: Repository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<CheckResult?>(null) }

    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(state.autoUpdate, role = Role.Switch) { SaveScope.launch { repository.setAutoUpdate(it) } }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text("自动检查更新", style = MaterialTheme.typography.titleSmall)
                Note("打开软件时检查，每天最多一次。会连接 GitHub，不会上传你的记录。口诀等文字会自动更新。")
            }
            Switch(checked = state.autoUpdate, onCheckedChange = null)
        }
        HorizontalDivider()
        ActionRow(
            "检查更新",
            when {
                checking -> "正在检查…"
                state.update != null -> "有新版本 ${state.update.version}"
                else -> "现在是 ${BuildConfig.VERSION_NAME}"
            }
        ) {
            if (!checking) scope.launch {
                checking = true
                try {
                    result = Updates.check(context.applicationContext, repository)
                } finally {
                    checking = false
                }
            }
        }
    }

    when (val now = result) {
        null -> Unit
        is CheckResult.New -> AlertDialog(
            modifier = Modifier.noDialogDim(),
            onDismissRequest = { result = null },
            title = { Text("有新版本 ${now.info.version}") },
            text = {
                Text(
                    listOf(now.info.notes, "点「去下载」会打开浏览器。下载后点安装包，直接盖过旧版，记录不会丢。")
                        .filter { it.isNotEmpty() }
                        .joinToString("\n\n")
                )
            },
            confirmButton = {
                Button(onClick = {
                    openLink(context, now.info.url)
                    result = null
                }) { Text("去下载") }
            },
            dismissButton = { TextButton(onClick = { result = null }) { Text("以后再说") } }
        )
        CheckResult.Latest -> Message("已经是最新版", "现在是 ${BuildConfig.VERSION_NAME}。") { result = null }
        CheckResult.Failed -> Message("没有连上 GitHub", "请检查网络，过一会儿再试。不影响使用。") { result = null }
    }
}

@Composable
private fun Message(title: String, text: String, onClose: () -> Unit) {
    AlertDialog(
        modifier = Modifier.noDialogDim(),
        onDismissRequest = onClose,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onClose) { Text("好了") } }
    )
}

private fun openLink(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        .onFailure { Toast.makeText(context, "没有找到浏览器", Toast.LENGTH_SHORT).show() }
}
