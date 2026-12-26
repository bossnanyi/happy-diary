package com.java.myapplication.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.java.myapplication.data.model.HabitItem
import com.java.myapplication.data.model.HabitType

/**
 * 习惯卡片：所有操作即时保存（旧版需再点 ✓ 保存，极易漏存）。
 * 计数 +/-、开关、备注编辑均直接落盘；触控目标 ≥48dp。
 */
@Composable
fun HabitCard(
    habit: HabitItem,
    value: String?,
    daysSinceLast: Int?,
    onValueChange: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMove: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var noteEditing by remember { mutableStateOf(false) }

    val done = when (habit.type) {
        HabitType.COUNT -> (value?.toIntOrNull() ?: 0) > 0
        HabitType.SWITCH -> value == "true"
        else -> !value.isNullOrBlank()
    }
    val container by animateColorAsState(
        targetValue = if (done) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        label = "habitCardColor"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = container)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HabitIcon(habit.icon, habit.color)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = when {
                    habit.type == HabitType.NOTE && !value.isNullOrBlank() -> value
                    done -> when (habit.type) {
                        HabitType.COUNT -> "已记录 ${value} 次"
                        HabitType.SWITCH -> "已完成"
                        else -> "已记录"
                    }
                    daysSinceLast != null && daysSinceLast > 0 -> "距上次记录 $daysSinceLast 天"
                    daysSinceLast == null -> "还没有记录过"
                    else -> "未记录"
                }
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (done) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            when (habit.type) {
                HabitType.COUNT -> {
                    val count = value?.toIntOrNull() ?: 0
                    FilledTonalIconButton(
                        onClick = {
                            if (count > 0) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onValueChange((count - 1).toString())
                            }
                        },
                        enabled = count > 0,
                        modifier = Modifier.size(48.dp)
                    ) { Icon(Icons.Filled.Remove, contentDescription = "减少一次") }
                    Text(
                        count.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .width(36.dp)
                            .semantics { contentDescription = "当前 $count 次" },
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    FilledIconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onValueChange((count + 1).toString())
                        },
                        modifier = Modifier.size(48.dp)
                    ) { Icon(Icons.Filled.Add, contentDescription = "增加一次") }
                }
                HabitType.SWITCH -> {
                    Switch(
                        checked = value == "true",
                        onCheckedChange = { checked ->
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onValueChange(if (checked) "true" else "false")
                        },
                        thumbContent = if (value == "true") {
                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.semantics {
                            contentDescription = "${habit.name}，${if (value == "true") "已完成" else "未完成"}"
                        }
                    )
                }
                else -> {
                    TextButton(onClick = { noteEditing = true }) {
                        Text(if (value.isNullOrBlank()) "写备注" else "编辑")
                    }
                }
            }

            Column {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "${habit.name} 更多操作")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("编辑项目") },
                        leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                        onClick = { menuOpen = false; onEdit() }
                    )
                    DropdownMenuItem(
                        text = { Text("上移") },
                        leadingIcon = { Icon(Icons.Filled.ArrowUpward, contentDescription = null) },
                        onClick = { menuOpen = false; onMove(-1) }
                    )
                    DropdownMenuItem(
                        text = { Text("下移") },
                        leadingIcon = { Icon(Icons.Filled.ArrowDownward, contentDescription = null) },
                        onClick = { menuOpen = false; onMove(1) }
                    )
                    DropdownMenuItem(
                        text = { Text("删除项目", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        },
                        onClick = { menuOpen = false; confirmDelete = true }
                    )
                }
            }
        }
    }

    if (noteEditing) {
        var text by remember(habit.id, value) { mutableStateOf(value ?: "") }
        AlertDialog(
            onDismissRequest = { noteEditing = false },
            title = { Text(habit.name) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("备注") },
                    placeholder = { Text("写点什么…（清空保存即删除当天备注）") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            },
            confirmButton = {
                TextButton(onClick = { onValueChange(text); noteEditing = false }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { noteEditing = false }) { Text("取消") }
            }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("删除「${habit.name}」？") },
            text = { Text("该项目的全部历史记录会一并删除，无法撤销。建议先在设置里做一次本地备份。") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("取消") }
            }
        )
    }
}
