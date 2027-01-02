package com.frostfall.snow.ui

import android.content.Context
import android.os.Build
import android.view.WindowManager
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

enum class DeviceUi(
    val label: String,
    val family: String,
    val available: Boolean,
) {
    HYPEROS("HyperOS", "小米 / Redmi", true),
    COLOROS("ColorOS", "一加 / OPPO", true),
    ORANGEOS("OrangeOS", "vivo / iQOO · OriginOS", true),
}

data class DeviceSnapshot(
    val model: String,
    val brand: String,
    val suggested: DeviceUi,
)

/**
 * 按 KernelSU 管理器的方式读系统属性：优先 ro.product.marketname，
 * 再退到 ro.product.model，最后才用 Build.MODEL。
 */
object RefreshInfo {
    fun maxHz(context: Context): Int = runCatching {
        val wm = context.getSystemService(WindowManager::class.java)
        wm.defaultDisplay.supportedModes.maxOfOrNull { it.refreshRate }?.roundToInt() ?: 60
    }.getOrDefault(60)

    /** 90 优先；屏幕或 CPU 撑不住就回 60。 */
    fun recommended(context: Context): Int {
        val max = maxHz(context)
        val cores = Runtime.getRuntime().availableProcessors()
        return if (max >= 90 && cores >= 6) 90 else 60
    }
}

object DeviceInfo {
    @Volatile
    private var cached: DeviceSnapshot? = null

    private fun prop(key: String): String = runCatching {
        val p = ProcessBuilder("getprop", key).redirectErrorStream(true).start()
        if (!p.waitFor(1, TimeUnit.SECONDS)) {
            p.destroyForcibly()
            return@runCatching ""
        }
        p.inputStream.bufferedReader().use { it.readText() }.trim()
    }.getOrDefault("")

    fun snapshot(): DeviceSnapshot {
        cached?.let { return it }
        return synchronized(this) {
            cached ?: buildSnapshot().also { cached = it }
        }
    }

    private fun buildSnapshot(): DeviceSnapshot {
        val market = prop("ro.product.marketname")
        val modelProp = prop("ro.product.model")
        val model = market.ifBlank { modelProp.ifBlank { Build.MODEL }.ifBlank { "未知设备" } }
        val brand = Build.BRAND.ifBlank { Build.MANUFACTURER }.ifBlank { "Android" }
            .replaceFirstChar { it.uppercase() }
        val hay = listOf(
            Build.MANUFACTURER, Build.BRAND, model,
            prop("ro.product.brand"), prop("ro.miui.ui.version.name"),
            prop("ro.build.version.oplusrom"), prop("ro.vivo.os.version"),
        ).joinToString(" ").lowercase()
        val suggested = when {
            hay.contains("vivo") || hay.contains("iqoo") -> DeviceUi.ORANGEOS
            hay.contains("oneplus") || hay.contains("oppo") || hay.contains("realme") ->
                DeviceUi.COLOROS
            else -> DeviceUi.HYPEROS
        }
        return DeviceSnapshot(model = model, brand = brand, suggested = suggested)
    }
}
