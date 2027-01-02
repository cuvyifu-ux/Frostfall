package com.frostfall.snow.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.frostfall.snow.BuildConfig
import com.frostfall.snow.data.ConfigStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 问题反馈：给每个设备生成一个虚拟邮箱地址，用它作为反馈身份。
 *
 * 收件地址只存在于这段代码里，任何界面、文案、更新日志都不展示，
 * 用户看到的只有自己的虚拟邮箱。
 */
object FeedbackMailer {

    /** 收件地址：只在构造 mailto 时使用，不参与任何 UI 展示。 */
    private const val INBOX = "1906507040@qq.com"

    private const val FILE = "frostfall_feedback"
    private const val KEY_MAILBOX = "mailbox"

    /** 虚拟邮箱：ff-<10 位随机>@anon.frostfall，首次调用时生成并固定下来。 */
    fun mailbox(context: Context): String {
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        prefs.getString(KEY_MAILBOX, null)?.takeIf { it.isNotBlank() }?.let { return it }
        val alphabet = "abcdefghijkmnpqrstuvwxyz23456789"
        val random = java.security.SecureRandom()
        val tag = buildString {
            repeat(10) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
        val generated = "ff-$tag@anon.frostfall"
        prefs.edit().putString(KEY_MAILBOX, generated).apply()
        return generated
    }

    /** 打开邮件客户端，收件人、标题、正文都已经填好，用户只需补充问题描述。 */
    fun send(context: Context): Boolean {
        val subject = "霜落 ${BuildConfig.VERSION_NAME} 问题反馈"
        val body = buildBody(context)
        val uri = Uri.parse(
            "mailto:" + Uri.encode(INBOX) +
                "?subject=" + Uri.encode(subject) +
                "&body=" + Uri.encode(body),
        )
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_EMAIL, arrayOf(INBOX))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }
            .recoverCatching {
                context.startActivity(Intent.createChooser(fallback, "选择邮件应用").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }
            .getOrElse { false }
    }

    private fun buildBody(context: Context): String {
        val snapshot = DeviceInfo.snapshot()
        val ui = runCatching { DeviceUi.valueOf(AppPrefs.deviceUi(context)) }
            .getOrDefault(snapshot.suggested)
        val config = runCatching { ConfigStore.load(context) }.getOrNull()
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(Date())
        return buildString {
            appendLine("—— 以下信息由霜落自动填写，请勿删除 ——")
            appendLine("虚拟邮箱：${mailbox(context)}")
            appendLine("版本：${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("系统：${ui.label} · ${snapshot.brand}")
            appendLine("机型：${snapshot.model}")
            appendLine("Android：${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("ABI：${Build.SUPPORTED_ABIS.firstOrNull() ?: "未知"}")
            if (config != null) {
                appendLine("模块：桌面 ${onOff(config.homeScreen)} · 锁屏 ${onOff(config.lockScreen)}")
            }
            appendLine("时间：$time")
            appendLine()
            appendLine("—— 请在这里描述问题 ——")
            appendLine("1. 出现问题的界面：")
            appendLine("2. 操作步骤：")
            appendLine("3. 期望结果 / 实际结果：")
            appendLine("4. 是否可复现：")
        }
    }

    private fun onOff(value: Boolean): String = if (value) "ON" else "OFF"
}
