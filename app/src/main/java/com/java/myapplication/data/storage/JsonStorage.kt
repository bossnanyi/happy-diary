package com.java.myapplication.data.storage

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.java.myapplication.data.model.DailyCheckIn
import com.java.myapplication.data.model.HabitItem
import com.java.myapplication.data.model.HabitRecord
import com.java.myapplication.data.model.isMeaningful
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/** 全量数据快照，UI 只订阅这一条流，避免各页面各自读文件造成状态不一致。 */
data class AppData(
    val habits: List<HabitItem> = emptyList(),
    val records: List<HabitRecord> = emptyList(),
    val checkIns: List<DailyCheckIn> = emptyList()
) {
    fun recordFor(habitId: Long, date: String): HabitRecord? =
        records.filter { it.habitId == habitId && it.date == date }
            .maxByOrNull { it.timestamp }

    fun recordsOn(date: String): List<HabitRecord> = records.filter { it.date == date }
    fun isCheckedIn(date: String): Boolean = checkIns.any { it.date == date && it.checked }

    /** 某习惯在 [beforeDate] 之前最近一次有效记录日期（yyyy-MM-dd）。 */
    fun previousRecordDate(habitId: Long, beforeDate: String): String? =
        records.filter { it.habitId == habitId && it.date < beforeDate && it.isMeaningful() }
            .maxByOrNull { it.date }?.date
}

/**
 * 本地 JSON 存储（文件位置与格式与 v3.x 完全一致，可覆盖升级）：
 * filesDir/happy_data/{habits,records,checkins}.json
 *
 * v4.0 可靠性改进（旧版缺陷：解析失败返回空列表、下一次写入即覆盖全部数据）：
 * - 所有读写 synchronized 串行化；
 * - 写入走“临时文件 + rename”原子替换，并保留一份 .bak；
 * - 主文件损坏时先尝试 .bak，仍失败则把坏文件改名留档（*.corrupt-<时间>），绝不静默清空；
 * - 恢复备份用 replaceAll 一次性替换（旧版 insertAll 合并会让已删除习惯“复活”）。
 */
class JsonStorage(context: Context) {
    private val gson = Gson()
    private val dir = File(context.filesDir, "happy_data").also { it.mkdirs() }
    private val habitsFile = File(dir, "habits.json")
    private val recordsFile = File(dir, "records.json")
    private val checkInsFile = File(dir, "checkins.json")

    private val lock = Any()
    private val _data = MutableStateFlow(loadAll())
    val data: StateFlow<AppData> = _data.asStateFlow()

    // ---------- 读取 ----------
    private fun loadAll(): AppData = synchronized(lock) {
        AppData(
            habits = readList<HabitItem>(habitsFile).sortedWith(compareBy({ it.sortOrder }, { it.createdAt })),
            records = readList(recordsFile),
            checkIns = readList(checkInsFile)
        )
    }

    private inline fun <reified T> readList(file: File): List<T> {
        parseList<T>(file)?.let { return it }
        // 主文件损坏/不可读：尝试备份副本
        val bak = File(file.parentFile, file.name + ".bak")
        parseList<T>(bak)?.let { recovered ->
            runCatching { bak.copyTo(file, overwrite = true) }
            return recovered
        }
        if (file.exists() && file.length() > 0) {
            // 两份都坏：留档坏文件供人工抢救，再以空列表启动
            runCatching {
                file.renameTo(File(file.parentFile, "${file.name}.corrupt-${System.currentTimeMillis()}"))
            }
        }
        return emptyList()
    }

    private inline fun <reified T> parseList(file: File): List<T>? {
        if (!file.exists() || file.length() == 0L) return if (file.exists()) emptyList() else null
        return try {
            val type = object : TypeToken<List<T>>() {}.type
            gson.fromJson<List<T>>(file.readText(Charsets.UTF_8), type)
        } catch (_: Exception) {
            null
        }
    }

    // ---------- 写入 ----------
    private fun <T> writeList(file: File, list: List<T>) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(gson.toJson(list), Charsets.UTF_8)
        if (file.exists()) runCatching { file.copyTo(File(file.parentFile, file.name + ".bak"), overwrite = true) }
        if (!tmp.renameTo(file)) {
            // 个别文件系统 rename 跨设备失败时退化为复制
            tmp.copyTo(file, overwrite = true)
            tmp.delete()
        }
    }

    private fun publish(data: AppData) {
        _data.value = data.copy(
            habits = data.habits.sortedWith(compareBy({ it.sortOrder }, { it.createdAt }))
        )
    }

    private fun mutate(transform: (AppData) -> AppData) {
        synchronized(lock) {
            val next = transform(_data.value)
            writeList(habitsFile, next.habits)
            writeList(recordsFile, next.records)
            writeList(checkInsFile, next.checkIns)
            publish(next)
        }
    }

    fun snapshot(): AppData = _data.value

    // ---------- 习惯 ----------
    fun addHabit(item: HabitItem): HabitItem {
        var created = item
        mutate { data ->
            val maxOrder = data.habits.maxOfOrNull { it.sortOrder } ?: -1
            var id = item.id
            while (data.habits.any { it.id == id }) id++
            created = item.copy(id = id, sortOrder = maxOrder + 1)
            data.copy(habits = data.habits + created)
        }
        return created
    }

    fun updateHabit(item: HabitItem) = mutate { data ->
        data.copy(habits = data.habits.map { if (it.id == item.id) item else it })
    }

    /** 删除习惯及其全部记录（调用方需先向用户确认）。 */
    fun deleteHabit(id: Long) = mutate { data ->
        data.copy(
            habits = data.habits.filter { it.id != id },
            records = data.records.filter { it.habitId != id }
        )
    }

    /** 上移/下移一位并重写 sortOrder。 */
    fun moveHabit(id: Long, delta: Int) = mutate { data ->
        val list = data.habits.toMutableList()
        val index = list.indexOfFirst { it.id == id }
        val target = index + delta
        if (index < 0 || target !in list.indices) return@mutate data
        val moved = list.removeAt(index)
        list.add(target, moved)
        data.copy(habits = list.mapIndexed { i, h -> h.copy(sortOrder = i) })
    }

    // ---------- 记录 ----------
    /**
     * 写入某习惯某天的值；空 / "0" / "false" 表示清除当天记录（与旧版约定一致，
     * 并修复旧版备注清空后仍留一条空记录的问题）。
     */
    fun upsertRecord(habitId: Long, date: String, value: String) = mutate { data ->
        val cleaned = value.trim()
        val rest = data.records.filterNot { it.habitId == habitId && it.date == date }
        if (cleaned.isEmpty() || cleaned == "0" || cleaned == "false") {
            data.copy(records = rest)
        } else {
            data.copy(
                records = rest + HabitRecord(
                    habitId = habitId,
                    date = date,
                    timestamp = System.currentTimeMillis(),
                    value = cleaned
                )
            )
        }
    }

    // ---------- 签到 ----------
    fun setCheckIn(date: String, checked: Boolean) = mutate { data ->
        val rest = data.checkIns.filterNot { it.date == date }
        data.copy(checkIns = if (checked) rest + DailyCheckIn(date = date) else rest)
    }

    // ---------- 备份恢复 ----------
    /** 一次性全量替换（恢复前调用方应先做本地快照）。 */
    fun replaceAll(habits: List<HabitItem>, records: List<HabitRecord>, checkIns: List<DailyCheckIn>) =
        mutate { AppData(habits, records, checkIns) }
}
