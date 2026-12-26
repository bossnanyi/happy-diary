package com.java.myapplication.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.java.myapplication.data.model.HabitItem
import com.java.myapplication.domain.Shift
import com.java.myapplication.ui.MainViewModel
import com.java.myapplication.ui.common.EmptyState
import com.java.myapplication.ui.common.HabitCard
import com.java.myapplication.ui.common.HabitEditorSheet
import com.java.myapplication.ui.common.SectionTitle
import com.java.myapplication.ui.common.ShiftChip
import com.java.myapplication.ui.theme.ShiftColors
import com.java.myapplication.util.DateUtils
import com.java.myapplication.util.DateUtils.key
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

@Composable
fun CalendarScreen(viewModel: MainViewModel) {
    val data by viewModel.data.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val visibleMonth by viewModel.visibleMonth.collectAsState()
    viewModel.shiftVersion.collectAsState()
    val today = LocalDate.now()
    var showYearShift by remember { mutableStateOf(false) }
    var editorTarget by remember { mutableStateOf<HabitItem?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val monthDays = DateUtils.daysInMonth(visibleMonth)
    val dayShiftCount = monthDays.count { viewModel.shiftManager.shiftOf(it) == Shift.DAY }
    val nightShiftCount = monthDays.count { viewModel.shiftManager.shiftOf(it) == Shift.NIGHT }
    val checkedCount = monthDays.count { data.isCheckedIn(it.key()) }
    val activeCount = monthDays.count { data.recordsOn(it.key()).isNotEmpty() }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("日历", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "左右滑动切换月份，点日期查看/补记",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { viewModel.goToday() }) { Text("回到今天") }
                }
            }

            item {
                var dragTotal by remember { mutableFloatStateOf(0f) }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(visibleMonth) {
                            detectHorizontalDragGestures(
                                onDragStart = { dragTotal = 0f },
                                onHorizontalDrag = { _, amount -> dragTotal += amount },
                                onDragEnd = {
                                    when {
                                        dragTotal < -80f -> viewModel.moveMonth(1)
                                        dragTotal > 80f -> viewModel.moveMonth(-1)
                                    }
                                }
                            )
                        },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { viewModel.moveMonth(-1) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Filled.ChevronLeft, contentDescription = "上个月")
                            }
                            Text(
                                visibleMonth.format(DateUtils.monthFormatter),
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { viewModel.moveMonth(1) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Filled.ChevronRight, contentDescription = "下个月")
                            }
                        }
                        Row(Modifier.fillMaxWidth()) {
                            listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                                Text(
                                    label,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        MonthGrid(
                            yearMonth = visibleMonth,
                            selectedDate = selectedDate,
                            today = today,
                            shiftOf = { viewModel.shiftManager.shiftOf(it) },
                            hasRecord = { data.recordsOn(it.key()).isNotEmpty() },
                            checkedIn = { data.isCheckedIn(it.key()) },
                            recordIcons = { day ->
                                data.recordsOn(day.key())
                                    .mapNotNull { r -> data.habits.find { it.id == r.habitId }?.icon }
                                    .distinct().take(2)
                            },
                            onSelect = { viewModel.selectDate(it) }
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            buildString {
                                append("本月：签到 $checkedCount 天 · 有记录 $activeCount 天")
                                if (viewModel.shiftManager.isConfigured) {
                                    append(" · 白班 $dayShiftCount 天 · 晚班 $nightShiftCount 天")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (viewModel.shiftManager.isConfigured) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button) { showYearShift = !showYearShift },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionTitle(
                                    "${visibleMonth.year} 年倒班总览",
                                    "每 4 周白晚轮换，可左右滑动查看 12 个月",
                                    Modifier.weight(1f)
                                )
                                Icon(
                                    if (showYearShift) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (showYearShift) "收起" else "展开"
                                )
                            }
                            if (showYearShift) {
                                Spacer(Modifier.height(10.dp))
                                val listState = rememberLazyListState(
                                    initialFirstVisibleItemIndex =
                                        if (visibleMonth.year == today.year) today.monthValue - 1 else 0
                                )
                                LazyRow(
                                    state = listState,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items((1..12).toList()) { month ->
                                        MiniMonth(
                                            yearMonth = YearMonth.of(visibleMonth.year, month),
                                            today = today,
                                            shiftOf = { viewModel.shiftManager.shiftOf(it) },
                                            onSelect = { viewModel.selectDate(it) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                val shift = viewModel.shiftManager.shiftOf(selectedDate)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            selectedDate.format(DateUtils.displayFormatter),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            selectedDate.format(DateUtils.weekdayFormatter) +
                                if (selectedDate == today) " · 今天" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (shift != null) {
                        ShiftChip(shift)
                        Spacer(Modifier.size(8.dp))
                    }
                    val checked = data.isCheckedIn(selectedDate.key())
                    FilledTonalButton(
                        onClick = { viewModel.setCheckIn(selectedDate, !checked) }
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(4.dp))
                        Text(if (checked) "已签到" else "签到")
                    }
                }
            }

            if (data.habits.isEmpty()) {
                item { EmptyState("🌱", "还没有记录项目", "点右下角「新项目」添加第一个") }
            } else {
                items(data.habits, key = { it.id }) { habit ->
                    val dateKey = selectedDate.key()
                    val prev = data.previousRecordDate(habit.id, dateKey)
                    val daysSince = prev?.let {
                        DateUtils.parseOrNull(it)?.let { d ->
                            ChronoUnit.DAYS.between(d, selectedDate).toInt()
                        }
                    }
                    HabitCard(
                        habit = habit,
                        value = data.recordFor(habit.id, dateKey)?.value,
                        daysSinceLast = daysSince,
                        onValueChange = { viewModel.setRecord(habit.id, selectedDate, it) },
                        onEdit = { editorTarget = habit; showEditor = true },
                        onDelete = { viewModel.deleteHabit(habit) },
                        onMove = { viewModel.moveHabit(habit, it) }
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

@Composable
private fun MonthGrid(
    yearMonth: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    shiftOf: (LocalDate) -> Shift?,
    hasRecord: (LocalDate) -> Boolean,
    checkedIn: (LocalDate) -> Boolean,
    recordIcons: (LocalDate) -> List<String>,
    onSelect: (LocalDate) -> Unit
) {
    val dark = isSystemInDarkTheme()
    val days = DateUtils.daysInMonth(yearMonth)
    val offset = yearMonth.atDay(1).dayOfWeek.value - 1
    val cells: List<LocalDate?> = List(offset) { null } + days
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        cells.chunked(7).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // 每行固定 7 槽位（旧版踩坑：不满行会被 weight 拉宽）
                val padded = row + List(7 - row.size) { null }
                padded.forEach { day ->
                    if (day == null) {
                        Spacer(Modifier.weight(1f).aspectRatio(0.82f))
                    } else {
                        val shift = shiftOf(day)
                        val isSelected = day == selectedDate
                        val isToday = day == today
                        val container = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            shift == Shift.DAY ->
                                if (dark) ShiftColors.dayContainerDark else ShiftColors.dayContainerLight
                            shift == Shift.NIGHT ->
                                if (dark) ShiftColors.nightContainerDark else ShiftColors.nightContainerLight
                            hasRecord(day) || checkedIn(day) -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainer
                        }
                        val content = when {
                            isSelected -> MaterialTheme.colorScheme.onPrimary
                            shift == Shift.DAY ->
                                if (dark) ShiftColors.dayContentDark else ShiftColors.dayContentLight
                            shift == Shift.NIGHT ->
                                if (dark) ShiftColors.nightContentDark else ShiftColors.nightContentLight
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.82f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(container)
                                .then(
                                    if (isToday && !isSelected) Modifier.border(
                                        2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)
                                    ) else Modifier
                                )
                                .clickable(role = Role.Button) { onSelect(day) }
                                .semantics {
                                    selected = isSelected
                                    contentDescription = buildString {
                                        append(day.format(DateUtils.displayFormatter))
                                        if (isToday) append("，今天")
                                        if (shift != null) append("，${shift.label}")
                                        if (checkedIn(day)) append("，已签到")
                                        if (hasRecord(day)) append("，已有记录")
                                    }
                                }
                                .padding(top = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                day.dayOfMonth.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = content
                            )
                            val icons = recordIcons(day)
                            Text(
                                when {
                                    checkedIn(day) -> "✓"
                                    icons.isNotEmpty() -> icons.joinToString("")
                                    shift != null -> shift.shortLabel
                                    else -> " "
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = content,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMonth(
    yearMonth: YearMonth,
    today: LocalDate,
    shiftOf: (LocalDate) -> Shift?,
    onSelect: (LocalDate) -> Unit
) {
    val dark = isSystemInDarkTheme()
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.padding(10.dp)) {
            Text(
                "${yearMonth.monthValue} 月",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            val days = DateUtils.daysInMonth(yearMonth)
            val offset = yearMonth.atDay(1).dayOfWeek.value - 1
            val cells: List<LocalDate?> = List(offset) { null } + days
            cells.chunked(7).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    val padded = row + List(7 - row.size) { null }
                    padded.forEach { day ->
                        if (day == null) {
                            Spacer(Modifier.size(30.dp))
                        } else {
                            val shift = shiftOf(day)
                            val container = when (shift) {
                                Shift.DAY -> if (dark) ShiftColors.dayContainerDark else ShiftColors.dayContainerLight
                                Shift.NIGHT -> if (dark) ShiftColors.nightContainerDark else ShiftColors.nightContainerLight
                                null -> Color.Transparent
                            }
                            val content = when (shift) {
                                Shift.DAY -> if (dark) ShiftColors.dayContentDark else ShiftColors.dayContentLight
                                Shift.NIGHT -> if (dark) ShiftColors.nightContentDark else ShiftColors.nightContentLight
                                null -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(container)
                                    .then(
                                        if (day == today) Modifier.border(
                                            1.5.dp, MaterialTheme.colorScheme.primary, CircleShape
                                        ) else Modifier
                                    )
                                    .clickable(role = Role.Button) { onSelect(day) }
                                    .semantics {
                                        contentDescription =
                                            "${day.format(DateUtils.displayFormatter)}${shift?.let { "，${it.label}" } ?: ""}"
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = content
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
            }
        }
    }
}
