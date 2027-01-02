package com.frostfall.snow.util

import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

/**
 * 仅供“让改动立即生效”的辅助：结束桌面 / SystemUI 进程让 Hook 重新注入。
 * 没有 root 时静默失败，不影响模块本身。
 */
object RootShell {

    fun available(): Boolean = runCatching {
        val p = ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
        if (!p.waitFor(2, TimeUnit.SECONDS)) {
            p.destroyForcibly()
            return@runCatching false
        }
        val out = p.inputStream.bufferedReader().use(BufferedReader::readText)
        p.exitValue() == 0 && out.contains("uid=0")
    }.getOrDefault(false)

    fun exec(command: String): Boolean = runCatching {
        val p = ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
        p.waitFor() == 0
    }.getOrDefault(false)

    /**
     * 真正杀死桌面进程，而不是只发一个 HOME Intent 把自己送回桌面。
     * HyperOS / MIUI 的桌面通常叫 com.miui.home；
     * OrangeOS / OriginOS（vivo）的桌面通常叫 com.bbk.launcher2；
     * 新版 vivo 也可能使用 com.android.launcher3。
     * 同时兜底 AOSP 启动器。
     */
    fun restartLauncher(): Boolean = exec(
        "kill -9 \$(pidof com.miui.home) 2>/dev/null; " +
        "kill -9 \$(pidof com.bbk.launcher2) 2>/dev/null; " +
        "kill -9 \$(pidof com.android.launcher3) 2>/dev/null; " +
        "kill -9 \$(pidof com.android.launcher) 2>/dev/null",
    )

    fun restartSystemUi(): Boolean = exec("killall com.android.systemui")
}
