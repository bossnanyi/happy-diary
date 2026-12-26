package com.java.myapplication.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class Shift(val label: String, val shortLabel: String) {
    DAY("白班", "白"),
    NIGHT("晚班", "晚")
}

/**
 * 倒班纯算法（与 v3.x 语义一致，可单测）：
 * 以开始日期为锚点，每 28 天（4 周）白/晚交替，向前向后无限推算。
 * 结束日期仅在“已填写且尚未过期”时截断；已过期视为继续轮换（旧版约定，勿改）。
 */
object ShiftCalculator {
    const val CYCLE_DAYS = 28L

    fun shiftOf(date: LocalDate, start: LocalDate?, end: LocalDate?, today: LocalDate = LocalDate.now()): Shift? {
        if (start == null) return null
        if (end != null && date.isAfter(end) && !end.isBefore(today)) return null
        val days = ChronoUnit.DAYS.between(start, date)
        val cycle = Math.floorMod(Math.floorDiv(days, CYCLE_DAYS), 2L)
        return if (cycle == 0L) Shift.DAY else Shift.NIGHT
    }

    /** 下一次换班日期（不含今天）；未配置或已被结束日期截断时返回 null。 */
    fun nextChange(from: LocalDate, start: LocalDate?, end: LocalDate?, today: LocalDate = LocalDate.now()): LocalDate? {
        if (start == null) return null
        val current = shiftOf(from, start, end, today) ?: return null
        var d = from.plusDays(1)
        repeat(CYCLE_DAYS.toInt() + 1) {
            val s = shiftOf(d, start, end, today)
            if (s != null && s != current) return d
            if (s == null) return null
            d = d.plusDays(1)
        }
        return null
    }
}
