package com.java.myapplication.data.backup

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.java.myapplication.data.storage.JsonStorage
import com.java.myapplication.data.webdav.BackupData
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 本地备份三份保险（与 v3.x 相同位置，旧备份文件可被新版恢复）：
 * 内部目录 / App 外部目录 / 系统 Download 可见文件。
 * 恢复改为“校验通过后全量替换”，并在替换前自动保存一份恢复前快照。
 */
class LocalBackupManager(private val context: Context, private val storage: JsonStorage) {

    private val internalFile = File(context.filesDir, "happy_data/local_backup.json")
    private val snapshotFile = File(context.filesDir, "happy_data/pre_restore_snapshot.json")
    private val externalFile =
        File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "快乐本地备份.json")
    private val downloadFileName = "快乐本地备份.json"

    fun backup(): Result<String> = runCatching {
        val data = storage.snapshot()
        val json = BackupCodec.encode(data)
        internalFile.parentFile?.mkdirs()
        internalFile.writeText(json, Charsets.UTF_8)
        runCatching {
            externalFile.parentFile?.mkdirs()
            externalFile.writeText(json, Charsets.UTF_8)
        }
        val visible = runCatching { saveToDownloads(json) }.getOrDefault("")
        buildString {
            append("本地备份成功：${data.habits.size} 个项目、${data.records.size} 条记录")
            if (visible.isNotBlank()) append("\n文件：$visible")
        }
    }

    /** 读取并校验本地备份，不直接写数据。 */
    fun readBackup(): Result<BackupData> = runCatching {
        val json = readFromDownloads()
            ?: externalFile.takeIf { it.exists() }?.readText(Charsets.UTF_8)
            ?: internalFile.takeIf { it.exists() }?.readText(Charsets.UTF_8)
            ?: throw java.io.IOException("未找到本地备份文件，请先执行一次本地备份")
        BackupCodec.parseAndValidate(json).getOrThrow()
    }

    /** 恢复前快照：任何恢复操作前调用，误恢复可从该文件找回。 */
    fun savePreRestoreSnapshot() {
        runCatching {
            snapshotFile.parentFile?.mkdirs()
            snapshotFile.writeText(BackupCodec.encode(storage.snapshot()), Charsets.UTF_8)
        }
    }

    fun lastBackupInfo(): String {
        val f = if (externalFile.exists()) externalFile else internalFile
        return if (f.exists()) {
            val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.CHINA)
            "上次本地备份：${sdf.format(Date(f.lastModified()))}（${f.length() / 1024} KB）"
        } else "尚未本地备份"
    }

    private fun saveToDownloads(json: String): String {
        if (Build.VERSION.SDK_INT < 29) {
            @Suppress("DEPRECATION")
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val f = File(dir, downloadFileName)
            f.writeText(json, Charsets.UTF_8)
            return f.absolutePath
        }
        val resolver = context.contentResolver
        // 删除旧的同名文件（仅本 App 创建的条目可见/可删）
        resolver.query(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Downloads._ID),
            "${MediaStore.Downloads.DISPLAY_NAME}=?",
            arrayOf(downloadFileName), null
        )?.use { c ->
            while (c.moveToNext()) {
                resolver.delete(
                    Uri.withAppendedPath(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI, c.getLong(0).toString()
                    ), null, null
                )
            }
        }
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, downloadFileName)
            put(MediaStore.Downloads.MIME_TYPE, "application/json")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw java.io.IOException("无法写入下载目录")
        resolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            ?: throw java.io.IOException("无法打开下载目录文件")
        return "Download/$downloadFileName"
    }

    private fun readFromDownloads(): String? {
        if (Build.VERSION.SDK_INT < 29) {
            @Suppress("DEPRECATION")
            val f = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                downloadFileName
            )
            return f.takeIf { it.exists() }?.readText(Charsets.UTF_8)
        }
        val resolver = context.contentResolver
        resolver.query(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Downloads._ID),
            "${MediaStore.Downloads.DISPLAY_NAME}=?",
            arrayOf(downloadFileName), null
        )?.use { c ->
            if (c.moveToFirst()) {
                val uri = Uri.withAppendedPath(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, c.getLong(0).toString()
                )
                resolver.openInputStream(uri)?.use {
                    return it.readBytes().toString(Charsets.UTF_8)
                }
            }
        }
        return null
    }
}
