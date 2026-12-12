package com.frostfall.snow.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.BitmapShader
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import com.frostfall.snow.data.ConfigClient

/**
 * 雪花素材：用户图片按需解码并限制尺寸；没有图片时使用内置的极简雪花图形，
 * 保证模块在“零配置”时也立刻可用。
 */
object SnowBitmaps {
    private const val MAX_EDGE = 256

    fun loadUser(context: Context, names: List<String>, cornerFraction: Float): List<Bitmap> {
        if (names.isEmpty()) return emptyList()
        return names.mapNotNull { name ->
            runCatching { decode(context, ConfigClient.imageUri(name)) }
                .getOrNull()
                ?.let { roundCorners(it, cornerFraction) }
        }
    }

    /** 用 BitmapShader 画圆角矩形，边缘带抗锯齿，四角保持透明。 */
    private fun roundCorners(src: Bitmap, fraction: Float): Bitmap {
        val f = fraction.coerceIn(0f, 0.5f)
        if (f <= 0f || src.width <= 0 || src.height <= 0) return src
        // 透明底 PNG（雪晶、贴纸、图标）不切圆角，避免把主体边缘吃掉。
        // 只给不透明照片/背景图做圆角；用户说的“有些 PNG 不使用”就走这条。
        if (hasTransparentEdge(src)) return src
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val radius = minOf(src.width, src.height) * f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        Canvas(out).drawRoundRect(
            RectF(0f, 0f, src.width.toFloat(), src.height.toFloat()),
            radius, radius, paint,
        )
        return out
    }

    private fun hasTransparentEdge(src: Bitmap): Boolean {
        val w = src.width
        val h = src.height
        if (w <= 1 || h <= 1) return true
        val xs = intArrayOf(0, w / 2, w - 1)
        val ys = intArrayOf(0, h / 2, h - 1)
        for (x in xs) {
            for (y in ys) {
                if (android.graphics.Color.alpha(src.getPixel(x, y)) < 230) return true
            }
        }
        return false
    }

    private fun decode(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > MAX_EDGE || bounds.outHeight / sample > MAX_EDGE) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }

    /** 三枚内置雪花：柔光点、六枝雪晶、细十字星。 */
    fun fallback(
        density: Float,
        showDot: Boolean = true,
        showCrystal: Boolean = true,
        showStar: Boolean = true,
    ): List<Bitmap> {
        val edge = (72 * density).toInt().coerceIn(48, 160)
        // 顺序固定：雪点、雪花、四芒星；关闭的素材直接不参与随机。
        val list = buildList {
            if (showDot) add(dot(edge))
            if (showCrystal) add(crystal(edge))
            if (showStar) add(star(edge))
        }
        // 这里不再强制兜底雪晶：图片也在飘的时候，「全关内置」就是真的只要图片。
        return list
    }

    private fun newBitmap(edge: Int): Pair<Bitmap, Canvas> {
        val bmp = Bitmap.createBitmap(edge, edge, Bitmap.Config.ARGB_8888)
        return bmp to Canvas(bmp)
    }

    private fun dot(edge: Int): Bitmap {
        val (bmp, canvas) = newBitmap(edge)
        val r = edge / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                r, r, r,
                intArrayOf(Color.argb(255, 255, 255, 255), Color.argb(160, 255, 255, 255), Color.argb(0, 255, 255, 255)),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(r, r, r, paint)
        return bmp
    }

    private fun crystal(edge: Int): Bitmap {
        val (bmp, canvas) = newBitmap(edge)
        val c = edge / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeWidth = edge * 0.035f
            style = Paint.Style.STROKE
        }
        val arm = edge * 0.44f
        repeat(6) { i ->
            val rad = Math.toRadians((i * 60).toDouble())
            val dx = Math.cos(rad).toFloat()
            val dy = Math.sin(rad).toFloat()
            canvas.drawLine(c, c, c + dx * arm, c + dy * arm, paint)
            // 两侧短枝
            val bx = c + dx * arm * 0.62f
            val by = c + dy * arm * 0.62f
            val branch = arm * 0.26f
            val a1 = rad + Math.toRadians(52.0)
            val a2 = rad - Math.toRadians(52.0)
            canvas.drawLine(bx, by, bx + Math.cos(a1).toFloat() * branch, by + Math.sin(a1).toFloat() * branch, paint)
            canvas.drawLine(bx, by, bx + Math.cos(a2).toFloat() * branch, by + Math.sin(a2).toFloat() * branch, paint)
        }
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(c, c, edge * 0.30f, Color.argb(90, 255, 255, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        canvas.drawCircle(c, c, edge * 0.30f, glow)
        return bmp
    }

    private fun star(edge: Int): Bitmap {
        val (bmp, canvas) = newBitmap(edge)
        val c = edge / 2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, edge.toFloat(), edge.toFloat(), Color.WHITE, Color.argb(40, 255, 255, 255), Shader.TileMode.CLAMP)
            style = Paint.Style.FILL
        }
        val path = Path()
        path.moveTo(c, c - edge * 0.42f)
        path.lineTo(c + edge * 0.07f, c - edge * 0.06f)
        path.lineTo(c + edge * 0.42f, c)
        path.lineTo(c + edge * 0.07f, c + edge * 0.06f)
        path.lineTo(c, c + edge * 0.42f)
        path.lineTo(c - edge * 0.07f, c + edge * 0.06f)
        path.lineTo(c - edge * 0.42f, c)
        path.lineTo(c - edge * 0.07f, c - edge * 0.06f)
        path.close()
        canvas.drawPath(path, paint)
        return bmp
    }
}
