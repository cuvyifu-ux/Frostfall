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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.withFrameNanos
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.theme.MiuixTheme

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

/** 预览带：橙绿渐变 + 按帧率跳动的小球。 */
@Composable
private fun FpsPreviewCard(fps: Int) {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(fps) {
        val step = 1_000_000_000L / fps.coerceIn(1, 240)
        var next = 0L
        while (true) {
            val now = withFrameNanos { it }
            if (now >= next) {
                phase = (phase + 0.012f) % 1f
                next = now + step
            }
        }
    }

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
        val twoPi = (PI * 2).toFloat()
        Canvas(Modifier.fillMaxSize()) {
            val radius = 16.dp.toPx()
            val floorY = size.height - 30.dp.toPx() - radius
            val cx = size.width / 2f + sin(phase * twoPi) * (size.width * 0.28f)
            val bounce = abs(sin(phase * twoPi * 2f))
            val cy = floorY - bounce * (size.height * 0.52f)

            // 地面投影，跳得越高越淡越小
            drawOval(
                color = Color.Black.copy(alpha = 0.12f * (1f - bounce * 0.55f)),
                topLeft = Offset(cx - radius * (1.2f - bounce * 0.4f), size.height - 32.dp.toPx()),
                size = Size(radius * (2.4f - bounce * 0.8f), 6.dp.toPx()),
            )
            drawCircle(Color.White.copy(alpha = 0.96f), radius, Offset(cx, cy))
            drawCircle(
                Color.White.copy(alpha = 0.5f),
                radius * 0.34f,
                Offset(cx - radius * 0.3f, cy - radius * 0.3f),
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
            "按设定帧率跳动",
            modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.92f),
        )
    }
}