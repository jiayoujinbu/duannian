package com.duannian.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duannian.app.data.AppState
import com.duannian.app.data.Days
import com.duannian.app.data.Repository
import com.duannian.app.data.SaveScope
import com.duannian.app.data.Thought
import kotlinx.coroutines.launch

/** 写下的念头：列表里点一条看全文，修改和删除在全文页 */
@Composable
internal fun ThoughtsPage(state: AppState, repository: Repository, onBack: () -> Unit, modifier: Modifier) {
    var openId by rememberSaveable { mutableLongStateOf(-1L) }
    val list = rememberLazyListState()
    val open = state.records.thoughts.firstOrNull { it.id == openId }
    if (open != null) {
        ThoughtDetail(open, repository, onBack = { openId = -1L }, modifier)
        return
    }
    BackHandler(onBack = onBack)
    val months = remember(state.records.thoughts) {
        state.records.thoughts.sortedByDescending { it.time }
            .groupBy { Days.date(it.time).withDayOfMonth(1) }
            .toList()
    }
    val thisYear = Days.date(System.currentTimeMillis()).year
    Column(modifier.fillMaxSize()) {
        PageHeader("写下的念头", onBack)
        if (months.isEmpty()) Note("还没有写下的念头。", Modifier.padding(20.dp))
        LazyColumn(
            Modifier.weight(1f),
            state = list,
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)
        ) {
            months.forEach { (month, thoughts) ->
                item(key = month.toString()) {
                    Note(
                        (if (month.year == thisYear) "" else "${month.year} 年 ") + "${month.monthValue} 月",
                        Modifier.padding(top = 18.dp, bottom = 6.dp)
                    )
                }
                items(thoughts, key = { it.id }) { thought ->
                    HorizontalDivider()
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { openId = thought.id }
                            .padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Note(thoughtTime(thought))
                        Text(
                            thought.text,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun thoughtTime(t: Thought) = dayTitle(Days.index(t.time)) + "  " + formatTimeHM(t.time)

@Composable
private fun ThoughtDetail(thought: Thought, repository: Repository, onBack: () -> Unit, modifier: Modifier) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var text by rememberSaveable { mutableStateOf(thought.text) }
    var deleting by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf(false) }
    fun save() {
        val new = text.trim()
        if (new.isNotEmpty() && new != thought.text) SaveScope.launch { repository.editThought(thought.id, new) }
        editing = false
    }
    // 改到一半返回时先问一句，不会直接丢掉
    val back = {
        when {
            !editing -> onBack()
            text.isNotBlank() && text.trim() != thought.text -> asking = true
            else -> editing = false
        }
    }
    BackHandler(onBack = back)
    Column(modifier.fillMaxSize().imePadding()) {
        PageHeader(thoughtTime(thought), back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            if (editing) {
                OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), minLines = 5)
            } else {
                Card(Modifier.fillMaxWidth()) {
                    Text(
                        thought.text,
                        Modifier.padding(18.dp),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 29.sp)
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val size = Modifier.weight(1f).heightIn(min = 48.dp)
            if (editing) {
                TextButton(onClick = { editing = false }, size) { Text("取消") }
                Button(onClick = ::save, size, enabled = text.isNotBlank()) { Text("保存") }
            } else {
                TextButton(onClick = { deleting = true }, size) { Text("删除", color = MaterialTheme.colorScheme.error) }
                FilledTonalButton(onClick = {
                    text = thought.text
                    editing = true
                }, size) { Text("修改") }
            }
        }
    }
    if (asking) AlertDialog(
        modifier = Modifier.noDialogDim(),
        onDismissRequest = { asking = false },
        title = { Text("保存修改吗？") },
        confirmButton = {
            Button(onClick = {
                asking = false
                save()
            }) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = {
                asking = false
                editing = false
            }) { Text("不保存") }
        }
    )
    if (deleting) AlertDialog(
        modifier = Modifier.noDialogDim(),
        onDismissRequest = { deleting = false },
        title = { Text("删除这条念头？") },
        text = { Text("删除后不能恢复。") },
        confirmButton = {
            TextButton(onClick = {
                deleting = false
                SaveScope.launch { repository.removeThought(thought.id) }
                onBack()
            }) { Text("删除", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = { deleting = false }) { Text("取消") } }
    )
}
