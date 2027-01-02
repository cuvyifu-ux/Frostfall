package com.frostfall.snow.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.frostfall.snow.BuildConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** 一次更新检查的结果。 */
sealed interface UpdateResult {
    data class Available(val info: UpdateInfo) : UpdateResult

    data class Latest(val remoteVersion: String) : UpdateResult

    data class Failed(val message: String) : UpdateResult
}

data class UpdateInfo(
    val versionName: String,
    val versionCode: Int?,
    val notes: String,
    val apkUrl: String,
    val publishedAt: String,
    /** 可选：安装包 SHA-256，填了就校验，防止下载被替换。 */
    val sha256: String = "",
    /** 安装包字节数，直链用 HEAD 取，Release 用 assets[].size。 */
    val sizeBytes: Long = 0L,
)

/**
 * 更新源解析与下载/安装。
 *
 * 三种填法都认：
 * 1. GitHub Release 里 APK 的直链，文件名带版本号：
 *    https://github.com/<owner>/<repo>/releases/download/v2.5.3/Frostfall-2.5.3-debug.apk
 * 2. 仓库的 releases/latest 页面或 API：
 *    https://github.com/<owner>/<repo>/releases/latest
 *    https://api.github.com/repos/<owner>/<repo>/releases/latest
 * 3. 自己维护的 update.json。
 *
 * 版本号一律和 BuildConfig.VERSION_NAME 逐段比较，只认更大的那个。
 */
object UpdateManager {

    const val AUTHOR = "羽澜"
    const val LICENSE = "GPL-3.0"

    /** 输入框的格式示例，不作为真实地址。 */
    const val REPO_PATH = "cuvyifu-ux / Frostfall"
    const val REPO_URL = "https://github.com/cuvyifu-ux/Frostfall"

    /** 内置更新源：仓库的最新发布页，界面上不展示、不可改。 */
    const val MANIFEST_URL = "https://github.com/cuvyifu-ux/Frostfall/releases/latest"
    const val ISSUES_URL = "$REPO_URL/issues"
    const val LICENSE_URL = "$REPO_URL/blob/main/LICENSE"

    const val URL_HINT = "https://github.com/<owner>/Frostfall/releases/download/v2.5.3/Frostfall-2.5.3-debug.apk"

    /*
     * 国内访问 github.com 经常超时，所以同时准备直连和几个公共加速前缀，
     * 检查时并发打过去，谁先返回用谁；下载沿用先成功的那条线路。
     * 前缀为空串表示直连。
     */
    private val MIRRORS = listOf(
        "",
        "https://ghfast.top/",
        "https://gh-proxy.com/",
        "https://ghproxy.net/",
    )

    /** 上次检查成功的线路，下载时优先复用。 */
    @Volatile
    private var activePrefix: String = ""

    private fun via(url: String, prefix: String): String =
        if (prefix.isEmpty()) url else prefix + url

    suspend fun check(context: Context, rawUrl: String): UpdateResult = withContext(Dispatchers.IO) {
        if (BuildConfig.PREVIEW) {
            return@withContext UpdateResult.Failed("预览包不提供在线更新，请安装正式包")
        }
        val url = rawUrl.trim()
        if (url.isEmpty()) return@withContext UpdateResult.Failed("还没有填写更新源")
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            return@withContext UpdateResult.Failed("更新源需要是 http(s) 链接")
        }
        runCatching {
            when {
                // 直接指向 APK：从文件名 / 路径里的版本号判断新旧，HEAD 取文件大小。
                isDirectApk(url) -> checkDirect(url)
                // 仓库地址：走 releases.atom 拿最新标签，再拼 Release 直链。
                // 不走 api.github.com，匿名额度用完也不会 403。
                url.contains("github.com") &&
                    (url.contains("/releases/latest") || url.contains("/releases.atom")) ->
                    checkGithubReleases(url)
                else -> parse(raceText(url).second)
            }
        }.getOrElse { t ->
            UpdateResult.Failed(t.message?.takeIf { it.isNotBlank() } ?: "无法连接更新源")
        }
    }

    private fun isDirectApk(url: String): Boolean =
        url.substringBefore('?').substringBefore('#').endsWith(".apk", ignoreCase = true)

    /** 从 /download/v2.5.3/... 或文件名 Frostfall-2.5.3-debug.apk 里取版本号。 */
    private fun versionFromUrl(raw: String): String {
        Regex("""/download/(?:v)?(\d+(?:\.\d+)+)""").find(raw)?.let { return it.groupValues[1] }
        val name = raw.substringBefore('?').substringAfterLast('/')
        Regex("""(\d+\.\d+(?:\.\d+)*)""").find(name)?.let { return it.value }
        return ""
    }

    private suspend fun checkGithubReleases(url: String): UpdateResult {
        val match = Regex("""github\.com/([^/]+)/([^/]+)/releases""").find(url)
            ?: throw IllegalStateException("链接格式不对，需要 github.com/<owner>/<repo>")
        val owner = match.groupValues[1]
        val repo = match.groupValues[2]

        // 公开的 atom feed，不带 API 额度限制；多线路竞速，谁先通用谁。
        val (prefix, atom) = raceText("https://github.com/$owner/$repo/releases.atom")
        activePrefix = prefix
        val tag = Regex("""/releases/tag/([^"<\s]+)""").find(atom)?.groupValues?.get(1)
            ?: throw IllegalStateException("仓库里还没有发布版本")
        val version = tag.removePrefix("v").removePrefix("V")
        if (compareVersion(version, BuildConfig.VERSION_NAME) <= 0) {
            return UpdateResult.Latest(version)
        }

        // 发版命名固定：Frostfall-<版本>-debug.apk，前缀不变只换版本号。
        val expected = "https://github.com/$owner/$repo/releases/download/$tag/Frostfall-$version-debug.apk"
        var apkUrl = expected
        var size = headSize(expected)
        if (size < 0) {
            // 命名对不上时，退回抓 Release 展开页里的第一个 APK 链接。
            val asset = assetsApkUrl(owner, repo, tag)
                ?: throw IllegalStateException("这个 Release 里没有 APK 附件")
            apkUrl = asset
            size = headSize(asset).coerceAtLeast(0L)
        }
        return UpdateResult.Available(
            UpdateInfo(
                versionName = version,
                versionCode = null,
                notes = "",
                apkUrl = apkUrl,
                publishedAt = "",
                sizeBytes = size,
            ),
        )
    }

    /** 只取响应头里的长度；多线路并发，全失败返回 -1。 */
    private suspend fun headSize(url: String): Long = coroutineScope {
        val winner = CompletableDeferred<Long>()
        val done = AtomicInteger(0)
        val total = MIRRORS.size
        val jobs = MIRRORS.map { prefix ->
            launch(Dispatchers.IO) {
                val size = runCatching { sizeByHead(via(url, prefix)) }
                    .getOrDefault(-1L)
                    .takeIf { it > 0 }
                    // Release 资产会被 302 到对象存储，个别实现跟随 HEAD 后拿不到长度，退一步只取 1 字节。
                    ?: runCatching { sizeByRange(via(url, prefix)) }.getOrDefault(-1L)
                if (size > 0 && !winner.isCompleted) winner.complete(size)
                if (done.incrementAndGet() == total && !winner.isCompleted) {
                    winner.complete(-1L)
                }
            }
        }
        try {
            winner.await()
        } finally {
            jobs.forEach { it.cancel() }
        }
    }

    private fun sizeByHead(url: String): Long {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            requestMethod = "HEAD"
            setRequestProperty("User-Agent", "Frostfall/${BuildConfig.VERSION_NAME}")
        }
        return try {
            if (conn.responseCode in 200..299) conn.contentLengthLong else -1L
        } finally {
            conn.disconnect()
        }
    }

    private fun sizeByRange(url: String): Long {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Frostfall/${BuildConfig.VERSION_NAME}")
            setRequestProperty("Range", "bytes=0-0")
        }
        return try {
            if (conn.responseCode !in 200..299) return -1L
            val range = conn.getHeaderField("Content-Range")
            val total = range?.substringAfterLast('/')?.toLongOrNull()
            total ?: conn.contentLengthLong
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun assetsApkUrl(owner: String, repo: String, tag: String): String? {
        val html = runCatching {
            raceText("https://github.com/$owner/$repo/releases/expanded_assets/$tag").second
        }.getOrNull() ?: return null
        val path = Regex("""href="(/[^"]*?/releases/download/[^"]+?\.apk)""")
            .find(html)?.groupValues?.get(1) ?: return null
        return "https://github.com" + path.replace("&amp;", "&")
    }

    /** 直链：只取响应头，不下载正文。 */
    private suspend fun checkDirect(url: String): UpdateResult {
        val version = versionFromUrl(url)
        if (version.isBlank()) {
            throw IllegalStateException("链接里找不到版本号，文件名请带上版本号")
        }
        val size = headSize(url)
        if (size < 0) throw IllegalStateException("下载链接不可用，检查地址是否正确")
        if (compareVersion(version, BuildConfig.VERSION_NAME) <= 0) {
            return UpdateResult.Latest(version)
        }
        return UpdateResult.Available(
            UpdateInfo(
                versionName = version,
                versionCode = null,
                notes = "",
                apkUrl = url,
                publishedAt = "",
                sizeBytes = size,
            ),
        )
    }

    private fun request(url: String, connectMs: Int = 8_000, readMs: Int = 8_000): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = connectMs
            readTimeout = readMs
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Frostfall/${BuildConfig.VERSION_NAME}")
            setRequestProperty("Accept", "*/*")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException(
                    when (code) {
                        404 -> "更新源不存在（404），检查地址是否写错"
                        403 -> "更新源拒绝访问（403），可能触发了频率限制"
                        else -> "更新源返回 HTTP $code"
                    },
                )
            }
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    /** 并发请求同一个地址的多个线路，返回最先成功的那条和正文。 */
    private suspend fun raceText(url: String): Pair<String, String> = coroutineScope {
        val winner = CompletableDeferred<Pair<String, String>>()
        val done = AtomicInteger(0)
        val total = MIRRORS.size
        val jobs = MIRRORS.map { prefix ->
            launch(Dispatchers.IO) {
                runCatching { request(via(url, prefix)) }
                    .onSuccess { text -> if (!winner.isCompleted) winner.complete(prefix to text) }
                if (done.incrementAndGet() == total && !winner.isCompleted) {
                    winner.completeExceptionally(
                        IllegalStateException("连不上更新源，换个网络或稍后再试"),
                    )
                }
            }
        }
        try {
            winner.await()
        } finally {
            jobs.forEach { it.cancel() }
        }
    }

    private fun parse(body: String): UpdateResult {
        val json = runCatching { JSONObject(body) }
            .getOrElse { return UpdateResult.Failed("更新源返回的不是合法 JSON") }

        // ---- 形态一：自定义 update.json ----
        val customName = json.optString("versionName")
        if (customName.isNotBlank() || json.has("versionCode")) {
            val name = customName.ifBlank { "0.0.0" }
            val code = if (json.has("versionCode")) json.optInt("versionCode") else null
            val apk = firstNonBlank(json.optString("apkUrl"), json.optString("apk"), json.optString("url"))
            if (apk.isBlank()) return UpdateResult.Failed("更新源没有给下载地址（apkUrl）")
            val newer = if (code != null) {
                code > BuildConfig.VERSION_CODE
            } else {
                compareVersion(name, BuildConfig.VERSION_NAME) > 0
            }
            if (!newer) return UpdateResult.Latest(name)
            return UpdateResult.Available(
                UpdateInfo(
                    versionName = name,
                    versionCode = code,
                    notes = firstNonBlank(json.optString("notes"), json.optString("changelog"), json.optString("body")),
                    apkUrl = apk,
                    publishedAt = firstNonBlank(
                        json.optString("publishedAt"),
                        json.optString("published_at"),
                        json.optString("date"),
                    ),
                    sha256 = json.optString("sha256"),
                    sizeBytes = json.optLong("size", 0L),
                ),
            )
        }

        // ---- 形态二：GitHub Release ----
        val tag = json.optString("tag_name")
        if (tag.isNotBlank()) {
            val name = tag.removePrefix("v").removePrefix("V")
            val assets = json.optJSONArray("assets")
            var apk = ""
            var size = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val item = assets.optJSONObject(i) ?: continue
                    val assetName = item.optString("name")
                    if (assetName.endsWith(".apk", ignoreCase = true) &&
                        !assetName.contains("preview", ignoreCase = true)
                    ) {
                        apk = item.optString("browser_download_url")
                        size = item.optLong("size", 0L)
                        break
                    }
                }
                if (apk.isBlank()) {
                    for (i in 0 until assets.length()) {
                        val item = assets.optJSONObject(i) ?: continue
                        if (item.optString("name").endsWith(".apk", ignoreCase = true)) {
                            apk = item.optString("browser_download_url")
                            size = item.optLong("size", 0L)
                            break
                        }
                    }
                }
            }
            if (apk.isBlank()) return UpdateResult.Failed("这个 Release 里没有 APK 附件")
            if (compareVersion(name, BuildConfig.VERSION_NAME) <= 0) return UpdateResult.Latest(name)
            return UpdateResult.Available(
                UpdateInfo(
                    versionName = name,
                    versionCode = null,
                    notes = json.optString("body"),
                    apkUrl = apk,
                    publishedAt = json.optString("published_at").take(10),
                    sizeBytes = size,
                ),
            )
        }

        return UpdateResult.Failed("认不出这个更新源格式")
    }

    private fun firstNonBlank(vararg values: String): String =
        values.firstOrNull { it.isNotBlank() && it != "null" } ?: ""

    /** 2026-11-22 → 2026 年 11 月 22 日；格式对不上就原样返回。 */
    fun readableDate(raw: String): String {
        val parts = raw.split('-')
        if (parts.size != 3) return raw
        val y = parts[0].toIntOrNull() ?: return raw
        val m = parts[1].toIntOrNull() ?: return raw
        val d = parts[2].toIntOrNull() ?: return raw
        return "${y} 年 ${m} 月 ${d} 日"
    }

    /** 版本号逐段比较，忽略 -preview 这类后缀；a 新于 b 返回正数。 */
    fun compareVersion(a: String, b: String): Int {
        fun parts(raw: String) = raw.removePrefix("v").removePrefix("V")
            .substringBefore("-").substringBefore("+")
            .split('.').map { it.toIntOrNull() ?: 0 }
        val pa = parts(a)
        val pb = parts(b)
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val x = pa.getOrElse(i) { 0 }
            val y = pb.getOrElse(i) { 0 }
            if (x != y) return x - y
        }
        return 0
    }

    suspend fun download(
        context: Context,
        apkUrl: String,
        sha256: String = "",
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        // 先走上次检查成功的那条线路，不行再挨个换，最多试三次。
        val order = (listOf(activePrefix) + MIRRORS).distinct().take(3)
        var lastError: Throwable? = null
        for (prefix in order) {
            try {
                val file = downloadOnce(context, via(apkUrl, prefix), sha256, onProgress)
                activePrefix = prefix
                return@withContext file
            } catch (t: Throwable) {
                lastError = t
                onProgress(0f)
            }
        }
        throw IllegalStateException(
            "下载失败：${lastError?.message?.takeIf { it.isNotBlank() } ?: "网络不通，换个网络再试"}",
        )
    }

    private fun downloadOnce(
        context: Context,
        apkUrl: String,
        sha256: String,
        onProgress: (Float) -> Unit,
    ): File {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        // 只留最新一个，别把缓存撑大。
        dir.listFiles()?.forEach { if (it.isFile && it.name.endsWith(".apk")) it.delete() }
        val target = File(dir, "frostfall-update.apk")

        val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Frostfall/${BuildConfig.VERSION_NAME}")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("下载失败：HTTP $code")
            val total = conn.contentLengthLong
            conn.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var read = 0L
                    var lastReport = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        output.write(buffer, 0, n)
                        read += n
                        if (total > 0 && read - lastReport > 256 * 1024) {
                            lastReport = read
                            onProgress((read.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            if (target.length() < 64 * 1024) {
                target.delete()
                throw IllegalStateException("下载到的文件不完整")
            }
            if (sha256.isNotBlank()) {
                val actual = sha256Of(target)
                if (!actual.equals(sha256.trim(), ignoreCase = true)) {
                    target.delete()
                    throw IllegalStateException("安装包校验失败，已删除下载文件")
                }
            }
            onProgress(1f)
            return target
        } finally {
            conn.disconnect()
        }
    }

    private fun sha256Of(file: File): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun canInstall(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(context: Context) {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    /** 安装意图：界面和通知共用一份，避免两处 flag 不一致。 */
    fun installIntent(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.update", file)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /** 拉起系统安装器；模块本身不持有任何静默安装能力。 */
    fun install(context: Context, file: File) {
        context.startActivity(installIntent(context, file))
    }
}

data class ChangelogEntry(
    val version: String,
    val date: String,
    val items: List<String>,
)

/** 内置更新日志：随版本手动维护，离线也能看。 */
object Changelog {
    val entries = listOf(
        ChangelogEntry(
            "2.9.1",
            "2027-01-02",
            listOf(
                "问题反馈改走项目自建接口（Cloudflare Worker），不再依赖第三方表单服务",
                "反馈内容与截图保存在自建接口里，接口地址由 feedback.json 下发，换地址无需重新打包",
            ),
        ),
        ChangelogEntry(
            "2.9.0",
            "2027-01-02",
            listOf(
                "问题反馈支持添加最多 4 张截图，图片会自动压缩并作为附件提交",
                "反馈提交增加备用入口；移除反馈弹窗中的跳转提示",
            ),
        ),
        ChangelogEntry(
            "2.8.2",
            "2027-01-02",
            listOf("未填写联系方式时，反馈会使用隐藏的匿名身份作为回复地址。"),
        ),
        ChangelogEntry(
            "2.8.1",
            "2027-01-02",
            listOf(
                "问题反馈改为应用内填写提交，不再跳转邮件应用，也不显示反馈身份编号",
                "反馈可选择附带版本、系统、机型与模块状态等诊断信息",
            ),
        ),
        ChangelogEntry(
            "2.8.0",
            "2027-01-02",
            listOf(
                "关于页新增问题反馈：自动生成虚拟邮箱，一键带环境信息发出去",
                "进入关于页即检测 GitHub 上的新版本，结果直接显示在检查更新一行",
            ),
        ),
        ChangelogEntry(
            "2.7.1",
            "2027-01-02",
            listOf("系统名称统一为 OrangeOS"),
        ),
        ChangelogEntry(
            "2.7.0",
            "2027-01-02",
            listOf(
                "适配 OrangeOS / OriginOS：接入 vivo 桌面包名、重启与模块作用域",
                "保留原有箭头、关闭等图标的视觉样式",
            ),
        ),
        ChangelogEntry(
            "2.6.0",
            "2026-11-22",
            listOf(
                "升级 Miuix 到 0.9.5：玻璃材质、边缘高光改用新的 material 描边",
                "保留原有箭头、关闭等图标的视觉样式，仅适配新版运行时",
                "编译工具链对齐新版：Kotlin 2.5、compileSdk 37.2",
            ),
        ),
        ChangelogEntry(
            "2.5.16",
            "2026-11-22",
            listOf(
                "修复连续打断返回后再次进入页面时，进场动画可能被跳过的问题",
                "返回收尾协程被取消时也会复位手势状态，避免页面停在硬切或中途位移",
            ),
        ),
        ChangelogEntry(
            "2.5.15",
            "2026-11-22",
            listOf(
                "解锁时立刻停掉飘雪，不再压在解锁动画上抢帧",
                "桌面雪层解锁时不再改可见性，改用 alpha 接管，切卡片不再重排",
                "锁屏门控降频、面板雪改为展开时才挂载",
                "模糊档位改为素材加载后预生成，落到底部不再掉帧",
            ),
        ),
        ChangelogEntry(
            "2.5.14",
            "2026-11-22",
            listOf(
                "连续打断返回手势后，再进主题页不再卡顿、位置也不会留在中途",
                "主题页预览延后一帧挂载，进场动画不再等它",
            ),
        ),
        ChangelogEntry(
            "2.5.13",
            "2026-11-22",
            listOf(
                "修复预测返回连续被打断、返回迟钝的问题",
                "主题设置页改为可竖向滚动",
            ),
        ),
        ChangelogEntry(
            "2.5.12",
            "2026-11-22",
            listOf(
                "修复从「主页卡片 / 底栏」退回扩展菜单时，会闪一帧主页的问题",
            ),
        ),
        ChangelogEntry(
            "2.5.11",
            "2026-11-22",
            listOf(
                "帧率页新增自定义帧率条，30–185 共 8 个卡点，滑到附近自动吸附",
                "扩展功能的「主页卡片」「底栏」升级为第三层，返回时先退回扩展菜单",
                "修复扩展页用预测返回收起后，页面又自己从边上滑进来一次的问题",
                "主题预览同时显示手机与平板，两台按各自比例跟着设置实时重绘",
            ),
        ),
        ChangelogEntry(
            "2.5.10",
            "2026-11-22",
            listOf(
                "帧率预览的小球改成沿波浪轨道滚动，轨迹与速率取自「屏幕刷新率」的动画",
                "低帧率时小球位置会一格一格地跳，高帧率才连成顺滑的一条",
            ),
        ),
        ChangelogEntry(
            "2.5.9",
            "2026-11-22",
            listOf(
                "帧率从弹窗改成独立页面：顶部的球按设定帧率跳动，帧率高低一眼看出",
                "帧率改成行尾下拉选择，去掉「默认」与滑块、输入框",
                "主题预览里的悬浮底栏改成真正浮起的样子，开关切换时能看出差别",
            ),
        ),
        ChangelogEntry(
            "2.5.8",
            "2026-11-22",
            listOf(
                "检查更新改为多线路并发：直连不通时自动走加速线路，不再卡在 GitHub 超时",
                "下载安装包同样按线路切换，失败自动重试",
            ),
        ),
        ChangelogEntry(
            "2.5.7",
            "2026-11-22",
            listOf(
                "新增更新通知：每 12 小时检查一次，发现新版本发系统通知",
                "点通知直接进入更新页；同一版本只提醒一次",
                "下载安装包时，通知栏显示下载进度条，完成后点通知即可安装",
                "移除「更新来源」说明与「已是最新版」下的小字",
            ),
        ),
        ChangelogEntry(
            "2.5.6",
            "2026-11-22",
            listOf(
                "检查结果改为「当前已是最新版 / 发现新的版本」，卡片高度不再被裁",
            ),
        ),
        ChangelogEntry(
            "2.5.5",
            "2026-11-22",
            listOf(
                "关于页新增「开源页」：项目主页、问题反馈、协议与完整更新日志",
                "检查更新与开源页分开，各自独立",
            ),
        ),
        ChangelogEntry(
            "2.5.4",
            "2026-11-22",
            listOf(
                "检查更新改走 releases.atom，不再消耗 GitHub API 额度",
                "按固定命名 Frostfall-<版本>-debug.apk 直接拼下载直链",
            ),
        ),
        ChangelogEntry(
            "2.5.3",
            "2026-11-22",
            listOf(
                "更新源改为 GitHub Release 链接，默认指向仓库的 releases/latest",
                "也支持直接填 APK 直链，按文件名里的版本号判断新旧",
                "检查时读取安装包大小，更新源可随时修改、即时保存",
            ),
        ),
        ChangelogEntry(
            "2.5.2",
            "2026-11-22",
            listOf(
                "默认更新源指向开源仓库，装好即可直接检查更新",
            ),
        ),
        ChangelogEntry(
            "2.5.1",
            "2026-11-22",
            listOf(
                "修复更新页底色透明：关于页卡片透出来，文字叠在一起",
            ),
        ),
        ChangelogEntry(
            "2.5.0",
            "2026-11-22",
            listOf(
                "开源：GPL-3.0，作者羽澜",
                "关于页显示作者、编译时间与开源协议",
                "新增更新日志，按版本查看改动",
                "新增更新检测：填 update.json 或 GitHub Release 地址即可检查、下载并直接安装",
                "扩展功能二级页支持预测返回，底栏不再在二级页冒头",
                "主题页撤页不再闪出一帧完整页面",
            ),
        ),
        ChangelogEntry(
            "2.4.8",
            "2026-11-18",
            listOf(
                "修复主题页窗口式预测返回落地时闪一帧",
                "扩展功能二级页改为跟手预测返回",
                "底栏显隐只由二级页状态决定，去掉残留路径",
            ),
        ),
        ChangelogEntry(
            "2.4.7",
            "2026-11-15",
            listOf(
                "主题预览只保留手机，随底栏、液态玻璃、莫奈、模糊与背景实时变化",
                "深色 / 浅色预览改为可点选，带倾斜反馈",
            ),
        ),
        ChangelogEntry(
            "2.4.6",
            "2026-11-14",
            listOf(
                "底栏页加入真实底栏预览，尺寸、曲线、子胶囊实时生效",
                "底栏宽度默认自适应，恢复旧版观感",
            ),
        ),
    )
}