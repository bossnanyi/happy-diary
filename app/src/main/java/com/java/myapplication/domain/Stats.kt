package com.java.myapplication.domain

import com.java.myapplication.data.model.HabitItem
import com.java.myapplication.data.model.isMeaningful
import com.java.myapplication.data.model.numericValue
import com.java.myapplication.data.storage.AppData
import com.java.myapplication.util.DateUtils
import com.java.myapplication.util.DateUtils.key
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class StatsRange(val label: String) { WEEK("周"), MONTH("月"), YEAR("年") }

data class HabitStats(
    val habit: HabitItem,
    /** 区间内总量（计数求和；开关/备注按天计 1）。 */
    val total: Int,
    /** 区间内有记录的天数。 */
    val activeDays: Int,
    /** 区间内已过去的天数（不含未来，修复旧版把未来天数算进完成率分母）。 */
    val elapsedDays: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val lastRecordDate: LocalDate?
) {
    val rate: Float get() = if (elapsedDays == 0) 0f else activeDays.toFloat() / elapsedDays
}

data class TrendBucket(val label: String, val value: Int, val isCurrent: Boolean = false)

object StatsCalculator {

    fun rangeOf(range: StatsRange, today: LocalDate): Pair<LocalDate, LocalDate> = when (range) {
        StatsRange.WEEK -> DateUtils.weekOf(today).let { it.first() to it.last() }
        StatsRange.MONTH -> YearMonth.from(today).let { it.atDay(1) to it.atEndOfMonth() }
        StatsRange.YEAR -> LocalDate.of(today.year, 1, 1) to LocalDate.of(today.year, 12, 31)
    }

    fun habitStats(data: AppData, range: StatsRange, today: LocalDate = LocalDate.now()): List<HabitStats> {
        val (start, end) = rangeOf(range, today)
        val elapsedEnd = minOf(end, today)
        val elapsed = if (elapsedEnd.isBefore(start)) 0
        else (ChronoUnit.DAYS.between(start, elapsedEnd) + 1).toInt()
        return data.habits.map { habit ->
            val all = data.records.filter { it.habitId == habit.id && it.isMeaningful() }
            val inRange = all.filter {
                val d = DateUtils.parseOrNull(it.date)
                d != null && !d.isBefore(start) && !d.isAfter(end)
            }
            val activeDates = all.mapNotNull { DateUtils.parseOrNull(it.date) }.toSet()
            HabitStats(
                habit = habit,
                total = inRange.sumOf { it.numericValue() },
                activeDays = inRange.map { it.date }.distinct().size,
                elapsedDays = elapsed,
                currentStreak = currentStreak(activeDates, today),
                bestStreak = bestStreak(activeDates),
                lastRecordDate = activeDates.maxOrNull()
            )
        }.sortedByDescending { it.activeDays }
    }

    /**
     * 当前连续天数：今天还没记录不算断（宽限到今晚），从昨天往前数；
     * 今天已记录则从今天往前数。（借鉴 Loop/Habo 的低压 streak 设计）
     */
    fun currentStreak(dates: Set<LocalDate>, today: LocalDate): Int {
        var cursor = if (today in dates) today else today.minusDays(1)
        var streak = 0
        while (cursor in dates) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun bestStreak(dates: Set<LocalDate>): Int {
        if (dates.isEmpty()) return 0
        val sorted = dates.sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            run = if (sorted[i] == sorted[i - 1].plusDays(1)) run + 1 else 1
            best = maxOf(best, run)
        }
        return best
    }

    fun checkInDates(data: AppData): Set<LocalDate> =
        data.checkIns.filter { it.checked }
            .mapNotNull { DateUtils.parseOrNull(it.date) }.toSet()

    /** 任意记录或签到的活跃日期集合（热力图用）。 */
    fun activeDates(data: AppData): Set<LocalDate> =
        data.records.filter { it.isMeaningful() }
            .mapNotNull { DateUtils.parseOrNull(it.date) }.toSet() + checkInDates(data)

    /** 趋势桶：周=每天，月=按周聚合，年=按月聚合，避免旧版年视图 365 个标签挤爆。 */
    fun trend(data: AppData, range: StatsRange, today: LocalDate = LocalDate.now()): List<TrendBucket> {
        val records = data.records.filter { it.isMeaningful() }
        fun valueOn(date: LocalDate): Int =
            records.filter { it.date == date.key() }.sumOf { it.numericValue() }
        return when (range) {
            StatsRange.WEEK -> DateUtils.weekOf(today).map { d ->
                TrendBucket(
                    label = listOf("一", "二", "三", "四", "五", "六", "日")[d.dayOfWeek.value - 1],
                    value = valueOn(d),
                    isCurrent = d == today
                )
            }
            StatsRange.MONTH -> {
                val ym = YearMonth.from(today)
                val days = DateUtils.daysInMonth(ym)
                days.chunked(7).mapIndexed { index, chunk ->
                    TrendBucket(
                        label = "第${index + 1}周",
                        value = chunk.sumOf { valueOn(it) },
                        isCurrent = today in chunk
                    )
                }
            }
            StatsRange.YEAR -> (1..12).map { month ->
                val ym = YearMonth.of(today.year, month)
                TrendBucket(
                    label = "${month}月",
                    value = DateUtils.daysInMonth(ym).sumOf { valueOn(it) },
                    isCurrent = month == today.monthValue
                )
            }
        }
    }

    /** 24 小时分布（按记录最后修改时间）。 */
    fun hourly(data: AppData): List<Int> {
        val counts = IntArray(24)
        val zone = java.time.ZoneId.systemDefault()
        data.records.filter { it.isMeaningful() }.forEach { r ->
            val hour = java.time.Instant.ofEpochMilli(r.timestamp).atZone(zone).hour
            counts[hour]++
        }
        return counts.toList()
    }
}
