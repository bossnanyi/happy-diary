package com.java.myapplication.data.backup

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.java.myapplication.data.model.HabitType
import com.java.myapplication.data.storage.AppData
import com.java.myapplication.data.webdav.BackupData
import com.java.myapplication.util.DateUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 备份编解码与校验。恢复前必须先 parseAndValidate 成功，
 * 避免旧版“先删数据、后发现备份损坏”的数据丢失路径。
 */
object BackupCodec {
    private val prettyGson: Gson = GsonBuilder().setPrettyPrinting().create()
    private val gson = Gson()

    fun encode(data: AppData): String = prettyGson.toJson(
        BackupData(data.habits, data.records, data.checkIns)
    )

    fun parseAndValidate(json: String): Result<BackupData> = runCatching {
        require(json.isNotBlank()) { "备份文件为空" }
        require(json.length <= 20 * 1024 * 1024) { "备份文件过大（超过 20MB）" }
        val data = gson.fromJson(json, BackupData::class.java)
            ?: error("备份内容不是有效的 JSON")
        // Gson 对缺失字段给 null（绕过 Kotlin 非空），逐项校验
        @Suppress("SENSELESS_COMPARISON")
        require(data.habits != null && data.records != null && data.checkIns != null) {
            "备份缺少 habits / records / checkIns 字段"
        }
        val habitIds = HashSet<Long>()
        data.habits.forEach { h ->
            require(h.name.isNotBlank()) { "备份中存在无名称的项目" }
            require(h.type in HabitType.all) { "项目「${h.name}」类型无效：${h.type}" }
            require(habitIds.add(h.id)) { "备份中项目 id 重复：${h.id}" }
        }
        data.records.forEach { r ->
            require(r.habitId in habitIds) { "备份中存在指向已删除项目的记录" }
            require(DateUtils.parseOrNull(r.date) != null) { "记录日期无效：${r.date}" }
            require(!r.value.isNullOrBlank()) { "备份中存在空记录" }
        }
        data.checkIns.forEach { c ->
            require(DateUtils.parseOrNull(c.date) != null) { "签到日期无效：${c.date}" }
        }
        // 去重：同一习惯同一天只保留最后修改的一条；同一天签到只保留一条
        val records = data.records
            .groupBy { it.habitId to it.date }
            .values.map { group -> group.maxByOrNull { it.timestamp }!! }
        val checkIns = data.checkIns.distinctBy { it.date }
        data.copy(records = records, checkIns = checkIns)
    }

    /** CSV 导出（带 BOM，Excel 直接打开不乱码；字段做标准转义，修复旧版逗号错列）。 */
    fun toCsv(data: AppData): String {
        val habits = data.habits.associateBy { it.id }
        val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.CHINA)
        val sb = StringBuilder("\uFEFF日期,时间,项目,类型,值,备注\n")
        data.records.sortedByDescending { it.timestamp }.forEach { r ->
            val h = habits[r.habitId]
            sb.append(
                listOf(
                    r.date,
                    timeFormat.format(Date(r.timestamp)),
                    h?.name ?: "（已删除项目）",
                    h?.let { HabitType.label(it.type) } ?: "",
                    r.value,
                    r.note ?: ""
                ).joinToString(",") { csvEscape(it) }
            ).append('\n')
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else value
}
