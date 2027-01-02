package com.frostfall.snow.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.frostfall.snow.BuildConfig
import com.frostfall.snow.data.ConfigStore
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 应用内反馈提交：不跳转邮件应用，也不在界面展示任何收件地址。
 *
 * 文字与截图直接发到项目自建的反馈接口（Cloudflare Worker，见仓库 worker/），
 * 接口地址从 feedback.json 读取，换地址不需要重新打包。
 */
object FeedbackService {

    private const val CONFIG_URL =
        "https://raw.githubusercontent.com/cuvyifu-ux/Frostfall/main/feedback.json"

    /** 直连不通时的公共加速前缀。 */
    private val CONFIG_PREFIXES = listOf("", "https://ghfast.top/", "https://gh-proxy.com/")

    private const val FILE = "frostfall_feedback"
    private const val KEY_ANONYMOUS_ID = "anonymous_id"
    private const val KEY_ENDPOINT = "endpoint"
    private const val KEY_ENDPOINT_AT = "endpoint_at"
    private const val CONFIG_TTL_MS = 24L * 60L * 60L * 1000L

    private const val MAX_IMAGE_BYTES = 8L * 1024L * 1024L
    private const val MAX_IMAGE_EDGE = 1600

    sealed interface Result {
        data object Success : Result

        data class Failure(val message: String) : Result
    }

    private data class UploadImage(
        val filename: String,
        val mimeType: String,
        val bytes: ByteArray,
    )

    private fun prefs(context: Context) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** 稳定的匿名编号，仅用于后台关联同一次安装的问题，不在界面展示。 */
    private fun anonymousId(context: Context): String {
        val store = prefs(context)
        store.getString(KEY_ANONYMOUS_ID, null)?.takeIf { it.isNotBlank() }?.let { return it }
        val alphabet = "abcdefghijkmnpqrstuvwxyz23456789"
        val random = java.security.SecureRandom()
        val id = buildString {
            repeat(10) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
        store.edit().putString(KEY_ANONYMOUS_ID, id).apply()
        return id
    }

    /** 读取反馈接口地址：命中缓存就直接用，没有缓存或过期才去仓库里取。 */
    private fun endpoint(context: Context): String? {
        val store = prefs(context)
        val cached = store.getString(KEY_ENDPOINT, "").orEmpty()
        val cachedAt = store.getLong(KEY_ENDPOINT_AT, 0L)
        val fresh = System.currentTimeMillis() - cachedAt < CONFIG_TTL_MS
        if (cached.isNotBlank() && fresh) return cached

        for (prefix in CONFIG_PREFIXES) {
            val body = runCatching { getText(prefix + CONFIG_URL) }.getOrNull() ?: continue
            val value = runCatching {
                org.json.JSONObject(body).optString("endpoint")
            }.getOrNull().orEmpty().trim().trimEnd('/')
            store.edit()
                .putString(KEY_ENDPOINT, value)
                .putLong(KEY_ENDPOINT_AT, System.currentTimeMillis())
                .apply()
            return value.ifBlank { null }
        }
        return cached.ifBlank { null }
    }

    private fun getText(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 12_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Frostfall/${BuildConfig.VERSION_NAME}")
        }
        try {
            if (conn.responseCode !in 200..299) return ""
            return conn.inputStream.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun submit(
        context: Context,
        userMessage: String,
        contact: String,
        images: List<Uri> = emptyList(),
        includeDiagnostics: Boolean = true,
    ): Result = withContextIo {
        val base = endpoint(context)
            ?: return@withContextIo Result.Failure("反馈通道尚未启用，请稍后再试。")

        val preparedImages = images.mapNotNull { prepareImage(context, it) }
        if (images.isNotEmpty() && preparedImages.isEmpty()) {
            return@withContextIo Result.Failure("图片读取失败，请重新选择截图后再提交。")
        }

        val message = buildMessage(context, userMessage.trim(), includeDiagnostics, preparedImages.size)
        val fields = LinkedHashMap<String, String>()
        fields["message"] = message
        fields["feedback_id"] = anonymousId(context)
        fields["version"] = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
        fields["system"] = runCatching { DeviceUi.valueOf(AppPrefs.deviceUi(context)) }
            .getOrDefault(DeviceInfo.snapshot().suggested).label
        contact.trim().takeIf { it.isNotEmpty() }?.let { fields["contact"] = it }

        post(base + "/api/feedback", fields, preparedImages)
    }

    private fun post(
        url: String,
        fields: Map<String, String>,
        images: List<UploadImage>,
    ): Result {
        val boundary = "----FrostfallFeedback${System.currentTimeMillis()}"
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Frostfall/${BuildConfig.VERSION_NAME}")
        }

        try {
            connection.outputStream.use { output ->
                fields.forEach { (name, value) ->
                    output.write("--$boundary\r\n".toByteArray(Charsets.UTF_8))
                    output.write(
                        ("Content-Disposition: form-data; name=\"$name\"\r\n\r\n")
                            .toByteArray(Charsets.UTF_8),
                    )
                    output.write(value.toByteArray(Charsets.UTF_8))
                    output.write("\r\n".toByteArray(Charsets.UTF_8))
                }
                images.forEach { image ->
                    output.write("--$boundary\r\n".toByteArray(Charsets.UTF_8))
                    output.write(
                        ("Content-Disposition: form-data; name=\"attachments[]\"; " +
                            "filename=\"${image.filename}\"\r\n")
                            .toByteArray(Charsets.UTF_8),
                    )
                    output.write(
                        ("Content-Type: ${image.mimeType}\r\n\r\n").toByteArray(Charsets.UTF_8),
                    )
                    output.write(image.bytes)
                    output.write("\r\n".toByteArray(Charsets.UTF_8))
                }
                output.write("--$boundary--\r\n".toByteArray(Charsets.UTF_8))
            }

            val code = connection.responseCode
            val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.let { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                }
                .orEmpty()

            if (code in 200..299) return Result.Success
            return Result.Failure(humanizeError(body, code))
        } catch (e: Exception) {
            return when (e) {
                is java.net.UnknownHostException,
                is java.net.SocketTimeoutException,
                is java.net.ConnectException ->
                    Result.Failure("无法连接反馈服务，请检查网络后重试。")

                else -> Result.Failure("提交失败，请稍后重试。")
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun prepareImage(context: Context, uri: Uri): UploadImage? {
        if (uri.scheme != "content" && uri.scheme != "file") return null
        val resolver = context.contentResolver
        val displayName = queryDisplayName(context, uri)
        val original = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        if (original.size > MAX_IMAGE_BYTES) return null

        val decoded = runCatching { BitmapFactory.decodeByteArray(original, 0, original.size) }
            .getOrNull()

        val bytes = if (decoded != null) {
            val sample = calculateInSampleSize(decoded.width, decoded.height)
            val sampled = if (sample > 1) {
                BitmapFactory.decodeByteArray(
                    original,
                    0,
                    original.size,
                    BitmapFactory.Options().apply { inSampleSize = sample },
                ) ?: decoded
            } else {
                decoded
            }
            val output = ByteArrayOutputStream()
            sampled.compress(Bitmap.CompressFormat.JPEG, 82, output)
            val compressed = output.toByteArray()
            if (compressed.isNotEmpty()) compressed else original
        } else {
            original
        }

        if (bytes.isEmpty() || bytes.size > MAX_IMAGE_BYTES) return null
        val safeName = displayName
            .substringAfterLast('/')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(60)
            .ifBlank { "screenshot.jpg" }
            .let { if (it.lowercase(Locale.ROOT).endsWith(".jpg")) it else "$it.jpg" }
        return UploadImage(safeName, "image/jpeg", bytes)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String {
        if (uri.scheme != "content") return uri.lastPathSegment.orEmpty()
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        }.getOrNull().orEmpty()
    }

    private fun calculateInSampleSize(width: Int, height: Int): Int {
        var sample = 1
        while (width / sample > MAX_IMAGE_EDGE * 2 || height / sample > MAX_IMAGE_EDGE * 2) {
            sample *= 2
        }
        return sample
    }

    private fun buildMessage(
        context: Context,
        userMessage: String,
        includeDiagnostics: Boolean,
        imageCount: Int,
    ): String {
        val attachmentLine = if (imageCount > 0) "截图附件：$imageCount 张（已自动压缩）\n" else ""
        if (!includeDiagnostics) {
            return userMessage + if (attachmentLine.isNotBlank()) "\n$attachmentLine" else ""
        }

        val snapshot = DeviceInfo.snapshot()
        val ui = runCatching { DeviceUi.valueOf(AppPrefs.deviceUi(context)) }
            .getOrDefault(snapshot.suggested)
        val config = runCatching { ConfigStore.load(context) }.getOrNull()
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(Date())

        return buildString {
            appendLine(userMessage)
            if (attachmentLine.isNotBlank()) {
                appendLine()
                append(attachmentLine.trimEnd())
            }
            appendLine()
            appendLine("—— 自动诊断信息 ——")
            appendLine("版本：${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("系统：${ui.label} · ${snapshot.brand}")
            appendLine("机型：${snapshot.model}")
            appendLine("Android：${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("ABI：${Build.SUPPORTED_ABIS.firstOrNull() ?: "未知"}")
            if (config != null) {
                appendLine("模块：桌面 ${onOff(config.homeScreen)} · 锁屏 ${onOff(config.lockScreen)}")
            }
            appendLine("时间：$time")
        }
    }

    private fun humanizeError(body: String, code: Int): String = when {
        body.contains("message_too_short") -> "请至少填写 5 个字的问题描述。"
        body.contains("attachments_too_large") || code == 413 ->
            "截图总大小超过限制，请减少图片数量后再提交。"
        code == 401 || code == 403 -> "反馈通道未授权，请联系开发者检查接口配置。"
        code == 404 -> "反馈接口地址已失效，请稍后再试。"
        code == 429 -> "提交过于频繁，请稍后再试。"
        code in 500..599 -> "反馈服务暂时不可用，请稍后再试。"
        else -> "提交失败（$code），请稍后重试。"
    }

    private fun onOff(value: Boolean): String = if (value) "ON" else "OFF"
}

private suspend fun <T> withContextIo(block: () -> T): T =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { block() }
