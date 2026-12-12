package com.frostfall.snow.data

import android.content.ContentResolver
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import java.io.File

/**
 * Hook 侧配置读取：优先走 ContentProvider，失败时退化为直接读文件（部分系统允许）。
 * 同时注册 ContentObserver，模块内改动可在不重启进程的情况下即时生效。
 */
object ConfigClient {
    private const val AUTHORITY = "com.frostfall.snow.provider"
    val CONFIG_URI: Uri = Uri.parse("content://$AUTHORITY/config")

    private var cached: SnowConfig? = null
    private var cachedAt = 0L

    fun load(context: Context, force: Boolean = false): SnowConfig {
        val now = System.currentTimeMillis()
        if (!force && cached != null && now - cachedAt < 1500L) return cached!!
        val config = readFromProvider(context) ?: readFromFile(context) ?: SnowConfig.DEFAULT.copy(enabled = false)
        cached = config
        cachedAt = now
        return config
    }

    private fun readFromProvider(context: Context): SnowConfig? = runCatching {
        context.contentResolver.query(CONFIG_URI, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) SnowConfig.fromJson(cursor.getString(0)) else null
        }
    }.getOrNull()?.takeIf { it.revision >= 0 }

    private fun readFromFile(context: Context): SnowConfig? = runCatching {
        val file = File("/data/data/com.frostfall.snow/files/config.json")
        if (file.exists() && file.canRead()) SnowConfig.fromJson(file.readText()) else null
    }.getOrNull()

    fun watch(context: Context, onChange: () -> Unit): ContentObserver? {
        return runCatching {
            val resolver: ContentResolver = context.contentResolver
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean, uri: Uri?) {
                    cached = null
                    onChange()
                }
            }
            resolver.registerContentObserver(CONFIG_URI, true, observer)
            observer
        }.getOrNull()
    }

    fun imageUri(name: String): Uri = Uri.parse("content://$AUTHORITY/image/$name")
}
