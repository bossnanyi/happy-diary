package com.java.myapplication.ui.today

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.java.myapplication.data.model.HabitItem
import com.java.myapplication.data.model.HabitType
import com.java.myapplication.domain.StatsCalculator
import com.java.myapplication.ui.MainViewModel
import com.java.myapplication.ui.common.EmptyState
import com.java.myapplication.ui.common.HabitCard
import com.java.myapplication.ui.common.HabitEditorSheet
import com.java.myapplication.ui.common.ShiftChip
import com.java.myapplication.util.DateUtils
import com.java.myapplication.util.DateUtils.key
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private val Templates = listOf(
    Triple("喝水", HabitType.COUNT, "💧"),
    Triple("运动", HabitType.SWITCH, "💪"),
    Triple("阅读", HabitType.SWITCH, "📚"),
    Triple("早睡", HabitType.SWITCH, "💤"),
    Triple("心情日记", HabitType.NOTE, "📝")
)

@Composable
fun TodayScreen(viewModel: MainViewModel) {
    val data by viewModel.data.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    viewModel.shiftVersion.collectAsState() // 倒班设置变更时刷新
    val today = LocalDate.now()
    val dateKey = selectedDate.key()
    var editorTarget by remember { mutableStateOf<HabitItem?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val doneCount = data.habits.count { habit ->
        val v = data.recordFor(habit.id, dateKey)?.value
        when (habit.type) {
            HabitType.COUNT -> (v?.toIntOrNull() ?: 0) > 0
            HabitType.SWITCH -> v == "true"
            else -> !v.isNullOrBlank()
        }
    }
    val progress = if (data.habits.isEmpty()) 0f else doneCount.toFloat() / data.habits.size
    val animatedProgress by animateFloatAsState(progress, label = "todayProgress")
    val checkedIn = data.isCheckedIn(dateKey)
    val streak = StatsCalculator.currentStreak(StatsCalculator.checkInDates(data), today)
    val shift = viewModel.shiftManager.shiftOf(selectedDate)
    val nextChange = viewModel.shiftManager.nextChange(today)

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editorTarget = null; showEditor = true },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("新项目") }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        when {
                            selectedDate == today -> "今天也要快乐"
                            selectedDate == today.minusDays(1) -> "补记昨天"
                            selectedDate.isAfter(today) -> "提前看看"
                            else -> "回顾这一天"
                        },
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "${selectedDate.format(DateUtils.displayFormatter)} · ${selectedDate.format(DateUtils.weekdayFormatter)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (shift != null) ShiftChip(shift)
                    }
                    if (shift != null && nextChange != null && selectedDate == today) {
                        Text(
                            "下次换班：${nextChange.format(DateUtils.displayFormatter)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                // 本周条：快速切换日期（借鉴同类应用的 week strip）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DateUtils.weekOf(selectedDate).forEach { day ->
                        val isSelected = day == selectedDate
                        val hasRecord = data.recordsOn(day.key()).isNotEmpty() || data.isCheckedIn(day.key())
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .size(width = 44.dp, height = 62.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                )
                                .clickable(role = Role.Button) { viewModel.selectDate(day) }
                                .padding(top = 7.dp)
                                .semantics {
                                    contentDescription = "${day.format(DateUtils.displayFormatter)}" +
                                        if (hasRecord) "，已有记录" else ""
                                }
                        ) {
                            Text(
                                listOf("一", "二", "三", "四", "五", "六", "日")[day.dayOfWeek.value - 1],
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                day.dayOfMonth.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Box(
                                Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            !hasRecord -> androidx.compose.ui.graphics.Color.Transparent
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            else -> MaterialTheme.colorScheme.primary
                                        }
                                    )
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier.size(64.dp),
                                strokeWidth = 7.dp,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                            Text(
                                if (data.habits.isEmpty()) "—" else "$doneCount/${data.habits.size}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                when {
                                    data.habits.isEmpty() -> "从第一个小习惯开始"
                                    doneCount == data.habits.size -> "全部完成，太棒了 🎉"
                                    doneCount == 0 -> "还没开始，点一下就好"
                                    else -> "已完成 $doneCount 项，继续加油"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (streak > 0) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        "连续签到 $streak 天",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        FilledTonalButton(
                            onClick = { viewModel.setCheckIn(selectedDate, !checkedIn) }
                        ) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.size(4.dp))
                            Text(if (checkedIn) "已签到" else "签到")
                        }
                    }
                }
            }

            if (data.habits.isEmpty()) {
                item {
                    EmptyState("🌱", "还没有记录项目", "选一个模板快速开始，或点右下角新建")
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Templates.forEach { (name, type, icon) ->
                            Button(
                                onClick = {
                                    viewModel.addHabit(name, type, icon, 0xFF2F9E93)
                                },
                                modifier = Modifier.fillMaxWidth().height(52.dp)
                            ) { Text("$icon  添加「$name」") }
                        }
                    }
                }
            } else {
                items(data.habits, key = { it.id }) { habit ->
                    val value = data.recordFor(habit.id, dateKey)?.value
                    val prev = data.previousRecordDate(habit.id, dateKey)
                    val daysSince = prev?.let {
                        DateUtils.parseOrNull(it)?.let { d ->
                            ChronoUnit.DAYS.between(d, selectedDate).toInt()
                        }
                    }
                    HabitCard(
                        habit = habit,
                        value = value,
                        daysSinceLast = daysSince,
                        onValueChange = { viewModel.setRecord(habit.id, selectedDate, it) },
                        onEdit = { editorTarget = habit; showEditor = true },
                        onDelete = { viewModel.deleteHabit(habit) },
                        onMove = { viewModel.moveHabit(habit, it) }
                    )
                }
                item {
                    Text(
                        "小提示：点 + / 开关即时保存，不用再点确认；长按菜单可编辑、排序、删除。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    )
                }
            }
        }
    }

    if (showEditor) {
        HabitEditorSheet(
            initial = editorTarget,
            existingNames = data.habits.map { it.name }.toSet(),
            onDismiss = { showEditor = false },
            onSave = { name, type, icon, color ->
                val target = editorTarget
                if (target == null) viewModel.addHabit(name, type, icon, color)
                else viewModel.updateHabit(target.copy(name = name, type = type, icon = icon, color = color))
                showEditor = false
            }
        )
    }
}
