package com.frostfall.snow.ui

import android.app.Activity
import android.content.Context
import android.graphics.BitmapFactory
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frostfall.snow.ui.liquid.FloatingBottomBar
import com.frostfall.snow.ui.liquid.FloatingBottomBarItem
import com.frostfall.snow.ui.liquid.LocalFloatingBottomBarReflectionLayer
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.frostfall.snow.BuildConfig
import com.frostfall.snow.R
import com.frostfall.snow.ui.glow.HyperGlowSplashView
import com.frostfall.snow.data.ConfigStore
import com.frostfall.snow.data.SnowConfig
import com.frostfall.snow.data.TiltMode
import com.frostfall.snow.overlay.SnowScene
import com.frostfall.snow.overlay.SnowView
import com.frostfall.snow.util.RootShell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ListPopupDefaults
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.layout.DialogDefaults
import top.yukonga.miuix.kmp.window.WindowDialog
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.roundToInt

/** 与 KernelSU 同款的两档底色：深色纯黑，浅色浅灰。 */
private val ksuDarkBackground = Color(0xFF000000)
private val ksuLightBackground = Color(0xFFF2F2F2)

private val onboardingGradient = Brush.linearGradient(
    listOf(Color(0xFFC9D8FF), Color(0xFFF4D6E7), Color(0xFFFFF3EA)),
)

@Composable
fun FrostfallScreen(
    monetEnabled: Boolean,
    onMonetChange: (Boolean) -> Unit,
    background: AppBackground,
    onBackgroundChange: (AppBackground) -> Unit,
    updateRequest: Int = 0,
) {
    val context = LocalContext.current
    var onboarded by rememberSaveable { mutableStateOf(AppPrefs.onboarded(context)) }
    var showOnboarding by rememberSaveable { mutableStateOf(false) }
    var onboardingFast by rememberSaveable { mutableStateOf(false) }

    AnimatedContent(
        targetState = !onboarded || showOnboarding,
        transitionSpec = {
            fadeIn(tween(if (showOnboarding) 100 else 300)) togetherWith fadeOut(tween(300))
        },
        modifier = Modifier.fillMaxSize(),
        label = "onboardingVisibility",
    ) { inOnboarding ->
        if (inOnboarding) {
            Onboarding(
                fastWelcome = onboardingFast,
                onDone = { ui ->
                    AppPrefs.setDeviceUi(context, ui)
                    AppPrefs.setOnboarded(context, true)
                    onboarded = true
                    showOnboarding = false
                },
            )
        } else {
            AppShell(
                monetEnabled = monetEnabled,
                onMonetChange = onMonetChange,
                background = background,
                onBackgroundChange = onBackgroundChange,
                onShowOnboarding = {
                    onboardingFast = true
                    showOnboarding = true
                },
                updateRequest = updateRequest,
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/* 开场：HyperCeiler 式渐变 + 功能介绍 + 首次机型选择                    */
/* ------------------------------------------------------------------ */

@Composable
private fun Onboarding(fastWelcome: Boolean = false, onDone: (DeviceUi) -> Unit) {
    val context = LocalContext.current
    DisposableEffect(context) {
        val window = (context as? Activity)?.window
        if (window == null) {
            onDispose {}
        } else {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            val oldStatus = controller.isAppearanceLightStatusBars
            val oldNav = controller.isAppearanceLightNavigationBars
            controller.isAppearanceLightStatusBars = true
            controller.isAppearanceLightNavigationBars = true
            onDispose {
                controller.isAppearanceLightStatusBars = oldStatus
                controller.isAppearanceLightNavigationBars = oldNav
            }
        }
    }
    var step by rememberSaveable { mutableStateOf(0) }
    var selected by rememberSaveable { mutableStateOf(DeviceInfo.snapshot().suggested.name) }
    var agreed by rememberSaveable { mutableStateOf(false) }
    var showOrange by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(onboardingGradient),
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                if (targetState > initialState) {
                    (slideInHorizontally(tween(320)) { it / 5 } + fadeIn(tween(260)))
                        .togetherWith(slideOutHorizontally(tween(240)) { -it / 5 } + fadeOut(tween(180)))
                } else {
                    (slideInHorizontally(tween(320)) { -it / 5 } + fadeIn(tween(260)))
                        .togetherWith(slideOutHorizontally(tween(240)) { it / 5 } + fadeOut(tween(180)))
                }
            },
            label = "onboardingStep",
        ) { current ->
            when (current) {
                0 -> WelcomeScreen(fast = fastWelcome, onNext = { step = 1 })
                1 -> TermsScreen(
                    agreed = agreed,
                    onAgreedChange = { agreed = it },
                    onAgree = { step = 2 },
                    onBack = { step = 0 },
                )
                2 -> FeatureIntroScreen(onNext = { step = 3 }, onBack = { step = 1 })
                3 -> FlakeIntroScreen(onNext = { step = 4 }, onBack = { step = 2 })
                4 -> PermissionScreen(onNext = { step = 5 }, onBack = { step = 3 })
                5 -> ModelIntroScreen(
                    selected = DeviceUi.valueOf(selected),
                    onSelect = { selected = it.name },
                    onOrange = { showOrange = true },
                    onNext = { step = 6 },
                    onBack = { step = 4 },
                )
                else -> FinishScreen(
                    onDone = { onDone(DeviceUi.valueOf(selected)) },
                )
            }
        }
    }
    OrangeNotice(show = showOrange, onDismiss = { showOrange = false })
}

@Composable
private fun WelcomeScreen(fast: Boolean = false, onNext: () -> Unit) {
    // 先立即铺底色和文字，把开销较大的 shader 光幕推迟到下一帧，避免点开用户引导时先卡一下。
    var glowReady by remember { mutableStateOf(false) }
    LaunchedEffect(fast) {
        delay(if (fast) 0 else 120)
        glowReady = true
    }
    var shown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(fast) {
        delay(if (fast) 0 else 60)
        shown = true
    }
    var buttonShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(fast) {
        delay(if (fast) 0 else 1340)
        buttonShown = true
    }
    val enter by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(760),
        label = "welcomeEnter",
    )
    val buttonIn by animateFloatAsState(
        targetValue = if (buttonShown) 1f else 0f,
        animationSpec = tween(450),
        label = "welcomeButton",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF6F1F3)),
    ) {
        if (glowReady) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context -> HyperGlowSplashView(context) },
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 54.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(104.dp))
            Box(
                modifier = Modifier
                    .size(136.dp)
                    .graphicsLayer {
                        alpha = enter
                        scaleX = 0.86f + 0.14f * enter
                        scaleY = 0.86f + 0.14f * enter
                    }
                    .clip(RoundedCornerShape(38.dp))
                    .background(Color(0xFF0D1017)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
            Spacer(Modifier.height(26.dp))
            Text(
                "霜落",
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF15171C),
                modifier = Modifier.graphicsLayer {
                    alpha = enter
                    translationY = (1f - enter) * 16f
                },
            )
            Text(
                "FROSTFALL",
                fontSize = 15.sp,
                fontFamily = FontFamily(Font(R.font.cinzel)),
                fontWeight = FontWeight.Medium,
                letterSpacing = 3.sp,
                color = Color(0xFF6A6F7C),
                modifier = Modifier.graphicsLayer { alpha = enter },
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "锁屏与桌面之间，下一场安静的雪。",
                fontSize = 14.sp,
                color = Color(0xFF6A6F7C),
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer { alpha = enter },
            )
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF3F4350).copy(alpha = 0.78f))
                    .clickable(onClick = onNext),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(26.dp)) {
                    val w = size.width
                    val h = size.height
                    drawLine(
                        color = Color.White,
                        start = Offset(w * 0.18f, h * 0.5f),
                        end = Offset(w * 0.82f, h * 0.5f),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(w * 0.56f, h * 0.24f),
                        end = Offset(w * 0.82f, h * 0.5f),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(w * 0.56f, h * 0.76f),
                        end = Offset(w * 0.82f, h * 0.5f),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "轻触继续",
                fontSize = 12.sp,
                color = Color(0xFF777C88),
                modifier = Modifier.graphicsLayer { alpha = enter },
            )
        }
    }
}

private val USER_AGREEMENT = """
《霜落用户协议》

生效日期：2026 年 11 月 29 日

一、服务说明
霜落（Frostfall）是一款在 Android 设备本地运行的锁屏与桌面飘雪模块，需配合 LSPosed 或 root 环境使用。本应用仅提供视觉效果与本地设置，不提供账号、云同步或在线内容服务。

二、使用条件
1. 你应确认设备已解锁、具备安装模块的能力，并在操作前自行备份重要数据。
2. 修改系统界面存在风险，可能出现界面异常、无法开机等情况，你应自行承担相关后果。
3. 不得将本应用用于违法、侵权、干扰他人设备或破坏系统稳定的行为。

三、权限与数据
本应用不主动收集、不上传、不出售你的个人信息。设备型号、系统版本、LSPosed 与 root 状态仅在本机读取，用于界面适配和功能判断；设置项与雪花素材仅保存在本机。你主动提交问题反馈时，反馈内容、可选联系方式、截图附件以及诊断信息才会通过反馈通道发送。

四、知识产权
应用界面、图标与代码归开发者所有。你自行添加的图片素材权利归你，你应确保有权使用，并自行承担由此产生的责任。

五、免责声明
本应用按“现状”提供，不保证兼容所有设备与系统版本。因使用或无法使用本应用造成的损失，开发者不承担法律责任；法律另有规定的除外。

六、协议变更与终止
版本更新可能调整功能与条款，更新后继续使用视为接受变更。你可以随时卸载本应用以停止使用。

七、联系方式
如对协议有疑问，可通过应用内反馈渠道联系开发者。


《霜落隐私政策》

1. 本应用不建立用户账户，不收集姓名、手机号、位置、通讯录、照片等个人信息。
2. 为实现飘雪与界面适配，应用仅在本机读取屏幕尺寸、系统版本、机型、LSPosed 与 root 状态。
3. 你选择的本地图片只在本机读取并用于生成雪花，不会上传到服务器。
4. 应用不集成广告、统计 SDK；除你主动提交的问题反馈外，不向第三方共享或出售数据。反馈内容、可选联系方式、截图附件和诊断信息仅用于处理你提交的问题。
5. 卸载应用后，本地设置与缓存随应用数据一并删除；已经提交的反馈邮件按反馈服务的留存规则处理。
    """.trimIndent()

@Composable
private fun TermsScreen(
    agreed: Boolean,
    onAgreedChange: (Boolean) -> Unit,
    onAgree: () -> Unit,
    onBack: () -> Unit,
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 54.dp),
    ) {
        Text("协议与声明", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15171C))
        Spacer(Modifier.height(8.dp))
        Text(
            "使用霜落前，请阅读并同意以下条款",
            fontSize = 14.sp,
            color = Color(0xFF4A4F5E).copy(alpha = 0.86f),
        )
        Spacer(Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.58f)),
        ) {
            Text(
                USER_AGREEMENT,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                fontSize = 13.sp,
                lineHeight = 21.sp,
                color = Color(0xFF2B2F3A),
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onAgreedChange(!agreed) }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val shape = RoundedCornerShape(6.dp)
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(shape)
                    .background(if (agreed) Color(0xFF3482FF) else Color.White.copy(alpha = 0.8f))
                    .border(1.dp, if (agreed) Color(0xFF3482FF) else Color(0x33000000), shape),
                contentAlignment = Alignment.Center,
            ) {
                if (agreed) Text("✓", fontSize = 14.sp, color = Color.White)
            }
            Spacer(Modifier.width(10.dp))
            Text(
                "我已阅读并同意上述《用户协议》与《隐私政策》",
                fontSize = 13.sp,
                color = Color(0xFF3F4350),
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(
                text = "返回",
                onClick = onBack,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = onAgree,
                enabled = agreed,
                minWidth = 0.dp,
                modifier = Modifier.weight(2f),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) { Text("同意并继续") }
        }
    }
}

@Composable
private fun FeatureIntroScreen(onNext: () -> Unit, onBack: () -> Unit) {
    var shown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(40)
        shown = true
    }
    val headerIn by animateFloatAsState(if (shown) 1f else 0f, tween(420), label = "featureHeader")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 26.dp, vertical = 58.dp),
    ) {
        Column(
            modifier = Modifier.graphicsLayer {
                alpha = headerIn
                translationY = (1f - headerIn) * 28f
            },
        ) {
            Text(
                if (BuildConfig.PREVIEW) "FROSTFALL ${BuildConfig.VERSION_NAME} · 空壳预览包" else "FROSTFALL ${BuildConfig.VERSION_NAME} · 功能介绍",
                fontSize = 13.sp,
                color = Color(0xFF6A6F7C),
            )
            Text("下一场安静的雪", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15171C))
            if (BuildConfig.PREVIEW) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF3E2C9))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFB4762A)),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "空壳预览包 · 界面可看，无任何实际效果",
                        fontSize = 12.sp,
                        color = Color(0xFF8A5A16),
                    )
                }
            }
        }
        Spacer(Modifier.height(26.dp))
        OnboardFeature("锁屏与桌面双层", "锁屏覆盖在最上层，桌面藏在图标之下。", 0, shown)
        OnboardFeature("自己的雪花素材", "内置雪晶与自定义图片随机混用，可调圆角。", 1, shown)
        OnboardFeature("跟着手机倾斜", "每片独立自转、斜切与完整翻面。", 2, shown)
        OnboardFeature("按系统适配", "HyperOS、ColorOS、OrangeOS 已适配。", 3, shown)
        OnboardFeature("重写的 Miuix 界面", "设置、关于与下拉全部换成 Miuix 原生组件，配液态玻璃底栏。", 4, shown)
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onBack,
                minWidth = 0.dp,
                modifier = Modifier.weight(1f),
            ) { Text("上一步") }
            Button(
                onClick = onNext,
                minWidth = 0.dp,
                modifier = Modifier.weight(2f),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) { Text("下一步") }
        }
    }
}

/** 引导第三步：先挑要飘的素材，四类里至少留一种。 */
@Composable
private fun FlakeIntroScreen(onNext: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var shown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(40)
        shown = true
    }
    val headerIn by animateFloatAsState(if (shown) 1f else 0f, tween(420), label = "flakeHeader")
    var config by remember { mutableStateOf(ConfigStore.load(context)) }
    var hint by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun apply(next: SnowConfig) {
        config = next
        scope.launch(Dispatchers.IO) { ConfigStore.save(context, next) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 26.dp, vertical = 58.dp),
    ) {
        Column(
            modifier = Modifier.graphicsLayer {
                alpha = headerIn
                translationY = (1f - headerIn) * 28f
            },
        ) {
            Text("首次使用", fontSize = 13.sp, color = Color(0xFF6A6F7C))
            Text("飘什么", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15171C))
            Text(
                "四类素材随机混着飘，之后可以在设置里改。",
                fontSize = 13.sp,
                color = Color(0xFF666C78),
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Spacer(Modifier.height(20.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(0.dp),
            cornerRadius = 20.dp,
            colors = CardDefaults.defaultColors(
                color = Color.White.copy(alpha = 0.72f),
                contentColor = Color(0xFF15171C),
            ),
        ) {
            FlakeIntroRow("飘落雪花", "六枝雪晶", config.showCrystal) { on ->
                if (!on && !config.showStar && !config.showDot && !config.showImage) {
                    hint = true
                } else {
                    hint = false
                    apply(config.copy(showCrystal = on))
                }
            }
            FlakeIntroRow("飘落四芒星", "细长星芒", config.showStar) { on ->
                if (!on && !config.showCrystal && !config.showDot && !config.showImage) {
                    hint = true
                } else {
                    hint = false
                    apply(config.copy(showStar = on))
                }
            }
            FlakeIntroRow("飘落雪点", "细小雪粒", config.showDot) { on ->
                if (!on && !config.showCrystal && !config.showStar && !config.showImage) {
                    hint = true
                } else {
                    hint = false
                    apply(config.copy(showDot = on))
                }
            }
            FlakeIntroRow("飘落图片", "自己添加的图片素材", config.showImage) { on ->
                if (!on && !config.showCrystal && !config.showStar && !config.showDot) {
                    hint = true
                } else {
                    hint = false
                    apply(config.copy(showImage = on))
                }
            }
        }
        Text(
            if (hint) "至少留一种，雪才飘得起来" else "图片可以在设置里随时添加",
            fontSize = 12.sp,
            color = if (hint) Color(0xFFB4523F) else Color(0xFF777C88),
            modifier = Modifier.padding(top = 10.dp, start = 4.dp),
        )
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onBack, minWidth = 0.dp, modifier = Modifier.weight(1f)) { Text("上一步") }
            Button(
                onClick = onNext,
                minWidth = 0.dp,
                modifier = Modifier.weight(2f),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) { Text("下一步") }
        }
    }
}

@Composable
private fun FlakeIntroRow(
    title: String,
    summary: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color(0xFF15171C))
            Text(summary, fontSize = 12.sp, color = Color(0xFF6A6F7C))
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun OnboardFeature(
    title: String,
    summary: String,
    index: Int,
    shown: Boolean,
) {
    AnimatedVisibility(
        visible = shown,
        enter = slideInVertically(
            animationSpec = tween(420, delayMillis = 90 + index * 80),
            initialOffsetY = { it / 3 },
        ) + fadeIn(tween(320, delayMillis = 90 + index * 80)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 3.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF394150)),
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color(0xFF1B1E25))
                Text(summary, fontSize = 13.sp, color = Color(0xFF666C78))
            }
        }
    }
}

@Composable
private fun ModelIntroScreen(
    selected: DeviceUi,
    onSelect: (DeviceUi) -> Unit,
    onOrange: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
) {
    var shown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(40)
        shown = true
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 26.dp, vertical = 58.dp),
    ) {
        Text("首次使用", fontSize = 13.sp, color = Color(0xFF6A6F7C))
        Text("选择你的系统", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15171C))
        Text(
            "之后可以在设置里随时更改；OrangeOS 暂时不可用。",
            fontSize = 13.sp,
            color = Color(0xFF666C78),
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(Modifier.height(24.dp))
        DeviceUi.entries.forEachIndexed { index, ui ->
            AnimatedVisibility(
                visible = shown,
                enter = slideInVertically(
                    animationSpec = tween(420, delayMillis = 80 + index * 80),
                    initialOffsetY = { it / 3 },
                ) + fadeIn(tween(320, delayMillis = 80 + index * 80)),
            ) {
                Column {
                    ModelCard(
                        ui = ui,
                        selected = ui == selected,
                        onClick = {
                            if (ui.available) onSelect(ui) else onOrange()
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onBack, minWidth = 0.dp, modifier = Modifier.weight(1f)) {
                Text("上一步")
            }
            Button(
                onClick = onNext,
                minWidth = 0.dp,
                modifier = Modifier.weight(2f),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) { Text("下一步") }
        }
    }
}


@Composable
private fun PermissionScreen(onNext: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var checking by remember { mutableStateOf(true) }
    var rootReady by remember { mutableStateOf(false) }
    var moduleReady by remember { mutableStateOf(false) }
    var version by remember { mutableStateOf(1) }

    LaunchedEffect(version) {
        checking = true
        val root = withContext(Dispatchers.IO) { RootShell.available() }
        val active = withContext(Dispatchers.IO) { AppPrefs.moduleActive(context) }
        rootReady = root
        moduleReady = active
        checking = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 26.dp, vertical = 54.dp),
    ) {
        Text("首次使用", fontSize = 13.sp, color = Color(0xFF6A6F7C))
        Text("设备权限", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15171C))
        Text(
            "霜落需要 root 与 LSPosed 模块，才能把雪花写入锁屏和桌面。",
            fontSize = 13.sp,
            color = Color(0xFF666C78),
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(Modifier.height(24.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(0.dp),
            cornerRadius = 20.dp,
            colors = CardDefaults.defaultColors(
                color = Color.White.copy(alpha = 0.72f),
                contentColor = Color(0xFF15171C),
            ),
        ) {
            Column {
                PermissionRow(
                    title = "root 权限",
                    summary = "读取系统状态、写入锁屏与桌面",
                    state = if (checking) 0 else if (rootReady) 1 else 2,
                )
                Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(0.6.dp).background(Color(0x1A000000)))
                PermissionRow(
                    title = "LSPosed 模块",
                    summary = "模块已启用并作用于桌面与 SystemUI",
                    state = if (checking) 0 else if (moduleReady) 1 else 2,
                )
            }
        }
        Text(
            "如果刚在 LSPosed 中启用模块，先重启桌面或 SystemUI 再重新检测。也可以先继续，稍后在设置里处理。",
            fontSize = 12.sp,
            color = Color(0xFF6A6F7C),
            lineHeight = 18.sp,
            modifier = Modifier.padding(top = 12.dp, start = 4.dp, end = 4.dp),
        )
        Spacer(Modifier.height(10.dp))
        TextButton(
            text = if (checking) "检测中…" else "重新检测",
            onClick = { if (!checking) version++ },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.textButtonColorsPrimary(),
        )
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onBack, minWidth = 0.dp, modifier = Modifier.weight(1f)) {
                Text("上一步")
            }
            Button(
                onClick = onNext,
                minWidth = 0.dp,
                modifier = Modifier.weight(2f),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) { Text("下一步") }
        }
    }
}

@Composable
private fun PermissionRow(title: String, summary: String, state: Int) {
    val color = when (state) {
        1 -> Color(0xFF2E9E5B)
        2 -> Color(0xFFD68A2E)
        else -> Color(0xFF8B919C)
    }
    val label = when (state) {
        1 -> "正常"
        2 -> "未检测到"
        else -> "检测中"
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(color.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(18.dp)) {
                val r = size.minDimension * 0.42f
                drawCircle(color, radius = r, style = Stroke(1.6.dp.toPx()))
                if (state == 1) {
                    drawLine(color, Offset(size.width * 0.28f, size.height * 0.52f), Offset(size.width * 0.44f, size.height * 0.68f), 2.2.dp.toPx(), StrokeCap.Round)
                    drawLine(color, Offset(size.width * 0.44f, size.height * 0.68f), Offset(size.width * 0.74f, size.height * 0.34f), 2.2.dp.toPx(), StrokeCap.Round)
                } else if (state == 2) {
                    drawLine(color, Offset(size.width * 0.36f, size.height * 0.36f), Offset(size.width * 0.64f, size.height * 0.64f), 2.2.dp.toPx(), StrokeCap.Round)
                    drawLine(color, Offset(size.width * 0.64f, size.height * 0.36f), Offset(size.width * 0.36f, size.height * 0.64f), 2.2.dp.toPx(), StrokeCap.Round)
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(summary, fontSize = 12.sp, color = Color(0xFF6A6F7C))
        }
        Text(label, fontSize = 12.sp, color = color)
    }
}

@Composable
private fun FinishScreen(onDone: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F7F7))
            .padding(horizontal = 24.dp, vertical = 54.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(0.34f))
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF0D1017)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Spacer(Modifier.height(24.dp))
        Text("霜落", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15171C))
        Spacer(Modifier.height(18.dp))
        Text("欢迎来到 霜落", fontSize = 17.sp, color = Color(0xFF6A6F7C))
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onDone,
            modifier = Modifier.fillMaxWidth(),
            minWidth = 0.dp,
            minHeight = 56.dp,
            cornerRadius = 28.dp,
        ) { Text("开始使用", fontSize = 16.sp) }
    }
}

/* ------------------------------------------------------------------ */
/* 主界面：底栏两个页，首页只显示机型和开关，设置里放全部配置             */
/* ------------------------------------------------------------------ */

@Composable
private fun AppShell(
    monetEnabled: Boolean,
    onMonetChange: (Boolean) -> Unit,
    background: AppBackground,
    onBackgroundChange: (AppBackground) -> Unit,
    onShowOnboarding: () -> Unit,
    updateRequest: Int = 0,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val device = remember { DeviceInfo.snapshot() }
    var config by remember { mutableStateOf(ConfigStore.load(context)) }
    var rootReady by remember { mutableStateOf(false) }
    var moduleActive by remember { mutableStateOf(false) }
    var checked by remember { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf(0) }
    // 子页面：0 = 不在子页面，1 = 主题。
    var subPage by rememberSaveable { mutableStateOf(0) }

    // 点通知进来：直接落到更新页。
    LaunchedEffect(updateRequest) {
        if (updateRequest > 0) subPage = 3
    }

    /*
     * 自动检查更新：每 12 小时最多一次，发现新版本发系统通知。
     * 同一个版本只通知一次，避免反复打扰。
     */
    var pendingNotice by remember { mutableStateOf<UpdateInfo?>(null) }
    val notifyPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val info = pendingNotice
        pendingNotice = null
        if (granted && info != null) UpdateNotifier.show(context, info)
    }
    LaunchedEffect(Unit) {
        if (BuildConfig.PREVIEW) return@LaunchedEffect
        val now = System.currentTimeMillis()
        if (now - AppPrefs.lastUpdateCheckAt(context) < 12 * 60 * 60 * 1000L) return@LaunchedEffect
        AppPrefs.setLastUpdateCheckAt(context, now)
        val result = UpdateManager.check(context, UpdateManager.MANIFEST_URL)
        if (result is UpdateResult.Available &&
            AppPrefs.notifiedVersion(context) != result.info.versionName
        ) {
            AppPrefs.setNotifiedVersion(context, result.info.versionName)
            if (UpdateNotifier.canNotify(context)) {
                UpdateNotifier.show(context, result.info)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pendingNotice = result.info
                notifyPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
    var ui by remember {
        mutableStateOf(
            runCatching { DeviceUi.valueOf(AppPrefs.deviceUi(context)) }
                .getOrDefault(device.suggested),
        )
    }
    var cardFont by remember { mutableStateOf(AppPrefs.cardFont(context)) }
    var predictiveBack by remember { mutableStateOf(AppPrefs.predictiveBack(context)) }
    var backStyle by remember { mutableStateOf(AppPrefs.backStyle(context)) }
    var backScale by remember { mutableStateOf(AppPrefs.backScale(context)) }
    // 主题页的预测返回进度：0 = 原位，1 = 完全收起。
    val backWindow = remember { Animatable(0f) }
    // 手势期间直接用普通状态跟手，不走 Animatable 的互斥锁，零延迟。
    var backPull by remember { mutableFloatStateOf(0f) }
    // 手势带出来的雾：跟手速度越快越糊，手指停住就回到正常值。
    var gestureBlur by remember { mutableFloatStateOf(0f) }
    var lastMoveAt by remember { mutableLongStateOf(0L) }
    // 越过系统滑动上限之后还有多少额外拖动（px→比例），用来继续加深顶栏模糊。
    var backExtra by remember { mutableFloatStateOf(0f) }
    var backTouchX by remember { mutableFloatStateOf(0f) }
    // 每 240dp 额外拖动折算成 1.0 的雾量增量（再限到 0.35）。
    val extraUnitPx = with(LocalDensity.current) { 240.dp.toPx() }
    var gesturing by remember { mutableStateOf(false) }
    // 松手后的收尾：固定往右收起（缩小 + 平移出屏），不再瞬间消失。
    val backExit = remember { Animatable(0f) }
    // 手势收尾时单独淡出，避免“已经滑出去了又被退出动画滑一次”。
    val backAlpha = remember { Animatable(1f) }
    var skipExit by remember { mutableStateOf(false) }
    // 从第三层退回扩展菜单的那一帧：扩展页不要跟着吃上一次手势的位移，否则会露出下面一帧主页。
    var returningFromThird by remember { mutableStateOf(false) }
    // 二级页刚进场：这一小段时间里任何手势残留都不参与绘制，进场第一帧永远是原位满屏。
    var pageEntering by remember { mutableStateOf(false) }
    /*
     * 底栏显隐：目标值只有一个布尔，视觉值交给 animateFloatAsState 自己去追。
     * 以前用 Animatable + barMounted 两个手写状态，快速连点 / 连续打断时两个协程会互相抢，
     * 出现“主题页上还压着一条底栏”。
     */
    var barRising by remember { mutableStateOf(false) }
    // 手势的“代”号：每次进主题页 +1，旧的收尾协程发现代号变了就不再撤页。
    var backToken by remember { mutableStateOf(0) }
    var floatingBar by remember { mutableStateOf(AppPrefs.floatingBar(context)) }
    var glassBar by remember { mutableStateOf(AppPrefs.glassBar(context)) }
    var titleBlur by remember { mutableStateOf(AppPrefs.titleBlur(context)) }
    // ---- 扩展功能（关于页连点版本号 + 扩展码解锁）----
    var extUnlocked by remember { mutableStateOf(AppPrefs.extUnlocked(context)) }
    var showExtCode by remember { mutableStateOf(false) }
    var barHeightDp by remember { mutableStateOf(AppPrefs.extBarHeight(context)) }
    var barWidthPct by remember { mutableStateOf(AppPrefs.extBarWidth(context)) }
    var barMarginDp by remember { mutableStateOf(AppPrefs.extBarMargin(context)) }
    var barStiffness by remember { mutableStateOf(AppPrefs.extBarStiffness(context)) }
    var barDamping by remember { mutableStateOf(AppPrefs.extBarDamping(context)) }
    var lensWidthDp by remember { mutableStateOf(AppPrefs.extLensWidth(context)) }
    var lensHeightDp by remember { mutableStateOf(AppPrefs.extLensHeight(context)) }
    var lensPressPct by remember { mutableStateOf(AppPrefs.extLensPress(context)) }
    var lensBouncePct by remember { mutableStateOf(AppPrefs.extLensBounce(context)) }
    var lensBlurPct by remember { mutableStateOf(AppPrefs.extLensBlur(context)) }
    var lensRefractPct by remember { mutableStateOf(AppPrefs.extLensRefraction(context)) }
    var cardWidthPct by remember { mutableStateOf(AppPrefs.extCardWidth(context)) }
    var cardScalePct by remember { mutableStateOf(AppPrefs.extCardScale(context)) }
    var cardMarginDp by remember { mutableStateOf(AppPrefs.extCardMargin(context)) }
    var homeText by remember { mutableStateOf(AppPrefs.extHomeText(context)) }
    var checkWeight by remember { mutableStateOf(AppPrefs.extCheckWeight(context)) }
    // 扩展功能里的二级页：0 菜单、1 主页卡片、2 底栏。
    var extSection by remember { mutableStateOf(0) }
    // 更新页进去后是否自动检查（从「检查更新」进来是 true，从「更新日志」进来是 false）。
    var updateAutoCheck by remember { mutableStateOf(false) }
    var swipeSwitch by remember { mutableStateOf(AppPrefs.swipeSwitch(context)) }
    // 返回手势期间不额外占用状态。
    // 跨页落位时的入场动画进度（1 → 0）。
    val jumpAnim = remember { Animatable(0f) }
    val pagerState = rememberPagerState(initialPage = page, pageCount = { 3 })
    // 越过一半就同步底栏，不等页面停稳；返回手势预览期间不抢状态。
    var backActive by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState.currentPage, backActive) {
        // 预测性返回过程中不跟着 pager 改 page，不然滑到一半标题和底栏先跳了。
        if (backActive) return@LaunchedEffect
        if (page != pagerState.currentPage) page = pagerState.currentPage
    }
    val barBackdrop = rememberLayerBackdrop()
    var lastRootCheck by remember { mutableStateOf(0L) }

    // 检测期间固定显示「检测中」，至少停留 0.1 秒，避免绿色卡片先闪一下。
    val runPermissionCheck: suspend (Long) -> Unit = { minMillis ->
        checked = false
        if (BuildConfig.PREVIEW) {
            // 预览包：不碰 root，直接按「就绪」渲染，只跑 UI。
            delay(minMillis)
            rootReady = true
            moduleActive = true
            checked = true
        } else {
            val began = SystemClock.elapsedRealtime()
            val root = withContext(Dispatchers.IO) { RootShell.available() }
            val active = withContext(Dispatchers.IO) { AppPrefs.moduleActive(context) }
            val cost = SystemClock.elapsedRealtime() - began
            if (cost < minMillis) delay(minMillis - cost)
            rootReady = root
            moduleActive = active
            checked = true
        }
    }

    LaunchedEffect(Unit) {
        lastRootCheck = SystemClock.elapsedRealtime()
        runPermissionCheck(100L)
        while (true) {
            moduleActive = withContext(Dispatchers.IO) { AppPrefs.moduleActive(context) }
            delay(2500)
        }
    }

    val activity = context as? ComponentActivity
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val now = SystemClock.elapsedRealtime()
                if (now - lastRootCheck > 3000L) {
                    lastRootCheck = now
                    scope.launch { runPermissionCheck(100L) }
                }
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }

    LaunchedEffect(config) {
        delay(260)
        withContext(Dispatchers.IO) { ConfigStore.save(context, config) }
    }

    val ready = checked && (BuildConfig.PREVIEW || (rootReady && moduleActive))
    // 底色取 KernelSU 的两档：深色纯黑，浅色浅灰底（白卡片才分得出来）。
    val darkTheme = isSystemInDarkTheme()
    val systemBg by animateColorAsState(
        when (background) {
            AppBackground.SYSTEM -> if (darkTheme) ksuDarkBackground else ksuLightBackground
            AppBackground.LIGHT -> ksuLightBackground
            AppBackground.BLACK -> ksuDarkBackground
        },
        tween(340),
        label = "systemBg",
    )
    val scrollBehavior = MiuixScrollBehavior(rememberTopAppBarState())
    LaunchedEffect(page, subPage) {
        scrollBehavior.state.heightOffset = 0f
    }

    /*
     * 标题切换虚化：点击底栏那一刻立刻起雾，切换过程保持，交互结束立刻散去。
     */
    val switchBlur = remember { Animatable(0f) }
    var blurArmed by remember { mutableStateOf(false) }
    /*
     * 每次切页 / 进出主题页：50ms 起雾 → 等过渡真的结束 → 50ms 散雾。
     * 等的是这次过渡本身（pager 停稳 / 主题页动画放完），并带超时兜底，
     * 免得有个状态没复位就一直糊着。
     */
    LaunchedEffect(page, subPage) {
        if (!blurArmed) {
            blurArmed = true
            return@LaunchedEffect
        }
        // 从当前雾量接着往深里走，不硬切。
        switchBlur.animateTo(1f, tween(durationMillis = 90, easing = blurInEasing))
        withTimeoutOrNull(1200) {
            if (subPage != 0) {
                // 主题页进场 300ms。
                delay(320)
            } else {
                // 退出动画 260ms（手势收尾约 270ms），然后等 pager 彻底停下。
                delay(300)
                withTimeoutOrNull(800) {
                    snapshotFlow { pagerState.isScrollInProgress }.first { !it }
                }
                delay(20)
            }
        }
        switchBlur.animateTo(0f, tween(durationMillis = 140, easing = blurOutEasing))
    }


    /*
     * 返回：两种模式只注册一个回调，避免普通 BackHandler 抢在预测手势前面，
     * 让系统认为“无人支持预测返回”而直接跳过动画。
     */
    val activityRef = context as? ComponentActivity
    val backToHome: () -> Unit = {
        if (pagerState.currentPage != 0) {
            page = 0
            scope.launch {
                pagerState.animateScrollToPage(
                    page = 0,
                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                )
            }
        } else {
            activityRef?.moveTaskToBack(true)
        }
    }

    /*
     * 预测返回只在主题页（第二窗口）生效，主页 / 设置 / 关于之间就是普通返回。
     * 窗口预测：整页缩小 + 圆角 + 右移下移，露出后面那一页。
     * 平移预测：整页跟手往右挪出去。
     */
    if (subPage != 0 && backStyle != 0) {
        PredictiveBackHandler(enabled = true) { progress ->
            var pulled = 0f
            var completed = false
            /*
             * 预测返回的手势很容易连着来：松手后收尾动画还没走完，用户又往回拉一把。
             * 这一次手势先领一个代号，上一把的收尾（动画、复位、撤页）全部作废，
             * 否则旧的收尾会把 gesturing 改回 false、把 backWindow 写回旧值，
             * 手指还在动、画面却停在旧位置——就是“持续打断就出问题”的来源。
             */
            val myToken = ++backToken
            pageEntering = false
            backExit.snapTo(0f)
            backWindow.snapTo(0f)
            backAlpha.snapTo(1f)
            backPull = 0f
            skipExit = false
            returningFromThird = false
            gesturing = true
            lastMoveAt = SystemClock.elapsedRealtime()
            var lastPull = 0f
            backExtra = 0f
            backTouchX = 0f
            /*
             * 手势被系统打断、或者 collect 抛出任何非取消异常时，必须仍然走到收尾：
             * 以前只要有一个异常漏过去，gesturing 就永远停在 true，
             * 页面卡在“缩小 90% + 右移”那一帧，看门狗也因为 gesturing 为真而不动手。
             */
            try {
                progress.collect { event ->
                    // progress 本身就是 0 → 1：手势越多，窗口收得越多。
                    pulled = event.progress.coerceIn(0f, 1f)
                    backPull = pulled
                    // 系统把手势进度卡在 1 之后，手指继续走还会照常给 touchX：
                    // 用它换算成额外量，页不动了但雾还能继续加深。
                    val x = event.touchX
                    if (pulled >= 0.995f) {
                        if (backTouchX != 0f) {
                            backExtra = (backExtra + abs(x - backTouchX) / extraUnitPx)
                                .coerceAtMost(0.35f)
                        }
                        backTouchX = x
                    } else {
                        backTouchX = x
                    }
                    val now = SystemClock.elapsedRealtime()
                    val dt = (now - lastMoveAt).coerceAtLeast(1L)
                    val speed = abs(pulled - lastPull) / dt
                    lastMoveAt = now
                    lastPull = pulled
                    // 基础 0.35 → 到顶 0.80，再叠额外拖动；速度再补一点。
                    val target = (0.35f + 0.45f * pulled + backExtra +
                        (speed * 600f).coerceIn(0f, 0.2f)).coerceIn(0f, 1f)
                    // 按时间常数 40ms 指数跟进：手势事件频率高低都一样顺，不会一跳一跳。
                    val k = 1f - exp(-dt / 40f)
                    gestureBlur += (target - gestureBlur) * k
                }
                completed = true
            } catch (cancel: CancellationException) {
                // 系统中途收回手势，按当前进度决定落点。
            } catch (t: Throwable) {
                // 任何其他异常都不该把页面留在半缩态。
            }
            /*
             * 收尾全部放进 scope.launch：手势被系统取消时，这段协程本身已经 cancelled，
             * 这里只要再有一个挂起调用（以前的 backWindow.snapTo）就会立刻抛取消异常，
             * 后面的 gesturing = false 和散雾全都跑不到，标题就一直糊在主题页上。
             */
            val commit = completed || pulled >= 0.5f
            val frozenPull = backPull
            val frozenBlur = gestureBlur

            scope.launch {
                // 已经被后来的手势接替：位移与收尾都归新那一把，这里整段跳过，
                // 不能再去写 gesturing / backWindow，否则会把正在跟手的那一页定住。
                if (backToken != myToken) return@launch
                // 先把跟手值交给动画值，再摘掉 gesturing：顺序反了会露出一帧旧位置，
                // 就是“松手后先顿一下才收”的来源。
                backWindow.snapTo(frozenPull)
                switchBlur.snapTo(frozenBlur)
                gesturing = false
                if (commit) {
                    // 底栏和收页同时起步：同一帧、同一时长，落地是同一下。
                    barRising = true
                    /*
                     * 第三层退回扩展菜单：下面那层就是扩展页本身，它必须从收尾的第一帧起
                     * 就留在原位，否则会被这次退出位移一起推走，动画结束那一下露出主页。
                     */
                    val fromThird = subPage == 6
                    if (fromThird) returningFromThird = true
                    launch {
                        switchBlur.animateTo(1f, tween(durationMillis = 90, easing = blurInEasing))
                    }
                    launch {
                        // 收尾时长按剩下的距离走：拖得多收得快，拖得少也不会硬等 240ms。
                        backExit.animateTo(
                            1f,
                            tween(
                                durationMillis = (180 + 120 * (1f - frozenPull.coerceIn(0f, 1f)))
                                    .roundToInt(),
                                easing = FastOutSlowInEasing,
                            ),
                        )
                        /*
                         * 收尾期间用户又进来一次（代号变了）：这次退出作废，
                         * 否则会把刚打开的主题页又撤掉，或者把缩小/偏移的中间态留在屏幕上。
                         */
                        if (backToken != myToken) {
                            returningFromThird = false
                            return@launch
                        }
                        // 第三层只退回扩展菜单，其余二级页退回主界面。
                        val target = if (fromThird) 2 else 0
                        if (subPage == target) {
                            returningFromThird = false
                            return@launch
                        }
                        // 撤页当帧就移除，不要在同一帧再把手势值归零：
                        // 否则会先按“原位满屏”重画一帧，看起来就是闪一下。
                        skipExit = true
                        if (fromThird) extSection = 0
                        subPage = target
                        /*
                         * 撤页之后必须把收尾余值抹平：以前留给“下次打开时复位”，
                         * 结果下次进场的第一帧还带着“已滑出屏幕”的位移，
                         * 看起来就是页面又自己从边上滑进来一次。
                         */
                        try {
                            withFrameNanos { }
                            backExit.snapTo(0f)
                            backPull = 0f
                            backWindow.snapTo(0f)
                            backAlpha.snapTo(1f)
                            /*
                             * 这里不能再 snapTo(0f)：撤页是下一帧才生效，
                             * 当帧把位移/缩小抹平，就会闪出一帧“原位满屏”的主题页。
                             * 余值留给下次打开时的复位逻辑处理。
                             */
                        } finally {
                            // 即使协程在中途被取消（连续打断、页面重建），
                            // 也不能让 skipExit / returningFromThird 留在 true，
                            // 否则下一次进出场会变成无动画的硬切。
                            skipExit = false
                            returningFromThird = false
                        }
                    }.invokeOnCompletion {
                        if (backToken != myToken) return@invokeOnCompletion
                        // 收完把余值抹平，下一次进来不可能继承到半缩状态。
                        backPull = 0f
                    }
                } else {
                    launch {
                        switchBlur.animateTo(0f, tween(durationMillis = 140, easing = blurOutEasing))
                    }
                    backWindow.animateTo(0f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
                    backExit.snapTo(0f)
                    backAlpha.animateTo(1f, tween(durationMillis = 120))
                }
            }
        }
    } else {
        BackHandler(enabled = true) {
            if (subPage != 0) subPage = 0 else backToHome()
        }
    }

    // 松手才清雾；手指停住就保持当前雾量，不再自己变淡。
    LaunchedEffect(gesturing) {
        if (!gesturing) {
            gestureBlur = 0f
            backExtra = 0f
            backTouchX = 0f
        }
    }

    // 底栏跟随二级页：进主题页往下沉走，回到主列表从下方升起。
    LaunchedEffect(subPage) {
        barRising = subPage == 0
    }

    // 打开二级页时复位手势状态，下次进来从头开始。
    var prevSubPage by remember { mutableStateOf(0) }
    LaunchedEffect(subPage) {
        val entering = prevSubPage == 0 && subPage != 0
        prevSubPage = subPage
        // 进菜单时才清掉第三层的分区；进第三层本身不能清，否则会画成底栏。
        if (subPage == 2) extSection = 0
        if (entering) {
            // 作废上一条还没走完的收尾协程。
            backToken++
            pageEntering = true
            // 上一次收起的余值在这里清掉；这时这一页还没画出来，看不到跳变。
            skipExit = false
            gesturing = false
            backPull = 0f
            backExit.snapTo(0f)
            backWindow.snapTo(0f)
            backAlpha.snapTo(1f)
            try {
                // 入场动画 300ms，多留一点余量再解锁。
                delay(340)
            } finally {
                // 连续快速进出会取消这个 effect；不能因为 delay 被取消就把
                // pageEntering 永远留在 true，导致后续返回手势被强行归位。
                pageEntering = false
            }
        } else {
            // 退到主页 / 第三层退到菜单时，入场锁也不能残留。
            pageEntering = false
        }
    }

    /*
     * 兜底：停在主题页、手指也不在屏幕上，却还留着收尾余值（连续打断留下的半缩状态），
     * 700ms 后抹平，不让它卡在“缩小 90% + 右移”那一帧上。
     */
    LaunchedEffect(subPage, gesturing) {
        if (subPage != 0 && !gesturing) {
            delay(400)
            if (subPage != 0 && !gesturing) {
                skipExit = false
                backPull = 0f
                backExit.snapTo(0f)
                backWindow.snapTo(0f)
                backAlpha.snapTo(1f)
                switchBlur.snapTo(0f)
                barRising = false
            }
        }
    }

    // 扩展码校验：连点版本号后弹窗输入，命中才解锁扩展功能入口。
    var extCodeInput by remember { mutableStateOf("") }
    var extCodeWrong by remember { mutableStateOf(false) }
    MiuixDialog(
        show = showExtCode,
        onDismissRequest = {
            showExtCode = false
            extCodeInput = ""
            extCodeWrong = false
        },
        title = "扩展功能",
        summary = "输入扩展码以解锁。解锁后入口出现在设置页最底部。",
    ) {
        BasicTextField(
            value = extCodeInput,
            onValueChange = {
                extCodeInput = it.take(24)
                extCodeWrong = false
            },
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.09f))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            singleLine = true,
            textStyle = TextStyle(fontSize = 17.sp, color = MiuixTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
        )
        if (extCodeWrong) {
            Spacer(Modifier.height(8.dp))
            Text(
                "扩展码不正确",
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    showExtCode = false
                    extCodeInput = ""
                    extCodeWrong = false
                },
                minWidth = 0.dp,
                modifier = Modifier.weight(1f),
            ) { Text("取消") }
            Button(
                onClick = {
                    if (extCodeInput.trim() == AppPrefs.EXTENSION_CODE) {
                        extUnlocked = true
                        AppPrefs.setExtUnlocked(context, true)
                        showExtCode = false
                        extCodeInput = ""
                        extCodeWrong = false
                        subPage = 2
                    } else {
                        extCodeWrong = true
                    }
                },
                minWidth = 0.dp,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) { Text("解锁") }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = systemBg,
        topBar = {
            val barTitle = when {
                subPage == 6 -> if (extSection == 1) "主页卡片" else "底栏"
                subPage == 2 -> "扩展功能"
                subPage == 5 -> "帧率"
                subPage == 4 -> "开源"
                subPage == 3 -> "更新"
                subPage == 1 -> "主题"
                pagerState.currentPage == 0 -> "霜落"
                pagerState.currentPage == 1 -> "设置"
                else -> "关于"
            }
            TopAppBar(
                title = barTitle,
                largeTitle = barTitle,
                color = systemBg,
                titleColor = MiuixTheme.colorScheme.onSurface,
                largeTitleColor = MiuixTheme.colorScheme.onSurface,
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    if (subPage != 0) {
                        IconButton(onClick = {
                            when {
                                subPage == 6 -> {
                                    // 第三层先退回扩展菜单，菜单不能跟着一起收走。
                                    extSection = 0
                                    subPage = 2
                                }
                                subPage == 2 && extSection != 0 -> extSection = 0
                                else -> subPage = 0
                            }
                        }) {
                            FrostfallIcon(
                                imageVector = FrostfallIcons.ArrowRight,
                                contentDescription = "返回",
                                tint = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.rotate(180f),
                            )
                        }
                    }
                },
                actions = {
                    if (subPage == 0 && pagerState.currentPage == 0) RebootMenu()
                },
                modifier = titleBlurModifier(titleBlur) {
                    maxOf(
                        switchBlur.value,
                        jumpAnim.value,
                        abs(pagerState.currentPageOffsetFraction) * 2f,
                        if (gesturing) gestureBlur else 0f,
                    ).coerceIn(0f, 1f)
                },
            )
        },
        bottomBar = {
            // 主题设置里不出现底栏：用位移+透明度收起，回来时再从下往上飘上来。
            // 只看 subPage：二级页里无论如何都不会再冒出来。
            val barVisible = subPage == 0
            val barV by animateFloatAsState(
                targetValue = if (barVisible) 1f else 0f,
                animationSpec = tween(
                    // 升起要和收页同长（240ms），落地才是同一下；
                    // 下沉干脆一点（110ms），免得压在刚滑进来的主题页上。
                    durationMillis = if (barVisible) 240 else 110,
                    easing = FastOutSlowInEasing,
                ),
                label = "bottomBarVisible",
            )
            if (barV > 0.01f) Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = (1f - barV) * size.height
                        alpha = barV
                    },
            ) {
            BottomNav(
                selected = page,
                floating = floatingBar,
                glass = glassBar,
                backdrop = barBackdrop,
                barHeightDp = barHeightDp,
                barWidthPct = barWidthPct,
                barMarginDp = barMarginDp,
                stiffness = barStiffness.toFloat(),
                dampingRatio = barDamping / 100f,
                lensWidthDp = lensWidthDp,
                lensHeightDp = lensHeightDp,
                lensPressPct = lensPressPct,
                lensBouncePct = lensBouncePct,
                lensBlurPct = lensBlurPct,
                lensRefractPct = lensRefractPct,
                onSelect = { target ->
                    // 子页面开着时，点底栏先退回主列表。
                    if (subPage != 0) subPage = 0
                    page = target
                    val from = pagerState.currentPage
                    scope.launch {
                        // 相邻页 260ms；跨页按跳过的页数加时长，中间那页会真真切切滑过去。
                        val span = abs(target - from).coerceAtLeast(1)
                        pagerState.animateScrollToPage(
                            page = target,
                            animationSpec = tween(
                                durationMillis = 260 + (span - 1) * 140,
                                easing = FastOutSlowInEasing,
                            ),
                        )
                    }
                },
            )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(barBackdrop),
        ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // 跨页直落时给一点右入场的位移，避免“没有动画”。
                    translationX = jumpAnim.value * 28.dp.toPx()
                    alpha = 1f - jumpAnim.value * 0.3f
                },
            userScrollEnabled = swipeSwitch && subPage == 0,
            beyondViewportPageCount = 1,
            // 和 KernelSU 一样：一次手势最多翻一页，回弹干脆。
            flingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                pagerSnapDistance = PagerSnapDistance.atMost(1),
            ),
            key = { it },
        ) { currentPage ->
            if (currentPage == 0) {
                HomePage(
                    config = config,
                    ui = ui,
                    cardWidthPct = cardWidthPct,
                    cardScalePct = cardScalePct,
                    cardMarginDp = cardMarginDp,
                    showText = homeText,
                    checkWeightPct = checkWeight,
                    device = device,
                    rootReady = rootReady,
                    moduleActive = moduleActive,
                    ready = ready,
                    checking = !checked,
                    cardFont = cardFont,
                    scaffoldPadding = padding,
                    scrollBehavior = scrollBehavior,
                    onToggle = { config = config.copy(enabled = it) },
                )
            } else if (currentPage == 1) {
                SettingsPage(
                    config = config,
                    onConfigChange = { config = it },
                    ui = ui,
                    device = device,
                    onUiChange = {
                        ui = it
                        AppPrefs.setDeviceUi(context, it)
                    },
                    monetEnabled = monetEnabled,
                    onMonetChange = onMonetChange,
                    background = background,
                    onBackgroundChange = onBackgroundChange,
                    cardFont = cardFont,
                    onCardFontChange = {
                        cardFont = it
                        AppPrefs.setCardFont(context, it)
                    },
                    titleBlur = titleBlur,
                    onOpenFps = { subPage = 5 },
                    visible = page == 1,
                    onTitleBlurChange = {
                        titleBlur = it
                        AppPrefs.setTitleBlur(context, it)
                    },
                    predictiveBack = predictiveBack,
                    onPredictiveBackChange = {
                        predictiveBack = it
                        AppPrefs.setPredictiveBack(context, it)
                    },
                    swipeSwitch = swipeSwitch,
                    onSwipeSwitchChange = {
                        swipeSwitch = it
                        AppPrefs.setSwipeSwitch(context, it)
                    },
                    floatingBar = floatingBar,
                    onFloatingBarChange = {
                        floatingBar = it
                        AppPrefs.setFloatingBar(context, it)
                    },
                    glassBar = glassBar,
                    onGlassBarChange = {
                        glassBar = it
                        AppPrefs.setGlassBar(context, it)
                    },
                    onOpenTheme = { subPage = 1 },
                    onOpenExtension = { if (extUnlocked) subPage = 2 },
                    extUnlocked = extUnlocked,
                    scaffoldPadding = padding,
                    scrollBehavior = scrollBehavior,
                )
            } else {
                AboutPage(
                    device = device,
                    ui = ui,
                    scaffoldPadding = padding,
                    scrollBehavior = scrollBehavior,
                    onShowOnboarding = onShowOnboarding,
                    onVersionTripleTap = {
                        if (extUnlocked) subPage = 2 else showExtCode = true
                    },
                    onOpenUpdate = { auto ->
                        updateAutoCheck = auto
                        subPage = 3
                    },
                    onOpenSource = { subPage = 4 },
                )
            }
        }

        /*
         * 主题单独一页：点设置里的「主题」从右侧滑入，底栏保持不动。
         */
        // 二级页（主题 / 扩展功能）共用一套手势位移。
        val backPageLayer = Modifier.graphicsLayer {
            // 刚进场时一律按原位画：上一次被打断留下的位移/缩小不参与这一帧。
            val p = if (pageEntering) 0f else
                (if (gesturing) backPull else backWindow.value).coerceIn(0f, 1f)
            // 松手后的收尾进度，固定往右收。
            val e = if (pageEntering) 0f else backExit.value.coerceIn(0f, 1f)
            alpha = if (pageEntering) 1f else backAlpha.value
            if (backStyle == 2) {
                // 窗口预测：随手势缩小 + 往右下收，露出下面那页。
                val scale = (1f - (1f - backScale) * p) * (1f - 0.08f * e)
                scaleX = scale
                scaleY = scale
                translationX = p * size.width * 0.10f + e * size.width
                translationY = p * 22.dp.toPx() + e * 18.dp.toPx()
                shape = RoundedCornerShape((30f * p + 18f * e).dp)
                clip = p > 0.002f || e > 0.002f
            } else {
                // 平移预测：整页跟手滑出去，松手接着往右收起。
                translationX = (p + e) * size.width
                clip = false
            }
        }
        AnimatedVisibility(
            visible = subPage == 1,
            enter = slideInHorizontally(tween(durationMillis = 300, easing = FastOutSlowInEasing)) { it } +
                fadeIn(tween(durationMillis = 180)),
            exit = if (skipExit) {
                ExitTransition.None
            } else {
                slideOutHorizontally(tween(durationMillis = 260, easing = FastOutSlowInEasing)) { it } +
                    fadeOut(tween(durationMillis = 160))
            },
        ) {
            ThemePage(
                modifier = backPageLayer,
                floatingBar = floatingBar,
                onFloatingBarChange = {
                    floatingBar = it
                    AppPrefs.setFloatingBar(context, it)
                },
                glassBar = glassBar,
                onGlassBarChange = {
                    glassBar = it
                    AppPrefs.setGlassBar(context, it)
                },
                backStyle = backStyle,
                onBackStyleChange = {
                    backStyle = it
                    AppPrefs.setBackStyle(context, it)
                },
                backScale = backScale,
                onBackScaleChange = {
                    backScale = it
                    AppPrefs.setBackScale(context, it)
                },
                monetEnabled = monetEnabled,
                onMonetChange = onMonetChange,
                background = background,
                onBackgroundChange = onBackgroundChange,
                titleBlur = titleBlur,
                onTitleBlurChange = {
                    titleBlur = it
                    AppPrefs.setTitleBlur(context, it)
                },
                cardFont = cardFont,
                onCardFontChange = {
                    cardFont = it
                    AppPrefs.setCardFont(context, it)
                },
                systemBg = systemBg,
                scaffoldPadding = padding,
                scrollBehavior = scrollBehavior,
            )
        }

        /*
         * 更新：从关于页进入，与主题 / 扩展共用同一套二级页进场和预测返回。
         */
        AnimatedVisibility(
            visible = subPage == 3,
            enter = slideInHorizontally(tween(durationMillis = 300, easing = FastOutSlowInEasing)) { it } +
                fadeIn(tween(durationMillis = 180)),
            exit = if (skipExit) {
                ExitTransition.None
            } else {
                slideOutHorizontally(tween(durationMillis = 260, easing = FastOutSlowInEasing)) { it } +
                    fadeOut(tween(durationMillis = 160))
            },
        ) {
            UpdateScreen(
                modifier = backPageLayer,
                scaffoldPadding = padding,
                scrollBehavior = scrollBehavior,
                autoCheck = updateAutoCheck,
                systemBg = systemBg,
            )
        }

        /*
         * 帧率：替代原来的弹窗，整页选择 + 跳动小球预览。
         */
        AnimatedVisibility(
            visible = subPage == 5,
            enter = slideInHorizontally(tween(durationMillis = 300, easing = FastOutSlowInEasing)) { it } +
                fadeIn(tween(durationMillis = 180)),
            exit = if (skipExit) {
                ExitTransition.None
            } else {
                slideOutHorizontally(tween(durationMillis = 260, easing = FastOutSlowInEasing)) { it } +
                    fadeOut(tween(durationMillis = 160))
            },
        ) {
            FpsScreen(
                modifier = backPageLayer,
                scaffoldPadding = padding,
                scrollBehavior = scrollBehavior,
                systemBg = systemBg,
                currentFps = config.fps,
                onPick = { fps -> config = config.copy(fps = fps) },
            )
        }

        /*
         * 开源：仓库与协议说明，与更新页同一套进出场。
         */
        AnimatedVisibility(
            visible = subPage == 4,
            enter = slideInHorizontally(tween(durationMillis = 300, easing = FastOutSlowInEasing)) { it } +
                fadeIn(tween(durationMillis = 180)),
            exit = if (skipExit) {
                ExitTransition.None
            } else {
                slideOutHorizontally(tween(durationMillis = 260, easing = FastOutSlowInEasing)) { it } +
                    fadeOut(tween(durationMillis = 160))
            },
        ) {
            OpenSourceScreen(
                modifier = backPageLayer,
                scaffoldPadding = padding,
                scrollBehavior = scrollBehavior,
                systemBg = systemBg,
            )
        }

        /*
         * 第二层：扩展功能菜单。
         * 第三层（主页卡片 / 底栏）出现时这一页保持在下面，不再收起，退回来时不用重新进场。
         */
        AnimatedVisibility(
            visible = subPage == 2 || subPage == 6,
            enter = slideInHorizontally(tween(durationMillis = 300, easing = FastOutSlowInEasing)) { it } +
                fadeIn(tween(durationMillis = 180)),
            exit = if (skipExit) {
                ExitTransition.None
            } else {
                slideOutHorizontally(tween(durationMillis = 260, easing = FastOutSlowInEasing)) { it } +
                    fadeOut(tween(durationMillis = 160))
            },
        ) {
            ExtensionPage(
                // 只有自己当前台、且不是刚被第三层退回时才吃预测返回的位移；
                // 被第三层盖住或正在退回时保持原位，避免露出一帧下面的主页。
                modifier = if (subPage == 2 && !returningFromThird) {
                    backPageLayer
                } else {
                    Modifier.fillMaxSize()
                },
                systemBg = systemBg,
                scaffoldPadding = padding,
                onSectionChange = { section ->
                    extSection = section
                    subPage = 6
                },
            )
        }

        /*
         * 第三层：扩展功能的具体面板，从右侧盖到菜单上面，返回时只退回菜单。
         */
        AnimatedVisibility(
            visible = subPage == 6,
            enter = slideInHorizontally(tween(durationMillis = 300, easing = FastOutSlowInEasing)) { it } +
                fadeIn(tween(durationMillis = 180)),
            exit = if (skipExit) {
                ExitTransition.None
            } else {
                slideOutHorizontally(tween(durationMillis = 260, easing = FastOutSlowInEasing)) { it } +
                    fadeOut(tween(durationMillis = 160))
            },
        ) {
            ExtensionDetail(
                modifier = backPageLayer,
                section = extSection,
                systemBg = systemBg,
                scaffoldPadding = padding,
                floatingBar = floatingBar,
                glassBar = glassBar,
                barHeight = barHeightDp,
                onBarHeightChange = {
                    barHeightDp = it
                    AppPrefs.setExtBarHeight(context, it)
                },
                barWidth = barWidthPct,
                onBarWidthChange = {
                    barWidthPct = it
                    AppPrefs.setExtBarWidth(context, it)
                },
                barMargin = barMarginDp,
                onBarMarginChange = {
                    barMarginDp = it
                    AppPrefs.setExtBarMargin(context, it)
                },
                stiffness = barStiffness,
                onStiffnessChange = {
                    barStiffness = it
                    AppPrefs.setExtBarStiffness(context, it)
                },
                damping = barDamping,
                onDampingChange = {
                    barDamping = it
                    AppPrefs.setExtBarDamping(context, it)
                },
                lensWidth = lensWidthDp,
                onLensWidthChange = {
                    lensWidthDp = it
                    AppPrefs.setExtLensWidth(context, it)
                },
                lensHeight = lensHeightDp,
                onLensHeightChange = {
                    lensHeightDp = it
                    AppPrefs.setExtLensHeight(context, it)
                },
                lensPress = lensPressPct,
                onLensPressChange = {
                    lensPressPct = it
                    AppPrefs.setExtLensPress(context, it)
                },
                lensBounce = lensBouncePct,
                onLensBounceChange = {
                    lensBouncePct = it
                    AppPrefs.setExtLensBounce(context, it)
                },
                lensBlur = lensBlurPct,
                onLensBlurChange = {
                    lensBlurPct = it
                    AppPrefs.setExtLensBlur(context, it)
                },
                lensRefract = lensRefractPct,
                onLensRefractChange = {
                    lensRefractPct = it
                    AppPrefs.setExtLensRefraction(context, it)
                },
                cardWidth = cardWidthPct,
                onCardWidthChange = {
                    cardWidthPct = it
                    AppPrefs.setExtCardWidth(context, it)
                },
                cardScale = cardScalePct,
                onCardScaleChange = {
                    cardScalePct = it
                    AppPrefs.setExtCardScale(context, it)
                },
                cardMargin = cardMarginDp,
                onCardMarginChange = {
                    cardMarginDp = it
                    AppPrefs.setExtCardMargin(context, it)
                },
                homeText = homeText,
                onHomeTextChange = {
                    homeText = it
                    AppPrefs.setExtHomeText(context, it)
                },
                checkWeight = checkWeight,
                onCheckWeightChange = {
                    checkWeight = it
                    AppPrefs.setExtCheckWeight(context, it)
                },
            )
        }
        }
    }
}

@Composable
private fun HomePage(
    config: SnowConfig,
    ui: DeviceUi,
    device: DeviceSnapshot,
    rootReady: Boolean,
    moduleActive: Boolean,
    ready: Boolean,
    checking: Boolean,
    cardFont: Int,
    scaffoldPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
    cardWidthPct: Int = 100,
    cardScalePct: Int = 100,
    cardMarginDp: Int = 20,
    showText: Boolean = true,
    checkWeightPct: Int = 100,
    onToggle: (Boolean) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(
            start = cardMarginDp.dp,
            end = cardMarginDp.dp,
            top = scaffoldPadding.calculateTopPadding() + 8.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 20.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (showText) item {
            Column {
                Text(
                    "当前设备",
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Text(
                    text = styledCardText(device.model, cardFont),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 34.sp,
                    maxLines = 2,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${ui.label} · ${device.brand}",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        item {
            PowerCard(
                config = config,
                fontIndex = cardFont,
                widthPct = cardWidthPct,
                scalePct = cardScalePct,
                checkWeightPct = checkWeightPct,
                rootReady = rootReady,
                moduleActive = moduleActive,
                ready = ready,
                checking = checking,
                onToggle = onToggle,
            )
        }
        item {
            PreviewCard(config = config)
        }
    }
}

@Composable
private fun PowerCard(
    config: SnowConfig,
    fontIndex: Int,
    widthPct: Int = 100,
    scalePct: Int = 100,
    checkWeightPct: Int = 100,
    rootReady: Boolean,
    moduleActive: Boolean,
    ready: Boolean,
    checking: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val working = !checking && ready && config.enabled
    // 浅色底上不能再用深色的绿卡，换成浅底深字，和底栏、卡片保持一套明暗。
    val lightCard = MiuixTheme.colorScheme.surface.luminance() > 0.5f
    val targetAccent = when {
        checking -> Color(0xFF8F98A6)
        working -> if (lightCard) Color(0xFF1E9E4F) else Color(0xFF36D167)
        else -> if (lightCard) Color(0xFFC77818) else Color(0xFFF0A33A)
    }
    val targetCard = when {
        checking -> if (lightCard) Color(0xFFEFEFF2) else Color(0xFF23262C)
        working -> if (lightCard) Color(0xFFE4F6EA) else Color(0xFF1A3825)
        else -> if (lightCard) Color(0xFFFCEBE4) else Color(0xFF3A0D0D)
    }
    val targetContent = when {
        checking -> if (lightCard) Color(0xFF5B616B) else Color(0xFFB8BEC9)
        working -> if (lightCard) Color(0xFF0F2E1B) else Color(0xFFEAF7ED)
        else -> if (lightCard) Color(0xFF3A1F12) else Color(0xFFF7EDEC)
    }
    val accent by animateColorAsState(targetAccent, tween(320), label = "cardAccent")
    val cardColor by animateColorAsState(targetCard, tween(320), label = "cardBg")
    val contentColor by animateColorAsState(targetContent, tween(320), label = "cardText")
    val line2 = if (checking) {
        "正在检测 root 与 LSPosed"
    } else {
        styledCardText(
            "桌面 ${if (config.homeScreen) "ON" else "OFF"} · 锁屏 ${if (config.lockScreen) "ON" else "OFF"}",
            fontIndex,
        )
    }
    val line3 = styledCardText(
        "LSPosed ${if (moduleActive) "ON" else "OFF"} · root ${if (rootReady) "ON" else "OFF"}",
        fontIndex,
    )

    val cardHeight = (158f * scalePct.coerceIn(50, 160) / 100f).dp
    Card(
        modifier = Modifier
            .fillMaxWidth(widthPct.coerceIn(40, 100) / 100f)
            .height(cardHeight),
        insideMargin = PaddingValues(0.dp),
        cornerRadius = 24.dp,
        colors = CardDefaults.defaultColors(color = cardColor, contentColor = contentColor),
        onClick = { if (!checking) onToggle(!config.enabled) },
        showIndication = true,
        pressFeedbackType = PressFeedbackType.Tilt,
    ) {
        Box(Modifier.fillMaxWidth().height(cardHeight)) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 27.dp, y = 31.dp)
                    .size(110.dp),
            ) {
                val stroke = 12.dp.toPx() * checkWeightPct.coerceIn(50, 250) / 100f
                drawCircle(accent.copy(alpha = 0.14f), radius = size.minDimension * 0.47f)
                drawCircle(accent, radius = size.minDimension * 0.47f, style = Stroke(width = stroke))
                if (working) {
                    drawLine(
                        accent, Offset(size.width * 0.29f, size.height * 0.52f),
                        Offset(size.width * 0.44f, size.height * 0.68f),
                        strokeWidth = stroke, cap = StrokeCap.Round,
                    )
                    drawLine(
                        accent, Offset(size.width * 0.44f, size.height * 0.68f),
                        Offset(size.width * 0.73f, size.height * 0.35f),
                        strokeWidth = stroke, cap = StrokeCap.Round,
                    )
                } else {
                    drawLine(
                        accent, Offset(size.width * 0.30f, size.height * 0.52f),
                        Offset(size.width * 0.70f, size.height * 0.52f),
                        strokeWidth = stroke, cap = StrokeCap.Round,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                if (!ready && !checking) {
                    Text("权限未就绪", fontSize = 12.sp, color = accent)
                    Spacer(Modifier.height(1.dp))
                }
                Text(
                    when {
                        checking -> "检测中"
                        working -> "工作中"
                        else -> "未工作"
                    },
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(line2, fontSize = 15.sp)
                Spacer(Modifier.height(2.dp))
                if (!checking) {
                    Text(
                        line3,
                        fontSize = 15.sp,
                        color = if (ready) contentColor else accent,
                    )
                }
            }
        }
    }
}


/* ------------------------------------------------------------------ */
/* 扩展功能（调试页）                                                  */
/* ------------------------------------------------------------------ */

/**
 * 第二层：扩展功能的菜单。点进去的「主页卡片 / 底栏」是第三层，不再在这里替换内容。
 */
@Composable
private fun ExtensionPage(
    modifier: Modifier = Modifier,
    systemBg: Color,
    scaffoldPadding: PaddingValues,
    onSectionChange: (Int) -> Unit,
) {
    ExtensionMenu(
        modifier = modifier,
        systemBg = systemBg,
        scaffoldPadding = scaffoldPadding,
        onSectionChange = onSectionChange,
    )
}

/** 第三层：扩展功能的具体面板，盖在菜单之上。 */
@Composable
private fun ExtensionDetail(
    modifier: Modifier = Modifier,
    section: Int,
    systemBg: Color,
    scaffoldPadding: PaddingValues,
    floatingBar: Boolean,
    glassBar: Boolean,
    barHeight: Int,
    onBarHeightChange: (Int) -> Unit,
    barWidth: Int,
    onBarWidthChange: (Int) -> Unit,
    barMargin: Int,
    onBarMarginChange: (Int) -> Unit,
    stiffness: Int,
    onStiffnessChange: (Int) -> Unit,
    damping: Int,
    onDampingChange: (Int) -> Unit,
    lensWidth: Int,
    onLensWidthChange: (Int) -> Unit,
    lensHeight: Int,
    onLensHeightChange: (Int) -> Unit,
    lensPress: Int,
    onLensPressChange: (Int) -> Unit,
    lensBounce: Int,
    onLensBounceChange: (Int) -> Unit,
    lensBlur: Int,
    onLensBlurChange: (Int) -> Unit,
    lensRefract: Int,
    onLensRefractChange: (Int) -> Unit,
    cardWidth: Int,
    onCardWidthChange: (Int) -> Unit,
    cardScale: Int,
    onCardScaleChange: (Int) -> Unit,
    cardMargin: Int,
    onCardMarginChange: (Int) -> Unit,
    homeText: Boolean,
    onHomeTextChange: (Boolean) -> Unit,
    checkWeight: Int,
    onCheckWeightChange: (Int) -> Unit,
) {
    Box(modifier = modifier.fillMaxSize().background(systemBg)) {
        if (section == 1) {
            ExtensionCardSection(
                systemBg = systemBg,
                scaffoldPadding = scaffoldPadding,
                cardWidth = cardWidth,
                onCardWidthChange = onCardWidthChange,
                cardScale = cardScale,
                onCardScaleChange = onCardScaleChange,
                cardMargin = cardMargin,
                onCardMarginChange = onCardMarginChange,
                homeText = homeText,
                onHomeTextChange = onHomeTextChange,
                checkWeight = checkWeight,
                onCheckWeightChange = onCheckWeightChange,
            )
        } else {
            ExtensionBarSection(
                systemBg = systemBg,
                scaffoldPadding = scaffoldPadding,
                floatingBar = floatingBar,
                glassBar = glassBar,
                barHeight = barHeight,
                onBarHeightChange = onBarHeightChange,
                barWidth = barWidth,
                onBarWidthChange = onBarWidthChange,
                barMargin = barMargin,
                onBarMarginChange = onBarMarginChange,
                stiffness = stiffness,
                onStiffnessChange = onStiffnessChange,
                damping = damping,
                onDampingChange = onDampingChange,
                lensWidth = lensWidth,
                onLensWidthChange = onLensWidthChange,
                lensHeight = lensHeight,
                onLensHeightChange = onLensHeightChange,
                lensPress = lensPress,
                onLensPressChange = onLensPressChange,
                lensBounce = lensBounce,
                onLensBounceChange = onLensBounceChange,
                lensBlur = lensBlur,
                onLensBlurChange = onLensBlurChange,
                lensRefract = lensRefract,
                onLensRefractChange = onLensRefractChange,
            )
        }
    }
}


/** 扩展功能的落地页：两块，各自再进一页。 */
@Composable
private fun ExtensionMenu(
    modifier: Modifier = Modifier,
    systemBg: Color,
    scaffoldPadding: PaddingValues,
    onSectionChange: (Int) -> Unit,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(systemBg),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = scaffoldPadding.calculateTopPadding() + 8.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
                cornerRadius = 20.dp,
            ) {
                BasicComponent(
                    title = "主页卡片",
                    summary = "KernelSU 大卡的宽高、边距 · 对勾粗细 · 文字显示",
                    onClick = { onSectionChange(1) },
                    endActions = {
                        FrostfallIcon(
                            imageVector = FrostfallIcons.ArrowRight,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    },
                )
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
                cornerRadius = 20.dp,
            ) {
                BasicComponent(
                    title = "底栏",
                    summary = "尺寸与边距 · 动画曲线 · 子胶囊",
                    onClick = { onSectionChange(2) },
                    endActions = {
                        FrostfallIcon(
                            imageVector = FrostfallIcons.ArrowRight,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    },
                )
            }
        }
    }
}

/** 主页卡片：预览固定在顶部，列表从下面滚过去。 */
@Composable
private fun ExtensionCardSection(
    systemBg: Color,
    scaffoldPadding: PaddingValues,
    cardWidth: Int,
    onCardWidthChange: (Int) -> Unit,
    cardScale: Int,
    onCardScaleChange: (Int) -> Unit,
    cardMargin: Int,
    onCardMarginChange: (Int) -> Unit,
    homeText: Boolean,
    onHomeTextChange: (Boolean) -> Unit,
    checkWeight: Int,
    onCheckWeightChange: (Int) -> Unit,
) {
    // 只影响预览的配色：点深色 / 浅色看效果，不动主题。
    var previewLight by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(systemBg),
    ) {
        val topInset = scaffoldPadding.calculateTopPadding()
        val previewHeight = 152.dp
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = topInset + previewHeight + 18.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                SettingsCard {
                    ValueSlider(
                        "卡片宽度",
                        "${cardWidth}%",
                        cardWidth.toFloat(),
                        60f..100f,
                        keyPoints = listOf(70f, 85f, 100f),
                    ) { onCardWidthChange(it.roundToInt()) }
                    ValueSlider(
                        "卡片高度",
                        "${cardScale}%",
                        cardScale.toFloat(),
                        70f..140f,
                        keyPoints = listOf(80f, 100f, 120f),
                    ) { onCardScaleChange(it.roundToInt()) }
                    ValueSlider(
                        "卡片边距",
                        "${cardMargin}dp",
                        cardMargin.toFloat(),
                        8f..32f,
                        keyPoints = listOf(12f, 20f, 28f),
                    ) { onCardMarginChange(it.roundToInt()) }
                }
            }
            item {
                SettingsCard {
                    ValueSlider(
                        "对勾粗细",
                        "${checkWeight}%",
                        checkWeight.toFloat(),
                        40f..250f,
                        keyPoints = listOf(60f, 100f, 160f),
                    ) { onCheckWeightChange(it.roundToInt()) }
                    SwitchRow(
                        "主页文字显示",
                        "关闭后主页只保留大卡，不显示设备说明文字",
                        homeText,
                        onHomeTextChange,
                    )
                }
            }
        }
        // 浮动预览层：只跟设置走，不跟列表走。
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = topInset + 4.dp)
                .background(systemBg)
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            HomeCardPreview(
                widthPct = cardWidth,
                scalePct = cardScale,
                marginDp = cardMargin,
                showText = homeText,
                checkWeight = checkWeight,
                light = previewLight,
                onLightChange = { previewLight = it },
            )
        }
    }
}

/** 底栏：尺寸、曲线、子胶囊。 */
@Composable
private fun ExtensionBarSection(
    systemBg: Color,
    scaffoldPadding: PaddingValues,
    floatingBar: Boolean,
    glassBar: Boolean,
    barHeight: Int,
    onBarHeightChange: (Int) -> Unit,
    barWidth: Int,
    onBarWidthChange: (Int) -> Unit,
    barMargin: Int,
    onBarMarginChange: (Int) -> Unit,
    stiffness: Int,
    onStiffnessChange: (Int) -> Unit,
    damping: Int,
    onDampingChange: (Int) -> Unit,
    lensWidth: Int,
    onLensWidthChange: (Int) -> Unit,
    lensHeight: Int,
    onLensHeightChange: (Int) -> Unit,
    lensPress: Int,
    onLensPressChange: (Int) -> Unit,
    lensBounce: Int,
    onLensBounceChange: (Int) -> Unit,
    lensBlur: Int,
    onLensBlurChange: (Int) -> Unit,
    lensRefract: Int,
    onLensRefractChange: (Int) -> Unit,
) {
    // 预览用真实底栏：给它一份自己的背景图层去折射，图层和底栏必须是兄弟节点。
    val previewBackdrop = rememberLayerBackdrop()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(systemBg),
    ) {
    val topInset = scaffoldPadding.calculateTopPadding()
    val previewHeight = 168.dp
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topInset + previewHeight + 18.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!floatingBar) {
            item {
                Text(
                    "当前是常规贴底栏，本页的尺寸与曲线不生效。",
                    modifier = Modifier.padding(horizontal = 4.dp),
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        item {
            SettingsCard {
                Text(
                    "底栏尺寸（仅悬浮底栏 / 液态玻璃底栏生效）",
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(6.dp))
                ValueSlider(
                    "底栏高度",
                    "${barHeight}dp",
                    barHeight.toFloat(),
                    44f..84f,
                    keyPoints = listOf(48f, 56f, 62f, 72f),
                ) { onBarHeightChange(it.roundToInt()) }
                ValueSlider(
                    "底栏宽度",
                    if (barWidth <= 0) "自适应" else "${barWidth}%",
                    barWidth.toFloat(),
                    0f..100f,
                    keyPoints = listOf(0f, 70f, 85f, 100f),
                ) { onBarWidthChange(it.roundToInt()) }
                ValueSlider(
                    "底栏边距",
                    "${barMargin}dp",
                    barMargin.toFloat(),
                    0f..32f,
                    keyPoints = listOf(0f, 8f, 16f),
                ) { onBarMarginChange(it.roundToInt()) }
            }
        }
        item {
            SettingsCard {
                Text(
                    "底栏动画曲线（仅调整悬浮底栏与液态玻璃底栏）",
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(6.dp))
                ValueSlider(
                    "回弹刚度",
                    "$stiffness",
                    stiffness.toFloat(),
                    300f..1600f,
                    keyPoints = listOf(500f, 750f, 1000f),
                ) { onStiffnessChange(it.roundToInt()) }
                ValueSlider(
                    "回弹阻尼",
                    "${damping / 100f}",
                    damping.toFloat(),
                    40f..130f,
                    keyPoints = listOf(70f, 90f, 110f),
                ) { onDampingChange(it.roundToInt()) }
            }
        }
        item {
            SettingsCard {
                Text(
                    "子胶囊",
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(6.dp))
                ValueSlider(
                    "子胶囊宽度",
                    if (lensWidth == 0) "自动" else "${lensWidth}dp",
                    lensWidth.toFloat(),
                    0f..120f,
                    keyPoints = listOf(0f, 60f, 84f, 100f),
                ) { onLensWidthChange(it.roundToInt()) }
                ValueSlider(
                    "子胶囊高度",
                    "${lensHeight}dp",
                    lensHeight.toFloat(),
                    40f..80f,
                    keyPoints = listOf(44f, 56f, 68f),
                ) { onLensHeightChange(it.roundToInt()) }
                ValueSlider(
                    "点击放大",
                    "${lensPress}%",
                    lensPress.toFloat(),
                    100f..200f,
                    keyPoints = listOf(100f, 139f, 170f),
                ) { onLensPressChange(it.roundToInt()) }
                ValueSlider(
                    "滑动弹跳",
                    "${lensBounce}%",
                    lensBounce.toFloat(),
                    0f..200f,
                    keyPoints = listOf(0f, 100f, 150f),
                ) { onLensBounceChange(it.roundToInt()) }
                ValueSlider(
                    "模糊强度",
                    "${lensBlur}%",
                    lensBlur.toFloat(),
                    0f..200f,
                    keyPoints = listOf(50f, 100f, 150f),
                ) { onLensBlurChange(it.roundToInt()) }
                ValueSlider(
                    "折射强度",
                    "${lensRefract}%",
                    lensRefract.toFloat(),
                    0f..200f,
                    keyPoints = listOf(50f, 100f, 150f),
                ) { onLensRefractChange(it.roundToInt()) }
            }
        }
    }
    // 浮动预览层：真底栏，参数改一下立刻能看到。
    Column(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .padding(top = topInset + 4.dp)
            .background(systemBg)
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(18.dp)),
        ) {
            // 折射源：只有这一层被录制，底栏在它外面，不能互为父子。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(previewBackdrop),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF2C5364),
                                    Color(0xFF203A43),
                                    Color(0xFF6D3B7A),
                                )
                            )
                        ),
                )
                Row(
                    modifier = Modifier.fillMaxSize().padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(0.55f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.22f)),
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .align(Alignment.Bottom)
                            .fillMaxHeight(0.4f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF8BD3FF).copy(alpha = 0.35f)),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
            ) {
                BottomNav(
                    selected = 1,
                    floating = floatingBar,
                    glass = glassBar,
                    backdrop = previewBackdrop,
                    onSelect = {},
                    navInset = false,
                    barHeightDp = barHeight,
                    barWidthPct = barWidth,
                    barMarginDp = barMargin,
                    stiffness = stiffness.toFloat(),
                    dampingRatio = damping / 100f,
                    lensWidthDp = lensWidth,
                    lensHeightDp = lensHeight,
                    lensPressPct = lensPress,
                    lensBouncePct = lensBounce,
                    lensBlurPct = lensBlur,
                    lensRefractPct = lensRefract,
                )
            }
        }
    }
    }
}

@Composable
private fun HomeCardPreview(
    widthPct: Int,
    scalePct: Int,
    marginDp: Int,
    showText: Boolean,
    checkWeight: Int,
    light: Boolean,
    onLightChange: (Boolean) -> Unit,
) {
    val weight = checkWeight.coerceIn(40, 250) / 100f
    // 预览按真卡的六成画：看得清宽、高、边距与对勾的粗细，又不至于把上半屏吃满。
    val cardHeight = (158f * scalePct.coerceIn(50, 160) / 100f * 0.55f).dp
    val cardBg by animateColorAsState(
        if (light) Color(0xFFE4F6EA) else Color(0xFF1A3825),
        tween(220),
        label = "previewCardBg",
    )
    val titleColor by animateColorAsState(
        if (light) Color(0xFF0F2E1B) else Color(0xFFEAF7ED),
        tween(220),
        label = "previewTitle",
    )
    val subColor by animateColorAsState(
        if (light) Color(0xFF2C6A42) else Color(0xFFCFE3D2),
        tween(220),
        label = "previewSub",
    )
    val checkColor by animateColorAsState(
        if (light) Color(0xFF1E9E4F) else Color(0xFF36D167),
        tween(220),
        label = "previewCheck",
    )
    Column(Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = (marginDp.coerceIn(0, 40) * 0.85f).dp)
                    .fillMaxWidth(widthPct.coerceIn(40, 100) / 100f)
                    .height(cardHeight)
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text("工作中", fontSize = 15.sp, color = titleColor)
                    Text("桌面 ON · 锁屏 ON", fontSize = 10.sp, color = subColor)
                    if (showText) {
                        Text(
                            "LSPosed ON · root ON",
                            fontSize = 10.sp,
                            color = subColor.copy(alpha = 0.8f),
                        )
                    }
                }
                CheckGlyph(
                    accent = checkColor,
                    weight = weight,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 16.dp, y = 18.dp)
                        .size(66.dp),
                )
            }
        }
        // 深色 / 浅色：点一下切预览配色，带 Miuix 的倾斜按压反馈。
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CheckSwatch(
                label = "深色",
                dark = true,
                weight = weight,
                selected = !light,
                onClick = { onLightChange(false) },
                modifier = Modifier.weight(1f),
            )
            CheckSwatch(
                label = "浅色",
                dark = false,
                weight = weight,
                selected = light,
                onClick = { onLightChange(true) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CheckSwatch(
    label: String,
    dark: Boolean,
    weight: Float,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (dark) Color(0xFF1A3825) else Color(0xFFE4F6EA)
    val accent = if (dark) Color(0xFF36D167) else Color(0xFF1E9E4F)
    val textColor = if (dark) Color(0xFF9FB6A6) else Color(0xFF2C6A42)
    Card(
        modifier = modifier
            .height(46.dp)
            .then(
                if (selected) {
                    Modifier.border(1.2.dp, accent, RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            ),
        insideMargin = PaddingValues(0.dp),
        cornerRadius = 12.dp,
        colors = CardDefaults.defaultColors(color = bg, contentColor = textColor),
        onClick = onClick,
        showIndication = true,
        pressFeedbackType = PressFeedbackType.Tilt,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            CheckGlyph(accent = accent, weight = weight, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, fontSize = 11.sp, color = textColor)
        }
    }
}

/** 主页大卡那个半圆对勾：外圈 + 折线，粗细由 weight 统一缩放。 */
@Composable
private fun CheckGlyph(
    accent: Color,
    weight: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.11f * weight
        val radius = size.minDimension * 0.47f
        drawCircle(accent.copy(alpha = 0.14f), radius = radius)
        drawCircle(accent, radius = radius, style = Stroke(width = stroke))
        drawLine(
            accent,
            Offset(size.width * 0.29f, size.height * 0.52f),
            Offset(size.width * 0.44f, size.height * 0.68f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            accent,
            Offset(size.width * 0.44f, size.height * 0.68f),
            Offset(size.width * 0.73f, size.height * 0.35f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

/* ------------------------------------------------------------------ */
/* 底栏                                                                */
/* ------------------------------------------------------------------ */

@Composable
private fun BottomNav(
    selected: Int,
    floating: Boolean,
    glass: Boolean,
    backdrop: Backdrop,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    barHeightDp: Int = 62,
    barWidthPct: Int = 100,
    barMarginDp: Int = 0,
    stiffness: Float = 750f,
    dampingRatio: Float = 0.9f,
    lensWidthDp: Int = 0,
    lensHeightDp: Int = 56,
    lensPressPct: Int = 139,
    lensBouncePct: Int = 100,
    lensBlurPct: Int = 100,
    lensRefractPct: Int = 100,
    navInset: Boolean = true,
) {
    // 0 = 自适应：不撑满，按内容宽度居中，也就是 2.2.x 及以前的样子。
    val barWidthModifier = if (barWidthPct <= 0) {
        Modifier
    } else {
        Modifier.fillMaxWidth(barWidthPct.coerceIn(40, 100) / 100f)
    }
    if (!floating) {
        Column(
            modifier = modifier
                .padding(horizontal = barMarginDp.dp)
                .then(if (barWidthPct <= 0) Modifier.fillMaxWidth() else barWidthModifier)
                .background(Color(0xFF0B0B0C)),
        ) {
            Box(Modifier.fillMaxWidth().height(0.6.dp).background(Color.White.copy(alpha = 0.06f)))
            Row(Modifier.fillMaxWidth().navigationBarsPadding().height(barHeightDp.dp)) {
                BottomNavItem("主页", selected == 0, 0) { onSelect(0) }
                BottomNavItem("设置", selected == 1, 1) { onSelect(1) }
                BottomNavItem("关于", selected == 2, 2) { onSelect(2) }
            }
        }
        return
    }

    // 直接使用 KernelSU 的 FloatingBottomBar：拖动、液态透镜、图标折射都在源码里。
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (navInset) Modifier.navigationBarsPadding() else Modifier)
            .padding(top = 6.dp, bottom = 10.dp)
            .padding(horizontal = barMarginDp.dp),
        contentAlignment = Alignment.Center,
    ) {
        FloatingBottomBar(
            selectedIndex = selected,
            onSelected = onSelect,
            backdrop = backdrop,
            tabsCount = 3,
            isBlurEnabled = glass,
            barHeight = (barHeightDp + 2).dp,
            tabHeight = lensHeightDp.dp,
            subCapsuleWidth = if (lensWidthDp > 0) lensWidthDp.dp else null,
            pressedScale = lensPressPct / 100f,
            bounceScale = lensBouncePct / 100f,
            blurScale = lensBlurPct / 100f,
            refractionScale = lensRefractPct / 100f,
            stiffness = stiffness,
            dampingRatio = dampingRatio,
            modifier = barWidthModifier,
        ) { activateTab ->
            FloatingBottomBarItem(
                selected = selected == 0,
                onClick = { activateTab(0) },
                modifier = Modifier.defaultMinSize(minWidth = 84.dp),
            ) {
                FloatingTabContent(
                    type = 0,
                    label = "主页",
                    selected = selected == 0,
                    glass = glass,
                    reflection = LocalFloatingBottomBarReflectionLayer.current,
                )
            }
            FloatingBottomBarItem(
                selected = selected == 1,
                onClick = { activateTab(1) },
                modifier = Modifier.defaultMinSize(minWidth = 84.dp),
            ) {
                FloatingTabContent(
                    type = 1,
                    label = "设置",
                    selected = selected == 1,
                    glass = glass,
                    reflection = LocalFloatingBottomBarReflectionLayer.current,
                )
            }
            FloatingBottomBarItem(
                selected = selected == 2,
                onClick = { activateTab(2) },
                modifier = Modifier.defaultMinSize(minWidth = 84.dp),
            ) {
                FloatingTabContent(
                    type = 2,
                    label = "关于",
                    selected = selected == 2,
                    glass = glass,
                    reflection = LocalFloatingBottomBarReflectionLayer.current,
                )
            }
        }
    }
}

@Composable
private fun FloatingTabContent(
    type: Int,
    label: String,
    selected: Boolean,
    glass: Boolean,
    reflection: Boolean,
) {
    val accent = MiuixTheme.colorScheme.primary
    val tint = if (!glass && selected) accent else LocalContentColor.current
    NavGlyph(type = type, tint = tint, contentDescription = label)
    Spacer(Modifier.height(3.dp))
    Text(
        text = label,
        fontSize = 11.sp,
        color = tint,
    )
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.BottomNavItem(
    label: String,
    selected: Boolean,
    type: Int,
    accent: Boolean = false,
    onClick: () -> Unit,
) {
    val tint = when {
        selected && accent -> MiuixTheme.colorScheme.primary
        selected -> Color(0xFFF2F3F5)
        accent -> Color(0xFF9AA0AA)
        else -> Color(0xFF6C6F78)
    }
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        NavGlyph(type = type, tint = tint)
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            fontSize = 11.sp,
            color = tint,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
        )
    }
}

@Composable
private fun NavGlyph(type: Int, tint: Color, size: Dp = 24.dp, contentDescription: String? = null) {
    val icon = when (type) {
        0 -> R.drawable.ic_nav_home_hc
        1 -> R.drawable.ic_nav_settings_hc
        else -> R.drawable.ic_nav_about_hc
    }
    Image(
        painter = painterResource(icon),
        contentDescription = contentDescription,
        modifier = Modifier.size(size),
        colorFilter = ColorFilter.tint(tint),
    )
}

/* ------------------------------------------------------------------ */
/* 设置页                                                              */
/* ------------------------------------------------------------------ */

/** 主页右上角电源按钮：重启桌面 / 重启 SystemUI / 全部重启。 */
@Composable
private fun RebootMenu() {
    var show by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val entries = remember {
        listOf("重启系统桌面", "重启系统 UI", "全部重启")
    }
    val items = remember {
        entries.map { DropdownItem(text = it, enabled = true, selected = false) }
    }
    Box {
        IconButton(
            onClick = { show = true },
            holdDownState = show,
        ) {
            FrostfallIcon(
                imageVector = FrostfallIcons.Close2,
                contentDescription = "重启",
                tint = MiuixTheme.colorScheme.onBackground,
            )
        }
        OverlayListPopup(
            show = show,
            popupPositionProvider = ListPopupDefaults.ContextMenuPositionProvider,
            alignment = PopupPositionProvider.Align.TopEnd,
            onDismissRequest = { show = false },
        ) {
            ListPopupColumn {
                items.forEachIndexed { index, item ->
                    DropdownImpl(
                        item = item,
                        optionSize = items.size,
                        isSelected = false,
                        index = index,
                        onSelectedIndexChange = {
                            show = false
                            scope.launch(Dispatchers.IO) {
                                if (BuildConfig.PREVIEW) return@launch
                                when (index) {
                                    0 -> RootShell.restartLauncher()
                                    1 -> RootShell.restartSystemUi()
                                    else -> {
                                        RootShell.restartLauncher()
                                        RootShell.restartSystemUi()
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

// 起雾：先快后缓，落到满雾时不会“啪”一下停住。
private val blurInEasing = CubicBezierEasing(0.15f, 0f, 0f, 1f)
// 散雾：标准缓入缓出，尾巴拖得柔一点，不走直线。
private val blurOutEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

/** 顶栏标题在页面切换过程中虚化：切换中变糊，停稳后恢复清晰。 */
@Composable
private fun titleBlurModifier(enabled: Boolean, progress: () -> Float): Modifier {
    if (!enabled) return Modifier
    val density = LocalDensity.current
    val maxBlur = with(density) { 6.dp.toPx() }
    // 半径在绘制阶段现取，不走重组；这样标题文字换了也不会有一帧没糊上。
    return Modifier.graphicsLayer {
        val radius = progress().coerceIn(0f, 1f) * maxBlur
        renderEffect = if (radius > 0.3f) BlurEffect(radius, radius, TileMode.Decal) else null
    }
}

/** 预测方式：Miuix 原生下拉行，和「背景颜色」保持一致。 */
@Composable
private fun PredictStyleRow(
    current: Int,
    onChange: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val labels = listOf("平移预测", "窗口预测")
    val items = labels.mapIndexed { index, text ->
        // current 是 1/2，index 是 0/1，得减一，之前这里差了一位，勾会落在另一项上。
        DropdownItem(text = text, enabled = true, selected = index == current - 1)
    }
    Box(Modifier.fillMaxWidth()) {
        BasicComponent(
            title = "预测方式",
            summary = if (current == 2) "整页缩小并向右下收" else "整页跟手滑出屏幕",
            insideMargin = PaddingValues(0.dp),
            onClick = { expanded = !expanded },
            endActions = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        labels[(current - 1).coerceIn(0, labels.lastIndex)],
                        fontSize = 15.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.width(10.dp))
                    DropdownArrowEndAction(
                        actionColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            },
        )
        OverlayListPopup(
            show = expanded,
            alignment = PopupPositionProvider.Align.End,
            enableWindowDim = true,
            onDismissRequest = { expanded = false },
        ) {
            ListPopupColumn {
                items.forEachIndexed { index, item ->
                    DropdownImpl(
                        item = item,
                        optionSize = items.size,
                        isSelected = item.selected,
                        index = index,
                        onSelectedIndexChange = {
                            expanded = false
                            onChange(index + 1)
                        },
                    )
                }
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* 主题页（从设置里进入的独立界面）                                     */
/* ------------------------------------------------------------------ */

@Composable
private fun ThemePage(
    modifier: Modifier = Modifier,
    floatingBar: Boolean,
    onFloatingBarChange: (Boolean) -> Unit,
    glassBar: Boolean,
    onGlassBarChange: (Boolean) -> Unit,
    backStyle: Int,
    onBackStyleChange: (Int) -> Unit,
    backScale: Float,
    onBackScaleChange: (Float) -> Unit,
    monetEnabled: Boolean,
    onMonetChange: (Boolean) -> Unit,
    background: AppBackground,
    onBackgroundChange: (AppBackground) -> Unit,
    titleBlur: Boolean,
    onTitleBlurChange: (Boolean) -> Unit,
    cardFont: Int,
    onCardFontChange: (Int) -> Unit,
    systemBg: Color,
    scaffoldPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
) {
    // 主题页可以竖向滚动：条目已经超过一屏，不能滚就翻不到底。
    // 滚动仍然走顶层那一套 scrollBehavior，顶栏照常跟着折叠。
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(systemBg)
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = scaffoldPadding.calculateTopPadding() + 8.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                "主题设置",
                modifier = Modifier.padding(start = 4.dp, top = 2.dp),
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        item {
            // 界面预览：等比缩小的界面示意图，随选项实时变化。
            // key(...) 保证任何一项变化都重建这棵子树，避免懒加载 item 复用旧内容。
            // 注意不要带 systemBg：它是 340ms 的动画颜色，带上就会每帧整棵重画。
            key(floatingBar, glassBar, monetEnabled, titleBlur, background) {
                ThemePreviewHost(
                    systemBg = systemBg,
                    floatingBar = floatingBar,
                    glassBar = glassBar,
                    background = background,
                    monetEnabled = monetEnabled,
                    titleBlur = titleBlur,
                )
            }
        }
        item {
            SettingsCard {
                SwitchRow(
                    "悬浮底栏",
                    "Apple 风格悬浮底栏，默认关闭",
                    floatingBar,
                    onFloatingBarChange,
                )
                AnimatedVisibility(
                    visible = floatingBar,
                    enter = expandVertically(tween(260)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(220)) + fadeOut(tween(140)),
                ) {
                    SwitchRow(
                        "液态玻璃",
                        "在悬浮底栏上使用背景模糊、折射与高光",
                        glassBar,
                        onGlassBarChange,
                    )
                }
                SwitchRow("莫奈取色", "默认关闭；开启后跟随壁纸取色", monetEnabled, onMonetChange)
                BackgroundRow(background, onBackgroundChange)
            }
        }
        item {
            // 预测返回：折叠面板里选 平移 / 窗口，窗口模式再选缩放比例。
            var expanded by remember { mutableStateOf(false) }
            SettingsCard {
                SwitchRow(
                    "可预测返回",
                    "仅在主题设置里生效，主页 / 设置 / 关于之间不生效",
                    backStyle != 0,
                    { on -> onBackStyleChange(if (on) 2 else 0) },
                )
                // 开了就像「液态玻璃」那样折在下面；选择走 Miuix 原生的下拉。
                AnimatedVisibility(
                    visible = backStyle != 0,
                    enter = expandVertically(tween(240)) + fadeIn(tween(160)),
                    exit = shrinkVertically(tween(200)) + fadeOut(tween(120)),
                ) {
                    Column {
                        PredictStyleRow(
                            current = backStyle,
                            onChange = { onBackStyleChange(it) },
                        )
                        AnimatedVisibility(
                            visible = backStyle == 2,
                            enter = expandVertically(tween(220)) + fadeIn(tween(140)),
                            exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
                        ) {
                            ValueSlider(
                                "缩放比例",
                                "${(backScale * 100).roundToInt()}%",
                                backScale,
                                0.80f..0.96f,
                                keyPoints = listOf(0.80f, 0.86f, 0.90f, 0.96f),
                            ) { onBackScaleChange(it) }
                        }
                    }
                }
            }
        }
        item {
            SettingsCard {
                SwitchRow("模糊", "标题收起时由淡出叠加虚化，底栏玻璃同样生效", titleBlur, onTitleBlurChange)
            }
        }
    }
}

/**
 * 预览的挂载点：两台设备加起来节点很多，放在点开的第一帧里组合会把进场动画顶住。
 * 第一帧先只占位同样大小的一张卡（视觉上就是空白卡片），下一帧再真正画。
 */
@Composable
private fun ThemePreviewHost(
    systemBg: Color,
    floatingBar: Boolean,
    glassBar: Boolean,
    background: AppBackground,
    monetEnabled: Boolean,
    titleBlur: Boolean,
) {
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { withFrameNanos { }; ready = true }
    if (ready) {
        ThemePreviewCard(
            systemBg = systemBg,
            floatingBar = floatingBar,
            glassBar = glassBar,
            background = background,
            monetEnabled = monetEnabled,
            titleBlur = titleBlur,
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MiuixTheme.colorScheme.surface),
        )
    }
}

/** 主题页顶部的界面预览：左手机、右平板，等比缩小，不参与交互。 */
@Composable
private fun ThemePreviewCard(
    systemBg: Color,
    floatingBar: Boolean,
    glassBar: Boolean,
    background: AppBackground,
    monetEnabled: Boolean,
    titleBlur: Boolean,
) {
    val cs = MiuixTheme.colorScheme
    // 莫奈开启时整台设备染上主色（取色），关闭时只留一点主色做强调。
    // 莫奈开：整块染色；关：退成灰调，开关的差别一眼能看出来。
    val accentColor = if (monetEnabled) cs.primary else cs.onSurface.copy(alpha = 0.20f)
    val cardColor = if (monetEnabled) cs.primaryContainer else cs.surfaceVariant
    val navColor = if (monetEnabled) cs.surfaceVariant else cs.surface
    val lineColor = cs.onSurface.copy(alpha = 0.45f)
    val faintLine = cs.onSurface.copy(alpha = 0.16f)
    val outline = cs.outline.copy(alpha = 0.35f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(cs.surface),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 手机 9:19.5、平板 16:10，各自按本来的比例画，设置一变两台同时重绘。
            DeviceMock(
                modifier = Modifier.width(62.dp).height(134.dp),
                systemBg = systemBg,
                accentColor = accentColor,
                cardColor = cardColor,
                navColor = navColor,
                lineColor = lineColor,
                faintLine = faintLine,
                outline = outline,
                label = "霜落",
                tablet = false,
                floatingBar = floatingBar,
                glassBar = glassBar,
                titleBlur = titleBlur,
            )
            DeviceMock(
                modifier = Modifier.width(148.dp).height(92.dp),
                systemBg = systemBg,
                accentColor = accentColor,
                cardColor = cardColor,
                navColor = navColor,
                lineColor = lineColor,
                faintLine = faintLine,
                outline = outline,
                label = "霜落",
                tablet = true,
                floatingBar = floatingBar,
                glassBar = glassBar,
                titleBlur = titleBlur,
            )
        }
        Text(
            background.label,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 6.dp),
            fontSize = 9.sp,
            color = cs.onSurfaceVariantSummary,
        )
    }
}

/** 预览里的单个设备示意：只画色块和极小的文字，尺寸完全由外部给定。 */
@Composable
private fun DeviceMock(
    modifier: Modifier,
    systemBg: Color,
    accentColor: Color,
    cardColor: Color,
    navColor: Color,
    lineColor: Color,
    faintLine: Color,
    outline: Color,
    label: String,
    tablet: Boolean,
    floatingBar: Boolean,
    glassBar: Boolean,
    titleBlur: Boolean,
) {
    val shape = RoundedCornerShape(if (tablet) 9.dp else 7.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(systemBg)
            .border(0.8.dp, outline, shape),
    ) {
        if (tablet) {
            // 平板走侧边导航：一条窄栏 + 内容区。
            Row(Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(9.dp)
                        .background(navColor),
                    verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    repeat(4) {
                        Box(
                            Modifier
                                .size(4.dp)
                                .clip(RoundedCornerShape(1.dp))
                                .background(if (it == 0) lineColor else faintLine),
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 5.dp, vertical = 5.dp),
                ) {
                    MockContent(
                        label = label,
                        accentColor = accentColor,
                        cardColor = cardColor,
                        navColor = navColor,
                        lineColor = lineColor,
                        faintLine = faintLine,
                        compact = true,
                        titleBlur = titleBlur,
                    )
                }
            }
        } else {
            // 底栏叠在内容之上：悬浮形态要露出一截内容，才能看出是“浮”起来的。
            Box(Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp, vertical = 5.dp),
                ) {
                    MockContent(
                        label = label,
                        accentColor = accentColor,
                        cardColor = cardColor,
                        navColor = navColor,
                        lineColor = lineColor,
                        faintLine = faintLine,
                        compact = false,
                        titleBlur = titleBlur,
                    )
                }
                if (floatingBar) {
                    // 悬浮底栏：左右留白、离底一段、圆角 + 投影；玻璃时更透并带一道高光边。
                    val barShape = RoundedCornerShape(4.5.dp)
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 6.dp)
                            .padding(bottom = 5.dp)
                            .fillMaxWidth()
                            .height(9.dp)
                            .shadow(if (glassBar) 3.dp else 2.dp, barShape, clip = false)
                            .clip(barShape)
                            .background(
                                if (glassBar) navColor.copy(alpha = 0.55f) else navColor,
                            )
                            .border(
                                if (glassBar) 0.7.dp else 0.5.dp,
                                if (glassBar) Color.White.copy(alpha = 0.45f) else faintLine,
                                barShape,
                            ),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(3) {
                            Box(
                                Modifier
                                    .size(2.6.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(if (it == 0) accentColor else faintLine),
                            )
                        }
                    }
                } else {
                    // 常规底栏：满宽贴底，和悬浮形态一眼就能区分。
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(8.dp)
                            .background(navColor),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(3) {
                            Box(
                                Modifier
                                    .size(2.6.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(if (it == 0) accentColor else faintLine),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 设备示意里的内容块：标题、强调卡、列表卡。 */
@Composable
private fun MockContent(
    label: String,
    accentColor: Color,
    cardColor: Color,
    navColor: Color,
    lineColor: Color,
    faintLine: Color,
    compact: Boolean,
    titleBlur: Boolean,
) {
    Column(Modifier.fillMaxSize()) {
        if (titleBlur) {
            // 模糊开启：标题位置画一条“起雾”的渐隐色块，示意顶栏虚化。
            Box(
                Modifier
                    .width(if (compact) 18.dp else 14.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            listOf(lineColor, lineColor.copy(alpha = 0.05f)),
                        )
                    ),
            )
        } else {
            Text(
                label,
                fontSize = if (compact) 4.sp else 4.5.sp,
                color = lineColor,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(if (compact) 3.dp else 3.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(if (compact) 12.dp else 15.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(accentColor),
        )
        Spacer(Modifier.height(3.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(3.dp))
                .background(cardColor),
        )
        Spacer(Modifier.height(3.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(if (compact) 6.dp else 7.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(navColor)
                .border(0.5.dp, faintLine, RoundedCornerShape(3.dp)),
        )
    }
}



@Composable
private fun SettingsPage(
    config: SnowConfig,
    onConfigChange: (SnowConfig) -> Unit,
    ui: DeviceUi,
    device: DeviceSnapshot,
    onUiChange: (DeviceUi) -> Unit,
    monetEnabled: Boolean,
    onMonetChange: (Boolean) -> Unit,
    background: AppBackground,
    onBackgroundChange: (AppBackground) -> Unit,
    cardFont: Int,
    onCardFontChange: (Int) -> Unit,
    predictiveBack: Boolean,
    onPredictiveBackChange: (Boolean) -> Unit,
    swipeSwitch: Boolean,
    onSwipeSwitchChange: (Boolean) -> Unit,
    floatingBar: Boolean,
    onFloatingBarChange: (Boolean) -> Unit,
    glassBar: Boolean,
    onGlassBarChange: (Boolean) -> Unit,
    titleBlur: Boolean,
    onTitleBlurChange: (Boolean) -> Unit,
    onOpenTheme: () -> Unit,
    onOpenFps: () -> Unit = {},
    onOpenExtension: () -> Unit = {},
    extUnlocked: Boolean = false,
    visible: Boolean,
    scaffoldPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    // 每次切回设置页都回到顶部，不保留上次的滚动位置。
    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        listState.requestScrollToItem(0)
        withFrameNanos { }
        listState.scrollToItem(0)
    }
    var showOrange by remember { mutableStateOf(false) }
    var showLastOne by remember { mutableStateOf(false) }
    var modelExpanded by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = scaffoldPadding.calculateTopPadding() + 8.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            // 主题设置的入口，放最上面。
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
                cornerRadius = 20.dp,
            ) {
                BasicComponent(
                    title = "主题设置",
                    summary = buildString {
                        append(background.label)
                        if (monetEnabled) append(" · Monet")
                        append(if (floatingBar) " · 悬浮底栏" else " · 常规底栏")
                    },
                    onClick = onOpenTheme,
                    endActions = {
                        FrostfallIcon(
                            imageVector = FrostfallIcons.ArrowRight,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    },
                )
            }
        }
        item {
            val systemItems = DeviceUi.entries.map { item ->
                DropdownItem(
                    text = item.label,
                    enabled = true,
                    selected = item == ui,
                    summary = if (item.available) item.family else "${item.family} · 开发中",
                )
            }
            Box(Modifier.fillMaxWidth()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                    cornerRadius = 20.dp,
                ) {
                    BasicComponent(
                        title = "当前系统",
                        summary = "${ui.label} · ${device.model}",
                        onClick = { modelExpanded = !modelExpanded },
                        endActions = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    ui.label,
                                    fontSize = 15.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                                Spacer(Modifier.width(10.dp))
                                // Miuix 自带的 DropdownArrowEndAction：下拉行尾部的原生箭头。
                                DropdownArrowEndAction(
                                    actionColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        },
                    )
                }
                OverlayListPopup(
                    show = modelExpanded,
                    alignment = PopupPositionProvider.Align.End,
                    enableWindowDim = true,
                    onDismissRequest = { modelExpanded = false },
                ) {
                    ListPopupColumn {
                        systemItems.forEachIndexed { index, item ->
                            DropdownImpl(
                                item = item,
                                optionSize = systemItems.size,
                                isSelected = item.selected,
                                index = index,
                                onSelectedIndexChange = {
                                    modelExpanded = false
                                    val picked = DeviceUi.entries[index]
                                    if (picked.available) {
                                        onUiChange(picked)
                                    } else {
                                        showOrange = true
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
        item {
            SettingsCard {
                SwitchRow("锁屏", "飘在最上层，盖住时钟与通知", config.lockScreen) {
                    onConfigChange(config.copy(lockScreen = it))
                }
                SwitchRow("桌面", "壁纸之上、应用图标之下", config.homeScreen) {
                    onConfigChange(config.copy(homeScreen = it))
                }
            }
        }
        item {
            SettingsCard {
                SwitchRow(
                    "横移返回手势",
                    "在页面内容上左右滑动，切换主页 / 设置 / 关于",
                    swipeSwitch,
                    onSwipeSwitchChange,
                )
            }
        }
        item {
            SettingsCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenFps() }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("帧率", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "当前 ${config.fps} fps · 桌面场景最高按 60 fps 运行",
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    Text("›", fontSize = 18.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                }
            }
        }
        item {
            SettingsCard {
                val enabledKinds = listOf(
                    config.showCrystal,
                    config.showStar,
                    config.showDot,
                    config.showImage,
                )
                fun toggleKind(kind: Int, value: Boolean) {
                    if (!value && enabledKinds.count { it } <= 1) {
                        showLastOne = true
                        return
                    }
                    when (kind) {
                        0 -> onConfigChange(config.copy(showCrystal = value))
                        1 -> onConfigChange(config.copy(showStar = value))
                        2 -> onConfigChange(config.copy(showDot = value))
                        else -> onConfigChange(config.copy(showImage = value))
                    }
                }
                FlakeSwitchRow("飘落雪花", "六枝雪晶", config.showCrystal, 0) { toggleKind(0, it) }
                FlakeSwitchRow("飘落四芒星", "细长星芒", config.showStar, 1) { toggleKind(1, it) }
                FlakeSwitchRow("飘落雪点", "细小雪粒", config.showDot, 2) { toggleKind(2, it) }
                FlakeSwitchRow("飘落图片", "自己添加的图片素材", config.showImage, 3) { toggleKind(3, it) }
                // 和液态玻璃底栏一样：勾上才在下面展开图片管理，取消就收起来。
                AnimatedVisibility(
                    visible = config.showImage,
                    enter = expandVertically(tween(220), expandFrom = Alignment.Top) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(180), shrinkTowards = Alignment.Top) + fadeOut(tween(120)),
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        Spacer(Modifier.height(4.dp))
                        ImageAdjustPanel(
                            config = config,
                            onConfigChange = onConfigChange,
                            card = false,
                        )
                    }
                }
                ValueSlider(
                    "数量", "${config.count}",
                    config.count.toFloat(), 20f..80f,
                    keyPoints = listOf(20f, 44f, 60f, 80f),
                ) { onConfigChange(config.copy(count = it.roundToInt())) }
                ValueSlider(
                    "大小", String.format(Locale.US, "%.2f×", config.sizeScale),
                    config.sizeScale, 0.4f..2.5f,
                    keyPoints = listOf(0.4f, 1f, 1.5f, 2.5f),
                ) { onConfigChange(config.copy(sizeScale = it)) }
                ValueSlider(
                    "速度", String.format(Locale.US, "%.2f×", config.speedScale),
                    config.speedScale, 0.2f..3f,
                    keyPoints = listOf(0.2f, 1f, 2f, 3f),
                ) { onConfigChange(config.copy(speedScale = it)) }
                ValueSlider(
                    "不透明度", "${(config.opacity * 100).roundToInt()}%",
                    config.opacity, 0.1f..1f,
                    keyPoints = listOf(0.1f, 0.5f, 0.9f, 1f),
                ) { onConfigChange(config.copy(opacity = it)) }
                ValueSlider(
                    "倾斜幅度", "${config.tiltAngle.roundToInt()}°",
                    config.tiltAngle, 0f..40f,
                    keyPoints = listOf(0f, 16f, 28f, 40f),
                ) { onConfigChange(config.copy(tiltAngle = it)) }
            }
        }
        // 扩展功能入口：只有用扩展码解锁后才出现在设置最底部。
        if (extUnlocked) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                    cornerRadius = 20.dp,
                ) {
                    BasicComponent(
                        title = "扩展功能",
                        summary = "底栏尺寸与曲线 · 子胶囊 · 主页卡片",
                        onClick = onOpenExtension,
                        endActions = {
                            FrostfallIcon(
                                imageVector = FrostfallIcons.ArrowRight,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        },
                    )
                }
            }
        }
    }

    OrangeNotice(show = showOrange, onDismiss = { showOrange = false })
    MiuixDialog(
        show = showLastOne,
        onDismissRequest = { showLastOne = false },
        title = "只剩一种素材了",
        summary = "只有一个还关闭，还不如不飘落呢。（˃̶˙꒳˙˂̶）",
    ) {
        TextButton(
            text = "知道了",
            onClick = { showLastOne = false },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.textButtonColorsPrimary(),
        )
    }

}

/** 关于页进来自动做的一次远端检查，只用于回填一行文案。 */
private sealed interface RemoteCheck {
    data object Checking : RemoteCheck

    data class Available(val version: String) : RemoteCheck

    data class Latest(val version: String) : RemoteCheck

    data class Failed(val message: String) : RemoteCheck
}

private fun RemoteCheck.summary(): String = when (this) {
    RemoteCheck.Checking -> "正在检测 GitHub 上的新版本"
    is RemoteCheck.Available -> "发现新版本 v$version，点击查看更新内容"
    is RemoteCheck.Latest -> "已是最新 · 远端 v$version"
    is RemoteCheck.Failed -> "检查失败：$message（点击重试）"
}

@Composable
private fun AboutPage(
    device: DeviceSnapshot,
    ui: DeviceUi,
    scaffoldPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
    onShowOnboarding: () -> Unit,
    onVersionTripleTap: () -> Unit = {},
    onOpenUpdate: (autoCheck: Boolean) -> Unit = {},
    onOpenSource: () -> Unit = {},
) {
    // 连点版本号 3 下（1.2 秒内）打开扩展功能入口。
    var versionTaps by remember { mutableIntStateOf(0) }
    var lastTapAt by remember { mutableLongStateOf(0L) }
    var showAgreement by remember { mutableStateOf(false) }
    var showFeedback by remember { mutableStateOf(false) }
    val context = LocalContext.current
    /*
     * 进关于页就在后台打一次 GitHub 的 releases/latest：
     * 不阻塞首帧，结果直接回填到「检查更新」那一行，用户不用先点进去才知道有没有新版。
     */
    var checkState by remember { mutableStateOf<RemoteCheck>(RemoteCheck.Checking) }
    LaunchedEffect(Unit) {
        checkState = when (val result = UpdateManager.check(context, UpdateManager.MANIFEST_URL)) {
            is UpdateResult.Available -> RemoteCheck.Available(result.info.versionName)
            is UpdateResult.Latest -> RemoteCheck.Latest(result.remoteVersion)
            is UpdateResult.Failed -> RemoteCheck.Failed(result.message)
        }
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = scaffoldPadding.calculateTopPadding() + 8.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(16.dp),
                cornerRadius = 20.dp,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF101827)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painterResource(R.drawable.ic_launcher_foreground),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("霜落", fontSize = 17.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "com.frostfall.snow",
                            fontSize = 11.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    Text(
                        "v${BuildConfig.VERSION_NAME}",
                        /*
                         * 连点区就是这几个字本身：
                         * 不做 indication（点了不会发白、不闪一圈），也不往外扩热区。
                         * 想点就点准它——本来就该是个藏起来的入口。
                         */
                        modifier = Modifier
                            .background(Color.Transparent)
                            .pointerInput(Unit) {
                                detectTapGestures {
                                    val now = System.currentTimeMillis()
                                    versionTaps =
                                        if (now - lastTapAt > 1200L) 1 else versionTaps + 1
                                    lastTapAt = now
                                    if (versionTaps >= 3) {
                                        versionTaps = 0
                                        onVersionTripleTap()
                                    }
                                }
                            },
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Spacer(Modifier.height(10.dp))
                AboutLine("作者", UpdateManager.AUTHOR)
                AboutLine("编译时间", UpdateManager.readableDate(BuildConfig.BUILD_TIME))
                Spacer(Modifier.height(6.dp))
                Text(
                    "锁屏与桌面雪花层 · LSPosed 模块 · ${UpdateManager.LICENSE}",
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
                cornerRadius = 20.dp,
            ) {
                BasicComponent(
                    title = "问题反馈",
                    summary = "在应用内填写并提交，可附带设备与模块信息",
                    onClick = { showFeedback = true },
                    endActions = {
                        Text("›", fontSize = 18.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    },
                )
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
                cornerRadius = 20.dp,
            ) {
                BasicComponent(
                    title = "开源页",
                    summary = "项目主页、问题反馈、协议与更新日志",
                    onClick = onOpenSource,
                    endActions = {
                        Text("›", fontSize = 18.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    },
                )
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
                cornerRadius = 20.dp,
            ) {
                BasicComponent(
                    title = "更新日志",
                    summary = "v${BuildConfig.VERSION_NAME} · ${UpdateManager.readableDate(BuildConfig.BUILD_TIME)}",
                    onClick = { onOpenUpdate(false) },
                    endActions = {
                        Text("›", fontSize = 18.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    },
                )
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
                cornerRadius = 20.dp,
            ) {
                BasicComponent(
                    title = "检查更新",
                    summary = checkState.summary(),
                    onClick = { onOpenUpdate(true) },
                    endActions = {
                        Text("›", fontSize = 18.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    },
                )
            }
        }
        item { UserGuideCard(onClick = onShowOnboarding) }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(0.dp),
                cornerRadius = 20.dp,
            ) {
                BasicComponent(
                    title = "用户协议与隐私政策",
                    summary = "设置与素材保存在本机；反馈仅在主动提交时发送",
                    onClick = { showAgreement = true },
                    endActions = {
                        Text("›", fontSize = 18.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                    },
                )
            }
        }
        item {
            SettingsCard {
                AboutLine("当前系统", "${ui.label} · ${device.model}")
                AboutLine("运行方式", "注入桌面与 SystemUI，不创建悬浮窗")
                AboutLine("数据处理", "所有设置与图片仅保存在本机")
            }
        }
    }

    if (showAgreement) {
        AgreementDialog(onDismiss = { showAgreement = false })
    }
    if (showFeedback) {
        FeedbackDialog(onDismiss = { showFeedback = false })
    }
}

@Composable
private fun FeedbackAttachmentPicker(
    attachments: List<Uri>,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("截图附件（可选）", fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text(
                "最多 4 张",
                fontSize = 11.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            attachments.forEachIndexed { index, uri ->
                FeedbackAttachmentThumb(uri = uri, onRemove = { onRemove(index) })
            }
            if (attachments.size < 4) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.09f))
                        .border(
                            1.dp,
                            MiuixTheme.colorScheme.primary.copy(alpha = 0.28f),
                            RoundedCornerShape(12.dp),
                        )
                        .clickable(onClick = onAdd),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "+",
                        fontSize = 24.sp,
                        color = MiuixTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedbackAttachmentThumb(uri: Uri, onRemove: () -> Unit) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.09f)),
    ) {
        bitmap?.let {
            Image(
                painter = remember(it) { BitmapPainter(it) },
                contentDescription = "反馈截图",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(20.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.58f))
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Text("×", fontSize = 12.sp, color = Color.White)
        }
    }
}

@Composable
private fun FeedbackDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var includeDiagnostics by remember { mutableStateOf(true) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var succeeded by remember { mutableStateOf(false) }
    var attachments by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(4),
    ) { uris ->
        if (uris.isNotEmpty()) {
            attachments = (attachments + uris).distinct().take(4)
        }
    }

    MiuixDialog(
        show = true,
        onDismissRequest = { if (!submitting) onDismiss() },
        title = "问题反馈",
        modifier = Modifier.fillMaxWidth(),
        outsideMargin = DpSize(10.dp, 10.dp),
        insideMargin = DpSize(20.dp, 20.dp),
        maxWidth = 460.dp,
        cornerRadius = 28.dp,
    ) {
        if (succeeded) {
            Column(Modifier.fillMaxWidth()) {
                Text(
                    "反馈已提交，感谢你的帮助。",
                    fontSize = 14.sp,
                    lineHeight = 21.sp,
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("完成") }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text("问题描述", fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                BasicTextField(
                    value = message,
                    onValueChange = {
                        message = it.take(3000)
                        error = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 150.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.09f))
                        .padding(14.dp),
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = MiuixTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
                    decorationBox = { inner ->
                        Box {
                            if (message.isEmpty()) {
                                Text(
                                    "请描述出现的问题、操作步骤和期望结果。",
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            inner()
                        }
                    },
                )

                Spacer(Modifier.height(14.dp))
                FeedbackAttachmentPicker(
                    attachments = attachments,
                    onAdd = {
                        runCatching {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        }
                    },
                    onRemove = { index ->
                        attachments = attachments.toMutableList().also { it.removeAt(index) }
                    },
                )

                Spacer(Modifier.height(14.dp))
                Text("联系方式（可选）", fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                BasicTextField(
                    value = contact,
                    onValueChange = {
                        contact = it.take(120)
                        error = null
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.09f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        color = MiuixTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
                    decorationBox = { inner ->
                        Box {
                            if (contact.isEmpty()) {
                                Text(
                                    "留下邮箱或其他联系方式，便于补充信息",
                                    fontSize = 13.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            inner()
                        }
                    },
                )

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("附带诊断信息", fontSize = 14.sp)
                        Text(
                            "版本、系统、机型、Android 版本与模块开关",
                            fontSize = 11.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Switch(
                        checked = includeDiagnostics,
                        onCheckedChange = { includeDiagnostics = it },
                    )
                }

                error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        it,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = Color(0xFFE5484D),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    text = "取消",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    enabled = !submitting,
                )
                Button(
                    onClick = {
                        if (message.trim().length < 5) {
                            error = "请至少填写 5 个字的问题描述。"
                        } else {
                            submitting = true
                            error = null
                            scope.launch {
                                val result = FeedbackService.submit(
                                    context = context,
                                    userMessage = message,
                                    contact = contact,
                                    includeDiagnostics = includeDiagnostics,
                                )
                                submitting = false
                                when (result) {
                                    FeedbackService.Result.Success -> succeeded = true
                                    is FeedbackService.Result.Failure -> error = result.message
                                }
                            }
                        }
                    },
                    enabled = !submitting,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (submitting) "提交中…" else "提交反馈")
                }
            }
        }
    }
}

@Composable
private fun UserGuideCard(onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(0.dp),
        cornerRadius = 20.dp,
    ) {
        BasicComponent(
            title = "用户引导",
            summary = "重新查看开屏、协议、权限检测与机型选择",
            onClick = onClick,
            endActions = {
                Text("›", fontSize = 18.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            },
        )
    }
}

@Composable
private fun AboutLine(title: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(
            value,
            fontSize = 12.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun AgreementDialog(onDismiss: () -> Unit) {
    // 原生 Miuix 弹窗：左右只留 10dp 外边距，接近整屏宽；正文区限高后自己滚动。
    val density = LocalDensity.current
    val screenHeight = LocalWindowInfo.current.containerSize.height
    val bodyMax = with(density) { (screenHeight * 0.58f).toDp() }
    MiuixDialog(
        show = true,
        onDismissRequest = onDismiss,
        title = "用户协议与隐私政策",
        modifier = Modifier.fillMaxWidth(),
        outsideMargin = DpSize(10.dp, 10.dp),
        insideMargin = DpSize(20.dp, 20.dp),
        maxWidth = 720.dp,
        cornerRadius = 28.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = bodyMax)
                // 离屏合成：下面的渐隐只吃掉正文的透明度，不会盖出一块颜色。
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(end = 6.dp),
            ) {
                // 开头留一点空，让《霜落用户协议》落在雾化带下方。
                Spacer(Modifier.height(18.dp))
                Text(
                    USER_AGREEMENT,
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 13.sp,
                    lineHeight = 21.sp,
                )
            }
            // 顶部雾化：越靠上越透明，正文滚到标题下方就化进卡片底色。
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(96.dp)
                    .drawBehind {
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.20f to Color.Black.copy(alpha = 0.18f),
                                0.45f to Color.Black.copy(alpha = 0.52f),
                                0.72f to Color.Black.copy(alpha = 0.84f),
                                1.0f to Color.Black,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            )
        }
        Spacer(Modifier.height(12.dp))
        TextButton(
            text = "关闭",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.textButtonColorsPrimary(),
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        cornerRadius = 20.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

/** 背景颜色：跟随系统 / 白色 / 黑色，行尾值和箭头都用 Miuix 原生件。 */
@Composable
private fun BackgroundRow(
    current: AppBackground,
    onChange: (AppBackground) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val items = AppBackground.entries.map { item ->
        DropdownItem(
            text = item.label,
            enabled = true,
            selected = item == current,
        )
    }
    Box(Modifier.fillMaxWidth()) {
        BasicComponent(
            title = "背景颜色",
            summary = "跟随系统时随深浅色自动切换",
            insideMargin = PaddingValues(0.dp),
            onClick = { expanded = !expanded },
            endActions = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        current.label,
                        fontSize = 15.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.width(10.dp))
                    DropdownArrowEndAction(
                        actionColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            },
        )
        OverlayListPopup(
            show = expanded,
            alignment = PopupPositionProvider.Align.End,
            enableWindowDim = true,
            onDismissRequest = { expanded = false },
        ) {
            ListPopupColumn {
                items.forEachIndexed { index, item ->
                    DropdownImpl(
                        item = item,
                        optionSize = items.size,
                        isSelected = item.selected,
                        index = index,
                        onSelectedIndexChange = {
                            expanded = false
                            onChange(AppBackground.entries[index])
                        },
                    )
                }
            }
        }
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
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp)
            Text(
                summary,
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun FlakeSwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    kind: Int,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(30.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(20.dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension / 2f
                when (kind) {
                    0 -> {
                        // 六枝雪晶
                        repeat(6) { i ->
                            val a = Math.toRadians((i * 60).toDouble())
                            val dx = kotlin.math.cos(a).toFloat()
                            val dy = kotlin.math.sin(a).toFloat()
                            drawLine(
                                color = Color.White.copy(alpha = if (checked) 0.95f else 0.35f),
                                start = c,
                                end = Offset(c.x + dx * r, c.y + dy * r),
                                strokeWidth = 1.6.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                            val bx = c.x + dx * r * 0.6f
                            val by = c.y + dy * r * 0.6f
                            val bl = r * 0.34f
                            listOf(a + 0.9, a - 0.9).forEach { ba ->
                                drawLine(
                                    color = Color.White.copy(alpha = if (checked) 0.8f else 0.3f),
                                    start = Offset(bx, by),
                                    end = Offset(
                                        bx + kotlin.math.cos(ba).toFloat() * bl,
                                        by + kotlin.math.sin(ba).toFloat() * bl,
                                    ),
                                    strokeWidth = 1.2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                    1 -> {
                        // 四芒星
                        val alpha = if (checked) 0.95f else 0.35f
                        val path = Path().apply {
                            moveTo(c.x, c.y - r)
                            quadraticBezierTo(c.x + r * 0.14f, c.y - r * 0.14f, c.x + r, c.y)
                            quadraticBezierTo(c.x + r * 0.14f, c.y + r * 0.14f, c.x, c.y + r)
                            quadraticBezierTo(c.x - r * 0.14f, c.y + r * 0.14f, c.x - r, c.y)
                            quadraticBezierTo(c.x - r * 0.14f, c.y - r * 0.14f, c.x, c.y - r)
                            close()
                        }
                        drawPath(path, Color.White.copy(alpha = alpha))
                    }
                    2 -> {
                        // 雪点
                        drawCircle(
                            color = Color.White.copy(alpha = if (checked) 0.95f else 0.35f),
                            radius = r * 0.45f,
                            center = c,
                        )
                    }
                    else -> {
                        // 图片：相框 + 山形，表示自定义图片素材
                        val alpha = if (checked) 0.95f else 0.35f
                        drawRoundRect(
                            color = Color.White.copy(alpha = alpha),
                            topLeft = Offset(c.x - r * 0.92f, c.y - r * 0.72f),
                            size = Size(r * 1.84f, r * 1.44f),
                            cornerRadius = CornerRadius(r * 0.26f),
                            style = Stroke(1.3.dp.toPx()),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = alpha),
                            radius = r * 0.16f,
                            center = Offset(c.x + r * 0.34f, c.y - r * 0.30f),
                        )
                        val path = Path().apply {
                            moveTo(c.x - r * 0.72f, c.y + r * 0.58f)
                            lineTo(c.x - r * 0.16f, c.y - r * 0.02f)
                            lineTo(c.x + r * 0.20f, c.y + r * 0.32f)
                            lineTo(c.x + r * 0.50f, c.y + r * 0.06f)
                            lineTo(c.x + r * 0.74f, c.y + r * 0.58f)
                            close()
                        }
                        drawPath(path, Color.White.copy(alpha = alpha))
                    }
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp)
            Text(
                summary,
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/**
 * 图片素材调整面板：设置页与「飘落图片」弹窗共用同一套内容。
 */
@Composable
private fun ImageAdjustPanel(
    config: SnowConfig,
    onConfigChange: (SnowConfig) -> Unit,
    card: Boolean = true,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(9),
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val names = withContext(Dispatchers.IO) {
                uris.mapNotNull { ConfigStore.addImage(context, it) }
            }
            if (names.isNotEmpty()) {
                onConfigChange(
                    config.copy(
                        images = (config.images + names).take(16),
                        revision = config.revision + 1,
                    ),
                )
            }
        }
    }
    val content: @Composable ColumnScope.() -> Unit = {
            Text(
                if (config.images.isEmpty()) {
                    "当前使用内置雪花。添加图片后会随机混用，建议透明底 PNG。"
                } else {
                    "共 ${config.images.size} 张自定义图片，与内置雪花随机混用。"
                },
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Spacer(Modifier.height(10.dp))
            ImageGrid(
                images = config.images,
                corner = if (config.imageCornerEnabled) config.imageCorner else 0f,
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
                        onConfigChange(
                            config.copy(
                                images = config.images - name,
                                revision = config.revision + 1,
                            ),
                        )
                    }
                },
            )
            Spacer(Modifier.height(12.dp))
            SwitchRow("图片圆角", "默认关闭；透明底 PNG 自动跳过", config.imageCornerEnabled) {
                onConfigChange(
                    config.copy(
                        imageCornerEnabled = it,
                        imageCorner = if (it && config.imageCorner <= 0f) 0.12f else config.imageCorner,
                    ),
                )
            }
            if (config.imageCornerEnabled) {
                ValueSlider(
                    "圆角大小",
                    if (config.imageCorner <= 0f) "直角" else "${(config.imageCorner * 100).roundToInt()}%",
                    config.imageCorner * 100f, 0f..50f,
                    keyPoints = listOf(0f, 12f, 25f, 50f),
                ) { onConfigChange(config.copy(imageCorner = (it / 100f).coerceIn(0f, 0.5f))) }
            }
    }
    if (card) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(16.dp),
            cornerRadius = 20.dp,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
        }
    } else {
        Column(Modifier.fillMaxWidth(), content = content)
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
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 15.sp, modifier = Modifier.weight(1f))
            Text(valueText, fontSize = 12.sp, color = MiuixTheme.colorScheme.primary)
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
private fun ModelCard(ui: DeviceUi, selected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(14.dp),
        cornerRadius = 20.dp,
        colors = if (selected) {
            CardDefaults.defaultColors(
                color = Color(0xFF20252E),
                contentColor = Color(0xFFF2F5FB),
            )
        } else {
            CardDefaults.defaultColors(
                color = Color(0xFFFFFFFF).copy(alpha = 0.64f),
                contentColor = Color(0xFF181B22),
            )
        },
        onClick = onClick,
        showIndication = true,
        pressFeedbackType = PressFeedbackType.Tilt,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(ui.label, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                Text(
                    ui.family,
                    fontSize = 12.sp,
                    color = if (selected) Color(0xFFB8C4D8) else Color(0xFF6B7180),
                )
            }
            if (!ui.available) {
                Text("开发中", fontSize = 11.sp, color = Color(0xFFF0A33A))
            } else if (selected) {
                Text("✓", fontSize = 20.sp)
            }
        }
    }
}

@Composable
private fun ModelRow(ui: DeviceUi, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) MiuixTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                ui.label,
                fontSize = 16.sp,
                color = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
            )
            Text(
                ui.family,
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        if (!ui.available) {
            Text("开发中", fontSize = 11.sp, color = Color(0xFFF0A33A))
        } else if (selected) {
            Text("✓", fontSize = 18.sp, color = MiuixTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun PreviewCard(config: SnowConfig) {
    // 预览卡也要跟着底色走：浅色时换成浅底深字，不然整块黑在浅色页里很突兀。
    val lightCard = MiuixTheme.colorScheme.surface.luminance() > 0.5f
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp),
        insideMargin = PaddingValues(0.dp),
        cornerRadius = 22.dp,
        colors = CardDefaults.defaultColors(
            if (lightCard) Color(0xFFEFF3FA) else Color(0xFF0B0E14),
            if (lightCard) Color(0xFF17203A) else Color.White,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (lightCard) {
                        Brush.verticalGradient(
                            listOf(Color(0xFFF7FAFF), Color(0xFFE7EDF7), Color(0xFFF1F5FC)),
                        )
                    } else {
                        Brush.verticalGradient(
                            listOf(Color(0xFF141A24), Color(0xFF080A0F), Color(0xFF1A2230)),
                        )
                    },
                ),
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx -> SnowView(ctx, SnowScene.PREVIEW, autoConfig = false) },
                update = { it.setConfig(config.copy(enabled = true)) },
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        "实时预览",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (lightCard) Color(0xFF15203A) else Color(0xFFF4F7FF),
                    )
                    Text(
                        "${config.count} 片 · ${config.fps} fps",
                        fontSize = 11.sp,
                        color = if (lightCard) Color(0xFF5F6E88) else Color(0xFF9AA6BC),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Text(
                    "落雪无声，界面照旧。",
                    fontSize = 11.sp,
                    color = if (lightCard) Color(0xFF7B8AA3) else Color(0xFF6E7A90),
                )
            }
        }
    }
}

@Composable
private fun ImageGrid(
    images: List<String>,
    corner: Float,
    onAdd: () -> Unit,
    onDelete: (String) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f))
                    .clickable(onClick = onAdd),
                contentAlignment = Alignment.Center,
            ) {
                Text("＋", fontSize = 28.sp, color = MiuixTheme.colorScheme.primary)
            }
        }
        items(images.size) { index ->
            ImageThumb(images[index], corner, onDelete)
        }
    }
}

@Composable
private fun ImageThumb(name: String, corner: Float, onDelete: (String) -> Unit) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, name) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                BitmapFactory.decodeFile(
                    java.io.File(ConfigStore.imagesDir(context), name).absolutePath,
                    BitmapFactory.Options().apply { inSampleSize = 2 },
                )?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(
        modifier = Modifier
            .size(76.dp)
            .clip(RoundedCornerShape(if (corner > 0f) (8f + 10f * corner * 2f).dp else 4.dp))
            .background(Color(0xFF22262E)),
    ) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(18.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable { onDelete(name) },
            contentAlignment = Alignment.Center,
        ) {
            Text("×", fontSize = 11.sp, color = Color.White)
        }
    }
}


/**
 * 原样使用 Miuix 的 WindowDialog（外观与 2.1.60 完全一致），只补一个关闭动画：
 * 点按钮或按返回时整张卡片往下沉一点再淡出，动画结束才真正关闭窗口。
 */
@Composable
private fun MiuixDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    title: String? = null,
    summary: String? = null,
    modifier: Modifier = Modifier,
    outsideMargin: DpSize = DialogDefaults.outsideMargin,
    insideMargin: DpSize = DialogDefaults.insideMargin,
    // 与 Miuix WindowDialog 的默认值一致：最大 420dp、圆角 32dp。
    maxWidth: Dp = 420.dp,
    cornerRadius: Dp = 32.dp,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(show) }
    val slide = remember { Animatable(0f) }
    var closing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val close: () -> Unit = {
        if (!closing) {
            closing = true
            scope.launch {
                slide.animateTo(1f, tween(durationMillis = 190, easing = FastOutSlowInEasing))
                // 先把窗口收掉，再交给外部改状态；这里不把 slide 归零，
                // 否则窗口消失前那一帧会跳回原位，看起来像回弹一下。
                visible = false
                closing = false
                onDismissRequest()
            }
        }
    }

    LaunchedEffect(show) {
        if (show) {
            // 下次打开时才开始归零，此时窗口还没显示，不会看到位移。
            closing = false
            slide.snapTo(0f)
            visible = true
        } else if (visible && !closing) {
            close()
        }
    }

    WindowDialog(
        show = visible,
        title = title,
        summary = summary,
        onDismissRequest = close,
        modifier = modifier.graphicsLayer {
            // 关闭：往下沉，同时淡出，最后窗口才被移除。
            translationY = slide.value * 120.dp.toPx()
            alpha = 1f - slide.value * 0.85f
        },
        outsideMargin = outsideMargin,
        insideMargin = insideMargin,
        maxWidth = maxWidth,
        cornerRadius = cornerRadius,
    ) {
        content()
    }
}

@Composable
private fun OrangeNotice(show: Boolean, onDismiss: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(show) {
        if (show) vibrateOnce(context)
    }
    MiuixDialog(
        show = show,
        onDismissRequest = onDismiss,
        title = "当前功能暂不可用",
        summary = "当前功能仅支持 HyperOS、ColorOS 与 OrangeOS，\n请切换系统后再次尝试。",
    ) {
        TextButton(
            text = "知道了",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.textButtonColorsPrimary(),
        )
    }
}

@Composable
private fun AnimatedDialog(
    onDismissRequest: () -> Unit,
    content: @Composable (close: () -> Unit) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    fun close() {
        if (!visible) return
        visible = false
        scope.launch {
            delay(220)
            onDismissRequest()
        }
    }

    Dialog(
        onDismissRequest = { close() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(
                    initialOffsetY = { it * 2 },
                    animationSpec = spring<IntOffset>(dampingRatio = 0.74f, stiffness = 430f),
                ) + fadeIn(tween(180)),
                exit = slideOutVertically(targetOffsetY = { it * 2 }, animationSpec = tween(200)) + fadeOut(tween(180)),
            ) {
                content { close() }
            }
        }
    }
}

private fun vibrateOnce(context: Context) {
    runCatching {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(35L, 110))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(35L)
        }
    }
}

private val styledUpper = listOf(
    "",
    "𝗔𝗕𝗖𝗗𝗘𝗙𝗚𝗛𝗜𝗝𝗞𝗟𝗠𝗡𝗢𝗣𝗤𝗥𝗦𝗧𝗨𝗩𝗪𝗫𝗬𝗭",
    "𝒜ℬ𝒞𝒟ℰℱ𝒢ℋℐ𝒥𝒦ℒℳ𝒩𝒪𝒫𝒬ℛ𝒮𝒯𝒰𝒱𝒲𝒳𝒴𝒵",
    "𝑨𝑩𝑪𝑫𝑬𝑭𝑮𝑯𝑰𝑱𝑲𝑳𝑴𝑵𝑶𝑷𝑸𝑹𝑺𝑻𝑼𝑽𝑾𝑿𝒀𝒁",
    "𝐴𝐵𝐶𝐷𝐸𝐹𝐺𝐻𝐼𝐽𝐾𝐿𝑀𝑁𝑂𝑃𝑄𝑅𝑆𝑇𝑈𝑉𝑊𝑋𝑌𝑍",
    "𝘈𝘉𝘊𝘋𝘌𝘍𝘎𝘏𝘐𝘑𝘒𝘓𝘔𝘕𝘖𝘗𝘘𝘙𝘚𝘛𝘜𝘝𝘞𝘟𝘠𝘡",
    "𝙰𝙱𝙲𝙳𝙴𝙵𝙶𝙷𝙸𝙹𝙺𝙻𝙼𝙽𝙾𝙿𝚀𝚁𝚂𝚃𝚄𝚅𝚆𝚇𝚈𝚉",
    "𝔸𝔹ℂ𝔻𝔼𝔽𝔾ℍ𝕀𝕁𝕂𝕃𝕄ℕ𝕆ℙℚℝ𝕊𝕋𝕌𝕍𝕎𝕏𝕐ℤ",
    "𝔄𝔅ℭ𝔇𝔈𝔉𝔊ℌℑ𝔍𝔎𝔏𝔐𝔑𝔒𝔓𝔔ℜ𝔖𝔗𝔘𝔙𝔚𝔛𝔜ℨ",
)

private val styledLower = listOf(
    "",
    "𝗮𝗯𝗰𝗱𝗲𝗳𝗴𝗵𝗶𝗷𝗸𝗹𝗺𝗻𝗼𝗽𝗾𝗿𝘀𝘁𝘂𝘃𝘄𝘅𝘆𝘇",
    "𝒶𝒷𝒸𝒹ℯ𝒻ℊ𝒽𝒾𝒿𝓀𝓁𝓂𝓃ℴ𝓅𝓆𝓇𝓈𝓉𝓊𝓋𝓌𝓍𝓎𝓏",
    "𝒂𝒃𝒄𝒅𝒆𝒇𝒈𝒉𝒊𝒋𝒌𝒍𝒎𝒏𝒐𝒑𝒒𝒓𝒔𝒕𝒖𝒗𝒘𝒙𝒚𝒛",
    "𝑎𝑏𝑐𝑑𝑒𝑓𝑔h𝚤𝚥𝑘𝑙𝑚𝑛𝑜𝑝𝑞𝑟𝑠𝑡𝑢𝑣𝑤𝑥𝑦𝑧",
    "𝘢𝘣𝘤𝘥𝘦𝘧𝘨𝘩𝘪𝘫𝘬𝘭𝘮𝘯𝘰𝘱𝘲𝘳𝘴𝘵𝘶𝘷𝘸𝘹𝘺𝘻",
    "𝚊𝚋𝚌𝚍𝚎𝚏𝚐𝚑𝚒𝚓𝚔𝚕𝚖𝚗𝚘𝚙𝚚𝚛𝚜𝚝𝚞𝚟𝚠𝚡𝚢𝚣",
    "𝕒𝕓𝕔𝕕𝕖𝕗𝕘𝕙𝕚𝕛𝕜𝕝𝕞𝕟𝕠𝕡𝕢𝕣𝕤𝕥𝕦𝕧𝕨𝕩𝕪𝕫",
    "𝔞𝔟𝔠𝔡𝔢𝔣𝔤𝔥𝔦𝔧𝔨𝔩𝔪𝔫𝔬𝔭𝔮𝔯𝔰𝔱𝔲𝔳𝔴𝔵𝔶𝔷",
)

private val styledDigits = listOf(
    "",
    "𝟬𝟭𝟮𝟯𝟰𝟱𝟲𝟳𝟴𝟵",
    "0123456789",
    "0123456789",
    "0123456789",
    "0123456789",
    "𝟶𝟷𝟸𝟹𝟺𝟻𝟼𝟽𝟾𝟿",
    "𝟘𝟙𝟚𝟛𝟜𝟝𝟞𝟟𝟠𝟡",
    "0123456789",
)

private fun styledCardText(text: String, fontIndex: Int): String {
    if (fontIndex <= 0 || fontIndex >= styledUpper.size) return text
    val upper = styledUpper[fontIndex].codePoints().toArray()
    val lower = styledLower[fontIndex].codePoints().toArray()
    val digits = styledDigits[fontIndex].codePoints().toArray()
    return buildString {
        text.codePoints().forEach { cp ->
            when {
                cp in 'A'.code..'Z'.code && upper.size >= 26 -> appendCodePoint(upper[cp - 'A'.code])
                cp in 'a'.code..'z'.code && lower.size >= 26 -> appendCodePoint(lower[cp - 'a'.code])
                cp in '0'.code..'9'.code && digits.size >= 10 -> appendCodePoint(digits[cp - '0'.code])
                else -> appendCodePoint(cp)
            }
        }
    }
}

private data class V2Font(val name: String, val sample: String)

private val v2CardFonts = listOf(
    V2Font("标准", "LSPosed·root"),
    V2Font("粗无衬线", "𝗟𝗦𝗣𝗼𝘀𝗲𝗱·𝗿𝗼𝗼𝘁"),
    V2Font("手写体", "𝓛𝓢𝓟𝓸𝓼𝓮𝓭·𝓻𝓸𝓸𝓽"),
    V2Font("粗斜体", "𝑳𝑺𝑷𝒐𝒔𝒆𝒅·𝒓𝒐𝒐𝒕"),
    V2Font("斜体", "𝐿𝑆𝑃𝑜𝑠𝑒𝑑·𝑟𝑜𝑜𝑡"),
    V2Font("无衬线斜体", "𝘓𝘚𝘗𝘰𝘴𝘦𝘥·𝘳𝘰𝘰𝘵"),
    V2Font("等宽", "𝙻𝚂𝙿𝚘𝚜𝚎𝚍·𝚛𝚘𝚘𝚝"),
    V2Font("双线体", "𝕃𝕊ℙ𝕠𝕤𝕖𝕕·𝕣𝕠𝕠𝕥"),
    V2Font("哥特体", "𝕷𝕾𝕻𝖔𝖘𝖊𝖉·𝖗𝖔𝖔𝖙"),
)
