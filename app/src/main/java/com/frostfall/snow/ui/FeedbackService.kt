package com.frostfall.snow.ui

import android.content.Context
import android.os.Build
import com.frostfall.snow.BuildConfig
import com.frostfall.snow.data.ConfigStore
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 应用内反馈提交：不跳转邮件应用，也不在界面展示收件地址或虚拟身份。
 *
 * 收件地址只作为表单服务的路由配置存在；真实邮件由服务端中转。
 * 注意：客户端 APK 仍可被逆向，因此这里只能避免普通用户在界面上看到地址，
 * 不能把收件地址对逆向分析完全隐藏。要彻底隐藏，需要自建反馈接口。
 */
object FeedbackService {

    /** 表单中转服务的收件路由；不允许出现在任何界面文案中。 */
    private const val INBOX = "1906507040@qq.com"
    private const val ENDPOINT = "https://formsubmit.co/ajax/"

    private const val FILE = "frostfall_feedback"
    private const val KEY_ANONYMOUS_ID = "anonymous_id"

    sealed interface Result {
        data object Success : Result

        data class Failure(val message: String) : Result
    }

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
        includeDiagnostics: Boolean = true,
    ): Result = withContextIo {
        val message = buildMessage(context, userMessage.trim(), includeDiagnostics)
        val payload = JSONObject()
            .put("_subject", "霜落 ${BuildConfig.VERSION_NAME} 问题反馈")
            .put("_template", "table")
            .put("_captcha", "false")
            .put("message", message)
            .put("feedback_id", anonymousId(context))

        val trimmedContact = contact.trim()
        // 未填写联系方式时使用固定的匿名反馈身份作为回复地址；
        // 该地址只存在于提交数据中，不会显示在应用界面。
        val replyTo = trimmedContact.ifBlank { "${anonymousId(context)}@anon.frostfall" }
        payload.put("_replyto", replyTo)
        if (trimmedContact.isNotEmpty()) {
            payload.put("contact", trimmedContact)
        }

        val encodedInbox = URLEncoder.encode(INBOX, "UTF-8")
        val connection = (URL(ENDPOINT + encodedInbox).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 30_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Frostfall/${BuildConfig.VERSION_NAME}")
        }

        try {
            connection.outputStream.use { output ->
                output.write(payload.toString().toByteArray(Charsets.UTF_8))
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            }.orEmpty()

            if (code !in 200..299) {
                return@withContextIo Result.Failure(humanizeError(response, code))
            }

            val json = runCatching { JSONObject(response) }.getOrNull()
            val successValue = json?.opt("success")
            val accepted = when (successValue) {
                is Boolean -> successValue
                is String -> successValue.equals("true", ignoreCase = true)
                else -> code in 200..299
            }
            if (accepted) {
                Result.Success
            } else {
                Result.Failure(humanizeError(response, code))
            }
        } catch (e: Exception) {
            Result.Failure(networkErrorMessage(e))
        } finally {
            connection.disconnect()
        }
    }

    private fun buildMessage(
        context: Context,
        userMessage: String,
        includeDiagnostics: Boolean,
    ): String {
        if (!includeDiagnostics) return userMessage

        val snapshot = DeviceInfo.snapshot()
        val ui = runCatching { DeviceUi.valueOf(AppPrefs.deviceUi(context)) }
            .getOrDefault(snapshot.suggested)
        val config = runCatching { ConfigStore.load(context) }.getOrNull()
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(Date())

        return buildString {
            appendLine(userMessage)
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

            code == 429 || lower.contains("rate") || lower.contains("limit") ->
                "提交过于频繁，请稍后再试。"

            code in 500..599 ->
                "反馈服务暂时不可用，请稍后再试。"

            raw.isNotBlank() ->
                "提交失败（$code），请稍后重试。"

            else -> "提交失败（$code），请检查网络后重试。"
        }
    }

    private fun networkErrorMessage(e: Exception): String = when (e) {
        is java.net.UnknownHostException,
        is java.net.SocketTimeoutException,
        is java.net.ConnectException ->
            "无法连接反馈服务，请检查网络后重试。"

        else -> "提交失败，请稍后重试。"
    }

    private fun onOff(value: Boolean): String = if (value) "ON" else "OFF"
}

private suspend fun <T> withContextIo(block: () -> T): T =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { block() }
