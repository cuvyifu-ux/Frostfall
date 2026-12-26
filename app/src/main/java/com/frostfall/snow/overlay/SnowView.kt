package com.frostfall.snow.overlay

import android.content.Context
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Choreographer
import android.view.Surface
import android.view.View
import android.view.WindowManager
import com.frostfall.snow.data.ConfigClient
import com.frostfall.snow.data.SnowConfig
import com.frostfall.snow.data.TiltMode
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

enum class SnowScene {
    LOCK,
    HOME,
    BAR,
    PREVIEW,
}

/**
 * 图片飘雪绘制层。既用于设置页的实时预览，也由 Hook 注入 SystemUI / 桌面。
 *
 * 参数模型参考 Miku-Snow 的飘雪引擎：
 * - 倾斜：每片粒子带一个与下落速度成比例的横向速度，落到左右边界回弹并翻转 skew；
 * - 大小：每片半径在屏幕短边 2.4%–6.6% 之间随机，再乘统一倍率；
 * - 速度：每片下落速度按屏高 4.5%–8.0%/秒随机，再乘统一倍率。
 * 其余（图片存储、跨进程配置、宿主注入）仍走本模块原有实现，不引入对方的悬浮窗方案。
 */
class SnowView(
    context: Context,
    val scene: SnowScene = SnowScene.PREVIEW,
    private val autoConfig: Boolean = false,
) : View(context) {

    private data class Flake(
        var baseX: Float = 0f,
        var y: Float = 0f,
        var radius: Float = 0f,
        var sizeRatio: Float = 0f,
        var speedRatio: Float = 0f,
        var vy: Float = 0f,
        var vx: Float = 0f,
        var tiltDir: Float = 1f,
        var tiltMag: Float = 1f,
        var skew: Float = 0f,
        var skewTarget: Float = 0f,
        var rot: Float = 0f,
        var rotSpeed: Float = 0f,
        var flip: Float = 0f,
        var flipSpeed: Float = 0f,
        var driftAmp: Float = 0f,
        var driftPhase: Float = 0f,
        var driftSpeed: Float = 0f,
        var alphaBase: Float = 1f,
        var alpha: Float = 1f,
        var bitmapIndex: Int = 0,
    )

    private val random = Random(System.nanoTime())
    private val flakes = ArrayList<Flake>(512)
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
        isDither = true
    }
    private val dst = RectF()
    private val blurCache = HashMap<Bitmap, MutableMap<Int, Bitmap>>()
    // 模糊版本的代号：换素材时旧的后台预热结果必须丢掉，不能塞进新缓存。
    private var bitmapGeneration = 0

    private var config: SnowConfig = SnowConfig.DEFAULT
    private var bitmaps: List<Bitmap> = emptyList()
    private var bitmapsSignature: String = ""
    private var bitmapReload: Runnable? = null

    private var running = false
    // 暂停推进但仍然显示：解锁切到桌面那一段用得上，不动可见性就不会触发窗口重排。
    private var paused = false
    private var lastFrameNanos = 0L
    private var lastDrawNanos = 0L
    private var frameAccumulator = 0L
    private var elapsed = 0f

    private var gyroDeg = 0f
    private var gyroTargetDeg = 0f

    private val mainHandler = Handler(Looper.getMainLooper())
    private var sensorManager: SensorManager? = null
    private var gravitySensor: Sensor? = null
    private var sensorRegistered = false
    private var configObserver: ContentObserver? = null
    private var released = false

    var onConfigChanged: ((SnowConfig) -> Unit)? = null

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "frostfall-bitmap").apply { isDaemon = true }
    }

    private val frameCallback = Choreographer.FrameCallback { frameTimeNanos -> onFrame(frameTimeNanos) }

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val rawX = event.values.getOrNull(0) ?: 0f
            val rawY = event.values.getOrNull(1) ?: 0f
            // 重力传感器用的是设备自然坐标；手机横过来后必须按屏幕旋转重映射，
            // 否则“下”会变成“左/右”，整场雪就反着飘。
            val rotated = remapGravity(rawX, rawY)
            val gx = rotated.first
            val gy = rotated.second
            val proj = hypot(gx, gy)
            if (proj < 1.5f) return

            // 把重力向量转成屏幕坐标下的“下方”：0° 向下，90° 向右。
            var nx = gx / proj
            var ny = gy / proj
            if (config.gyroInvert) {
                nx = -nx
                ny = -ny
            }
            // 只取重力的“水平分量”和“向下分量”的绝对值来计算角度。
            // 兼容各家 rotation 语义/传感器正负号相反的机型：
            // cos 永远为正，雪只会向下落，绝不可能整场往上飘。
            val down = abs(ny)
            var deg = Math.toDegrees(atan2(nx, down).toDouble()).toFloat()
            gyroTargetDeg = deg
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    init {
        setWillNotDraw(false)
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        setLayerType(LAYER_TYPE_NONE, null)
    }

    fun setConfig(newConfig: SnowConfig) {
        val old = config
        config = newConfig.sanitized()
        if (old == config && bitmaps.isNotEmpty()) {
            onConfigChanged?.invoke(config)
            return
        }
        resizeCount()
        retune()
        lastDrawNanos = 0L
        applySensorState()
        reloadBitmapsIfNeeded()
        onConfigChanged?.invoke(config)
        updateLoop()
        invalidate()
    }

    fun currentConfig(): SnowConfig = config

    /** 只停推进，不改可见性：粒子留在原地，恢复时从这一帧接着走。 */
    fun setPaused(value: Boolean) {
        if (paused == value) return
        paused = value
        updateLoop()
    }

    private fun sceneEnabled(): Boolean = when (scene) {
        SnowScene.PREVIEW -> true
        SnowScene.LOCK -> config.lockScreen
        SnowScene.HOME -> config.homeScreen
        SnowScene.BAR -> true
    }

    private fun desiredCount(): Int =
        if (config.enabled && sceneEnabled()) config.count else 0

    private fun resizeCount() {
        if (width <= 0 || height <= 0) return
        val target = desiredCount()
        while (flakes.size > target) flakes.removeAt(flakes.size - 1)
        while (flakes.size < target) flakes.add(spawn(initial = true))
    }

    /** 尺寸、速度、倾角变化时只改参数，不重置已有粒子的位置。 */
    private fun retune() {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val minDim = min(w, h)
        val tilt = tan(Math.toRadians(abs(config.tiltAngle).toDouble())).toFloat()
            .coerceIn(0f, 0.65f)
        val fixedDir = if (config.tiltAngle < 0f) -1f else 1f

        flakes.forEach { f ->
            f.radius = (minDim * (0.022f + 0.039f * f.sizeRatio) * config.sizeScale)
                .coerceIn(6f, minDim * 0.16f)
            f.vy = h * (0.045f + 0.035f * f.speedRatio) * config.speedScale
            when (config.tiltMode) {
                TiltMode.RANDOM -> {
                    val mag = tilt * f.tiltMag
                    f.vx = f.tiltDir * f.vy * mag
                    f.skewTarget = f.tiltDir * mag * 0.62f
                }
                TiltMode.FIXED -> {
                    f.vx = fixedDir * f.vy * tilt
                    f.skewTarget = fixedDir * tilt * 0.62f
                }
                TiltMode.GYRO -> {
                    f.vx = 0f
                    f.skewTarget = 0f
                }
            }
            // 重设参数时直接对齐，避免从 0 缓慢爬到目标，出现“先正面再斜”的闪一下。
            f.skew = f.skewTarget
            f.driftAmp = min(minDim * (0.006f + 0.016f * f.sizeRatio), f.radius * 0.30f)
            if (config.spin) {
                if (f.rotSpeed == 0f) {
                    f.rotSpeed = (if (random.nextBoolean()) 1f else -1f) *
                        (9f + random.nextFloat() * 30f)
                }
            } else {
                f.rot = 0f
                f.rotSpeed = 0f
            }
            f.baseX = f.baseX.coerceIn(f.radius, max(f.radius, w - f.radius))
        }
    }

    private fun spawn(initial: Boolean): Flake {
        val f = Flake()
        f.sizeRatio = random.nextFloat()
        f.speedRatio = random.nextFloat()
        f.tiltDir = if (random.nextBoolean()) 1f else -1f
        f.tiltMag = 0.12f + random.nextFloat() * 0.88f
        f.rot = random.nextFloat() * 360f
        f.rotSpeed = (if (random.nextBoolean()) 1f else -1f) *
            (9f + random.nextFloat() * 30f)
        f.flip = random.nextFloat() * 6.2832f
        f.flipSpeed = (if (random.nextBoolean()) 1f else -1f) *
            (0.22f + random.nextFloat() * 0.50f)
        f.driftPhase = random.nextFloat() * 6.2832f
        f.driftSpeed = 0.12f + random.nextFloat() * 0.38f
        f.alphaBase = 0.72f + random.nextFloat() * 0.28f
        f.alpha = 1f

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) {
            f.radius = 12f
            return f
        }
        val minDim = min(w, h)
        f.radius = (minDim * (0.022f + 0.039f * f.sizeRatio) * config.sizeScale)
            .coerceIn(6f, minDim * 0.16f)
        f.baseX = f.radius + random.nextFloat() * max(1f, w - 2f * f.radius)
        f.y = if (initial) {
            random.nextFloat() * h
        } else {
            -f.radius - random.nextFloat() * h * 0.20f
        }
        f.vy = h * (0.045f + 0.035f * f.speedRatio) * config.speedScale
        f.driftAmp = min(minDim * (0.006f + 0.016f * f.sizeRatio), f.radius * 0.30f)
        f.bitmapIndex = if (bitmaps.isEmpty()) 0 else random.nextInt(bitmaps.size)
        return f
    }

    private fun reloadBitmapsIfNeeded() {
        val corner = if (config.imageCornerEnabled) config.imageCorner else 0f
        val signature = config.images.joinToString("|") +
            "#" + config.revision + "#" + config.imageCornerEnabled + "#" + corner +
            "#" + config.showDot + config.showCrystal + config.showStar + config.showImage
        if (signature == bitmapsSignature && bitmaps.isNotEmpty()) return
        bitmapsSignature = signature
        val names = if (config.showImage) config.images else emptyList()
        val ctx = context.applicationContext
        // 拖动圆角滑杆会连续触发 setConfig，合并成一次解码/圆角处理。
        bitmapReload?.let { mainHandler.removeCallbacks(it) }
        val task = Runnable {
            runCatching {
                executor.execute {
                    val loaded = runCatching { SnowBitmaps.loadUser(ctx, names, corner) }
                        .getOrDefault(emptyList())
                    val fallback = runCatching {
                        SnowBitmaps.fallback(
                            resources.displayMetrics.density,
                            showDot = config.showDot,
                            showCrystal = config.showCrystal,
                            showStar = config.showStar,
                        )
                    }.getOrDefault(emptyList())
                    mainHandler.post {
                        if (bitmapsSignature != signature) return@post
                        // 自定义图片 + 仍然打开的内置素材；内置全关时只留图片。
                        clearBlurCache()
                        val oldCount = bitmaps.size
                        val merged = if (loaded.isNotEmpty()) loaded + fallback else fallback
                        // 全部素材都关掉（或图片缺失）时兜底成雪晶，避免一片都不飘。
                        bitmaps = if (merged.isNotEmpty()) {
                            merged
                        } else {
                            runCatching {
                                SnowBitmaps.fallback(
                                    resources.displayMetrics.density,
                                    showDot = true,
                                    showCrystal = true,
                                    showStar = true,
                                )
                            }.getOrDefault(emptyList())
                        }
                        flakeBitmapsChanged(oldCount)
                        prewarmBlurVariants()
                        updateLoop()
                        invalidate()
                    }
                }
            }
        }
        bitmapReload = task
        mainHandler.postDelayed(task, 140)
    }

    private fun flakeBitmapsChanged(oldCount: Int) {
        val count = bitmaps.size
        if (count <= 0) return
        flakes.forEach { f ->
            // 首次加载时粒子还没有图，统一分配；后续只是配置改了，
            // 保留每片原来的素材，否则每次调滑杆都会整屏换图闪一下。
            if (oldCount <= 0 || f.bitmapIndex >= count) {
                f.bitmapIndex = random.nextInt(count)
            }
        }
    }

    private fun remapGravity(gx: Float, gy: Float): Pair<Float, Float> {
        val rotation = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display?.rotation ?: Surface.ROTATION_0
            } else {
                @Suppress("DEPRECATION")
                (context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)
                    ?.defaultDisplay?.rotation ?: Surface.ROTATION_0
            }
        }.getOrDefault(Surface.ROTATION_0)
        var sx: Float
        var sy: Float
        when (rotation) {
            Surface.ROTATION_90 -> { sx = -gy; sy = gx }
            Surface.ROTATION_180 -> { sx = -gx; sy = -gy }
            Surface.ROTATION_270 -> { sx = gy; sy = -gx }
            else -> { sx = gx; sy = gy }
        }
        // 横屏时不同机型的 rotation 语义可能相反。只要映射后的“屏幕下”
        // 变成负数，就整体取反，保证雪始终朝屏幕下方落，而不是往上。
        if (rotation != Surface.ROTATION_0 && sy < 0f) {
            sx = -sx
            sy = -sy
        }
        return sx to sy
    }

    private fun applySensorState() {
        val need = autoConfig && config.tiltMode == TiltMode.GYRO && isAttachedToWindow
        if (need && !sensorRegistered) {
            runCatching {
                val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return@runCatching
                sensorManager = sm
                gravitySensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY)
                    ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
                gravitySensor?.let {
                    sm.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_GAME, 0)
                    sensorRegistered = true
                }
            }
        }
        if (!need && sensorRegistered) {
            runCatching { sensorManager?.unregisterListener(sensorListener) }
            sensorRegistered = false
            gyroTargetDeg = 0f
            gyroDeg = 0f
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (autoConfig) {
            configObserver = ConfigClient.watch(context) { reloadConfig() }
            reloadConfig()
        }
        applySensorState()
        updateLoop()
    }

    override fun onDetachedFromWindow() {
        stopLoop()
        runCatching { sensorManager?.unregisterListener(sensorListener) }
        sensorRegistered = false
        configObserver?.let { obs -> runCatching { context.contentResolver.unregisterContentObserver(obs) } }
        configObserver = null
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        updateLoop()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        updateLoop()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        // 屏幕尺寸变了，直接重新布一屏，避免旧坐标挤在角落。
        flakes.clear()
        resizeCount()
        retune()
        updateLoop()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        updateLoop()
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        updateLoop()
    }

    private fun reloadConfig() {
        if (!autoConfig) return
        runCatching {
            executor.execute {
                val cfg = runCatching { ConfigClient.load(context.applicationContext, force = false) }
                    .getOrDefault(SnowConfig.DEFAULT.copy(enabled = false))
                mainHandler.post { setConfig(cfg) }
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (bitmaps.isEmpty() || flakes.isEmpty()) return
        val opacity = config.opacity
        val count = bitmaps.size

        flakes.forEach { f ->
            if (f.alpha <= 0.01f || f.radius <= 0f) return@forEach
            val cx = f.baseX + sin(f.driftPhase) * f.driftAmp
            if (cx + f.radius < -4f || cx - f.radius > width + 4f) return@forEach
            if (f.y + f.radius < -4f || f.y - f.radius > height + 4f) return@forEach

            val bmp = bitmaps[f.bitmapIndex % count]
            val alpha = (f.alpha * f.alphaBase * opacity * 255f).toInt().coerceIn(0, 255)
            if (alpha == 0) return@forEach

            canvas.save()
            canvas.translate(cx, f.y)
            // 变换顺序改成“屏幕空间斜切”：先做横向翻转/斜切，最后再自转。
            // 旧顺序是 rotate -> skew，斜切量跟着自转一起转；转到 90° 附近时
            // 横向斜切变成纵向，画面会突然像正面图，再转回来又变斜。
            // 翻转用自然的 cos，不再夹到 22% 宽度；夹住会出现“缩到一条就不再转”的
            // 平板感。顺序是 skew -> rotate -> scale，翻转轴跟着图案本身走。
            // 完整的 360° 翻面：cos 从 +1 到 -1 再回到 +1，
            // 不夹宽度，保留真正的正反两面翻转。
            val flipScale = cos(f.flip.toDouble()).toFloat()
            if (abs(f.skew) > 0.001f) canvas.skew(f.skew, 0f)
            if (f.rot != 0f) canvas.rotate(f.rot)
            if (abs(flipScale - 1f) > 0.001f) canvas.scale(flipScale, 1f)
            drawSoftBitmap(canvas, bmp, f, alpha)
            canvas.restore()
        }
    }

    private fun updateLoop() {
        val shouldRun = !paused && isAttachedToWindow && isShown && visibility == VISIBLE &&
            windowVisibility == VISIBLE && config.enabled && sceneEnabled() &&
            config.count > 0 && bitmaps.isNotEmpty()
        if (shouldRun && !running) startLoop() else if (!shouldRun && running) stopLoop()
    }

    private fun startLoop() {
        running = true
        lastFrameNanos = 0L
        lastDrawNanos = 0L
        frameAccumulator = 0L
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    private fun stopLoop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
    }

    private fun onFrame(frameTimeNanos: Long) {
        if (!running) return
        try {
            // 用累积时间对齐目标帧率：120 Hz 屏幕上也能稳定落在 90 帧这类非整数倍档位
            if (lastFrameNanos != 0L) {
                val delta = frameTimeNanos - lastFrameNanos
                if (delta in 1..(1_000_000_000L / 15)) frameAccumulator += delta
            }
            lastFrameNanos = frameTimeNanos
            // 桌面层和启动器共用同一个窗口，帧率过高会让图标、壁纸一起高频合成。
            // 锁屏封顶到屏幕刷新率：解锁动画期间系统自己满帧合成，
            // 雪再往 60 以上堆只会跟它抢 GPU。
            val targetFps = when (scene) {
                SnowScene.HOME -> config.fps.coerceAtMost(60)
                SnowScene.LOCK -> {
                    val refresh = runCatching { display?.refreshRate ?: 60f }.getOrDefault(60f)
                    config.fps.coerceAtMost(refresh.toInt().coerceIn(60, 240))
                }
                else -> config.fps
            }
            val interval = 1_000_000_000L / targetFps.coerceIn(30, 240)
            if (frameAccumulator >= interval - 500_000L) {
                val dt = if (lastDrawNanos == 0L) 0.016f
                else ((frameTimeNanos - lastDrawNanos) / 1_000_000_000f).coerceIn(0.002f, 0.05f)
                lastDrawNanos = frameTimeNanos
                frameAccumulator = (frameAccumulator - interval).coerceAtLeast(0L)
                advance(dt)
                invalidate()
            }
        } catch (_: Throwable) {
            stopLoop()
            return
        }
        if (running) Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    private fun advance(dt: Float) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        elapsed += dt

        if (config.tiltMode == TiltMode.GYRO) {
            gyroDeg = smoothAngle(gyroDeg, gyroTargetDeg, (dt * 7f).coerceIn(0f, 1f))
            val rad = Math.toRadians(gyroDeg.toDouble())
            var gx = sin(rad).toFloat() * config.gyroSensitivity
            var gy = cos(rad).toFloat()
            val norm = max(0.0001f, hypot(gx, gy))
            gx /= norm
            gy /= norm

            flakes.forEach { f ->
                f.baseX += f.vy * gx * dt
                f.y += f.vy * gy * dt
                f.rot += f.rotSpeed * dt
                f.flip += f.flipSpeed * dt
                // 重力向下时也走底部渐隐；横向/向上流走时不按底边裁。
                f.alpha = if (gy > 0.2f) {
                    ((h - (f.y + f.radius)) / max(1f, h * 0.16f)).coerceIn(0f, 1f)
                } else {
                    1f
                }
                if (f.baseX < -f.radius * 2f || f.baseX > w + f.radius * 2f ||
                    f.y < -f.radius * 2f || f.y > h + f.radius * 2f
                ) {
                    respawnFlow(f, gx, gy)
                }
            }
            return
        }

        // 底部 16% 高度做“渐隐 + 逐片模糊”，落到边缘前先化开，避免生硬消失。
        val fadeZone = max(1f, h * 0.16f)
        flakes.forEach { f ->
            f.y += f.vy * dt
            f.baseX += (f.vx + sin(elapsed * f.driftSpeed + f.driftPhase) * f.driftAmp) * dt
            f.rot += f.rotSpeed * dt
            f.flip += f.flipSpeed * dt

            if (f.baseX - f.radius < 0f) {
                f.baseX = f.radius
                // 只有确实还在往墙里走才反向；否则会被漂移量按在边上，
                // 每帧都把 skew 翻一次，表现就是图标突然抖成正面。
                if (f.vx < 0f) {
                    // 只反向水平速度；不再翻 skew。翻目标会让 skew 平滑穿 0，
                    // 那零点几秒会突然正面对着你，就是用户看到的闪烁。
                    f.vx = -f.vx
                }
            } else if (f.baseX + f.radius > w) {
                f.baseX = w - f.radius
                if (f.vx > 0f) {
                    f.vx = -f.vx
                }
            }

            val remain = h - (f.y + f.radius)
            f.alpha = (remain / fadeZone).coerceIn(0f, 1f)

            if (f.y - f.radius > h) {
                respawnTop(f)
            }
        }
    }

    private fun smoothAngle(from: Float, to: Float, k: Float): Float {
        var delta = to - from
        while (delta > 180f) delta -= 360f
        while (delta < -180f) delta += 360f
        var result = from + delta * k
        if (result < 0f) result += 360f
        if (result >= 360f) result -= 360f
        return result
    }

    /** 每次重新入场都换一组倾斜方向与翻转相位，落下的过程不重复。 */
    private fun reroll(f: Flake) {
        f.tiltDir = if (random.nextBoolean()) 1f else -1f
        f.tiltMag = 0.12f + random.nextFloat() * 0.88f
        f.flip = random.nextFloat() * 6.2832f
        f.flipSpeed = (if (random.nextBoolean()) 1f else -1f) *
            (0.22f + random.nextFloat() * 0.50f)
        if (config.spin) {
            f.rot = random.nextFloat() * 360f
            f.rotSpeed = (if (random.nextBoolean()) 1f else -1f) *
                (9f + random.nextFloat() * 30f)
        }
        if (config.tiltMode == TiltMode.RANDOM) {
            val tilt = tan(Math.toRadians(abs(config.tiltAngle).toDouble())).toFloat()
                .coerceIn(0f, 0.65f)
            val mag = tilt * f.tiltMag
            f.vx = f.tiltDir * f.vy * mag
            f.skewTarget = f.tiltDir * mag * 0.62f
            // 新入场/重生时直接给到倾斜，不要从 0 过渡。
            f.skew = f.skewTarget
        }
    }

    private fun respawnTop(f: Flake) {
        val w = width.toFloat()
        val h = height.toFloat()
        reroll(f)
        f.y = -f.radius - random.nextFloat() * h * 0.15f
        f.baseX = f.radius + random.nextFloat() * max(1f, w - 2f * f.radius)
        f.alpha = 0f
    }

    /** 陀螺仪模式下没有左右边界：从流向的上风处补回来。 */
    private fun respawnFlow(f: Flake, gx: Float, gy: Float) {
        val w = width.toFloat()
        val h = height.toFloat()
        reroll(f)
        if (abs(gx) > abs(gy) + 0.05f) {
            if (gx > 0f) {
                f.baseX = -f.radius - random.nextFloat() * max(8f, w * 0.12f)
            } else {
                f.baseX = w + f.radius + random.nextFloat() * max(8f, w * 0.12f)
            }
            f.y = random.nextFloat() * h
        } else if (gy < 0f) {
            f.y = h + f.radius + random.nextFloat() * h * 0.20f
            f.baseX = random.nextFloat() * w
        } else {
            f.y = -f.radius - random.nextFloat() * h * 0.20f
            f.baseX = random.nextFloat() * w
        }
        f.alpha = 1f
    }

    /**
     * 底部渐隐期间在相邻模糊档之间交叉淡化。
     * 之前按阈值硬切档位，图会突然从斜的清晰图跳成另一张糊图，看起来像闪一下。
     */
    private fun drawSoftBitmap(canvas: Canvas, src: Bitmap, f: Flake, alpha: Int) {
        val soft = ((1f - f.alpha).coerceIn(0f, 1f) * 3f)
        val level = soft.toInt().coerceIn(0, 3)
        val mix = (soft - level).coerceIn(0f, 1f)
        if (mix > 0.01f && level < 3) {
            drawBitmapAt(canvas, src, f, (alpha * (1f - mix)).toInt(), level)
            drawBitmapAt(canvas, src, f, (alpha * mix).toInt(), level + 1)
        } else {
            drawBitmapAt(canvas, src, f, alpha, level)
        }
    }

    private fun drawBitmapAt(canvas: Canvas, src: Bitmap, f: Flake, alpha: Int, level: Int) {
        if (alpha <= 0) return
        val bmp = if (level <= 0) src else runCatching {
            blurredVariant(src, level)
        }.getOrDefault(src)
        paint.alpha = alpha.coerceIn(0, 255)
        dst.set(-f.radius, -f.radius, f.radius, f.radius)
        canvas.drawBitmap(bmp, null, dst, paint)
    }

    /**
     * 底部渐隐用的模糊版本：先把图缩小到 1/2、1/4、1/8，再用双线性插值拉回原尺寸。
     * 比 BlurMaskFilter 稳，硬件加速下也能真的糊掉画面内容；按等级缓存，不每帧生成。
     */
    private fun blurredVariant(src: Bitmap, level: Int): Bitmap {
        val variants = blurCache.getOrPut(src) { HashMap() }
        variants[level]?.let { if (!it.isRecycled) return it }
        val out = makeVariant(src, level)
        variants[level] = out
        return out
    }

    private fun makeVariant(src: Bitmap, level: Int): Bitmap {
        val factor = when (level) {
            1 -> 2
            2 -> 4
            else -> 8
        }
        val sw = max(1, src.width / factor)
        val sh = max(1, src.height / factor)
        val small = Bitmap.createScaledBitmap(src, sw, sh, true)
        val out = Bitmap.createScaledBitmap(small, src.width, src.height, true)
        if (small !== out) small.recycle()
        return out
    }

    /**
     * 素材一加载完就在后台把三档模糊版本做出来。
     * 以前是雪片第一次落到渐隐区时在 onDraw 里现做，两次缩放就在主线程上，
     * 表现是刚落到底部就掉一帧——解锁那一下尤其明显。
     */
    private fun prewarmBlurVariants() {
        val snapshot = bitmaps
        if (snapshot.isEmpty()) return
        val gen = bitmapGeneration
        runCatching {
            executor.execute {
                val built = ArrayList<Pair<Bitmap, MutableMap<Int, Bitmap>>>(snapshot.size)
                snapshot.forEach { src ->
                    val m = HashMap<Int, Bitmap>(4)
                    for (level in 1..3) {
                        runCatching { m[level] = makeVariant(src, level) }
                    }
                    built.add(src to m)
                }
                mainHandler.post {
                    if (gen != bitmapGeneration) {
                        built.forEach { (_, m) ->
                            m.values.forEach { b -> if (!b.isRecycled) b.recycle() }
                        }
                        return@post
                    }
                    built.forEach { (src, m) -> blurCache[src] = m }
                }
            }
        }
    }

    private fun clearBlurCache() {
        bitmapGeneration++
        blurCache.values.forEach { variants ->
            variants.values.forEach { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
        blurCache.clear()
    }

    fun release() {
        if (released) return
        released = true
        stopLoop()
        runCatching { sensorManager?.unregisterListener(sensorListener) }
        sensorRegistered = false
        configObserver?.let { obs -> runCatching { context.contentResolver.unregisterContentObserver(obs) } }
        configObserver = null
        clearBlurCache()
        executor.shutdownNow()
    }
}
