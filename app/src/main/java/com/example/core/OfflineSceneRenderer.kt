package com.example.core

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class StudioArtStyle(val label: String, val accentHex: Long) {
    NEON_CYBER("Neon Cyber", 0xFF9B5CFF),
    GOLDEN_SUNSET("Golden Sunset", 0xFFFF7A59),
    DREAMY_AURORA("Aurora", 0xFF22D3EE),
    CINEMATIC_NIGHT("Night Sky", 0xFF60A5FA),
    EMERALD_NATURE("Nature", 0xFF34D399),
    ROMANTIC_ROSE("Rose Glow", 0xFFE879F9)
}

enum class SceneTheme {
    SUNSET, NIGHT_MOON, NEON_CITY, SPACE_GALAXY, OCEAN_WAVES,
    FOREST_MOUNTAINS, LOVE_HEARTS, RAIN_MOOD, ABSTRACT_AURORA
}

data class StudioSceneConfig(
    val prompt: String,
    val caption: String,
    val style: StudioArtStyle,
    val theme: SceneTheme,
    val seed: Int,
    val isVerticalVideo: Boolean = false
)

/**
 * 100% Free & Offline procedural art renderer using Android Canvas/Bitmap.
 * Draws crisp layered atmospheric scenes (no internet, no API keys, no watermarks).
 */
object OfflineSceneRenderer {

    fun detectTheme(prompt: String, style: StudioArtStyle): SceneTheme {
        val lower = prompt.lowercase()
        return when {
            containsAny(lower, "love", "heart", "dil", "pyar", "mohabbat", "ishq", "romantic", "valentine", "rose", "phool", "دل", "پیار", "محبت") ->
                SceneTheme.LOVE_HEARTS
            containsAny(lower, "rain", "barish", "barsat", "storm", "monsoon", "umbrella", "بارش") ->
                SceneTheme.RAIN_MOOD
            containsAny(lower, "space", "galaxy", "planet", "universe", "cosmos", "rocket", "nebula", "star", "sitara", "kainat", "کہکشاں") ->
                SceneTheme.SPACE_GALAXY
            containsAny(lower, "city", "cyber", "neon", "future", "robot", "building", "shehar", "road", "car", "gaari", "شہر") ->
                SceneTheme.NEON_CITY
            containsAny(lower, "ocean", "sea", "beach", "river", "lake", "water", "wave", "samandar", "darya", "pani", "سمندر") ->
                SceneTheme.OCEAN_WAVES
            containsAny(lower, "sunset", "sunrise", "sun", "shaam", "subah", "sooraj", "suraj", "evening", "morning", "شام", "سورج") ->
                SceneTheme.SUNSET
            containsAny(lower, "moon", "night", "raat", "chaand", "chand", "eid", "ramzan", "ramadan", "masjid", "چاند", "رات") ->
                SceneTheme.NIGHT_MOON
            containsAny(lower, "mountain", "forest", "tree", "jungle", "nature", "green", "pahar", "hill", "garden", "پہاڑ", "جنگل") ->
                SceneTheme.FOREST_MOUNTAINS
            else -> when (style) {
                StudioArtStyle.GOLDEN_SUNSET -> SceneTheme.SUNSET
                StudioArtStyle.NEON_CYBER -> SceneTheme.NEON_CITY
                StudioArtStyle.CINEMATIC_NIGHT -> SceneTheme.NIGHT_MOON
                StudioArtStyle.EMERALD_NATURE -> SceneTheme.FOREST_MOUNTAINS
                StudioArtStyle.ROMANTIC_ROSE -> SceneTheme.LOVE_HEARTS
                StudioArtStyle.DREAMY_AURORA -> SceneTheme.ABSTRACT_AURORA
            }
        }
    }

    fun renderStillBitmap(config: StudioSceneConfig, width: Int = 1080, height: Int = 1080): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawFrame(canvas, width.toFloat(), height.toFloat(), config, timeProgress = 0.32f, sourcePhoto = null)
        return bitmap
    }

    fun drawFrame(
        canvas: Canvas,
        w: Float,
        h: Float,
        config: StudioSceneConfig,
        timeProgress: Float, // 0f..1f continuous animation progress
        sourcePhoto: Bitmap? = null
    ) {
        val t = timeProgress.coerceIn(0f, 1f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(config.seed)

        if (sourcePhoto != null) {
            drawPhotoAnimation(canvas, w, h, sourcePhoto, t, config, paint, rng)
            return
        }

        // 1. Sky / Backdrop Gradient
        val skyColors = paletteFor(config.theme, config.style)
        paint.shader = LinearGradient(0f, 0f, 0f, h, skyColors, null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // 2. Ambient Aurora Glow Blobs
        drawAmbientGlows(canvas, w, h, config.theme, config.style, t, paint)

        // 3. Theme-Specific Scenic Layers
        when (config.theme) {
            SceneTheme.SUNSET -> drawSunsetScene(canvas, w, h, t, paint, rng)
            SceneTheme.NIGHT_MOON -> drawNightMoonScene(canvas, w, h, t, paint, rng)
            SceneTheme.NEON_CITY -> drawNeonCityScene(canvas, w, h, t, paint, rng)
            SceneTheme.SPACE_GALAXY -> drawSpaceScene(canvas, w, h, t, paint, rng)
            SceneTheme.OCEAN_WAVES -> drawOceanScene(canvas, w, h, t, paint, rng)
            SceneTheme.FOREST_MOUNTAINS -> drawForestMountainsScene(canvas, w, h, t, paint, rng)
            SceneTheme.LOVE_HEARTS -> drawLoveHeartsScene(canvas, w, h, t, paint, rng)
            SceneTheme.RAIN_MOOD -> drawRainScene(canvas, w, h, t, paint, rng)
            SceneTheme.ABSTRACT_AURORA -> drawAbstractAuroraScene(canvas, w, h, t, paint, rng)
        }

        // 4. Floating Luminous Particles / Bokek Sparks
        drawFloatingSparks(canvas, w, h, config.theme, t, paint, rng)

        // 5. Subtle Cinematic Vignette
        paint.shader = RadialGradient(
            w * 0.5f, h * 0.45f, maxOf(w, h) * 0.72f,
            intArrayOf(Color.TRANSPARENT, Color.argb(145, 4, 4, 12)),
            floatArrayOf(0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // 6. Optional Glowing Caption Overlay
        if (config.caption.isNotBlank()) {
            drawCaptionOverlay(canvas, w, h, config.caption, t, paint)
        }
    }

    private fun drawPhotoAnimation(
        canvas: Canvas,
        w: Float,
        h: Float,
        photo: Bitmap,
        t: Float,
        config: StudioSceneConfig,
        paint: Paint,
        rng: Random
    ) {
        canvas.drawColor(Color.rgb(6, 7, 13))
        // Smooth Ken Burns zoom & gentle pan
        val scaleBase = maxOf(w / photo.width.toFloat(), h / photo.height.toFloat())
        val zoom = 1.04f + 0.12f * sin(t * PI).toFloat()
        val drawW = photo.width * scaleBase * zoom
        val drawH = photo.height * scaleBase * zoom
        val panX = (w - drawW) * (0.35f + 0.30f * t)
        val panY = (h - drawH) * 0.5f
        val dst = RectF(panX, panY, panX + drawW, panY + drawH)
        canvas.drawBitmap(photo, Rect(0, 0, photo.width, photo.height), dst, paint)

        // Soft color grade wash
        val tint = Color.argb(
            42,
            Color.red(config.style.accentHex.toInt()),
            Color.green(config.style.accentHex.toInt()),
            Color.blue(config.style.accentHex.toInt())
        )
        canvas.drawColor(tint)

        drawFloatingSparks(canvas, w, h, config.theme, t, paint, rng)
        if (config.caption.isNotBlank()) {
            drawCaptionOverlay(canvas, w, h, config.caption, t, paint)
        }
    }

    private fun paletteFor(theme: SceneTheme, style: StudioArtStyle): IntArray = when (theme) {
        SceneTheme.SUNSET -> intArrayOf(
            Color.rgb(22, 10, 48),
            Color.rgb(112, 34, 92),
            Color.rgb(230, 88, 76),
            Color.rgb(255, 178, 92)
        )
        SceneTheme.NIGHT_MOON -> intArrayOf(
            Color.rgb(4, 6, 20),
            Color.rgb(14, 18, 56),
            Color.rgb(42, 34, 98),
            Color.rgb(20, 48, 86)
        )
        SceneTheme.NEON_CITY -> intArrayOf(
            Color.rgb(8, 5, 24),
            Color.rgb(34, 12, 74),
            Color.rgb(19, 44, 108),
            Color.rgb(12, 12, 32)
        )
        SceneTheme.SPACE_GALAXY -> intArrayOf(
            Color.rgb(3, 3, 12),
            Color.rgb(24, 10, 56),
            Color.rgb(18, 36, 86),
            Color.rgb(6, 5, 18)
        )
        SceneTheme.OCEAN_WAVES -> intArrayOf(
            Color.rgb(8, 12, 38),
            Color.rgb(26, 46, 104),
            Color.rgb(20, 118, 156),
            Color.rgb(6, 26, 52)
        )
        SceneTheme.FOREST_MOUNTAINS -> intArrayOf(
            Color.rgb(10, 22, 38),
            Color.rgb(24, 68, 74),
            Color.rgb(58, 124, 106),
            Color.rgb(12, 28, 28)
        )
        SceneTheme.LOVE_HEARTS -> intArrayOf(
            Color.rgb(26, 6, 40),
            Color.rgb(92, 20, 96),
            Color.rgb(168, 48, 122),
            Color.rgb(46, 14, 58)
        )
        SceneTheme.RAIN_MOOD -> intArrayOf(
            Color.rgb(8, 14, 28),
            Color.rgb(22, 36, 62),
            Color.rgb(34, 52, 82),
            Color.rgb(10, 14, 24)
        )
        SceneTheme.ABSTRACT_AURORA -> when (style) {
            StudioArtStyle.GOLDEN_SUNSET -> intArrayOf(Color.rgb(24, 10, 44), Color.rgb(148, 48, 88), Color.rgb(255, 152, 82))
            StudioArtStyle.EMERALD_NATURE -> intArrayOf(Color.rgb(4, 16, 24), Color.rgb(16, 98, 92), Color.rgb(52, 211, 153))
            StudioArtStyle.ROMANTIC_ROSE -> intArrayOf(Color.rgb(20, 6, 36), Color.rgb(128, 32, 112), Color.rgb(232, 121, 249))
            else -> intArrayOf(Color.rgb(6, 7, 18), Color.rgb(42, 18, 96), Color.rgb(18, 68, 138), Color.rgb(8, 12, 28))
        }
    }

    private fun drawAmbientGlows(
        canvas: Canvas,
        w: Float,
        h: Float,
        theme: SceneTheme,
        style: StudioArtStyle,
        t: Float,
        paint: Paint
    ) {
        val accent = style.accentHex.toInt()
        val driftX = sin(t * 2.0 * PI).toFloat() * w * 0.08f
        val driftY = cos(t * 2.0 * PI).toFloat() * h * 0.04f

        paint.shader = RadialGradient(
            w * 0.25f + driftX, h * 0.26f + driftY, w * 0.62f,
            intArrayOf(Color.argb(90, Color.red(accent), Color.green(accent), Color.blue(accent)), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.25f + driftX, h * 0.26f + driftY, w * 0.62f, paint)

        val second = if (theme == SceneTheme.SUNSET) Color.rgb(255, 198, 92) else Color.rgb(34, 211, 238)
        paint.shader = RadialGradient(
            w * 0.78f - driftX, h * 0.38f, w * 0.55f,
            intArrayOf(Color.argb(75, Color.red(second), Color.green(second), Color.blue(second)), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.78f - driftX, h * 0.38f, w * 0.55f, paint)
        paint.shader = null
    }

    private fun drawStars(canvas: Canvas, w: Float, h: Float, count: Int, t: Float, paint: Paint, rng: Random) {
        for (i in 0 until count) {
            val sx = rng.nextFloat() * w
            val sy = rng.nextFloat() * h * 0.62f
            val baseR = 1.2f + rng.nextFloat() * (w * 0.0038f)
            val twinkle = 0.45f + 0.55f * sin(t * 2f * PI * (1 + (i % 3)) + i).toFloat().let { kotlin.math.abs(it) }
            paint.color = Color.argb((twinkle * 235).toInt(), 240, 244, 255)
            canvas.drawCircle(sx, sy, baseR * (0.7f + 0.3f * twinkle), paint)
        }
    }

    private fun drawMountainLayer(
        canvas: Canvas, w: Float, h: Float, baseYRatio: Float, ampRatio: Float,
        color: Int, paint: Paint, rng: Random
    ) {
        val path = Path()
        val baseY = h * baseYRatio
        path.moveTo(0f, h)
        path.lineTo(0f, baseY)
        val steps = 8
        for (i in 1..steps) {
            val x = (w / steps) * i
            val peak = baseY - rng.nextFloat() * h * ampRatio
            val midX = x - (w / steps) * 0.5f
            val midY = baseY - (0.3f + rng.nextFloat() * 0.7f) * h * ampRatio
            path.quadTo(midX, midY, x, peak)
        }
        path.lineTo(w, h)
        path.close()
        paint.color = color
        canvas.drawPath(path, paint)
    }

    private fun drawSunsetScene(canvas: Canvas, w: Float, h: Float, t: Float, paint: Paint, rng: Random) {
        drawStars(canvas, w, h, 35, t, paint, rng)
        val sunY = h * (0.50f - 0.04f * sin(t * PI).toFloat())
        val sunR = minOf(w, h) * 0.16f
        paint.shader = RadialGradient(
            w * 0.5f, sunY, sunR * 2.2f,
            intArrayOf(Color.argb(180, 255, 224, 130), Color.argb(70, 255, 110, 80), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.5f, sunY, sunR * 2.2f, paint)
        paint.shader = LinearGradient(
            0f, sunY - sunR, 0f, sunY + sunR,
            intArrayOf(Color.rgb(255, 245, 175), Color.rgb(255, 118, 92)),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.5f, sunY, sunR, paint)
        paint.shader = null

        drawMountainLayer(canvas, w, h, 0.64f, 0.14f, Color.rgb(74, 22, 72), paint, rng)
        drawMountainLayer(canvas, w, h, 0.74f, 0.12f, Color.rgb(34, 12, 48), paint, rng)

        // Shimmering water strip
        paint.color = Color.rgb(20, 10, 34)
        canvas.drawRect(0f, h * 0.78f, w, h, paint)
        for (i in 0..14) {
            val ry = h * 0.79f + i * (h * 0.013f)
            val halfW = sunR * (0.95f - i * 0.045f) + sin(t * 2f * PI + i).toFloat() * 14f
            paint.color = Color.argb((180 - i * 9).coerceAtLeast(30), 255, 198, 120)
            canvas.drawRoundRect(
                w * 0.5f - halfW, ry, w * 0.5f + halfW, ry + 5f, 4f, 4f, paint
            )
        }
    }

    private fun drawNightMoonScene(canvas: Canvas, w: Float, h: Float, t: Float, paint: Paint, rng: Random) {
        drawStars(canvas, w, h, 95, t, paint, rng)
        val moonX = w * 0.62f
        val moonY = h * (0.28f - 0.02f * sin(t * PI).toFloat())
        val moonR = minOf(w, h) * 0.11f

        paint.shader = RadialGradient(
            moonX, moonY, moonR * 3f,
            intArrayOf(Color.argb(145, 210, 232, 255), Color.argb(40, 110, 140, 255), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(moonX, moonY, moonR * 3f, paint)
        paint.shader = null

        paint.color = Color.rgb(245, 246, 255)
        canvas.drawCircle(moonX, moonY, moonR, paint)
        // Subtle crescent shadow
        paint.color = Color.rgb(14, 18, 56)
        canvas.drawCircle(moonX - moonR * 0.34f, moonY - moonR * 0.12f, moonR * 0.86f, paint)

        // Shooting star streak
        val streakP = (t * 1.4f) % 1f
        val stX = w * (0.1f + 0.65f * streakP)
        val stY = h * (0.12f + 0.22f * streakP)
        paint.strokeWidth = 3.5f
        paint.shader = LinearGradient(
            stX - 95f, stY - 32f, stX, stY,
            Color.TRANSPARENT, Color.argb(230, 190, 242, 255), Shader.TileMode.CLAMP
        )
        canvas.drawLine(stX - 95f, stY - 32f, stX, stY, paint)
        paint.shader = null

        drawMountainLayer(canvas, w, h, 0.72f, 0.16f, Color.rgb(24, 20, 58), paint, rng)
        drawMountainLayer(canvas, w, h, 0.82f, 0.12f, Color.rgb(10, 10, 28), paint, rng)
    }

    private fun drawNeonCityScene(canvas: Canvas, w: Float, h: Float, t: Float, paint: Paint, rng: Random) {
        drawStars(canvas, w, h, 45, t, paint, rng)
        val horizonY = h * 0.62f

        // Retro synth sun behind skyline
        val sunR = minOf(w, h) * 0.20f
        paint.shader = LinearGradient(
            0f, horizonY - sunR * 1.8f, 0f, horizonY,
            intArrayOf(Color.rgb(232, 121, 249), Color.rgb(34, 211, 238)),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.5f, horizonY - sunR * 0.25f, sunR, paint)
        paint.shader = null

        // Skyscraper silhouettes + glowing windows
        val bCount = 13
        val bWidth = w / bCount
        for (i in 0 until bCount) {
            val bh = h * (0.16f + rng.nextFloat() * 0.28f)
            val left = i * bWidth + 3f
            val right = left + bWidth - 6f
            val top = horizonY - bh
            paint.color = Color.rgb(10 + (i % 3) * 5, 10, 28 + (i % 4) * 6)
            canvas.drawRect(left, top, right, horizonY, paint)

            // Windows
            val cols = 3
            val rows = (bh / (h * 0.03f)).toInt().coerceIn(2, 10)
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    if (rng.nextFloat() > 0.45f) {
                        val lit = if ((r + c + i) % 2 == 0) Color.rgb(34, 211, 238) else Color.rgb(180, 120, 255)
                        paint.color = lit
                        val wx = left + (c + 0.5f) * ((right - left) / cols) - 4f
                        val wy = top + 12f + r * ((bh - 20f) / rows)
                        canvas.drawRect(wx, wy, wx + 8f, wy + 5f, paint)
                    }
                }
            }
        }

        // Animated perspective neon grid floor
        paint.color = Color.rgb(8, 6, 22)
        canvas.drawRect(0f, horizonY, w, h, paint)
        paint.strokeWidth = 2.5f
        for (i in -6..6) {
            paint.color = Color.argb(125, 155, 92, 255)
            canvas.drawLine(w * 0.5f + i * (w * 0.05f), horizonY, w * 0.5f + i * (w * 0.24f), h, paint)
        }
        val lineCount = 10
        for (i in 0 until lineCount) {
            val p = ((i.toFloat() / lineCount) + t) % 1f
            val y = horizonY + (p * p) * (h - horizonY)
            paint.color = Color.argb((70 + 140 * p).toInt(), 34, 211, 238)
            canvas.drawLine(0f, y, w, y, paint)
        }
    }

    private fun drawSpaceScene(canvas: Canvas, w: Float, h: Float, t: Float, paint: Paint, rng: Random) {
        drawStars(canvas, w, h, 140, t, paint, rng)
        val cx = w * 0.5f
        val cy = h * 0.44f
        val pr = minOf(w, h) * 0.16f

        // Swirling nebula halos
        paint.shader = RadialGradient(
            cx - pr * 0.6f, cy - pr * 0.5f, pr * 2.8f,
            intArrayOf(Color.argb(120, 155, 92, 255), Color.argb(55, 34, 211, 238), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, pr * 2.8f, paint)
        paint.shader = null

        // Back ring
        canvas.save()
        canvas.rotate(-18f + sin(t * 2f * PI).toFloat() * 4f, cx, cy)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = pr * 0.22f
        paint.color = Color.argb(130, 103, 232, 249)
        canvas.drawOval(RectF(cx - pr * 2.0f, cy - pr * 0.45f, cx + pr * 2.0f, cy + pr * 0.45f), paint)
        paint.style = Paint.Style.FILL
        canvas.restore()

        // Planet sphere
        paint.shader = RadialGradient(
            cx - pr * 0.35f, cy - pr * 0.35f, pr * 1.3f,
            intArrayOf(Color.rgb(216, 180, 254), Color.rgb(99, 102, 241), Color.rgb(18, 12, 48)),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, pr, paint)
        paint.shader = null
    }

    private fun drawOceanScene(canvas: Canvas, w: Float, h: Float, t: Float, paint: Paint, rng: Random) {
        drawStars(canvas, w, h, 40, t, paint, rng)
        val moonY = h * 0.32f
        paint.color = Color.rgb(235, 248, 255)
        canvas.drawCircle(w * 0.5f, moonY, minOf(w, h) * 0.085f, paint)

        val waveLayers = 6
        for (layer in 0 until waveLayers) {
            val baseY = h * (0.52f + layer * 0.075f)
            val path = Path()
            path.moveTo(0f, h)
            path.lineTo(0f, baseY)
            val steps = 28
            for (i in 0..steps) {
                val x = (w / steps) * i
                val wave = sin((i * 0.45) + (t * 2.0 * PI * (1 + layer % 2)) + layer).toFloat() * (14f + layer * 3f)
                path.lineTo(x, baseY + wave)
            }
            path.lineTo(w, h)
            path.close()
            paint.color = Color.argb(
                235,
                (14 + layer * 4).coerceAtMost(40),
                (56 + layer * 22).coerceAtMost(185),
                (118 + layer * 18).coerceAtMost(220)
            )
            canvas.drawPath(path, paint)
        }
    }

    private fun drawForestMountainsScene(canvas: Canvas, w: Float, h: Float, t: Float, paint: Paint, rng: Random) {
        drawStars(canvas, w, h, 30, t, paint, rng)
        val glowY = h * 0.42f
        paint.shader = RadialGradient(
            w * 0.5f, glowY, w * 0.42f,
            intArrayOf(Color.argb(110, 110, 231, 183), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(w * 0.5f, glowY, w * 0.42f, paint)
        paint.shader = null

        drawMountainLayer(canvas, w, h, 0.58f, 0.19f, Color.rgb(20, 74, 72), paint, rng)
        drawMountainLayer(canvas, w, h, 0.69f, 0.15f, Color.rgb(14, 52, 52), paint, rng)
        drawMountainLayer(canvas, w, h, 0.80f, 0.09f, Color.rgb(8, 28, 30), paint, rng)

        // Pine tree silhouettes
        paint.color = Color.rgb(6, 20, 22)
        val trees = 10
        for (i in 0 until trees) {
            val tx = (w / (trees - 1)) * i + rng.nextFloat() * 18f - 9f
            val th = h * (0.12f + rng.nextFloat() * 0.09f)
            val path = Path().apply {
                moveTo(tx, h - th)
                lineTo(tx - th * 0.28f, h)
                lineTo(tx + th * 0.28f, h)
                close()
            }
            canvas.drawPath(path, paint)
        }
    }

    private fun drawLoveHeartsScene(canvas: Canvas, w: Float, h: Float, t: Float, paint: Paint, rng: Random) {
        val count = 16
        for (i in 0 until count) {
            val seedX = rng.nextFloat() * w
            val startY = rng.nextFloat() * h
            val speed = 0.25f + rng.nextFloat() * 0.45f
            val y = ((startY - t * h * speed) % h + h) % h
            val size = (w * 0.032f) + rng.nextFloat() * (w * 0.055f)
            val swayX = seedX + sin(t * 2f * PI + i).toFloat() * 20f
            val alpha = (95 + rng.nextInt(120))
            paint.color = if (i % 2 == 0) {
                Color.argb(alpha, 232, 121, 249)
            } else {
                Color.argb(alpha, 251, 113, 133)
            }
            drawHeart(canvas, swayX, y, size, paint)
        }
    }

    private fun drawHeart(canvas: Canvas, cx: Float, cy: Float, size: Float, paint: Paint) {
        val path = Path().apply {
            moveTo(cx, cy + size * 0.35f)
            cubicTo(cx - size * 0.8f, cy - size * 0.15f, cx - size * 0.45f, cy - size * 0.8f, cx, cy - size * 0.25f)
            cubicTo(cx + size * 0.45f, cy - size * 0.8f, cx + size * 0.8f, cy - size * 0.15f, cx, cy + size * 0.35f)
            close()
        }
        canvas.drawPath(path, paint)
    }

    private fun drawRainScene(canvas: Canvas, w: Float, h: Float, t: Float, paint: Paint, rng: Random) {
        drawStars(canvas, w, h, 20, t, paint, rng)
        drawMountainLayer(canvas, w, h, 0.72f, 0.12f, Color.rgb(16, 26, 44), paint, rng)

        paint.strokeWidth = 3f
        for (i in 0 until 80) {
            val sx = rng.nextFloat() * w
            val sy = ((rng.nextFloat() * h + t * h * (1.2f + (i % 3) * 0.25f)) % h)
            val len = 26f + (i % 4) * 14f
            paint.color = Color.argb(95 + (i % 60), 165, 224, 255)
            canvas.drawLine(sx, sy, sx - 8f, sy + len, paint)
        }
    }

    private fun drawAbstractAuroraScene(canvas: Canvas, w: Float, h: Float, t: Float, paint: Paint, rng: Random) {
        drawStars(canvas, w, h, 50, t, paint, rng)
        val cx = w * 0.5f
        val cy = h * 0.46f
        val maxR = minOf(w, h) * 0.38f

        paint.style = Paint.Style.STROKE
        for (i in 0 until 5) {
            val radius = maxR * (0.35f + i * 0.17f) + sin(t * 2f * PI + i).toFloat() * 14f
            paint.strokeWidth = (10f - i * 1.4f).coerceAtLeast(3f)
            paint.color = when (i % 3) {
                0 -> Color.argb(185, 34, 211, 238)
                1 -> Color.argb(170, 155, 92, 255)
                else -> Color.argb(155, 232, 121, 249)
            }
            canvas.drawCircle(cx, cy, radius, paint)
        }
        paint.style = Paint.Style.FILL

        // Glowing central orb
        paint.shader = RadialGradient(
            cx, cy, maxR * 0.42f,
            intArrayOf(Color.rgb(244, 243, 255), Color.rgb(155, 92, 255), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, maxR * 0.42f, paint)
        paint.shader = null
    }

    private fun drawFloatingSparks(
        canvas: Canvas, w: Float, h: Float, theme: SceneTheme, t: Float, paint: Paint, rng: Random
    ) {
        val sparkCount = if (theme == SceneTheme.RAIN_MOOD) 10 else 28
        for (i in 0 until sparkCount) {
            val baseX = rng.nextFloat() * w
            val baseY = rng.nextFloat() * h
            val y = ((baseY - t * h * 0.18f * (1 + i % 3)) % h + h) % h
            val x = baseX + sin(t * 2f * PI + i * 0.7f).toFloat() * 18f
            val r = 2.5f + rng.nextFloat() * (w * 0.008f)
            val a = (55 + 115 * kotlin.math.abs(sin(t * 2f * PI + i))).toInt().coerceIn(20, 200)
            paint.color = when {
                theme == SceneTheme.SUNSET -> Color.argb(a, 255, 224, 130)
                theme == SceneTheme.FOREST_MOUNTAINS -> Color.argb(a, 110, 231, 183)
                else -> Color.argb(a, 103, 232, 249)
            }
            canvas.drawCircle(x, y, r, paint)
        }
    }

    private fun drawCaptionOverlay(
        canvas: Canvas, w: Float, h: Float, caption: String, t: Float, paint: Paint
    ) {
        val textSize = (w * 0.068f).coerceIn(32f, 84f)
        paint.textSize = textSize
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.setShadowLayer(18f, 0f, 4f, Color.argb(210, 6, 7, 13))

        val fade = (sin(t * PI).toFloat() * 1.4f).coerceIn(0.82f, 1f)
        paint.color = Color.argb((fade * 255).toInt(), 248, 246, 255)

        val lines = wrapText(caption.trim(), paint, w * 0.84f).take(3)
        val lineH = textSize * 1.24f
        val startY = h * 0.80f - ((lines.size - 1) * lineH) / 2f
        lines.forEachIndexed { idx, line ->
            canvas.drawText(line, w * 0.5f, startY + idx * lineH, paint)
        }
        paint.clearShadowLayer()
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = words.first()
        for (word in words.drop(1)) {
            val candidate = "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                lines.add(current)
                current = word
            }
        }
        lines.add(current)
        return lines
    }

    private fun containsAny(text: String, vararg words: String): Boolean =
        words.any { text.contains(it) }
}
