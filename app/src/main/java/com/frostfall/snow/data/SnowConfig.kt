package com.frostfall.snow.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * 倾斜模式。
 * RANDOM: 每片雪花随机取左/右方向，横向速度按倾角换算。
 * FIXED: 所有雪花沿同一个角度斜落（tiltAngle 为负则向左）。
 * GYRO: 跟随重力方向，机身倾斜时整场雪流转向；可反转。
 */
enum class TiltMode {
    RANDOM,
    FIXED,
    GYRO,
}

data class SnowConfig(
    val enabled: Boolean = true,
    val lockScreen: Boolean = true,
    val homeScreen: Boolean = true,
    val count: Int = 44,
    /** 尺寸倍率：每片基础半径为屏幕短边的 2.4%–6.6%，再乘这个倍率。 */
    val sizeScale: Float = 1.0f,
    /** 速度倍率：基础下落速度为屏高的 4.5%–8.0%/秒，再乘这个倍率。 */
    val speedScale: Float = 1.0f,
    val opacity: Float = 0.9f,
    val tiltMode: TiltMode = TiltMode.RANDOM,
    val tiltAngle: Float = 16f,
    val gyroInvert: Boolean = false,
    val gyroSensitivity: Float = 1.0f,
    val fps: Int = 90,
    val spin: Boolean = true,
    /** 内置素材开关：雪花（六枝雪晶）、四芒星、雪点。至少要留一个。 */
    val showCrystal: Boolean = true,
    val showStar: Boolean = true,
    val showDot: Boolean = true,
    /** 自定义图片是否参与飘落。 */
    val showImage: Boolean = true,
    val images: List<String> = emptyList(),
    /** 自定义图片圆角，按图片短边的比例，0..0.5。0 为直角。 */
    val imageCornerEnabled: Boolean = false,
    val imageCorner: Float = 0f,
    val revision: Int = 0,
) {
    fun sanitized(): SnowConfig = copy(
        count = if (count in 20..80) count else 44,
        sizeScale = sizeScale.coerceIn(0.4f, 2.5f),
        speedScale = speedScale.coerceIn(0.2f, 3f),
        opacity = opacity.coerceIn(0.1f, 1f),
        tiltAngle = tiltAngle.coerceIn(-60f, 60f),
        gyroSensitivity = gyroSensitivity.coerceIn(0.2f, 3f),
        fps = fps.coerceIn(30, 240),
        images = images.take(16),
        imageCorner = imageCorner.coerceIn(0f, 0.5f),
    ).let {
        if (!it.showCrystal && !it.showStar && !it.showDot && !it.showImage) {
            it.copy(showCrystal = true)
        } else {
            it
        }
    }

    fun toJson(): String = JSONObject().apply {
        put("enabled", enabled)
        put("lockScreen", lockScreen)
        put("homeScreen", homeScreen)
        put("count", count)
        put("sizeScale", sizeScale.toDouble())
        put("speedScale", speedScale.toDouble())
        put("opacity", opacity.toDouble())
        put("tiltMode", tiltMode.name)
        put("tiltAngle", tiltAngle.toDouble())
        put("gyroInvert", gyroInvert)
        put("gyroSensitivity", gyroSensitivity.toDouble())
        put("fps", fps)
        put("spin", spin)
        put("showCrystal", showCrystal)
        put("showStar", showStar)
        put("showDot", showDot)
        put("showImage", showImage)
        put("images", JSONArray(images))
        put("imageCornerEnabled", imageCornerEnabled)
        put("imageCorner", imageCorner.toDouble())
        put("revision", revision)
    }.toString()

    companion object {
        val DEFAULT = SnowConfig()

        fun fromJson(raw: String?): SnowConfig {
            if (raw.isNullOrBlank()) return DEFAULT
            return runCatching {
                val o = JSONObject(raw)
                val images = o.optJSONArray("images")?.let { arr ->
                    buildList {
                        for (i in 0 until arr.length()) {
                            val name = arr.optString(i, "")
                            if (name.isNotBlank()) add(name)
                        }
                    }
                } ?: emptyList()

                // 兼容 1.0.0：老版本用 dp 绝对值，这里折算成新倍率。
                val legacySizeDp = o.optDouble("sizeDp", Double.NaN)
                val legacySpeedDp = o.optDouble("speedDp", Double.NaN)
                val sizeScale = when {
                    o.has("sizeScale") -> o.optDouble("sizeScale", 1.0)
                    !legacySizeDp.isNaN() -> legacySizeDp / 22.0
                    else -> 1.0
                }
                val speedScale = when {
                    o.has("speedScale") -> o.optDouble("speedScale", 1.0)
                    !legacySpeedDp.isNaN() -> legacySpeedDp / 110.0
                    else -> 1.0
                }

                SnowConfig(
                    enabled = o.optBoolean("enabled", true),
                    lockScreen = o.optBoolean("lockScreen", true),
                    homeScreen = o.optBoolean("homeScreen", true),
                    count = o.optInt("count", 44),
                    sizeScale = sizeScale.toFloat(),
                    speedScale = speedScale.toFloat(),
                    opacity = o.optDouble("opacity", 0.9).toFloat(),
                    tiltMode = runCatching {
                        TiltMode.valueOf(o.optString("tiltMode", TiltMode.RANDOM.name))
                    }.getOrDefault(TiltMode.RANDOM),
                    tiltAngle = o.optDouble("tiltAngle", 16.0).toFloat(),
                    gyroInvert = o.optBoolean("gyroInvert", false),
                    gyroSensitivity = o.optDouble("gyroSensitivity", 1.0).toFloat(),
                    fps = o.optInt("fps", 90),
                    spin = o.optBoolean("spin", true),
                    showCrystal = o.optBoolean("showCrystal", true),
                    showStar = o.optBoolean("showStar", true),
                    showDot = o.optBoolean("showDot", true),
                    showImage = o.optBoolean("showImage", true),
                    images = images,
                    imageCornerEnabled = o.optBoolean("imageCornerEnabled", false),
                    imageCorner = o.optDouble("imageCorner", 0.0).toFloat(),
                    revision = o.optInt("revision", 0),
                )
            }.getOrDefault(DEFAULT).sanitized()
        }
    }
}
