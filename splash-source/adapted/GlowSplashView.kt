package com.frostfall.snow.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import com.frostfall.snow.R

/**
 * 开屏光幕。着色器与参数来自 HyperCeiler / Cemiuiler 的启动光幕实现：
 * library/provision/src/main/java/com/sevtinge/hyperceiler/provision/renderengine/GlowPainter.java
 * library/provision/src/main/res/raw/glow.glsl
 */
class GlowSplashView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private var shader: RuntimeShader? = null
    private var animator: ValueAnimator? = null

    init {
        setBackgroundColor(Color.BLACK)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (Build.VERSION.SDK_INT < 33) return
        val source = resources.openRawResource(R.raw.glow).bufferedReader().use { it.readText() }
        val runtimeShader = RuntimeShader(source)
        setStaticUniforms(runtimeShader)
        setResolution(runtimeShader, width, height)
        runtimeShader.setFloatUniform("uTime", 0f)
        shader = runtimeShader
        setRenderEffect(RenderEffect.createShaderEffect(runtimeShader))

        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, 2.4f).apply {
            duration = 2400L
            interpolator = LinearInterpolator()
            addUpdateListener { animation ->
                runtimeShader.setFloatUniform("uTime", animation.animatedValue as Float)
                invalidate()
            }
            start()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        shader?.let { setResolution(it, w, h) }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        setRenderEffect(null)
        shader = null
        super.onDetachedFromWindow()
    }

    private fun setResolution(shader: RuntimeShader, width: Int, height: Int) {
        shader.setFloatUniform(
            "uResolution",
            width.coerceAtLeast(1).toFloat(),
            height.coerceAtLeast(1).toFloat(),
        )
    }

    private fun setStaticUniforms(shader: RuntimeShader) {
        shader.setFloatUniform("uScale2", 0.82f)
        shader.setFloatUniform("uSpeed2", 0.49f)
        shader.setFloatUniform("uColorInMin", 0.3f)
        shader.setFloatUniform("uColorInMax", 1.0f)
        shader.setFloatUniform("uColorOutMin", 0.3f)
        shader.setFloatUniform("uColorOutMax", 0.86f)
        shader.setFloatUniform("uColorMidPoint", 0.47f)
        shader.setFloatUniform("uUseOklab", 1.0f)
        shader.setFloatUniform("uColorBlack", 0.961f, 0.157f, 0.157f)
        shader.setFloatUniform("uColorMid", 0.604f, 0.659f, 0.961f)
        shader.setFloatUniform("uColorWhite", 0.302f, 0.29f, 0.843f)
        shader.setFloatUniform("uScale", 1.3f)
        shader.setFloatUniform("uSpeed", 0.4f)
        shader.setFloatUniform("uBrightnessInMin", 0.25f)
        shader.setFloatUniform("uBrightnessInMax", 1.0f)
        shader.setFloatUniform("uBrightnessOutMin", 0.25f)
        shader.setFloatUniform("uBrightnessOutMax", 1.0f)
        shader.setFloatUniform("uShowCircle", 1.0f)
        shader.setFloatUniform("uCircleThickness", 0.4f)
        shader.setFloatUniform("uCircleFinalRadius", 1.0f)
        shader.setFloatUniform("uCircleYOffset", 0.1f)
        shader.setFloatUniform("uCircleSpeed", 0.9f)
        shader.setFloatUniform("uCircleColorFreq", 1.0f)
        shader.setFloatUniform("uCircleColorSpeed", 0.0f)
        shader.setFloatUniform("uCircleEasing", 1.4f)
        shader.setFloatUniform("uCircleAnimationOffset", 0.0f)
        shader.setFloatUniform("uMaskDelay", 0.3f)
        shader.setFloatUniform("uMaskThickness", 0.3f)
        shader.setFloatUniform("uCircleScreenBlend", 1.0f)
        shader.setFloatUniform("uCircleAddBlend", 0.04f)
        shader.setFloatUniform("uCircleColorOffset", 0.25f)
        shader.setFloatUniform("uCircleUVDistort", 0.0f)
        shader.setFloatUniform("uColorToDistortWidthRatio", 0.6f)
        shader.setFloatUniform("uDistortStartTime", 0.2f)
        shader.setFloatUniform("uDistortEndTime", 0.3f)
        shader.setFloatUniform("uDistortStart", 0.0f)
        shader.setFloatUniform("uDistortEnd", 1.0f)
        shader.setFloatUniform("uStripeFrequency", 0.0f)
        shader.setFloatUniform("uStripeStrengthX", 0.0f)
        shader.setFloatUniform("uStripeStrengthY", 0.0f)
        shader.setFloatUniform("uStripeUVDistort", 0.0f)
    }
}
