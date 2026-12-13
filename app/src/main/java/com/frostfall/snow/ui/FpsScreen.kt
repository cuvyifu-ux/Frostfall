package com.frostfall.snow.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.withFrameNanos
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.frostfall.snow.R

/**
 * 「帧率」二级页。
 *
 * 顶部是一条橙到绿的预览带，小球按设定帧率跳动：帧率低会明显一顿一顿，
 * 帧率高才连成一条顺滑的弧线，不靠文字也能看出差别。
 */
@Composable
fun FpsScreen(
    modifier: Modifier = Modifier,
    scaffoldPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
    systemBg: Color,
    currentFps: Int,
    onPick: (Int) -> Unit,
) {
    val context = LocalContext.current
    val maxHz = remember(context) { RefreshInfo.maxHz(context) }
    var expanded by remember { mutableStateOf(false) }
    val presets = remember(currentFps, maxHz) {
        val base = listOf(30, 45, 60, 90, 120, 144, 165, 185, 240)
            .filter { it <= maxHz.coerceAtLeast(currentFps) }
        (base + currentFps).distinct().sorted()
    }
    val items = remember(presets, currentFps) {
        presets.map { Hz -> DropdownItem(text = "$Hz Hz", enabled = true, selected = Hz == currentFps) }
    }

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
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            FpsPreviewCard(currentFps)
        }

        item {
            Text(
                "帧率越高，画面里的动效越顺滑，耗电也越多。",
                modifier = Modifier.padding(horizontal = 4.dp),
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }

        item {
            Box(Modifier.fillMaxWidth()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(0.dp),
                    cornerRadius = 20.dp,
                ) {
                    BasicComponent(
                        title = "帧率",
                        summary = "优先按设定值绘制；桌面场景最高 60 fps",
                        onClick = { expanded = true },
                        endActions = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "$currentFps Hz",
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
                }
                OverlayListPopup(
                    show = expanded,
                    alignment = PopupPositionProvider.Align.End,
                    enableWindowDim = true,
                    onDismissRequest = { expanded = false },
                ) {
                    ListPopupColumn {
                        presets.forEachIndexed { index, fps ->
                            DropdownImpl(
                                item = items[index],
                                optionSize = presets.size,
                                isSelected = fps == currentFps,
                                index = index,
                                onSelectedIndexChange = {
                                    expanded = false
                                    onPick(fps)
                                },
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(16.dp),
                cornerRadius = 20.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "自定义",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "$currentFps fps",
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = currentFps.toFloat().coerceIn(30f, 185f),
                    onValueChange = { raw -> onPick(snapFps(raw)) },
                    valueRange = 30f..185f,
                    keyPoints = FPS_STOPS.map { it.toFloat() },
                    showKeyPoints = true,
                    // 靠近卡点就吸过去，不用刚好压在点上。
                    magnetThreshold = 0.06f,
                )
                Text(
                    "卡点 30 / 45 / 60 / 90 / 120 / 144 / 165 / 185",
                    fontSize = 11.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(16.dp),
                cornerRadius = 20.dp,
            ) {
                Text("说明", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                Text(
                    "1. 为表明差异，预览中的小球按设定帧率跳动，实际以真实使用为准",
                    fontSize = 11.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "2. 桌面会同时向系统申请对应刷新率，锁屏以节流为准",
                    fontSize = 11.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "3. 设备最高 ${maxHz.coerceAtLeast(currentFps)} Hz，超过上限的设定不会生效",
                    fontSize = 11.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

/**
 * 预览带：橙绿渐变 + 沿波浪轨道滚动的小球。
 *
 * 轨迹直接取自「屏幕刷新率」动画里那颗球的 Lottie 关键帧（968×306 画布、80 帧 @60fps，
 * 即 1.33 秒滚一个来回），只按卡片尺寸等比缩放；显示节奏按设定帧率采样，
 * 帧率低就能看到位置一格一格地跳。
 */
@Composable
private fun FpsPreviewCard(fps: Int) {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(fps) {
        val total = 1_333_000_000L
        val step = 1_000_000_000L / fps.coerceIn(1, 240)
        var origin = -1L
        var next = 0L
        while (true) {
            val now = withFrameNanos { it }
            if (origin < 0L) {
                origin = now
                next = now
            }
            if (now >= next) {
                phase = ((now - origin) % total) / total.toFloat()
                next = now + step
            }
        }
    }

    val ball = ImageBitmap.imageResource(R.drawable.fps_ball)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFFF7C544), Color(0xFF0FC59A)),
                ),
            ),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            // 画布换算：原动画 968×306，球直径 92（368×25%）。
            val sx = size.width / 968f
            val sy = size.height / 306f
            val radius = 46f * sx
            val cx = trailX(phase) * sx
            val cy = trailY(phase) * sy
            // 原动画在 32–44 帧把球压扁过一下，这里照做，落地感更实。
            val squash = if (phase in 0.40f..0.55f) {
                val p = (phase - 0.40f) / 0.15f
                1f - 0.10f * sin(p * PI.toFloat())
            } else {
                1f
            }
            val half = radius
            drawImage(
                image = ball,
                dstOffset = IntOffset(
                    (cx - half).roundToInt(),
                    (cy - half * squash).roundToInt(),
                ),
                dstSize = IntSize(
                    (half * 2f).roundToInt(),
                    (half * 2f * squash).roundToInt(),
                ),
                filterQuality = FilterQuality.Medium,
            )
        }
        Text(
            "$fps fps",
            modifier = Modifier.align(Alignment.TopEnd).padding(14.dp),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
        )
        Text(
            "按设定帧率滚动",
            modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.92f),
        )
    }
}

/** 自定义帧率条的卡点。 */
private val FPS_STOPS = listOf(30, 45, 60, 90, 120, 144, 165, 185)

/** 拖到哪都先落到最近的卡点上，保证不会停在 97 这种值。 */
private fun snapFps(raw: Float): Int =
    FPS_STOPS.minByOrNull { kotlin.math.abs(it - raw) } ?: 60

/** 原动画 80 帧里每 4 帧一个采样点，x 是匀速推进。 */
private val TRAIL_X = floatArrayOf(
    -47f, 12f, 71f, 130f, 189f, 248f, 307f, 366f, 425f, 489.176f, 553.934f,
    618.692f, 683.451f, 748.209f, 812.967f, 877.725f, 942.484f, 1007.242f,
    1072f, 1072f, 1072f,
)

/** 同一条轨道上的 y：先下坡、再上坡、最后再滑下去，形成一次完整的波浪。 */
private val TRAIL_Y = floatArrayOf(
    29f, 33.456f, 46.008f, 65.683f, 91.769f, 123.774f, 161.417f, 204.707f, 254.477f,
    208.666f, 161.122f, 123.578f, 96.034f, 78.49f, 70.946f, 73.402f, 85.858f,
    108.314f, 140.77f, 183.226f, 235.682f,
)

private fun trailAt(trail: FloatArray, t: Float): Float {
    val clamped = t.coerceIn(0f, 1f) * (trail.size - 1)
    val i = clamped.toInt().coerceAtMost(trail.size - 2)
    val f = clamped - i
    return trail[i] + (trail[i + 1] - trail[i]) * f
}

private fun trailX(phase: Float): Float = trailAt(TRAIL_X, phase)

private fun trailY(phase: Float): Float = trailAt(TRAIL_Y, phase)
