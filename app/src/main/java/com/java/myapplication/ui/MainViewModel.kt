package com.java.myapplication.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.java.myapplication.HappyApp
import com.java.myapplication.data.backup.BackupCodec
import com.java.myapplication.data.backup.LocalBackupManager
import com.java.myapplication.data.model.HabitItem
import com.java.myapplication.data.settings.SettingsState
import com.java.myapplication.data.settings.ThemeMode
import com.java.myapplication.data.storage.AppData
import com.java.myapplication.data.webdav.BackupData
import com.java.myapplication.data.webdav.WebDavConfig
import com.java.myapplication.data.webdav.WebDavManager
import com.java.myapplication.util.DateUtils.key
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

/**
 * 单一 ViewModel 持有全 App 状态（旧版 4 个 ViewModel + 页面直读存储导致状态互相过期）。
 * 所有写操作在 IO 线程执行，UI 通过 StateFlow 订阅快照。
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as HappyApp
    private val storage = app.storage
    val shiftManager = app.shiftManager
    private val localBackup = LocalBackupManager(application, storage)
    private val webDav = WebDavManager(storage)

    val data: StateFlow<AppData> = storage.data
    val settings: StateFlow<SettingsState> = app.settings.state

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _visibleMonth = MutableStateFlow(YearMonth.now())
    val visibleMonth: StateFlow<YearMonth> = _visibleMonth.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _webDavConfig = MutableStateFlow(app.webDavPrefs.load())
    val webDavConfig: StateFlow<WebDavConfig> = _webDavConfig.asStateFlow()

    private val _shiftVersion = MutableStateFlow(0)
    /** 倒班设置变更计数，UI 订阅后重算班次。 */
    val shiftVersion: StateFlow<Int> = _shiftVersion.asStateFlow()

    fun showMessage(text: String) { _message.value = text }
    fun clearMessage() { _message.value = null }

    // ---------- 日期 ----------
    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
        _visibleMonth.value = YearMonth.from(date)
    }

    fun moveMonth(delta: Long) {
        _visibleMonth.value = _visibleMonth.value.plusMonths(delta)
    }

    fun goToday() = selectDate(LocalDate.now())

    // ---------- 习惯与记录 ----------
    private fun io(block: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) { block() }
    }

    fun addHabit(name: String, type: String, icon: String, color: Long) = io {
        storage.addHabit(HabitItem(name = name.trim(), type = type, icon = icon, color = color))
    }

    fun updateHabit(item: HabitItem) = io { storage.updateHabit(item.copy(name = item.name.trim())) }

    fun deleteHabit(item: HabitItem) = io {
        storage.deleteHabit(item.id)
        _message.value = "已删除「${item.name}」及其记录"
    }

    fun moveHabit(item: HabitItem, delta: Int) = io { storage.moveHabit(item.id, delta) }

    fun setRecord(habitId: Long, date: LocalDate, value: String) = io {
        storage.upsertRecord(habitId, date.key(), value)
    }

    fun setCheckIn(date: LocalDate, checked: Boolean) = io {
        storage.setCheckIn(date.key(), checked)
    }

    // ---------- 外观与倒班 ----------
    fun setThemeMode(mode: ThemeMode) = app.settings.setThemeMode(mode)
    fun setDynamicColor(enabled: Boolean) = app.settings.setDynamicColor(enabled)

    fun setShift(start: LocalDate?, end: LocalDate?) {
        shiftManager.startDate = start
        shiftManager.endDate = end
        _shiftVersion.value++
        _message.value = when {
            start == null -> "已清除倒班设置"
            end != null && end.isBefore(start) -> "结束日期早于开始日期，已保存但不会截断轮换"
            else -> "倒班设置已保存"
        }
    }

    // ---------- 备份 / 恢复 / 导入导出 ----------
    private fun busyIo(block: suspend () -> String) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            _message.value = try {
                withContext(Dispatchers.IO) { block() }
            } catch (e: Exception) {
                e.message ?: "操作失败"
            } finally {
                _busy.value = false
            }
        }
    }

    fun localBackup() = busyIo { localBackup.backup().getOrThrow() }

    /** 待确认恢复的备份（本地/WebDAV/导入文件统一走确认流程）。 */
    private val _pendingRestore = MutableStateFlow<BackupData?>(null)
    val pendingRestore: StateFlow<BackupData?> = _pendingRestore.asStateFlow()

    fun requestLocalRestore() {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                _pendingRestore.value = withContext(Dispatchers.IO) {
                    localBackup.readBackup().getOrThrow()
                }
            } catch (e: Exception) {
                _message.value = e.message ?: "读取本地备份失败"
            } finally { _busy.value = false }
        }
    }

    fun requestWebDavRestore() {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                _pendingRestore.value = webDav.download(_webDavConfig.value).getOrThrow()
            } catch (e: Exception) {
                _message.value = e.message ?: "下载远程备份失败"
            } finally { _busy.value = false }
        }
    }

    fun requestImport(uri: Uri) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                _pendingRestore.value = withContext(Dispatchers.IO) {
                    val json = getApplication<Application>().contentResolver
                        .openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                        ?: throw IllegalStateException("无法读取所选文件")
                    BackupCodec.parseAndValidate(json).getOrThrow()
                }
            } catch (e: Exception) {
                _message.value = "导入失败：${e.message ?: "文件不是有效的快乐备份"}"
            } finally { _busy.value = false }
        }
    }

    fun confirmRestore() {
        val backup = _pendingRestore.value ?: return
        _pendingRestore.value = null
        busyIo {
            localBackup.savePreRestoreSnapshot()
            storage.replaceAll(backup.habits, backup.records, backup.checkIns)
            "恢复成功：${backup.habits.size} 个项目、${backup.records.size} 条记录\n恢复前的数据已自动保存为内部快照"
        }
    }

    fun cancelRestore() { _pendingRestore.value = null }

    fun exportTo(uri: Uri, csv: Boolean) = busyIo {
        val content = if (csv) BackupCodec.toCsv(storage.snapshot())
        else BackupCodec.encode(storage.snapshot())
        getApplication<Application>().contentResolver.openOutputStream(uri)?.use {
            it.write(content.toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("无法写入所选位置")
        if (csv) "CSV 已导出" else "JSON 备份已导出"
    }

    fun localBackupInfo(): String = localBackup.lastBackupInfo()

    // ---------- WebDAV ----------
    fun saveWebDavConfig(config: WebDavConfig, showMessage: Boolean = true) {
        app.webDavPrefs.save(config)
        _webDavConfig.value = app.webDavPrefs.load()
        if (showMessage) _message.value = "WebDAV 设置已保存（密码已加密存储）"
    }

    fun webDavBackup() = busyIo {
        val result = webDav.backup(_webDavConfig.value).getOrThrow()
        app.webDavPrefs.lastAutoBackup = System.currentTimeMillis()
        result
    }

    fun webDavRemoteInfo() = busyIo { webDav.remoteInfo(_webDavConfig.value).getOrThrow() }

    fun lastBackupText(): String {
        val t = app.webDavPrefs.lastAutoBackup
        if (t == 0L) return "尚未备份"
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.CHINA)
        return "上次备份：${sdf.format(java.util.Date(t))}"
    }
}
