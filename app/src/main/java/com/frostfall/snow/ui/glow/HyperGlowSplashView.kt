package com.frostfall.snow.ui.glow

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.util.AttributeSet
import android.util.Log
import android.view.View
import com.frostfall.snow.R

/**
 * 把 HyperCeiler 的 `RenderViewLayout + GlowController + glow.glsl` 原样装进引导首屏。
 *
 * 真机上 RuntimeShader 不可用时退回静态同名色渐变，至少不会整页纯黑。
 */
class HyperGlowSplashView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : RenderViewLayout(context, attrs) {

    private var controller: GlowController? = null
    private var started = false
    private var glowChild: View? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (!started && w > 0 && h > 0) {
            started = true
            startGlow()
        }
    }

    private fun startGlow() {
        if (Build.VERSION.SDK_INT < 33) {
            setBackgroundResource(R.drawable.host_glow_fallback)
            return
        }
        val child = View(context).apply { setBackgroundColor(Color.BLACK) }
        glowChild = child
        attachView(child, 0.2f, Color.BLACK)
        val glow = GlowController(child)
        controller = glow
        try {
            glow.start(true)
            // 让光圈中心对准标题区域，数值按 HyperCeiler StartupFragment 的定位换算。
            glow.setCircleYOffset(0.14f)
        } catch (t: Throwable) {
            Log.e("FrostfallGlow", "RuntimeShader unavailable", t)
            controller = null
            removeAllViews()
            glowChild = null
            setBackgroundResource(R.drawable.host_glow_fallback)
        }
    }

    override fun onDetachedFromWindow() {
        controller?.stop()
        controller = null
        super.onDetachedFromWindow()
    }
}
