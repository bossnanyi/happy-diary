package com.java.myapplication.data.webdav

import com.google.gson.annotations.SerializedName
import com.java.myapplication.data.model.DailyCheckIn
import com.java.myapplication.data.model.HabitItem
import com.java.myapplication.data.model.HabitRecord

/** 备份 JSON 结构，键名与 v3.x 一致，旧备份可直接恢复。 */
data class BackupData(
    @SerializedName("habits") val habits: List<HabitItem>,
    @SerializedName("records") val records: List<HabitRecord>,
    @SerializedName("checkIns") val checkIns: List<DailyCheckIn>,
    @SerializedName("exportTime") val exportTime: Long = System.currentTimeMillis(),
    /** v4.0 新增（旧备份无此字段时 Gson 给 0，校验时按旧版处理）。 */
    @SerializedName("schemaVersion") val schemaVersion: Int = CURRENT_SCHEMA
) {
    companion object { const val CURRENT_SCHEMA = 2 }
}

data class WebDavConfig(
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val backupFileName: String = "happy_backup.json",
    val folder: String = "happy",
    val autoSync: Boolean = false
)
