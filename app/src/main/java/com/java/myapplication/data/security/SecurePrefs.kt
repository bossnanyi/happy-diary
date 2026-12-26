package com.java.myapplication.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * WebDAV 应用密码加密存储：Android KeyStore 中的 AES-256-GCM 密钥加密，
 * SharedPreferences 里只存密文（前缀 enc:v1:）。旧版明文密码在首次读取时自动迁移加密。
 * 密钥不出设备，云备份/换机后密码不可解密 —— 需重新填写（设置页已提示）。
 */
object SecurePrefs {
    private const val ALIAS = "happy_webdav_password"
    private const val PREFIX = "enc:v1:"

    fun encrypt(plain: String): String {
        if (plain.isEmpty()) return ""
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = cipher.iv
        val cipherText = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return PREFIX + Base64.encodeToString(iv, Base64.NO_WRAP) +
            ":" + Base64.encodeToString(cipherText, Base64.NO_WRAP)
    }

    /** 返回明文；旧版明文原样返回（由调用方回写加密）；解密失败返回空串。 */
    fun decrypt(stored: String?): String {
        if (stored.isNullOrEmpty()) return ""
        if (!stored.startsWith(PREFIX)) return stored
        return runCatching {
            val parts = stored.removePrefix(PREFIX).split(":")
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherText = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8)
        }.getOrDefault("")
    }

    fun isEncrypted(stored: String?): Boolean = stored?.startsWith(PREFIX) == true

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }
}

/** WebDAV 配置读写（偏好名/键名与 v3.x 一致，仅 password 改为加密存储）。 */
class WebDavPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("webdav", Context.MODE_PRIVATE)

    fun load(): com.java.myapplication.data.webdav.WebDavConfig {
        val storedPassword = prefs.getString("password", "") ?: ""
        val password = SecurePrefs.decrypt(storedPassword)
        if (password.isNotEmpty() && !SecurePrefs.isEncrypted(storedPassword)) {
            // 旧版明文迁移
            prefs.edit().putString("password", SecurePrefs.encrypt(password)).apply()
        }
        return com.java.myapplication.data.webdav.WebDavConfig(
            serverUrl = prefs.getString("serverUrl", "") ?: "",
            username = prefs.getString("username", "") ?: "",
            password = password,
            backupFileName = prefs.getString("backupFileName", "happy_backup.json") ?: "happy_backup.json",
            folder = prefs.getString("folder", "happy") ?: "happy",
            autoSync = prefs.getBoolean("autoSync", false)
        )
    }

    fun save(config: com.java.myapplication.data.webdav.WebDavConfig) {
        prefs.edit()
            .putString("serverUrl", config.serverUrl.trim())
            .putString("username", config.username.trim())
            .putString("password", SecurePrefs.encrypt(config.password))
            .putString("backupFileName", config.backupFileName.trim().ifBlank { "happy_backup.json" })
            .putString("folder", config.folder.trim().trim('/'))
            .putBoolean("autoSync", config.autoSync)
            .apply()
    }

    var lastAutoBackup: Long
        get() = prefs.getLong("lastAutoBackup", 0L)
        set(value) { prefs.edit().putLong("lastAutoBackup", value).apply() }
}
