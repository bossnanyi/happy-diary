package com.java.myapplication.ui.stats

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.java.myapplication.domain.StatsCalculator
import com.java.myapplication.domain.StatsRange
import com.java.myapplication.ui.MainViewModel
import com.java.myapplication.ui.common.EmptyState
import com.java.myapplication.ui.common.HabitIcon
import com.java.myapplication.ui.common.SectionTitle
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(viewModel: MainViewModel) {
    val data by viewModel.data.collectAsState()
    var range by remember { mutableStateOf(StatsRange.MONTH) }
    val today = LocalDate.now()

    val habitStats = remember(data, range) { StatsCalculator.habitStats(data, range, today) }
    val trend = remember(data, range) { StatsCalculator.trend(data, range, today) }
    val hourly = remember(data) { StatsCalculator.hourly(data) }
    val checkInDates = remember(data) { StatsCalculator.checkInDates(data) }
    val activeDates = remember(data) { StatsCalculator.activeDates(data) }
    val currentStreak = StatsCalculator.currentStreak(checkInDates, today)
    val bestStreak = StatsCalculator.bestStreak(checkInDates)
    val totalRecords = data.records.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("统计", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "完成率只计算已经过去的天数，不惩罚未来",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    title = "连续签到",
                    value = "$currentStreak 天",
                    icon = { Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    title = "最长连续",
                    value = "$bestStreak 天",
                    icon = { Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) },
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    title = "累计记录",
                    value = "$totalRecords 条",
                    icon = null,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(Modifier.padding(16.dp)) {
                    SectionTitle("最近 12 周活跃度", "颜色越深，当天记录越多")
                    Spacer(Modifier.height(12.dp))
                    Heatmap(activeDates = activeDates, recordCountOn = { day ->
                        data.records.count { it.date == day.toString() } +
                            if (day in checkInDates) 1 else 0
                    }, today = today)
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                StatsRange.entries.forEachIndexed { index, r ->
                    SegmentedButton(
                        selected = range == r,
                        onClick = { range = r },
                        shape = SegmentedButtonDefaults.itemShape(index, StatsRange.entries.size)
                    ) { Text("${r.label}视图") }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(Modifier.padding(16.dp)) {
                    SectionTitle(
                        "记录趋势",
                        when (range) {
                            StatsRange.WEEK -> "本周每天的记录量"
                            StatsRange.MONTH -> "本月按周聚合"
                            StatsRange.YEAR -> "本年按月聚合"
                        }
                    )
                    Spacer(Modifier.height(14.dp))
                    if (trend.all { it.value == 0 }) {
                        Text(
                            "这个周期还没有记录",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                            textAlign = TextAlign.Center
                        )
                    } else {
                        val maxValue = trend.maxOf { it.value }.coerceAtLeast(1)
                        Row(
                            modifier = Modifier.fillMaxWidth().height(132.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            trend.forEach { bucket ->
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Text(
                                        if (bucket.value > 0) bucket.value.toString() else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((14 + 78f * bucket.value / maxValue).dp)
                                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                            .background(
                                                if (bucket.isCurrent) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
                                            )
                                            .semantics {
                                                contentDescription = "${bucket.label}，${bucket.value} 次"
                                            }
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        bucket.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (bucket.isCurrent) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (bucket.isCurrent) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (hourly.any { it > 0 }) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        val peakHour = hourly.indices.maxByOrNull { hourly[it] } ?: 0
                        SectionTitle("24 小时分布", "最常在 $peakHour 点左右记录")
                        Spacer(Modifier.height(12.dp))
                        val maxHourly = hourly.max().coerceAtLeast(1)
                        Row(
                            modifier = Modifier.fillMaxWidth().height(72.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            hourly.forEachIndexed { hour, count ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height((4 + 52f * count / maxHourly).dp)
                                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                        .background(
                                            if (hour == peakHour) MaterialTheme.colorScheme.secondary
                                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                        )
                                        .semantics { contentDescription = "$hour 点，$count 次" }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf("0时", "6时", "12时", "18时", "23时").forEach {
                                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        item { SectionTitle("各项目", "按本周期活跃天数排序") }

        if (habitStats.isEmpty()) {
            item { EmptyState("📊", "暂无统计数据", "先在「今天」添加并记录一个项目") }
        } else {
            items(habitStats, key = { it.habit.id }) { stats ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HabitIcon(stats.habit.icon, stats.habit.color)
                        Column(Modifier.weight(1f)) {
                            Text(stats.habit.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                buildString {
                                    append("活跃 ${stats.activeDays}/${stats.elapsedDays} 天")
                                    if (stats.currentStreak > 0) append(" · 连续 ${stats.currentStreak} 天")
                                    if (stats.bestStreak > 1) append(" · 最佳 ${stats.bestStreak} 天")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { stats.rate.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = Color(stats.habit.color),
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "${stats.total} 次",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "${(stats.rate * 100).roundToInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    icon: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(Modifier.padding(14.dp)) {
            if (icon != null) {
                icon()
                Spacer(Modifier.height(6.dp))
            }
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** GitHub 风格热力图：12 列（周）× 7 行（周一至周日）。 */
@Composable
private fun Heatmap(
    activeDates: Set<LocalDate>,
    recordCountOn: (LocalDate) -> Int,
    today: LocalDate
) {
    val thisMonday = today.minusDays((today.dayOfWeek.value - 1).toLong())
    val firstMonday = thisMonday.minusWeeks(11)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        for (weekday in 0..6) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                for (week in 0..11) {
                    val day = firstMonday.plusWeeks(week.toLong()).plusDays(weekday.toLong())
                    val count = if (day.isAfter(today)) -1 else recordCountOn(day)
                    val color = when {
                        count < 0 -> Color.Transparent
                        count == 0 -> MaterialTheme.colorScheme.surfaceContainerHighest
                        count == 1 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        count == 2 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(color)
                            .semantics {
                                contentDescription =
                                    if (count < 0) "" else "$day，$count 条记录"
                            }
                    )
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "12 周前",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "累计活跃 ${activeDates.size} 天 · 本周",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
