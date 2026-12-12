package com.frostfall.snow.ui

import android.content.Context
import android.os.SystemClock
import android.graphics.BitmapFactory
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.viewinterop.AndroidView
import com.frostfall.snow.R
import com.frostfall.snow.data.ConfigStore
import com.frostfall.snow.data.SnowConfig
import com.frostfall.snow.data.TiltMode
import com.frostfall.snow.overlay.SnowScene
import com.frostfall.snow.overlay.SnowView
import com.frostfall.snow.util.RootShell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FrostfallLegacyScreen(
    monetEnabled: Boolean,
    onMonetChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var config by remember { mutableStateOf(ConfigStore.load(context)) }
    var rootAvailable by remember { mutableStateOf(false) }
    var moduleActive by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf(AppPage.HOME) }
    var cardFont by remember { mutableStateOf(AppPrefs.cardFont(context)) }

    BackHandler(enabled = page != AppPage.HOME) { page = AppPage.HOME }

    val activity = context as? ComponentActivity
    var lastRootCheck by remember { mutableStateOf(0L) }

    // root 只在进入/回到界面时检测一次，绝不再每 2.5 秒弹一次超级用户授权。
    // 模块心跳只读本地 SharedPreferences，不触发 root。
    LaunchedEffect(Unit) {
        lastRootCheck = SystemClock.elapsedRealtime()
        rootAvailable = withContext(Dispatchers.IO) { RootShell.available() }
        while (true) {
            moduleActive = withContext(Dispatchers.IO) { AppPrefs.moduleActive(context) }
            delay(2500)
        }
    }

    // 从后台回来时再检查一次 root；3 秒内不重复，避免刚打开就连续弹授权。
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val now = SystemClock.elapsedRealtime()
                if (now - lastRootCheck > 3000L) {
                    lastRootCheck = now
                    scope.launch {
                        rootAvailable = withContext(Dispatchers.IO) { RootShell.available() }
                    }
                }
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }

    // 滑动条拖动时合并写入，避免每一帧都落盘
    LaunchedEffect(config) {
        delay(260)
        withContext(Dispatchers.IO) { ConfigStore.save(context, config) }
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(9),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val names = withContext(Dispatchers.IO) {
                uris.mapNotNull { ConfigStore.addImage(context, it) }
            }
            if (names.isNotEmpty()) {
                config = config.copy(
                    images = (config.images + names).take(16),
                    revision = config.revision + 1,
                )
            }
        }
    }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = when (page) {
                    AppPage.HOME -> "霜落"
                    AppPage.THEME -> "主题"
                    AppPage.ABOUT -> "关于"
                },
                subtitle = when (page) {
                    AppPage.HOME -> "Frostfall · 锁屏与桌面雪花层"
                    AppPage.THEME -> "取色、卡片字体与返回手势"
                    AppPage.ABOUT -> "版本、包名与功能"
                },
            )
        },
    ) { innerPadding ->
        when (page) {
            AppPage.HOME -> LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                KsuStatusCard(
                    config = config,
                    fontIndex = cardFont,
                    rootReady = rootAvailable,
                    moduleActive = moduleActive,
                    onConfigChange = { config = it },
                )
            }

            item {
                HeroCard(config = config)
            }

            item { SmallTitle("场景") }
            item {
                SettingsCard {
                    SwitchRow(
                        title = "锁屏",
                        summary = "飘在最上层，盖住时钟与通知",
                        checked = config.lockScreen,
                        onChange = { config = config.copy(lockScreen = it) },
                    )
                    SwitchRow(
                        title = "桌面",
                        summary = "壁纸之上、应用图标之下",
                        checked = config.homeScreen,
                        onChange = { config = config.copy(homeScreen = it) },
                    )
                }
            }

            item { SmallTitle("形态") }
            item {
                SettingsCard {
                    ValueSlider(
                        title = "数量",
                        valueText = "${config.count}",
                        value = config.count.toFloat(),
                        range = 20f..80f,
                        keyPoints = listOf(44f),
                        onChange = { config = config.copy(count = it.roundToInt()) },
                    )
                    ValueSlider(
                        title = "大小",
                        valueText = String.format(Locale.US, "%.2f×", config.sizeScale),
                        value = config.sizeScale,
                        range = 0.4f..2.5f,
                        keyPoints = listOf(1f, 1.5f, 2f),
                        onChange = { config = config.copy(sizeScale = it) },
                    )
                    ValueSlider(
                        title = "速度",
                        valueText = String.format(Locale.US, "%.2f×", config.speedScale),
                        value = config.speedScale,
                        range = 0.2f..3f,
                        keyPoints = listOf(1f, 2f),
                        onChange = { config = config.copy(speedScale = it) },
                    )
                    ValueSlider(
                        title = "不透明度",
                        valueText = "${(config.opacity * 100).roundToInt()}%",
                        value = config.opacity,
                        range = 0.15f..1f,
                        onChange = { config = config.copy(opacity = it) },
                    )
                    Text(
                        text = "每片大小在屏幕短边 2.4%–6.6% 之间随机，下落速度在屏高 4.5%–8.0%/秒之间随机；上面的倍率会统一放大或缩小。",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            item { SmallTitle("自转") }
            item {
                SettingsCard {
                    SwitchRow(
                        title = "开启自转",
                        summary = "每片雪花绕自身中心旋转，方向与速度独立随机",
                        checked = config.spin,
                        onChange = { config = config.copy(spin = it) },
                    )
                    Text(
                        text = "自转只影响图案朝向，不影响下落方向和倾斜角度。",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            item { SmallTitle("倾斜") }
            item {
                SettingsCard {
                    Segmented(
                        options = listOf("随机", "固定", "陀螺仪"),
                        selected = config.tiltMode.ordinal,
                        onSelect = { index ->
                            config = config.copy(tiltMode = TiltMode.entries[index])
                        },
                    )
                    if (config.tiltMode != TiltMode.GYRO) {
                        ValueSlider(
                            title = if (config.tiltMode == TiltMode.RANDOM) "倾斜范围" else "倾斜角度",
                            valueText = String.format(Locale.US, "%+.0f°", config.tiltAngle),
                            value = config.tiltAngle,
                            range = -60f..60f,
                            onChange = { config = config.copy(tiltAngle = it) },
                        )
                    } else {
                        SwitchRow(
                            title = "反转方向",
                            summary = "雪花飘动与机身倾斜方向相反",
                            checked = config.gyroInvert,
                            onChange = { config = config.copy(gyroInvert = it) },
                        )
                        ValueSlider(
                            title = "重力灵敏度",
                            valueText = String.format(Locale.US, "%.2f×", config.gyroSensitivity),
                            value = config.gyroSensitivity,
                            range = 0.2f..3f,
                            onChange = { config = config.copy(gyroSensitivity = it) },
                        )
                    }
                    Text(
                        text = when (config.tiltMode) {
                            TiltMode.RANDOM -> "每片雪花独立随机取方向和倾斜幅度，不会整场朝同一个角度。"
                            TiltMode.FIXED -> "所有雪花沿同一角度斜落。"
                            TiltMode.GYRO -> "读取重力传感器，机身倾斜时雪流随之偏转。"
                        },
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            item { SmallTitle("帧率") }
            item {
                SettingsCard {
                    Segmented(
                        options = listOf("60", "90", "120"),
                        selected = when {
                            config.fps <= 70 -> 0
                            config.fps <= 100 -> 1
                            else -> 2
                        },
                        onSelect = { index ->
                            config = config.copy(fps = listOf(60, 90, 120)[index])
                        },
                    )
                    ValueSlider(
                        title = "自定义帧率",
                        valueText = "${config.fps} fps",
                        value = config.fps.toFloat(),
                        range = 30f..144f,
                        keyPoints = listOf(60f, 90f, 120f),
                        onChange = { config = config.copy(fps = it.roundToInt()) },
                    )
                    Text(
                        text = "按设定节流绘制。桌面会同时向系统申请对应刷新率，锁屏以节流为准。",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            item { SmallTitle("图片") }
            item {
                SettingsCard {
                    Text(
                        text = if (config.images.isEmpty()) {
                            "当前使用内置雪花。添加图片后会随机混用，建议 PNG 透明底、短边 256 px 以上。"
                        } else {
                            "共 ${config.images.size} 张自定义图片，与内置雪花随机混用。"
                        },
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(12.dp))
                    ImageGrid(
                        images = config.images,
                        onAdd = {
                            runCatching {
                                picker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            }
                        },
                        onDelete = { name ->
                            scope.launch {
                                withContext(Dispatchers.IO) { ConfigStore.deleteImage(context, name) }
                                config = config.copy(
                                    images = config.images - name,
                                    revision = config.revision + 1,
                                )
                            }
                        },
                    )
                    Spacer(Modifier.height(14.dp))
                    SwitchRow(
                        title = "图片圆角",
                        summary = "默认关闭；开启后只切自定义图片的角",
                        checked = config.imageCornerEnabled,
                        onChange = {
                            config = config.copy(
                                imageCornerEnabled = it,
                                imageCorner = if (it && config.imageCorner <= 0f) 0.12f else config.imageCorner,
                            )
                        },
                    )
                    if (config.imageCornerEnabled) {
                        ValueSlider(
                            title = "圆角大小",
                            valueText = if (config.imageCorner <= 0f) {
                                "直角"
                            } else {
                                "${(config.imageCorner * 100).roundToInt()}%"
                            },
                            value = config.imageCorner * 100f,
                            range = 0f..50f,
                            keyPoints = listOf(0f, 12f, 25f, 50f),
                            onChange = {
                                config = config.copy(
                                    imageCorner = (it / 100f).coerceIn(0f, 0.5f),
                                )
                            },
                        )
                    }
                    Text(
                        text = "透明底 PNG 会自动跳过圆角；内置雪花不受影响。",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }

            item { SmallTitle("生效") }
            item {
                SettingsCard {
                    Text(
                        text = if (rootAvailable) {
                            "已检测到 root。改动会实时下发；若宿主未重新注入，可结束对应进程使其重载。"
                        } else {
                            "未获得 root。多数改动可实时下发；结束桌面 / SystemUI 需要 root 权限。"
                        },
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (busy) return@Button
                                busy = true
                                scope.launch {
                                    withContext(Dispatchers.IO) { RootShell.restartLauncher() }
                                    delay(600)
                                    busy = false
                                }
                            },
                            enabled = rootAvailable && !busy,
                            minWidth = 0.dp,
                            modifier = Modifier.weight(1f),
                        ) { Text("重启桌面") }
                        Button(
                            onClick = {
                                if (busy) return@Button
                                busy = true
                                scope.launch {
                                    withContext(Dispatchers.IO) { RootShell.restartSystemUi() }
                                    delay(600)
                                    busy = false
                                }
                            },
                            enabled = rootAvailable && !busy,
                            minWidth = 0.dp,
                            modifier = Modifier.weight(1f),
                        ) { Text("重启系统界面") }
                    }
                }
            }

            item { SmallTitle("更多") }
            item {
                SettingsCard {
                    NavRow("主题", "莫奈取色、卡片字体、预测性返回") { page = AppPage.THEME }
                    NavRow("关于", "应用图标、名称、包名与功能") { page = AppPage.ABOUT }
                }
            }

            item {
                Text(
                    text = "Frostfall 1.5.1 · Miuix 0.9.4 · LSPosed / libxposed 兼容",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(start = 4.dp, top = 8.dp),
                )
            }
            }

            AppPage.THEME -> ThemePage(
                monetEnabled = monetEnabled,
                onMonetChange = onMonetChange,
                fontIndex = cardFont,
                onFontChange = {
                    cardFont = it
                    AppPrefs.setCardFont(context, it)
                },
            )

            AppPage.ABOUT -> AboutPage()
        }
    }
}


private enum class AppPage { HOME, THEME, ABOUT }

private data class CardFontStyle(val name: String, val sample: String)

private val cardFontStyles = listOf(
    CardFontStyle("标准", "LSPosed·root"),
    CardFontStyle("粗无衬线", "𝗟𝗦𝗣𝗼𝘀𝗲𝗱·𝗿𝗼𝗼𝘁"),
    CardFontStyle("手写体", "𝓛𝓢𝓟𝓸𝓼𝓮𝓭·𝓻𝓸𝓸𝓽"),
    CardFontStyle("粗斜体", "𝑳𝑺𝑷𝒐𝒔𝒆𝒅·𝒓𝒐𝒐𝒕"),
    CardFontStyle("斜体", "𝐿𝑆𝑃𝑜𝑠𝑒𝑑·𝑟𝑜𝑜𝑡"),
    CardFontStyle("无衬线斜体", "𝘓𝘚𝘗𝘰𝘴𝘦𝘥·𝘳𝘰𝘰𝘵"),
    CardFontStyle("等宽", "𝙻𝚂𝙿𝚘𝚜𝚎𝚍·𝚛𝚘𝚘𝚝"),
    CardFontStyle("双线体", "𝕃𝕊ℙ𝕠𝕤𝕖𝕕·𝕣𝕠𝕠𝕥"),
    CardFontStyle("哥特体", "𝕷𝕾𝕻𝖔𝖘𝖊𝖉·𝖗𝖔𝖔𝖙"),
)

@Composable
private fun KsuStatusCard(
    config: SnowConfig,
    fontIndex: Int,
    rootReady: Boolean,
    moduleActive: Boolean,
    onConfigChange: (SnowConfig) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var pendingSingle by remember { mutableStateOf<Job?>(null) }
    var lastTapAt by remember { mutableStateOf(0L) }
    var showDialog by remember { mutableStateOf(false) }
    var dialogLock by remember { mutableStateOf(config.lockScreen) }
    var dialogHome by remember { mutableStateOf(config.homeScreen) }

    val style = cardFontStyles.getOrElse(fontIndex) { cardFontStyles.first() }
    val dark = isSystemInDarkTheme()
    val ready = rootReady && moduleActive
    val working = ready && config.enabled
    // 照 LSPosed 概览页的状态卡做两套：工作中是绿色 + 右下角对勾，
    // 停止/权限未就绪是暗红 + 右下角橙色减号。倾斜反馈两套都保留。
    val accentColor = if (working) {
        if (dark) Color(0xFF36D167) else Color(0xFF1AA34A)
    } else {
        if (dark) Color(0xFFF0A33A) else Color(0xFFC96A20)
    }
    val cardColor = if (working) {
        if (dark) Color(0xFF1A3825) else Color(0xFFDFFAE4)
    } else {
        if (dark) Color(0xFF3A0D0D) else Color(0xFFFFE3DE)
    }
    val contentColor = if (working) {
        if (dark) Color(0xFFEAF7ED) else Color(0xFF164A29)
    } else {
        if (dark) Color(0xFFF7EDEC) else Color(0xFF5A1712)
    }
    val lsposedName = style.sample.substringBefore("·")
    val line2 = "桌面 ${if (config.homeScreen) "ON" else "OFF"} · 锁屏 ${if (config.lockScreen) "ON" else "OFF"}"
    val line3 = "$lsposedName ${if (moduleActive) "ON" else "OFF"} · root ${if (rootReady) "ON" else "OFF"}"

    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
        cornerRadius = 24.dp,
        colors = CardDefaults.defaultColors(color = cardColor, contentColor = contentColor),
        onClick = {
            val now = SystemClock.elapsedRealtime()
            if (now - lastTapAt in 1..340) {
                pendingSingle?.cancel()
                pendingSingle = null
                lastTapAt = 0L
                showDialog = false
                val nextEnabled = !config.enabled
                val bothOff = !config.lockScreen && !config.homeScreen
                onConfigChange(
                    config.copy(
                        enabled = nextEnabled,
                        lockScreen = if (nextEnabled && bothOff) true else config.lockScreen,
                        homeScreen = if (nextEnabled && bothOff) true else config.homeScreen,
                    ),
                )
            } else {
                lastTapAt = now
                pendingSingle?.cancel()
                pendingSingle = scope.launch {
                    delay(300)
                    dialogLock = config.lockScreen
                    dialogHome = config.homeScreen
                    showDialog = true
                    pendingSingle = null
                }
            }
        },
        showIndication = true,
        pressFeedbackType = PressFeedbackType.Tilt,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(158.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 27.dp, y = 31.dp)
                    .size(110.dp),
            ) {
                val stroke = 12.dp.toPx()
                drawCircle(
                    color = accentColor.copy(alpha = 0.14f),
                    radius = size.minDimension * 0.47f,
                )
                drawCircle(
                    color = accentColor,
                    radius = size.minDimension * 0.47f,
                    style = Stroke(width = stroke),
                )
                if (working) {
                    drawLine(
                        color = accentColor,
                        start = Offset(size.width * 0.29f, size.height * 0.52f),
                        end = Offset(size.width * 0.44f, size.height * 0.68f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = accentColor,
                        start = Offset(size.width * 0.44f, size.height * 0.68f),
                        end = Offset(size.width * 0.73f, size.height * 0.35f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                } else {
                    drawLine(
                        color = accentColor,
                        start = Offset(size.width * 0.30f, size.height * 0.52f),
                        end = Offset(size.width * 0.70f, size.height * 0.52f),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                if (!ready) {
                    Text(
                        text = "权限未就绪",
                        fontSize = 12.sp,
                        color = accentColor,
                    )
                    Spacer(Modifier.height(1.dp))
                }
                Text(
                    text = if (working) "工作中" else "未工作",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(text = line2, fontSize = 15.sp)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = line3,
                    fontSize = 13.sp,
                    color = if (ready) contentColor.copy(alpha = 0.72f) else accentColor,
                )
            }
        }
    }

    if (showDialog) {
        SceneDialog(
            lock = dialogLock,
            home = dialogHome,
            onLockChange = { dialogLock = it },
            onHomeChange = { dialogHome = it },
            onDismiss = { showDialog = false },
            onConfirm = {
                onConfigChange(config.copy(lockScreen = dialogLock, homeScreen = dialogHome))
                showDialog = false
            },
        )
    }
}

@Composable
private fun SceneDialog(
    lock: Boolean,
    home: Boolean,
    onLockChange: (Boolean) -> Unit,
    onHomeChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            insideMargin = PaddingValues(20.dp),
            cornerRadius = 24.dp,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("场景", style = MiuixTheme.textStyles.headline2)
                Text(
                    "勾选后点确定生效。只改场景，不会改变总开关。",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(6.dp))
                SwitchRow(
                    title = "锁屏",
                    summary = "锁屏上显示雪花",
                    checked = lock,
                    onChange = onLockChange,
                )
                SwitchRow(
                    title = "桌面",
                    summary = "壁纸之上、图标之下",
                    checked = home,
                    onChange = onHomeChange,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onDismiss,
                        minWidth = 0.dp,
                        modifier = Modifier.weight(1f),
                    ) { Text("取消") }
                    Button(
                        onClick = onConfirm,
                        minWidth = 0.dp,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) { Text("确定") }
                }
            }
        }
    }
}

@Composable
private fun ThemePage(
    monetEnabled: Boolean,
    onMonetChange: (Boolean) -> Unit,
    fontIndex: Int,
    onFontChange: (Int) -> Unit,
) {
    // 开莫奈取色会触发主题重组/重建，普通 remember 会把列表滚回顶部。
    // 用可保存的 LazyListState 固定滚动位置。
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { SmallTitle("取色") }
        item {
            SettingsCard {
                SwitchRow(
                    title = "莫奈取色",
                    summary = "默认关闭；开启后跟随壁纸取色",
                    checked = monetEnabled,
                    onChange = onMonetChange,
                )
                Text(
                    "关闭时使用霜落自己的深色 / 浅色主题。部分机型没有动态取色，开启后可能无变化。",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }

        item { SmallTitle("卡片字体") }
        item {
            SettingsCard {
                cardFontStyles.forEachIndexed { index, style ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable { onFontChange(index) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(style.name, style = MiuixTheme.textStyles.body1)
                            Text(
                                "「${style.sample}」",
                                style = MiuixTheme.textStyles.footnote2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                        if (index == fontIndex) {
                            Text("✓", color = MiuixTheme.colorScheme.primary)
                        }
                    }
                }
                Text(
                    "只改变大卡片第三行的花字，不影响其它文字。",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }

        item { SmallTitle("返回手势") }
        item {
            SettingsCard {
                Text(
                    "已启用预测性返回：在主题 / 关于页从屏幕边缘返回，会退回主页。",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Text(
                    "此功能因机型而异。",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun AboutPage() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF101827)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = "霜落图标",
                        modifier = Modifier.size(76.dp),
                        contentScale = ContentScale.Fit,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text("霜落", style = MiuixTheme.textStyles.headline2)
                Text(
                    "com.frostfall.snow",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        item { SmallTitle("功能") }
        item {
            SettingsCard {
                FeatureLine("锁屏最上层、桌面图标之下的飘雪层")
                FeatureLine("通知面板展开时显示雪花")
                FeatureLine("自定义图片与内置雪晶随机混用")
                FeatureLine("每片独立随机斜切与自转")
                FeatureLine("LSPosed 风格双态大卡片")
                FeatureLine("莫奈取色与卡片花字")
            }
        }
    }
}

@Composable
private fun FeatureLine(text: String) {
    Text(
        text = "· $text",
        style = MiuixTheme.textStyles.footnote1,
        color = MiuixTheme.colorScheme.onSurface,
    )
}

@Composable
private fun NavRow(title: String, summary: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MiuixTheme.textStyles.body1)
            Text(
                summary,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        Text("›", color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
    }
}

@Composable
private fun HeroCard(config: SnowConfig) {
    // 去掉预览右上角的开关。预览始终显示雪，只由上方大卡片控制总开关。
    val previewConfig = config.copy(enabled = true)
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
        cornerRadius = 24.dp,
        colors = CardDefaults.defaultColors(color = Color(0xFF0B0E14), contentColor = Color.White),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF141A24), Color(0xFF080A0F), Color(0xFF1A2230)),
                    ),
                ),
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx -> SnowView(ctx, SnowScene.PREVIEW, autoConfig = false) },
                update = { it.setConfig(previewConfig) },
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "实时预览",
                        style = MiuixTheme.textStyles.headline2,
                        color = Color(0xFFF4F7FF),
                    )
                    Text(
                        text = "${config.count} 片 · ${config.fps} fps",
                        style = MiuixTheme.textStyles.footnote2,
                        color = Color(0xFF9AA6BC),
                    )
                }
                Text(
                    text = "落雪无声，界面照旧。",
                    style = MiuixTheme.textStyles.footnote2,
                    color = Color(0xFF6E7A90),
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        cornerRadius = 18.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MiuixTheme.textStyles.body1)
            Text(
                text = summary,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ValueSlider(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    keyPoints: List<Float>? = null,
    onChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MiuixTheme.textStyles.body1, modifier = Modifier.weight(1f))
            Text(
                text = valueText,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            keyPoints = keyPoints,
            showKeyPoints = keyPoints != null,
            magnetThreshold = 0.03f,
        )
    }
}

@Composable
private fun Segmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEachIndexed { index, label ->
            Button(
                onClick = { onSelect(index) },
                minWidth = 0.dp,
                minHeight = 38.dp,
                cornerRadius = 12.dp,
                modifier = Modifier.weight(1f),
                colors = if (index == selected) {
                    ButtonDefaults.buttonColorsPrimary()
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Text(label, style = MiuixTheme.textStyles.footnote1)
            }
        }
    }
}

@Composable
private fun ImageGrid(
    images: List<String>,
    onAdd: () -> Unit,
    onDelete: (String) -> Unit,
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (images.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                images.forEach { name ->
                    Thumb(context = context, name = name, onDelete = { onDelete(name) })
                }
            }
        }
        Button(
            onClick = onAdd,
            minWidth = 0.dp,
            minHeight = 44.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("添加图片") }
    }
}

@Composable
private fun Thumb(context: Context, name: String, onDelete: () -> Unit) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, name) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(ConfigStore.imagesDir(context), name)
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(modifier = Modifier.size(66.dp)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .background(MiuixTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            bitmap?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } ?: Text("…", style = MiuixTheme.textStyles.footnote2)
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(22.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Color(0xCC000000))
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "×",
                color = Color.White,
                style = MiuixTheme.textStyles.footnote2,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
    }
}
