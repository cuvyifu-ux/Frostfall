package com.frostfall.snow.hook

import android.app.KeyguardManager
import android.content.Context
import android.graphics.Rect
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
 * 锁屏层：只在全屏的 Shade 容器里挂一张雪层。
 * 解锁后桌面/应用里不显示；通知面板展开时才显示；锁屏常显。
 * 不再单独往 StatusBarWindowView 挂层，避免解锁后状态栏还残留一条雪。
 */
object SystemUiHook {
    private const val TAG_FULL = "frostfall_lock_snow_full"

    private const val STATE_KEYGUARD = 1
    private const val STATE_SHADE_LOCKED = 2

    // 门控轮询间隔：锁屏常显，慢一点就够；展开通知面板时才需要看得勤。
    private const val GATE_LOCKED_MS = 200L
    private const val GATE_SHADE_MS = 120L

    private val handler = Handler(Looper.getMainLooper())
    private var gateRoot: ViewGroup? = null
    private var fullSnow: SnowView? = null
    private var panelSnow: SnowView? = null
    private var panelParent: ViewGroup? = null

    @Volatile
    private var statusBarState: Int? = null

    private val shadeRootClasses = listOf(
        "com.android.systemui.shade.NotificationShadeWindowView",
        "com.android.systemui.statusbar.phone.NotificationShadeWindowView",
        "com.android.systemui.shade.ShadeWindowView",
        "com.android.systemui.statusbar.phone.StatusBarWindowView",
    )

    private val stateControllerClasses = listOf(
        "com.android.systemui.statusbar.StatusBarStateControllerImpl",
        "com.android.systemui.statusbar.StatusBarStateController",
    )

    private val gate = object : Runnable {
        override fun run() {
            val root = gateRoot ?: return
            ModuleHeartbeat.report(root.context)
            val snow = fullSnow
            if (snow == null || !snow.isAttachedToWindow) {
                if (snow == null || snow.parent == null) stopGate() else handler.postDelayed(this, GATE_LOCKED_MS)
                return
            }
            val locked = isLocked(root.context)
            if (locked) {
                /*
                 * 锁屏常显，不需要每轮都去面板里翻反射、算可见区域：
                 * 以前 80ms 一轮，解锁那一两秒里正好和系统的解锁动画抢主线程。
                 */
                setVisible(snow, true)
                handler.postDelayed(this, GATE_LOCKED_MS)
                return
            }
            val expanded = shadeExpanded(root)
            val panel = findPanelView(root)
            // 状态字段在 HyperOS 上经常读不到或被同名方法盖掉，
            // 所以直接用面板的实际可见区域兜底：面板真的铺满大半个屏幕才算展开。
            // 光看面板“可见”不够：heads-up 时面板也可能铺满可见区域，
            // 必须同时确认它真的处于展开状态。
            val panelOpen = panel != null && panelShownEnough(panel) && expanded == true
            // 面板雪只在面板真的展开时才挂：解锁动画期间不再顺手创建第二个整屏动画层，
            // 解码素材、注册监听都在那一刻一起发生，就是解锁卡顿的一大来源。
            if (panelOpen && panelSnow == null) attachPanel(root)
            // 锁屏常显；解锁后只有通知面板真正展开才显示。
            // 通知 heads-up 不算展开，所以不会把整屏雪带出来。
            setVisible(snow, panelSnow == null && panelOpen)
            panelSnow?.let { ps ->
                val visible = panelOpen && ps.parent != null
                val target = if (visible) View.VISIBLE else View.INVISIBLE
                if (ps.visibility != target) ps.visibility = target
            }
            handler.postDelayed(this, GATE_SHADE_MS)
        }
    }

    private fun setVisible(snow: View, visible: Boolean) {
        val target = if (visible) View.VISIBLE else View.INVISIBLE
        if (snow.visibility != target) snow.visibility = target
    }

    fun install(lpparam: XC_LoadPackage.LoadPackageParam) {
        shadeRootClasses.forEach { name ->
            runCatching {
                val clazz = XposedHelpers.findClass(name, lpparam.classLoader)
                hookFinishInflate(clazz)
                hookAttach(clazz)
                hookVisibility(clazz)
                XposedBridge.log("Frostfall: found shade class $name")
            }
        }
        hookWindowManagerGlobal(lpparam)
        hookStatusBarState(lpparam)
    }

    private fun hookFinishInflate(clazz: Class<*>) {
        runCatching {
            XposedHelpers.findAndHookMethod(clazz, "onFinishInflate", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val root = param.thisObject as? View ?: return
                    runCatching { attach(root) }
                }
            })
        }
    }

    private fun hookAttach(clazz: Class<*>) {
        runCatching {
            XposedHelpers.findAndHookMethod(clazz, "onAttachedToWindow", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val root = param.thisObject as? View ?: return
                    runCatching { attach(root) }
                }
            })
        }
    }

    private fun hookVisibility(clazz: Class<*>) {
        runCatching {
            XposedHelpers.findAndHookMethod(
                clazz,
                "onWindowVisibilityChanged",
                Int::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val root = param.thisObject as? View ?: return
                        val visibility = param.args.getOrNull(0) as? Int ?: return
                        if (visibility == View.VISIBLE) runCatching { attach(root) }
                    }
                },
            )
        }
    }

    private fun hookWindowManagerGlobal(lpparam: XC_LoadPackage.LoadPackageParam) {
        runCatching {
            val clazz = XposedHelpers.findClass("android.view.WindowManagerGlobal", lpparam.classLoader)
            XposedBridge.hookAllMethods(clazz, "addView", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val view = param.args.getOrNull(0) as? View ?: return
                    val name = view.javaClass.name
                    if (name.contains("ShadeWindowView") || name.contains("StatusBarWindowView")) {
                        runCatching { attach(view) }
                    }
                }
            })
        }
    }

    private fun hookStatusBarState(lpparam: XC_LoadPackage.LoadPackageParam) {
        stateControllerClasses.forEach { name ->
            runCatching {
                val clazz = XposedHelpers.findClass(name, lpparam.classLoader)
                XposedBridge.hookAllMethods(clazz, "setState", object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val state = param.args.getOrNull(0) as? Int ?: return
                        statusBarState = state
                        // 解锁一开始就把雪停掉，不等下一轮门控（最多晚 200ms，
                        // 正好整段压在解锁动画上）。
                        if (state == 0) stopSnowNow()
                        XposedBridge.log("Frostfall: SystemUI state=$state")
                    }
                })
                runCatching {
                    XposedHelpers.findAndHookMethod(clazz, "getState", object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            val state = param.result as? Int ?: return
                            statusBarState = state
                        }
                    })
                }
                XposedBridge.log("Frostfall: found state controller $name")
            }
        }
    }

    private fun isLocked(context: Context): Boolean {
        val state = statusBarState
        /*
         * 状态控制器报 0（SHADE）就是已经解锁了。
         * 解锁动画那一两秒里 KeyguardManager 往往还报 locked，
         * 只看它会把雪又拉回屏幕上，正压在系统的解锁动画上。
         */
        if (state == 0) return false
        val stateLocked = state == STATE_KEYGUARD || state == STATE_SHADE_LOCKED
        val keyguardLocked = runCatching {
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.isKeyguardLocked == true || km?.isDeviceLocked == true
        }.getOrDefault(false)
        return stateLocked || keyguardLocked
    }

    private fun attach(root: View) {
        val group = root as? ViewGroup ?: return
        ModuleHeartbeat.report(group.context)
        val name = group.javaClass.name
        val full = when {
            isFullContainer(name) -> group
            name.contains("StatusBarWindowView") ->
                findFullChild(group) ?: findLargeChild(group)
            else -> findFullChild(group) ?: findLargeChild(group)
        }
        if (full == null) {
            if (name.contains("StatusBarWindowView")) {
                XposedBridge.log("Frostfall: no full shade container under StatusBarWindowView")
            }
            return
        }
        attachFull(full)
    }

    private fun attachFull(group: ViewGroup) {
        if (fullSnow != null && fullSnow?.parent === group) {
            fullSnow?.bringToFront()
            gateRoot = group
            startGate()
            return
        }
        // 新容器还没 attach 时先保留旧层，避免把正在显示的锁屏雪提前拆掉。
        if (fullSnow != null && fullSnow?.isAttachedToWindow == true && !group.isAttachedToWindow) return
        detachPanel()
        fullSnow?.let {
            runCatching { it.release() }
            (it.parent as? ViewGroup)?.removeView(it)
        }
        val ctx = group.context
        val snow = SnowView(ctx, SnowScene.LOCK, autoConfig = true).apply {
            tag = TAG_FULL
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
        val locked = isLocked(ctx)
        val expanded = shadeExpanded(group)
        val panel = findPanelView(group)
        val panelOpen = panel != null && panelShownEnough(panel) && expanded == true
        // 锁屏直接显示，通知面板已展开也直接显示；解锁收起时先藏。
        snow.visibility = if (locked || panelOpen) View.VISIBLE else View.INVISIBLE
        snow.elevation = 9999f
        group.addView(snow)
        snow.bringToFront()
        fullSnow = snow
        gateRoot = group
        XposedBridge.log(
            "Frostfall: attach FULL ${group.javaClass.name} ${group.width}x${group.height} " +
                "locked=$locked expanded=$expanded visible=${snow.visibility}",
        )
        startGate()
    }

    private fun attachPanel(full: ViewGroup) {
        val panel = findPanelView(full) as? ViewGroup ?: return
        val existing = panelSnow
        if (existing != null && existing.parent === panel) {
            existing.bringToFront()
            panelParent = panel
            return
        }
        detachPanel()
        val snow = SnowView(panel.context, SnowScene.LOCK, autoConfig = true).apply {
            tag = "frostfall_panel_snow"
            layoutParams = if (panel is FrameLayout) {
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            } else {
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }
            elevation = 9999f
            visibility = View.INVISIBLE
        }
        panel.addView(snow)
        snow.bringToFront()
        panelSnow = snow
        panelParent = panel
        XposedBridge.log("Frostfall: attach PANEL ${panel.javaClass.name} ${panel.width}x${panel.height}")
    }

    private fun detachPanel() {
        panelSnow?.let {
            runCatching { it.release() }
            (it.parent as? ViewGroup)?.removeView(it)
        }
        panelSnow = null
        panelParent = null
    }

    /** 解锁开始那一刻立刻停雪：可见性一变，View 自己就会停掉 Choreographer 循环。 */
    private fun stopSnowNow() {
        fullSnow?.let { setVisible(it, false) }
        panelSnow?.let { setVisible(it, false) }
        handler.removeCallbacks(gate)
        handler.post(gate)
    }

    private fun startGate() {
        handler.removeCallbacks(gate)
        handler.post(gate)
    }

    private fun stopGate() {
        handler.removeCallbacks(gate)
        gateRoot = null
    }

    private fun isFullContainer(name: String): Boolean =
        name.contains("NotificationShadeWindowView") ||
            (name.contains("ShadeWindowView") && !name.contains("StatusBarWindowView"))

    private fun findFullChild(view: ViewGroup): ViewGroup? {
        for (i in 0 until view.childCount) {
            val child = view.getChildAt(i)
            if (isFullContainer(child.javaClass.name)) return child as? ViewGroup
            if (child is ViewGroup) findFullChild(child)?.let { return it }
        }
        return null
    }

    /** 类名对不上时，按屏幕尺寸递归找全屏子容器。 */
    private fun findLargeChild(view: ViewGroup): ViewGroup? {
        val dm = view.resources.displayMetrics
        for (i in 0 until view.childCount) {
            val child = view.getChildAt(i) as? ViewGroup ?: continue
            if (child.width > dm.widthPixels * 0.7f && child.height > dm.heightPixels * 0.5f) {
                return child
            }
            findLargeChild(child)?.let { return it }
        }
        return null
    }

    /** 返回 true/false 表示读到了面板状态；null 表示 ROM 字段不认识，按收起处理。 */
    private fun shadeExpanded(root: ViewGroup): Boolean? {
        val panel = findPanelView(root)
        val candidates = ArrayList<Any>(6)
        // 面板本身最可靠；root 上可能有同名 isExpanded() 但语义不同，
        // 以前 root 先返回 false 会把真正展开的面板盖掉。
        if (panel != null) candidates.add(panel)
        listOf(
            "mNotificationPanelViewController",
            "mPanelViewController",
            "mShadeController",
            "mNotificationShadeWindowViewController",
        ).forEach { name ->
            runCatching { XposedHelpers.getObjectField(root, name) }.getOrNull()?.let { candidates.add(it) }
        }
        candidates.add(root)

        var sawFalse = false
        candidates.forEach { obj ->
            when (readExpanded(obj)) {
                true -> return true
                false -> sawFalse = true
                null -> Unit
            }
        }
        if (panel != null) {
            if (!panel.isShown || panel.alpha < 0.05f) return false
            if (panel.height > 0 && panel.translationY < -panel.height * 0.5f) return false
            runCatching { XposedHelpers.callMethod(panel, "getExpansionFraction") as? Number }
                .getOrNull()?.let { f ->
                    if (f.toFloat() > 0.03f) return true
                    sawFalse = true
                }
            runCatching { XposedHelpers.callMethod(panel, "getExpandedHeight") as? Number }
                .getOrNull()?.let { h ->
                    if (root.height > 0) {
                        if (h.toFloat() > root.height * 0.12f) return true
                        sawFalse = true
                    }
                }
        }
        return if (sawFalse) false else null
    }

    private fun readExpanded(obj: Any): Boolean? {
        listOf("isExpanded", "isShadeExpanded", "isPanelExpanded", "isFullyExpanded").forEach { name ->
            val value = runCatching { XposedHelpers.callMethod(obj, name) as? Boolean }.getOrNull()
            if (value != null) return value
        }
        listOf("mPanelExpanded", "mIsExpanded", "mExpanded", "mShadeExpanded").forEach { name ->
            val value = runCatching { XposedHelpers.getBooleanField(obj, name) }.getOrNull()
            if (value != null) return value
        }
        return null
    }

    /** 面板实际可见高度超过半屏，且顶部已经进入屏幕，判定为通知面板展开。 */
    private fun panelShownEnough(panel: View): Boolean {
        if (!panel.isShown || panel.alpha < 0.05f) return false
        if (panel.height > 0 && panel.translationY < -panel.height * 0.5f) return false
        val rect = Rect()
        if (!panel.getGlobalVisibleRect(rect)) return false
        val screenH = panel.resources.displayMetrics.heightPixels
        return rect.height() > screenH * 0.45f &&
            rect.top > -screenH * 0.15f &&
            rect.bottom > screenH * 0.5f
    }

    private fun findPanelView(view: View): View? {
        if (view.javaClass.name.contains("NotificationPanelView") || view.javaClass.name.contains("NotificationPanel")) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                findPanelView(view.getChildAt(i))?.let { return it }
            }
        }
        return null
    }
}
