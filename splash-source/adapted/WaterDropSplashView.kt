package com.frostfall.snow.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import com.frostfall.snow.R
import kotlin.math.hypot
import kotlin.math.max

/**
 * 引导首屏的水滴光幕。
 *
 * 背景是一张压暗的模糊图；扩散到当前位置的圆环会把同一张图放大、提高饱和度后
 * 绘制在环带里，形成类似水滴透镜折射周围颜色的效果。
 */
class WaterDropSplashView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private val blurBitmap: Bitmap? = BitmapFactory.decodeResource(resources, R.drawable.splash_bg_blur)
    private val sharpBitmap: Bitmap? = BitmapFactory.decodeResource(resources, R.drawable.splash_bg_sharp)

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isFilterBitmap = true
        colorFilter = ColorMatrixColorFilter(
            ColorMatrix().apply {
                setSaturation(1.35f)
                postConcat(
                    ColorMatrix(
                        floatArrayOf(
                            1.08f, 0f, 0f, 0f, 8f,
                            0f, 1.08f, 0f, 0f, 8f,
                            0f, 0f, 1.08f, 0f, 8f,
                            0f, 0f, 0f, 1f, 0f,
                        ),
                    ),
                )
            },
        )
    }
    private val coverMatrix = Matrix()
    private val lensMatrix = Matrix()
    private val ringPath = Path()
    private val innerPath = Path()
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        isAntiAlias = true
    }
    private val density = resources.displayMetrics.density

    private var progress = 0f
    private var animator: ValueAnimator? = null

    init {
        setBackgroundColor(Color.BLACK)
        isClickable = false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2400L
            interpolator = LinearInterpolator()
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width
        val h = height
        if (w <= 0 || h <= 0) return

        val blurred = blurBitmap
        if (blurred != null) {
            buildCoverMatrix(blurred, w, h, coverMatrix)
            canvas.drawBitmap(blurred, coverMatrix, null)
        }
        val cx = w / 2f
        val cy = h * 0.36f
        val maxRadius = hypot(w.toFloat(), h.toFloat()) * 0.72f
        val radius = maxRadius * progress
        if (radius < 2f) return

        val band = 76f * density
        val glowRadius = radius + band
        glowPaint.shader = RadialGradient(
            cx,
            cy,
            glowRadius,
            intArrayOf(
                Color.TRANSPARENT,
                Color.argb(12, 120, 150, 255),
                Color.argb(44, 255, 255, 255),
                Color.argb(18, 170, 195, 255),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0f, 0.68f, 0.90f, 0.97f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(cx, cy, glowRadius, glowPaint)

        val sharp = sharpBitmap
        if (sharp != null) {
            ringPath.reset()
            ringPath.addCircle(cx, cy, radius, Path.Direction.CW)
            val innerRadius = max(1f, radius - band)
            innerPath.reset()
            innerPath.addCircle(cx, cy, innerRadius, Path.Direction.CW)
            ringPath.op(innerPath, Path.Op.DIFFERENCE)

            buildCoverMatrix(sharp, w, h, coverMatrix)
            lensMatrix.set(coverMatrix)
            lensMatrix.postScale(1.18f, 1.18f, cx, cy)
            canvas.save()
            canvas.clipPath(ringPath)
            canvas.drawBitmap(sharp, lensMatrix, bitmapPaint)
            canvas.restore()
        }

        ringPaint.color = Color.argb(58, 72, 78, 98)
        ringPaint.strokeWidth = 3.2f * density
        canvas.drawCircle(cx, cy, radius + 1.2f * density, ringPaint)
        ringPaint.color = Color.argb(185, 255, 255, 255)
        ringPaint.strokeWidth = 2.0f * density
        canvas.drawCircle(cx, cy, radius, ringPaint)
        ringPaint.color = Color.argb(22, 190, 205, 245)
        ringPaint.strokeWidth = band * 0.72f
        canvas.drawCircle(cx, cy, radius - band * 0.30f, ringPaint)
    }

    private fun buildCoverMatrix(bitmap: Bitmap, w: Int, h: Int, out: Matrix) {
        val scale = max(w.toFloat() / bitmap.width, h.toFloat() / bitmap.height)
        val dx = (w - bitmap.width * scale) * 0.5f
        val dy = (h - bitmap.height * scale) * 0.5f
        out.setScale(scale, scale)
        out.postTranslate(dx, dy)
    }
}
