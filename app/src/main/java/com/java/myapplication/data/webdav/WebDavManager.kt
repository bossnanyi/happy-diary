package com.java.myapplication.data.webdav

import com.java.myapplication.data.backup.BackupCodec
import com.java.myapplication.data.storage.JsonStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * WebDAV 备份/恢复。
 *
 * v4.0 修复旧版问题：
 * - 尊重用户填写的完整服务器地址（协议/主机/端口/路径），不再强制改写到坚果云主机；
 *   旧版填任何地址实际都连 dav.jianguoyun.com，换服务商必然失败。
 * - 仅允许 https（本地局域网地址除外需用户自行评估，这里一律要求 https 防凭据明文传输）。
 * - 恢复前先完整校验备份，校验通过才替换数据；替换前由调用方做本地快照。
 * - 错误信息简洁可读，不再输出 DNS 诊断串。
 */
class WebDavManager(private val storage: JsonStorage) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    /** 解析并校验配置，返回备份文件 URL；配置不合法抛 IllegalArgumentException（中文提示）。 */
    internal fun targetUrl(config: WebDavConfig): HttpUrl {
        val raw = config.serverUrl.trim().ifBlank { "https://dav.jianguoyun.com/dav/" }
        val base = raw.toHttpUrlOrNull()
            ?: throw IllegalArgumentException("服务器地址格式不正确，请填写完整地址，如 https://dav.jianguoyun.com/dav/")
        require(base.isHttps) { "为保护账号密码，服务器地址必须以 https:// 开头" }
        require(config.username.isNotBlank()) { "请填写账号" }
        require(config.password.isNotBlank()) { "请填写应用密码" }
        val builder = base.newBuilder()
        // 保留用户路径（如 /dav/），逐段追加备份目录与文件名（自动 URL 编码）
        config.folder.trim().trim('/').split('/')
            .filter { it.isNotBlank() }
            .forEach { builder.addPathSegment(it) }
        builder.addPathSegment(config.backupFileName.trim().ifBlank { "happy_backup.json" })
        return builder.build()
    }

    private fun request(config: WebDavConfig, url: HttpUrl): Request.Builder =
        Request.Builder()
            .url(url)
            .header("Authorization", Credentials.basic(config.username.trim(), config.password))

    /** 逐级 MKCOL 建目录；405/301 视为已存在。坚果云要求目录预先存在时给出明确提示。 */
    /**
     * 只对用户填写的备份目录逐级 MKCOL。服务器地址自带的路径（如坚果云的 /dav）
     * 原样保留，绝不能对它发 MKCOL——坚果云会回 403，曾被误判成密码错误（v4.1 修复）。
     */
    private fun ensureFolder(config: WebDavConfig) {
        val base = config.serverUrl.trim().ifBlank { "https://dav.jianguoyun.com/dav/" }
            .toHttpUrlOrNull() ?: return
        val segments = config.folder.trim().trim('/').split('/').filter { it.isNotBlank() }
        if (segments.isEmpty()) return
        var url = base
        for (segment in segments) {
            url = url.newBuilder().addPathSegment(segment).build()
            val code = runCatching {
                client.newCall(request(config, url).method("MKCOL", null).build())
                    .execute().use { it.code }
            }.getOrDefault(-1)
            if (code == 401) throw IOException("账号或应用密码不正确（HTTP 401）")
            // 201=创建成功；200/405=已存在；其它交给 PUT 报真实错误
        }
    }

    suspend fun backup(config: WebDavConfig): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val url = targetUrl(config)
            val data = storage.snapshot()
            val json = BackupCodec.encode(data)
            ensureFolder(config)
            client.newCall(
                request(config, url)
                    .header("Content-Type", "application/json; charset=utf-8")
                    .put(json.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()
            ).execute().use { resp ->
                when {
                    resp.isSuccessful ->
                        "备份成功：${data.habits.size} 个项目、${data.records.size} 条记录"
                    resp.code == 401 || resp.code == 403 ->
                        throw IOException("账号或应用密码不正确（HTTP ${resp.code}）")
                    resp.code == 404 || resp.code == 409 ->
                        throw IOException("备份目录不存在。坚果云需先在网页端建好「${config.folder.ifBlank { "happy" }}」文件夹再备份")
                    else -> throw IOException("备份失败（HTTP ${resp.code}）")
                }
            }
        }
    }

    /** 下载并校验备份；不直接写数据，返回解析结果供调用方确认后替换。 */
    suspend fun download(config: WebDavConfig): Result<BackupData> = withContext(Dispatchers.IO) {
        runCatching {
            val url = targetUrl(config)
            val json = client.newCall(request(config, url).get().build()).execute().use { resp ->
                when {
                    resp.isSuccessful -> resp.body?.string()
                        ?: throw IOException("远程备份内容为空")
                    resp.code == 401 || resp.code == 403 ->
                        throw IOException("账号或应用密码不正确（HTTP ${resp.code}）")
                    resp.code == 404 ->
                        throw IOException("远程还没有备份文件，请先备份一次")
                    else -> throw IOException("下载失败（HTTP ${resp.code}）")
                }
            }
            BackupCodec.parseAndValidate(json).getOrThrow()
        }
    }

    suspend fun remoteInfo(config: WebDavConfig): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val url = targetUrl(config)
            client.newCall(request(config, url).head().build()).execute().use { resp ->
                when {
                    resp.isSuccessful -> {
                        val sizeKb = (resp.header("Content-Length")?.toLongOrNull() ?: 0) / 1024
                        val modified = resp.header("Last-Modified") ?: "未知"
                        "远程已有备份（约 $sizeKb KB）\n最后修改：$modified"
                    }
                    resp.code == 404 -> throw IOException("远程还没有备份文件")
                    resp.code == 401 || resp.code == 403 ->
                        throw IOException("账号或应用密码不正确（HTTP ${resp.code}）")
                    else -> throw IOException("检查失败（HTTP ${resp.code}）")
                }
            }
        }
    }

    companion object {
        fun describe(data: BackupData): String {
            val time = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
                .format(Date(data.exportTime))
            return "${data.habits.size} 个项目、${data.records.size} 条记录、${data.checkIns.size} 天签到\n备份时间：$time"
        }
    }
}
