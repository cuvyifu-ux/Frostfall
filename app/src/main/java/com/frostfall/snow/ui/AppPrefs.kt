package com.frostfall.snow.ui

import android.content.Context

/** 模块界面自己的偏好，和雪花配置分开存，避免影响注入进程。 */
object AppPrefs {
    private const val FILE = "frostfall_ui"
    private const val KEY_MONET = "monet"
    private const val KEY_CARD_FONT = "card_font"
    private const val KEY_MODULE_HEARTBEAT = "module_heartbeat"
    private const val KEY_ONBOARDED = "onboarded"
    private const val KEY_DEVICE_UI = "device_ui"
    private const val KEY_PREDICTIVE_BACK = "predictive_back"
    private const val KEY_FLOATING_BAR = "floating_bar"
    private const val KEY_GLASS_BAR = "glass_bar"
    private const val KEY_TITLE_BLUR = "title_blur"
    private const val KEY_BACK_STYLE = "back_style"
    private const val KEY_BACK_SCALE = "back_scale"
    private const val KEY_SWIPE_SWITCH = "swipe_switch"
    private const val KEY_BACKGROUND = "background"
    private const val KEY_UPDATE_URL = "update_url"
    private const val KEY_UPDATE_CHECK_AT = "update_check_at"
    private const val KEY_NOTIFIED_VERSION = "notified_version"

    fun monet(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_MONET, false)

    fun setMonet(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_MONET, enabled).apply()
    }

    fun background(context: Context): AppBackground =
        runCatching {
            // 旧版本存的是 WHITE，统一并到浅色。
            when (val raw = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                .getString(KEY_BACKGROUND, AppBackground.SYSTEM.name)) {
                "WHITE" -> AppBackground.LIGHT
                null -> AppBackground.SYSTEM
                else -> AppBackground.valueOf(raw)
            }
        }.getOrDefault(AppBackground.SYSTEM)

    fun setBackground(context: Context, value: AppBackground) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().putString(KEY_BACKGROUND, value.name).apply()
    }

    fun cardFont(context: Context): Int =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt(KEY_CARD_FONT, 0)

    fun setCardFont(context: Context, index: Int) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putInt(KEY_CARD_FONT, index).apply()
    }

    fun onboarded(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_ONBOARDED, false)

    fun setOnboarded(context: Context, value: Boolean = true) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ONBOARDED, value).apply()
    }

    fun deviceUi(context: Context): String =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(KEY_DEVICE_UI, "") ?: ""

    fun predictiveBack(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_PREDICTIVE_BACK, true)

    fun floatingBar(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_FLOATING_BAR, false)

    fun setFloatingBar(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_FLOATING_BAR, enabled).apply()
    }

    fun glassBar(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_GLASS_BAR, true)

    fun titleBlur(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_TITLE_BLUR, false)

    /** 预测返回样式：0 关闭，1 平移预测，2 窗口预测。只在主题页生效。 */
    fun backStyle(context: Context): Int =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt(KEY_BACK_STYLE, 2)

    fun setBackStyle(context: Context, style: Int) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putInt(KEY_BACK_STYLE, style).apply()
    }

    /** 窗口预测的初始缩放：0.86 / 0.90 / 0.94。 */
    fun backScale(context: Context): Float =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getFloat(KEY_BACK_SCALE, 0.9f)

    fun setBackScale(context: Context, scale: Float) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putFloat(KEY_BACK_SCALE, scale).apply()
    }

    fun setTitleBlur(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_TITLE_BLUR, enabled).apply()
    }

    fun setGlassBar(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_GLASS_BAR, enabled).apply()
    }

    fun swipeSwitch(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY_SWIPE_SWITCH, true)

    fun setSwipeSwitch(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_SWIPE_SWITCH, enabled).apply()
    }

    fun setPredictiveBack(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_PREDICTIVE_BACK, enabled).apply()
    }

    fun setDeviceUi(context: Context, ui: DeviceUi) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().putString(KEY_DEVICE_UI, ui.name).apply()
    }

    fun setModuleHeartbeat(context: Context, at: Long) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().putLong(KEY_MODULE_HEARTBEAT, at).apply()
    }

    fun moduleHeartbeat(context: Context): Long =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getLong(KEY_MODULE_HEARTBEAT, 0L)

    /** 模块注入进程每几秒写一次心跳，用来区分“LSPosed 里没启用”。 */
    fun moduleActive(context: Context, windowMs: Long = 15_000L): Boolean {
        val last = moduleHeartbeat(context)
        val now = System.currentTimeMillis()
        return last > 0L && now - last in 0..windowMs
    }
    // ---------- 扩展功能（关于页连点版本号 + 扩展码解锁后可见） ----------
    private const val KEY_EXT_UNLOCKED = "ext_unlocked"
    private const val KEY_EXT_BAR_HEIGHT = "ext_bar_height"
    private const val KEY_EXT_BAR_WIDTH = "ext_bar_width"
    private const val KEY_EXT_BAR_MARGIN = "ext_bar_margin"
    private const val KEY_EXT_BAR_STIFF = "ext_bar_stiff"
    private const val KEY_EXT_BAR_DAMP = "ext_bar_damp"
    private const val KEY_EXT_LENS_W = "ext_lens_w"
    private const val KEY_EXT_LENS_H = "ext_lens_h"
    private const val KEY_EXT_LENS_PRESS = "ext_lens_press"
    private const val KEY_EXT_LENS_BOUNCE = "ext_lens_bounce"
    private const val KEY_EXT_LENS_BLUR = "ext_lens_blur"
    private const val KEY_EXT_LENS_REFRACT = "ext_lens_refract"
    private const val KEY_EXT_CARD_WIDTH = "ext_card_width"
    private const val KEY_EXT_CARD_SCALE = "ext_card_scale"
    private const val KEY_EXT_CARD_MARGIN = "ext_card_margin"
    private const val KEY_EXT_HOME_TEXT = "ext_home_text"
    private const val KEY_EXT_CHECK_WEIGHT = "ext_check_weight"
    private const val KEY_EXT_PREVIEW_IMAGE = "ext_preview_image"

    /** 扩展码：121314yulan。 */
    const val EXTENSION_CODE = "121314yulan"

    fun extUnlocked(context: Context): Boolean = intPref(context, KEY_EXT_UNLOCKED, 0) == 1

    fun setExtUnlocked(context: Context, unlocked: Boolean) {
        setIntPref(context, KEY_EXT_UNLOCKED, if (unlocked) 1 else 0)
    }

    /** 底栏高度，dp。默认 62，和现在的贴底栏一致。 */
    fun extBarHeight(context: Context): Int = intPref(context, KEY_EXT_BAR_HEIGHT, 62)

    fun setExtBarHeight(context: Context, dp: Int) = setIntPref(context, KEY_EXT_BAR_HEIGHT, dp)

    /** 底栏宽度百分比，100 = 满宽。 */
    /** 底栏宽度百分比，0 = 自适应内容宽度（2.2.x 及以前的样子）。 */
    fun extBarWidth(context: Context): Int = intPref(context, KEY_EXT_BAR_WIDTH, 0)

    fun setExtBarWidth(context: Context, pct: Int) = setIntPref(context, KEY_EXT_BAR_WIDTH, pct)

    /** 底栏左右边距，dp。 */
    fun extBarMargin(context: Context): Int = intPref(context, KEY_EXT_BAR_MARGIN, 0)

    fun setExtBarMargin(context: Context, dp: Int) = setIntPref(context, KEY_EXT_BAR_MARGIN, dp)

    /** 底栏动画刚度 / 阻尼（×100），只作用于悬浮底栏与液态玻璃底栏。 */
    fun extBarStiffness(context: Context): Int = intPref(context, KEY_EXT_BAR_STIFF, 750)

    fun setExtBarStiffness(context: Context, value: Int) = setIntPref(context, KEY_EXT_BAR_STIFF, value)

    fun extBarDamping(context: Context): Int = intPref(context, KEY_EXT_BAR_DAMP, 90)

    fun setExtBarDamping(context: Context, value: Int) = setIntPref(context, KEY_EXT_BAR_DAMP, value)

    /** 折射球宽 / 高，dp；宽为 0 表示跟随单个 tab 宽度自动计算。 */
    fun extLensWidth(context: Context): Int = intPref(context, KEY_EXT_LENS_W, 0)

    fun setExtLensWidth(context: Context, dp: Int) = setIntPref(context, KEY_EXT_LENS_W, dp)

    fun extLensHeight(context: Context): Int = intPref(context, KEY_EXT_LENS_H, 56)

    fun setExtLensHeight(context: Context, dp: Int) = setIntPref(context, KEY_EXT_LENS_H, dp)

    /** 按下放大，百分比；139 ≈ 原来的 78/56。 */
    fun extLensPress(context: Context): Int = intPref(context, KEY_EXT_LENS_PRESS, 139)

    fun setExtLensPress(context: Context, pct: Int) = setIntPref(context, KEY_EXT_LENS_PRESS, pct)

    /** 滑动时的弹跳幅度，百分比。 */
    fun extLensBounce(context: Context): Int = intPref(context, KEY_EXT_LENS_BOUNCE, 100)

    fun setExtLensBounce(context: Context, pct: Int) = setIntPref(context, KEY_EXT_LENS_BOUNCE, pct)

    /** 折射球背后的模糊强度，百分比。 */
    fun extLensBlur(context: Context): Int = intPref(context, KEY_EXT_LENS_BLUR, 100)

    fun setExtLensBlur(context: Context, pct: Int) = setIntPref(context, KEY_EXT_LENS_BLUR, pct)

    /** 折射强度，百分比。 */
    fun extLensRefraction(context: Context): Int = intPref(context, KEY_EXT_LENS_REFRACT, 100)

    fun setExtLensRefraction(context: Context, pct: Int) = setIntPref(context, KEY_EXT_LENS_REFRACT, pct)

    /** 主页大卡宽度 / 高度百分比 / 外边距 dp。 */
    fun extCardWidth(context: Context): Int = intPref(context, KEY_EXT_CARD_WIDTH, 100)

    fun setExtCardWidth(context: Context, pct: Int) = setIntPref(context, KEY_EXT_CARD_WIDTH, pct)

    fun extCardScale(context: Context): Int = intPref(context, KEY_EXT_CARD_SCALE, 100)

    fun setExtCardScale(context: Context, pct: Int) = setIntPref(context, KEY_EXT_CARD_SCALE, pct)

    fun extCardMargin(context: Context): Int = intPref(context, KEY_EXT_CARD_MARGIN, 20)

    fun setExtCardMargin(context: Context, dp: Int) = setIntPref(context, KEY_EXT_CARD_MARGIN, dp)

    fun extHomeText(context: Context): Boolean = intPref(context, KEY_EXT_HOME_TEXT, 1) == 1

    fun setExtHomeText(context: Context, show: Boolean) = setIntPref(context, KEY_EXT_HOME_TEXT, if (show) 1 else 0)

    /** 主页大卡那个绿色半圆对勾的线条粗细，百分比，100 = 现在这样。 */
    fun extCheckWeight(context: Context): Int = intPref(context, KEY_EXT_CHECK_WEIGHT, 100)

    fun setExtCheckWeight(context: Context, pct: Int) = setIntPref(context, KEY_EXT_CHECK_WEIGHT, pct)

    /** 预览用的自定义图片（content:// 字符串），空串表示没有。 */
    fun extPreviewImage(context: Context): String =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(KEY_EXT_PREVIEW_IMAGE, "") ?: ""

    fun setExtPreviewImage(context: Context, uri: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().putString(KEY_EXT_PREVIEW_IMAGE, uri).apply()
    }

    /** 更新源：update.json 或 GitHub Release API，空串表示还没填。 */
    fun updateUrl(context: Context): String =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(KEY_UPDATE_URL, "") ?: ""

    fun setUpdateUrl(context: Context, url: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().putString(KEY_UPDATE_URL, url).apply()
    }

    /** 上次自动检查更新的时间戳，用来限流。 */
    fun lastUpdateCheckAt(context: Context): Long =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getLong(KEY_UPDATE_CHECK_AT, 0L)

    fun setLastUpdateCheckAt(context: Context, value: Long) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().putLong(KEY_UPDATE_CHECK_AT, value).apply()
    }

    /** 已经通知过的版本，避免同一个版本反复提醒。 */
    fun notifiedVersion(context: Context): String =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(KEY_NOTIFIED_VERSION, "") ?: ""

    fun setNotifiedVersion(context: Context, value: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit().putString(KEY_NOTIFIED_VERSION, value).apply()
    }

    private fun intPref(context: Context, key: String, def: Int): Int =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt(key, def)

    private fun setIntPref(context: Context, key: String, value: Int) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putInt(key, value).apply()
    }
}

/** 应用底色：跟随系统（按系统深色模式自动切）、浅色、黑色。 */
enum class AppBackground(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    BLACK("黑色"),
}
