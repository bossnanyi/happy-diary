package com.java.myapplication

import android.app.Application
import com.java.myapplication.data.security.WebDavPrefs
import com.java.myapplication.data.settings.AppSettings
import com.java.myapplication.data.shift.ShiftManager
import com.java.myapplication.data.storage.JsonStorage
import com.java.myapplication.data.webdav.WebDavManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HappyApp : Application() {
    val storage by lazy { JsonStorage(this) }
    val shiftManager by lazy { ShiftManager(this) }
    val settings by lazy { AppSettings(this) }
    val webDavPrefs by lazy { WebDavPrefs(this) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        maybeAutoBackup()
    }

    /**
     * 打开 App 时的静默自动备份（用户在设置中开启后才生效）：
     * 距上次备份超过 7 天才执行，失败不打扰用户。
     */
    private fun maybeAutoBackup() {
        val config = webDavPrefs.load()
        if (!config.autoSync || config.serverUrl.isBlank() ||
            config.username.isBlank() || config.password.isBlank()
        ) return
        val sevenDaysMs = 7L * 24 * 3600 * 1000
        if (System.currentTimeMillis() - webDavPrefs.lastAutoBackup < sevenDaysMs) return
        appScope.launch {
            val result = WebDavManager(storage).backup(config)
            if (result.isSuccess) {
                webDavPrefs.lastAutoBackup = System.currentTimeMillis()
            }
        }
    }
}
