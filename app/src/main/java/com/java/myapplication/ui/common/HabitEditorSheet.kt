package com.java.myapplication.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.java.myapplication.data.model.HabitItem
import com.java.myapplication.data.model.HabitType

val HabitIcons = listOf(
    "📌", "💪", "📚", "💧", "🏃", "🧘", "🍎", "💤", "📝", "🎯",
    "❤️", "🔥", "💊", "🧠", "🚶", "🏋️", "🧹", "💻", "☀️", "🌙",
    "☕", "🚭", "🍺", "🎮", "🎵", "✍️", "🌱", "🐱", "💰", "🧴"
)

val HabitColors = listOf(
    0xFF2F9E93L, 0xFFFF8A65L, 0xFFF48FB1L, 0xFF7C6BD9L,
    0xFFE8B93EL, 0xFF66BB6AL, 0xFF42A5F5L, 0xFFEF5350L
)

/** 新建/编辑习惯的底部抽屉（Material 3 ModalBottomSheet，替代旧版 AlertDialog）。 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HabitEditorSheet(
    initial: HabitItem?,
    existingNames: Set<String>,
    onDismiss: () -> Unit,
    onSave: (name: String, type: String, icon: String, color: Long) -> Unit
) {
    var name by remember(initial?.id) { mutableStateOf(initial?.name ?: "") }
    var type by remember(initial?.id) { mutableStateOf(initial?.type ?: HabitType.COUNT) }
    var icon by remember(initial?.id) { mutableStateOf(initial?.icon ?: "📌") }
    var customIcon by remember(initial?.id) { mutableStateOf("") }
    var color by remember(initial?.id) { mutableStateOf(initial?.color ?: HabitColors.first()) }

    val trimmed = name.trim()
    val duplicate = trimmed.isNotEmpty() &&
        trimmed in existingNames && trimmed != initial?.name
    val canSave = trimmed.isNotEmpty() && !duplicate

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HabitIcon(icon, color, size = 52)
                Spacer(Modifier.size(12.dp))
                Column {
                    Text(
                        if (initial == null) "新建记录项目" else "编辑记录项目",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        if (trimmed.isEmpty()) "给它起个名字" else trimmed,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 24) name = it },
                label = { Text("名称") },
                placeholder = { Text("如：喝水、运动、阅读") },
                singleLine = true,
                isError = duplicate,
                supportingText = {
                    if (duplicate) Text("已经有同名项目了")
                },
                modifier = Modifier.fillMaxWidth()
            )

            Text("记录方式", style = MaterialTheme.typography.labelLarge)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                HabitType.all.forEachIndexed { index, t ->
                    SegmentedButton(
                        selected = type == t,
                        onClick = { type = t },
                        shape = SegmentedButtonDefaults.itemShape(index, HabitType.all.size)
                    ) { Text(HabitType.label(t)) }
                }
            }
            Text(
                when (type) {
                    HabitType.COUNT -> "每天点 + 累计次数，如喝水杯数"
                    HabitType.SWITCH -> "每天完成/未完成，如是否运动"
                    else -> "每天写一句备注，如心情、日记"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text("图标", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HabitIcons.forEach { candidate ->
                    val selected = icon == candidate
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow
                            )
                            .clickable(role = Role.RadioButton) {
                                icon = candidate
                                customIcon = ""
                            }
                            .semantics { contentDescription = "图标 $candidate" },
                        contentAlignment = Alignment.Center
                    ) { Text(candidate, style = MaterialTheme.typography.titleMedium) }
                }
            }
            OutlinedTextField(
                value = customIcon,
                onValueChange = {
                    if (it.length <= 4) {
                        customIcon = it
                        if (it.isNotBlank()) icon = it.trim()
                    }
                },
                label = { Text("自定义图标（输入一个 emoji）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("颜色", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                HabitColors.forEach { candidate ->
                    ColorDot(candidate, selected = color == candidate) { color = candidate }
                }
            }

            Button(
                onClick = { if (canSave) onSave(trimmed, type, icon, color) },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(if (initial == null) "添加" else "保存修改")
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
