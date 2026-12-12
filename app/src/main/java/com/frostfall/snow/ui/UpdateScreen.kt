package com.frostfall.snow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frostfall.snow.BuildConfig
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File

/** 「更新」二级页：当前版本、更新源、检查结果与内置更新日志。 */
@Composable
fun UpdateScreen(
    modifier: Modifier = Modifier,
    scaffoldPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
    autoCheck: Boolean,
    systemBg: Color,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var url by remember {
        mutableStateOf(AppPrefs.updateUrl(context).ifBlank { BuildConfig.UPDATE_URL })
    }
    var result by remember { mutableStateOf<UpdateResult?>(null) }
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var pendingFile by remember { mutableStateOf<File?>(null) }
    var error by remember { mutableStateOf("") }

    val startCheck: () -> Unit = check@{
        if (checking || downloading) return@check
        val target = url.trim()
        url = target
        AppPrefs.setUpdateUrl(context, target)
        scope.launch {
            checking = true
            error = ""
            result = null
            val r = UpdateManager.check(context, target)
            result = r
            if (r is UpdateResult.Failed) error = r.message
            checking = false
        }
    }

    val startDownload: (UpdateInfo) -> Unit = { info ->
        if (!downloading) {
            scope.launch {
                downloading = true
                progress = 0f
                error = ""
                runCatching {
                    UpdateManager.download(context, info.apkUrl, info.sha256) { progress = it }
                }.onSuccess { file ->
                    pendingFile = file
                    downloading = false
                    if (UpdateManager.canInstall(context)) {
                        runCatching { UpdateManager.install(context, file) }
                            .onFailure { error = "没拉起安装器：${it.message ?: "未知原因"}" }
                    } else {
                        UpdateManager.openInstallPermission(context)
                        error = "需要先允许「霜落」安装应用，回来后再点安装"
                    }
                }.onFailure {
                    downloading = false
                    error = it.message?.takeIf { m -> m.isNotBlank() } ?: "下载失败"
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (autoCheck && !checking && result == null) startCheck()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            // 二级页必须自己铺底色，否则会透出下面的关于页，看着像卡片叠在一起。
            .background(systemBg)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = scaffoldPadding.calculateTopPadding() + 8.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ---- 当前版本 ----
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(16.dp),
                cornerRadius = 20.dp,
            ) {
                Text("霜落", fontSize = 17.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(2.dp))
                Text(
                    "v${BuildConfig.VERSION_NAME} · ${UpdateManager.readableDate(BuildConfig.BUILD_TIME)}",
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(10.dp))
                InfoRow("作者", UpdateManager.AUTHOR)
                InfoRow("编译时间", UpdateManager.readableDate(BuildConfig.BUILD_TIME))
                InfoRow("开源协议", UpdateManager.LICENSE)
            }
        }

        // ---- 更新源 ----
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(16.dp),
                cornerRadius = 20.dp,
            ) {
                Text("更新源", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "填 GitHub Release 里 APK 的直链，文件名带上版本号；也可以填仓库的 releases/latest 地址。填完立即保存。",
                    fontSize = 11.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(10.dp))
                BasicTextField(
                    value = url,
                    onValueChange = {
                        val next = it.take(512)
                        url = next
                        error = ""
                        // 边输边存，退出页面再回来不会丢。
                        AppPrefs.setUpdateUrl(context, next)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.09f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    textStyle = TextStyle(
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurface,
                    ),
                    maxLines = 3,
                    cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
                if (url.isBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "示例：${UpdateManager.URL_HINT}",
                        fontSize = 10.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = startCheck,
                    minWidth = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    enabled = !checking && !downloading,
                ) {
                    Text(if (checking) "正在检查…" else "检查更新", fontSize = 14.sp)
                }
            }
        }

        // ---- 检查结果 ----
        if (error.isNotBlank()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(16.dp),
                    cornerRadius = 20.dp,
                ) {
                    Text(
                        error,
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }

        val state = result
        if (state is UpdateResult.Latest) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(16.dp),
                    cornerRadius = 20.dp,
                ) {
                    Text("已是最新版本", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "远端 v${state.remoteVersion}，本机 v${BuildConfig.VERSION_NAME}",
                        fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }
        if (state is UpdateResult.Available) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(16.dp),
                    cornerRadius = 20.dp,
                ) {
                    Text(
                        "发现新版本 v${state.info.versionName}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        buildString {
                            append("v")
                            append(state.info.versionName)
                            if (state.info.sizeBytes > 0) {
                                append(" · ")
                                append(formatSize(state.info.sizeBytes))
                            }
                            if (state.info.publishedAt.isNotBlank()) {
                                append(" · ")
                                append(state.info.publishedAt)
                            }
                        },
                        fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        state.info.apkUrl,
                        fontSize = 10.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 2,
                    )
                    if (state.info.notes.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            state.info.notes,
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    if (downloading) {
                        Spacer(Modifier.height(12.dp))
                        ProgressBar(progress)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "正在下载 ${(progress * 100).toInt()}%",
                            fontSize = 11.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { startDownload(state.info) },
                            minWidth = 0.dp,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColorsPrimary(),
                            enabled = !downloading,
                        ) {
                            Text(if (downloading) "下载中…" else "下载并安装", fontSize = 14.sp)
                        }
                        if (pendingFile != null) {
                            Button(
                                onClick = {
                                    val file = pendingFile ?: return@Button
                                    if (UpdateManager.canInstall(context)) {
                                        runCatching { UpdateManager.install(context, file) }
                                            .onFailure { error = "没拉起安装器：${it.message ?: "未知原因"}" }
                                    } else {
                                        UpdateManager.openInstallPermission(context)
                                    }
                                },
                                minWidth = 0.dp,
                            ) { Text("安装", fontSize = 14.sp) }
                        }
                    }
                }
            }
        }

        // ---- 更新日志 ----
        item {
            Text(
                "更新日志",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
        }
        Changelog.entries.forEach { entry ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(16.dp),
                    cornerRadius = 20.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "v${entry.version}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            entry.date,
                            fontSize = 11.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    entry.items.forEach { line ->
                        Row {
                            Text(
                                "·",
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                            Text(
                                line,
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(title: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(
            value,
            fontSize = 12.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun ProgressBar(progress: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.18f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MiuixTheme.colorScheme.primary),
        )
    }
}

private fun formatSize(bytes: Long): String {
    if (bytes <= 0) return ""
    val mb = bytes / 1024.0 / 1024.0
    return if (mb >= 1) String.format(java.util.Locale.US, "%.1f MB", mb)
    else String.format(java.util.Locale.US, "%.0f KB", bytes / 1024.0)
}
