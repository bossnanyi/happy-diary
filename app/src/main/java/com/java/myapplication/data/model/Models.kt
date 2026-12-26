package com.java.myapplication.data.model

/**
 * 数据模型 —— 字段名与 v3.x 完全一致，保证旧 JSON / 旧备份可直接读取。
 * 不要随意改名；如需新增字段，给默认值并同步更新 BackupCodec 校验与交接文档。
 */
data class HabitItem(
    val id: Long = System.currentTimeMillis(),
    val name: String,
    val type: String = HabitType.COUNT, // COUNT | SWITCH | NOTE
    val icon: String = "📌",
    val color: Long = 0xFF5DBEB5,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class HabitRecord(
    val id: Long = System.currentTimeMillis(),
    val habitId: Long,
    val date: String,          // yyyy-MM-dd
    val timestamp: Long,       // 最后修改时间（毫秒）
    val value: String,         // 计数值 | "true" | 备注文字（空/0/false 不落盘）
    val note: String? = null
)

data class DailyCheckIn(
    val id: Long = System.currentTimeMillis(),
    val date: String,          // yyyy-MM-dd
    val timestamp: Long = System.currentTimeMillis(),
    val checked: Boolean = true
)

object HabitType {
    const val COUNT = "COUNT"
    const val SWITCH = "SWITCH"
    const val NOTE = "NOTE"
    val all = listOf(COUNT, SWITCH, NOTE)
    fun label(type: String): String = when (type) {
        COUNT -> "计数"
        SWITCH -> "完成开关"
        NOTE -> "备注"
        else -> "未知"
    }
}

/** 该记录是否代表“当天已完成/已记录”。 */
fun HabitRecord.isMeaningful(): Boolean =
    value.isNotBlank() && value != "0" && value != "false"

/** 计数型记录的数值；开关/备注按 1 次计（仅用于总量展示）。 */
fun HabitRecord.numericValue(): Int =
    value.toIntOrNull()?.coerceAtLeast(0) ?: if (isMeaningful()) 1 else 0
