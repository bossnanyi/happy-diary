package com.java.myapplication.util

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateUtils {
    val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    val displayFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA)
    val monthFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy年M月", Locale.CHINA)
    val weekdayFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEEE", Locale.CHINA)

    fun LocalDate.key(): String = format(dateFormatter)
    fun parseOrNull(value: String?): LocalDate? =
        value?.let { runCatching { LocalDate.parse(it, dateFormatter) }.getOrNull() }

    fun daysInMonth(yearMonth: YearMonth): List<LocalDate> =
        (1..yearMonth.lengthOfMonth()).map { yearMonth.atDay(it) }

    /** 以周一为一周开始，返回包含 [date] 的 7 天。 */
    fun weekOf(date: LocalDate): List<LocalDate> {
        val monday = date.minusDays((date.dayOfWeek.value - 1).toLong())
        return (0L..6L).map { monday.plusDays(it) }
    }
}
