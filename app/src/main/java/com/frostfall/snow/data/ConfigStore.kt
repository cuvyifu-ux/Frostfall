package com.frostfall.snow.data

import android.content.Context
import android.net.Uri
import java.io.File

/**
 * 模块 App 侧配置仓库：配置文件放在私有目录，由 SnowProvider 以只读方式暴露给
 * SystemUI / 桌面进程；写入后 notifyChange，被 Hook 的进程可以即时收到更新。
 */
object ConfigStore {
    /** 跟随实际包名：正式包 com.frostfall.snow.provider，预览包 com.frostfall.snow.preview.provider。 */
    fun authority(context: Context): String = "${context.packageName}.provider"
    fun configUri(context: Context): Uri = Uri.parse("content://${authority(context)}/config")

    private const val FILE_NAME = "config.json"

    fun configFile(context: Context): File = File(context.filesDir, FILE_NAME)

    fun imagesDir(context: Context): File = File(context.filesDir, "snow_images").apply { if (!exists()) mkdirs() }

    fun load(context: Context): SnowConfig {
        val file = configFile(context)
        val raw = runCatching { if (file.exists()) file.readText() else null }.getOrNull()
        return SnowConfig.fromJson(raw)
    }

    fun save(context: Context, config: SnowConfig): SnowConfig {
        val live = config.sanitized()
        runCatching {
            val file = configFile(context)
            val tmp = File(file.parentFile, "$FILE_NAME.tmp")
            tmp.writeText(live.toJson())
            if (!tmp.renameTo(file)) {
                file.writeText(live.toJson())
                tmp.delete()
            }
        }
        runCatching { context.contentResolver.notifyChange(configUri(context), null) }
        return live
    }

    fun addImage(context: Context, source: Uri): String? = runCatching {
        val dir = imagesDir(context)
        val name = "flake_${System.currentTimeMillis()}_${(0..999).random()}.img"
        val target = File(dir, name)
        context.contentResolver.openInputStream(source)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        if (target.length() <= 0L) {
            target.delete()
            return null
        }
        name
    }.getOrNull()

    fun deleteImage(context: Context, name: String) {
        runCatching { File(imagesDir(context), name).delete() }
    }
}
