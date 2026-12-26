package com.java.myapplication.data.shift

import android.content.Context
import com.java.myapplication.domain.Shift
import com.java.myapplication.domain.ShiftCalculator
import com.java.myapplication.util.DateUtils
import java.time.LocalDate

/**
 * 倒班设置持久化。SharedPreferences 名称与键名与 v3.x 一致（"shift" / startDate / endDate）。
 */
class ShiftManager(context: Context) {
    private val prefs = context.getSharedPreferences("shift", Context.MODE_PRIVATE)

    var startDate: LocalDate?
        get() = DateUtils.parseOrNull(prefs.getString("startDate", null))
        set(value) {
            prefs.edit().apply {
                if (value == null) remove("startDate")
                else putString("startDate", value.format(DateUtils.dateFormatter))
            }.apply()
        }

    var endDate: LocalDate?
        get() = DateUtils.parseOrNull(prefs.getString("endDate", null))
        set(value) {
            prefs.edit().apply {
                if (value == null) remove("endDate")
                else putString("endDate", value.format(DateUtils.dateFormatter))
            }.apply()
        }

    val isConfigured: Boolean get() = startDate != null

    fun shiftOf(date: LocalDate): Shift? =
        ShiftCalculator.shiftOf(date, startDate, endDate)

    fun nextChange(from: LocalDate = LocalDate.now()): LocalDate? =
        ShiftCalculator.nextChange(from, startDate, endDate)
}
