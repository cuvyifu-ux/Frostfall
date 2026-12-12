package com.frostfall.snow.data

import android.content.Context
import android.net.Uri

/** 被注入的 SystemUI / 桌面进程用 ContentProvider.call 回写存活心跳。 */
object ModuleHeartbeat {
    private const val AUTHORITY = "com.frostfall.snow.provider"
    private val URI: Uri = Uri.parse("content://$AUTHORITY/heartbeat")
    private var lastReportAt = 0L

    fun report(context: Context) {
        val now = System.currentTimeMillis()
        if (now - lastReportAt < 5_000L) return
        lastReportAt = now
        runCatching {
            context.contentResolver.call(URI, "heartbeat", null, null)
        }
    }
}
