package com.frostfall.snow.provider

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Binder
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.os.Process
import com.frostfall.snow.data.ConfigStore
import com.frostfall.snow.ui.AppPrefs
import java.io.File

/**
 * 只读桥接：把模块配置与用户图片以 content:// 形式提供给 SystemUI / 桌面进程，
 * 避免跨进程直接读取 /data/data 与 SELinux 限制带来的问题。
 */
class SnowProvider : ContentProvider() {

    private val allowedPackages = setOf(
        "com.android.systemui",
        "com.miui.home",
        "com.bbk.launcher2",
        "com.android.launcher3",
        "com.android.launcher",
    )

    override fun onCreate(): Boolean = true

    /** 只允许系统进程、桌面与模块自身读取，避免图片被任意应用抓取。 */
    private fun enforceCaller() {
        val uid = Binder.getCallingUid()
        if (uid == Process.myUid() || uid == Process.SYSTEM_UID) return
        val packages = context?.packageManager?.getPackagesForUid(uid) ?: emptyArray()
        if (packages.any { allowedPackages.contains(it) }) return
        throw SecurityException("Frostfall provider: uid $uid is not allowed")
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        enforceCaller()
        if (method == "heartbeat") {
            val ctx = context ?: return null
            AppPrefs.setModuleHeartbeat(ctx, System.currentTimeMillis())
            return Bundle().apply { putBoolean("ok", true) }
        }
        return null
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        enforceCaller()
        val ctx = context ?: return null
        return when (uri.pathSegments.firstOrNull()) {
            "config" -> {
                val raw = runCatching { ConfigStore.configFile(ctx).readText() }.getOrNull()
                MatrixCursor(arrayOf("json")).apply {
                    addRow(arrayOf(raw ?: ""))
                }
            }
            "images" -> {
                val dir = ConfigStore.imagesDir(ctx)
                MatrixCursor(arrayOf("name", "size")).apply {
                    dir.listFiles()?.sortedBy { it.name }?.forEach { f ->
                        if (f.isFile) addRow(arrayOf<Any>(f.name, f.length()))
                    }
                }
            }
            else -> null
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        enforceCaller()
        val ctx = context ?: return null
        if (uri.pathSegments.firstOrNull() != "image") return null
        val name = uri.lastPathSegment ?: return null
        if (name.contains('/') || name.contains("..")) return null
        val file = File(ConfigStore.imagesDir(ctx), name)
        if (!file.isFile) return null
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun getType(uri: Uri): String = when (uri.pathSegments.firstOrNull()) {
        "config" -> "application/json"
        "image" -> "image/*"
        else -> "application/octet-stream"
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}
