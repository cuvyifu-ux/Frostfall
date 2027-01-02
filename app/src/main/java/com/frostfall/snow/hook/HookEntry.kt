package com.frostfall.snow.hook

import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.callbacks.XC_LoadPackage

class HookEntry : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        try {
            when (lpparam.packageName) {
                "com.android.systemui" -> SystemUiHook.install(lpparam)
                "com.miui.home",
                "com.bbk.launcher2",
                "com.android.launcher3",
                "com.android.launcher",
                -> LauncherHook.install(lpparam)
            }
        } catch (t: Throwable) {
            XposedBridge.log("Frostfall: hook failed in ${lpparam.packageName}: ${t.message}")
        }
    }
}
