package com.frostfall.snow.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.frostfall.snow.BuildConfig
import com.frostfall.snow.data.ConfigStore
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 应用内反馈提交：不跳转邮件应用，也不在界面展示收件地址或匿名身份。
 *
 * 收件地址只作为表单服务的路由配置存在；真实邮件由服务端中转。
 * 注意：客户端 APK 仍可被逆向，因此这里只能避免普通用户在界面上看到地址，
 * 不能把收件地址对逆向分析完全隐藏。要彻底隐藏，需要自建反馈接口。
 */
object FeedbackService {

    /** 表单中转服务的收件路由；不允许出现在任何界面文案中。 */
    private const val INBOX = "1906507040@qq.com"

    /** 主域在部分网络下无法解析，官方同构域名作为备用入口。 */
    private val ENDPOINTS = listOf(
        "https://formsubmit.io/ajax/",
        "https://formsubmit.co/ajax/",
    )

    private const val FILE = "frostfall_feedback"
    private const val KEY_ANONYMOUS_ID = "anonymous_id"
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

    /** 稳定的匿名反馈编号，仅用于服务端关联同一次安装的问题，不在界面展示。 */
    private fun anonymousId(context: Context): String {
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        prefs.getString(KEY_ANONYMOUS_ID, null)?.takeIf { it.isNotBlank() }?.let { return it }
        val alphabet = "abcdefghijkmnpqrstuvwxyz23456789"
        val random = java.security.SecureRandom()
        val id = buildString {
            repeat(10) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
        prefs.edit().putString(KEY_ANONYMOUS_ID, id).apply()
        return id
    }

    suspend fun submit(
        context: Context,
        userMessage: String,
        contact: String,
        images: List<Uri> = emptyList(),
        includeDiagnostics: Boolean = true,
    ): Result = withContextIo {
        val preparedImages = images.mapNotNull { prepareImage(context, it) }
        if (images.isNotEmpty() && preparedImages.isEmpty()) {
            return@withContextIo Result.Failure("图片读取失败，请重新选择截图后再提交。")
        }

        val message = buildMessage(context, userMessage.trim(), includeDiagnostics, preparedImages.size)
        val fields = LinkedHashMap<String, String>()
        fields["_subject"] = "霜落 ${BuildConfig.VERSION_NAME} 问题反馈"
        fields["_template"] = "table"
        fields["_captcha"] = "false"
        fields["message"] = message
        fields["feedback_id"] = anonymousId(context)

        val trimmedContact = contact.trim()
        // 未填写联系方式时使用固定的匿名反馈身份作为回复地址；
        // 该地址只存在于提交数据中，不会显示在应用界面。
        fields["_replyto"] = trimmedContact.ifBlank {
            "${anonymousId(context)}@anon.frostfall"
        }
        if (trimmedContact.isNotEmpty()) {
            fields["contact"] = trimmedContact
        }

        var lastException: Exception? = null
        for (endpoint in ENDPOINTS) {
            try {
                return@withContextIo postOnce(endpoint, fields, preparedImages)
            } catch (e: RetryableHttpException) {
                lastException = e
            } catch (e: IOException) {
                lastException = e
            }
        }
        networkErrorMessage(lastException)
    }

    private fun postOnce(
        endpoint: String,
        fields: Map<String, String>,
        images: List<UploadImage>,
    ): Result {
        val encodedInbox = URLEncoder.encode(INBOX, "UTF-8")
        val boundary = "----FrostfallFeedback${System.currentTimeMillis()}" +
            java.security.SecureRandom().nextInt(1_000_000)
        val connection = (URL(endpoint + encodedInbox).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 45_000
            doOutput = true
            setRequestProperty(
                "Content-Type",
                "multipart/form-data; boundary=$boundary",
            )
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Frostfall/${BuildConfig.VERSION_NAME}")
        }

        try {
            connection.outputStream.use { output ->
                fields.forEach { (name, value) ->
                    output.write("--$boundary\r\n".toByteArray(Charsets.UTF_8))
                    output.write(
                        "Content-Disposition: form-data; name=\"$name\"\r\n\r\n".toByteArray(Charsets.UTF_8),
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
                        ("Content-Type: ${image.mimeType}\r\n\r\n")
                            .toByteArray(Charsets.UTF_8),
                    )
                    output.write(image.bytes)
                    output.write("\r\n".toByteArray(Charsets.UTF_8))
                }
                output.write("--$boundary--\r\n".toByteArray(Charsets.UTF_8))
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            }.orEmpty()

            if (code == 429 || code in 500..599) {
                throw RetryableHttpException(code)
            }
            if (code !in 200..299) {
                return Result.Failure(humanizeError(response, code))
            }

            val json = runCatching { JSONObject(response) }.getOrNull()
            val successValue = json?.opt("success")
            val accepted = when (successValue) {
                is Boolean -> successValue
                is String -> successValue.equals("true", ignoreCase = true)
                else -> code in 200..299
            }
            return if (accepted) {
                Result.Success
            } else {
                Result.Failure(humanizeError(response, code))
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun prepareImage(context: Context, uri: Uri): UploadImage? {
        if (uri.scheme != "content" && uri.scheme != "file") return null
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri)?.takeIf { it.startsWith("image/") }
            ?: "image/jpeg"
        val displayName = queryDisplayName(context, uri)
        val original = resolver.openInputStream(uri)?.use { input ->
            input.readBytes()
        } ?: return null
        if (original.size > MAX_IMAGE_BYTES) return null

        val decoded = runCatching {
            BitmapFactory.decodeByteArray(original, 0, original.size)
        }.getOrNull()

        val bytes = if (decoded != null) {
            val sample = calculateInSampleSize(decoded.width, decoded.height)
            val sampled = if (sample > 1) {
                val options = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeByteArray(original, 0, original.size, options) ?: decoded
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
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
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
        val attachmentLine = if (imageCount > 0) {
            "截图附件：$imageCount 张（已自动压缩）\n"
        } else {
            ""
        }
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

    private fun humanizeError(raw: String, code: Int): String {
        val lower = raw.lowercase(Locale.ROOT)
        return when {
            lower.contains("activation") || lower.contains("confirm") ||
                lower.contains("verify") ->
                "反馈通道尚未完成首次确认，请联系开发者完成表单激活后再提交。"

            code == 413 ->
                "截图总大小超过限制，请减少图片数量或压缩后再提交。"

            code == 429 || lower.contains("rate") || lower.contains("limit") ->
                "提交过于频繁，请稍后再试。"

            code in 500..599 ->
                "反馈服务暂时不可用，请稍后再试。"

            raw.isNotBlank() ->
                "提交失败（$code），请稍后重试。"

            else -> "提交失败（$code），请检查网络后重试。"
        }
    }

    private fun networkErrorMessage(e: Exception?): Result.Failure {
        val message = when (e) {
            is java.net.UnknownHostException,
            is java.net.SocketTimeoutException,
            is java.net.ConnectException,
            is java.net.NoRouteToHostException ->
                "无法连接反馈服务，请检查网络后重试。"

            else -> "提交失败，请稍后重试。"
        }
        return Result.Failure(message)
    }

    private fun onOff(value: Boolean): String = if (value) "ON" else "OFF"

    private class RetryableHttpException(val code: Int) : IOException("retryable http $code")
}

private suspend fun <T> withContextIo(block: () -> T): T =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { block() }
