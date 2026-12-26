package com.frostfall.snow.hook

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.frostfall.snow.data.ModuleHeartbeat
import com.frostfall.snow.overlay.SnowScene
import com.frostfall.snow.overlay.SnowView
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

/**
 * 桌面层：把雪花层插到 DecorView 的最底层。
 * 这样它在壁纸窗口之上、所有图标与小组件之下，滑动页面时也不会盖住图标。
 */
object LauncherHook {
    private const val TAG = "frostfall_home_snow"

    private val handler = Handler(Looper.getMainLooper())
    private var watchedDecor: ViewGroup? = null
    private var keyguardManager: KeyguardManager? = null
    private var homeResumed = false

    /**
     * 锁屏时桌面 Activity 仍在下面 resume，若不收起这层，会出现
     * “SystemUI 一层雪 + 壁纸一层雪”两套不同步的动画。
     * 每 120ms 跟一次锁屏状态：锁屏只留 SystemUI 那层，解锁后再放出来。
     */
    private val keyguardGate = object : Runnable {
        override fun run() {
            val decor = watchedDecor ?: return
            ModuleHeartbeat.report(decor.context)
            val snow = decor.findViewWithTag<SnowView>(TAG)
            val locked = runCatching { keyguardManager?.isKeyguardLocked == true }
                .getOrDefault(false)
            if (snow != null) {
                /*
                 * 只按“锁屏 + 桌面是否 resumed”收起。窗口焦点在退出应用的一瞬间
                 * 会短暂丢失，继续用焦点判断会把刚显示的雪层又藏掉，形成“亮一下、
                 * 空一下、再亮”；而桌面 onPause 是明确状态，不会误判。
                 *
                 * 收起用 alpha + 暂停，不用 INVISIBLE：解锁走到桌面是系统的窗口切换，
                 * 切之前改可见性会让 decor 在切换那一帧重排重绘，正好卡在动画上。
                 * 保持 VISIBLE、只把 alpha 归零，雪层一直在那儿，切换过来就是接着飘。
                 */
                setShown(snow, !locked && homeResumed)
            }
            handler.postDelayed(this, 120L)
        }
    }

    fun install(lpparam: XC_LoadPackage.LoadPackageParam) {
        runCatching {
            XposedBridge.hookAllMethods(Activity::class.java, "onResume", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val activity = param.thisObject as? Activity ?: return
                    runCatching { onResume(activity) }
                }
            })
            XposedBridge.hookAllMethods(Activity::class.java, "onWindowFocusChanged", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val activity = param.thisObject as? Activity ?: return
                    if (!isHomeActivity(activity)) return
                    val hasFocus = param.args.getOrNull(0) as? Boolean ?: return
                    runCatching {
                        val snow = activity.window?.decorView?.findViewWithTag<SnowView>(TAG) ?: return@runCatching
                        val locked = runCatching {
                            activity.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
                        }.getOrDefault(false)
                        // 只负责“拿到焦点就立刻显示”；不在这里隐藏，
                        // 否则退出应用的过渡期会先亮后灭，等下一次轮询才恢复。
                        if (hasFocus && !locked) setShown(snow, true)
                    }
                }
            })
            XposedBridge.hookAllMethods(Activity::class.java, "onPause", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val activity = param.thisObject as? Activity ?: return
                    runCatching {
                        if (isHomeActivity(activity)) homeResumed = false
                        (activity.window?.decorView?.findViewWithTag<SnowView>(TAG))?.let {
                            setShown(it, false)
                        }
                    }
                }
            })
            XposedBridge.hookAllMethods(Activity::class.java, "onDestroy", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val activity = param.thisObject as? Activity ?: return
                    runCatching {
                        val decor = activity.window?.decorView as? ViewGroup ?: return@runCatching
                        decor.findViewWithTag<SnowView>(TAG)?.let {
                            it.release()
                            decor.removeView(it)
                        }
                        if (watchedDecor === decor) {
                            homeResumed = false
                            stopKeyguardGate()
                        }
                    }
                }
            })
        }
    }

    private fun onResume(activity: Activity) {
        if (!isHomeActivity(activity)) return
        homeResumed = true
        val decor = activity.window?.decorView as? ViewGroup ?: return
        val locked = runCatching {
            activity.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
        }.getOrDefault(false)
        val existing = decor.findViewWithTag<SnowView>(TAG)
        if (existing != null) {
            setShown(existing, !locked)
            startKeyguardGate(activity, decor)
            return
        }
        val snow = SnowView(activity, SnowScene.HOME, autoConfig = true).apply {
            tag = TAG
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
        decor.addView(snow, 0)
        // 不再对桌面 Window 调 setFrameRate：那会把整个启动器窗口锁到 90/120Hz，
        // 静态图标与壁纸也被迫持续合成，是桌面卡顿的主要来源。雪花层自己按 60fps 上限跑。
        setShown(snow, !locked)
        startKeyguardGate(activity, decor)
    }

    /** 露出/收起桌面雪：不动可见性，只切 alpha 与推进开关。 */
    private fun setShown(snow: SnowView, shown: Boolean) {
        if (snow.visibility != View.VISIBLE) snow.visibility = View.VISIBLE
        if (shown) {
            snow.setPaused(false)
            if (snow.alpha != 1f) snow.alpha = 1f
        } else {
            snow.setPaused(true)
            if (snow.alpha != 0f) snow.alpha = 0f
        }
    }

    private fun startKeyguardGate(activity: Activity, decor: ViewGroup) {
        watchedDecor = decor
        keyguardManager = activity.getSystemService(KeyguardManager::class.java)
        handler.removeCallbacks(keyguardGate)
        handler.post(keyguardGate)
    }

    private fun stopKeyguardGate() {
        handler.removeCallbacks(keyguardGate)
        watchedDecor = null
        keyguardManager = null
    }

    private fun isHomeActivity(activity: Activity): Boolean {
        val component = activity.componentName ?: return false
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = runCatching {
            activity.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull()?.activityInfo?.name
        return resolved != null && resolved == component.className
    }

}
