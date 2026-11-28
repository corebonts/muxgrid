package io.github.corebonts.muxgrid.core.designsystem

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.roundToInt

internal actual fun createGlowRenderer(
    backgroundColor: Color,
    lobeColors: List<Color>,
    rimBottomColor: Color,
    rimTopColor: Color,
): GlowRenderer {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val agsl = runCatching {
            AgslGlowRenderer(backgroundColor, lobeColors, rimBottomColor, rimTopColor)
        }.getOrNull()
        if (agsl != null) return agsl
    }
    return LowResBitmapGlowRenderer(backgroundColor, lobeColors, rimBottomColor, rimTopColor)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class AgslGlowRenderer(
    backgroundColor: Color,
    lobeColors: List<Color>,
    private val rimBottomColor: Color,
    private val rimTopColor: Color,
) : GlowRenderer {

    private val shader = RuntimeShader(AGSL_SOURCE)
    private val paint = Paint().apply {
        isDither = true
    }
    private val bgR = backgroundColor.red
    private val bgG = backgroundColor.green
    private val bgB = backgroundColor.blue

    private val lobeGeom = FloatArray(AmbientRadioGlowEngine.LOBE_COUNT * 4)
    private val lobeColor = FloatArray(AmbientRadioGlowEngine.LOBE_COUNT * 4)

    init {
        for (i in 0 until AmbientRadioGlowEngine.LOBE_COUNT) {
            val c = lobeColors[i]
            val base = i * 4
            lobeColor[base] = c.red
            lobeColor[base + 1] = c.green
            lobeColor[base + 2] = c.blue
            lobeColor[base + 3] = 0f
        }
    }

    override fun draw(
        drawScope: DrawScope,
        engine: AmbientRadioGlowEngine,
    ) {
        val width = drawScope.size.width
        val height = drawScope.size.height
        val nativeCanvas = drawScope.drawContext.canvas.nativeCanvas
        for (i in 0 until AmbientRadioGlowEngine.LOBE_COUNT) {
            val base = i * 4
            val rxPx = engine.lobeRxNorm[i] * width
            val ryPx = engine.lobeRyNorm[i] * height
            lobeGeom[base] = engine.lobeCxNorm[i] * width
            lobeGeom[base + 1] = engine.lobeCyNorm[i] * height
            lobeGeom[base + 2] = 1f / rxPx.coerceAtLeast(1f)
            lobeGeom[base + 3] = 1f / ryPx.coerceAtLeast(1f)
            lobeColor[base + 3] = engine.lobeAlpha[i]
        }

        val rimHeightPx = (engine.rimHeightFrac * height).coerceAtLeast(24f)
        val topFadePx = (engine.topFadeFrac * height).coerceAtLeast(1f)

        shader.setFloatUniform("uResolution", width, height)
        shader.setFloatUniform("uBgColor", bgR, bgG, bgB, 1f)
        shader.setFloatUniform("uRimColorBottom", rimBottomColor.red, rimBottomColor.green, rimBottomColor.blue, 1f)
        shader.setFloatUniform("uRimColorMid", rimTopColor.red, rimTopColor.green, rimTopColor.blue, 1f)
        shader.setFloatUniform("uLobeGeom", lobeGeom)
        shader.setFloatUniform("uLobeColor", lobeColor)
        shader.setFloatUniform("uRimParams", rimHeightPx, engine.rimAlpha, topFadePx, DITHER_AMP)

        paint.shader = shader
        nativeCanvas.drawRect(0f, 0f, width, height, paint)
    }

    override fun dispose() = Unit

    companion object {
        private const val DITHER_AMP = 1.6f / 255f

        private const val AGSL_SOURCE = """
            uniform float2 uResolution;
            uniform float4 uBgColor;
            uniform float4 uRimColorBottom;
            uniform float4 uRimColorMid;
            uniform float4 uLobeGeom[7];
            uniform float4 uLobeColor[7];
            uniform float4 uRimParams;

            float radialWeight(float dist) {
                if (dist < 0.38) {
                    return mix(1.0, 0.55, dist / 0.38);
                } else if (dist < 0.72) {
                    return mix(0.55, 0.16, (dist - 0.38) / 0.34);
                } else {
                    return mix(0.16, 0.0, (dist - 0.72) / 0.28);
                }
            }

            half4 main(float2 fragCoord) {
                float3 col = uBgColor.rgb;

                for (int i = 0; i < 3; i++) {
                    float alphaScale = uLobeColor[i].a;
                    if (alphaScale > 0.004) {
                        float2 d = (fragCoord - uLobeGeom[i].xy) * uLobeGeom[i].zw;
                        float dist2 = dot(d, d);
                        if (dist2 < 1.0) {
                            float a = alphaScale * radialWeight(sqrt(dist2));
                            col = mix(col, uLobeColor[i].rgb, a);
                        }
                    }
                }

                for (int i = 3; i < 7; i++) {
                    float alphaScale = uLobeColor[i].a;
                    if (alphaScale > 0.004) {
                        float2 d = (fragCoord - uLobeGeom[i].xy) * uLobeGeom[i].zw;
                        float dist2 = dot(d, d);
                        if (dist2 < 1.0) {
                            float a = alphaScale * radialWeight(sqrt(dist2));
                            float3 src = uLobeColor[i].rgb * a;
                            col = src + col * (1.0 - src);
                        }
                    }
                }

                float rimHeight = max(uRimParams.x, 1.0);
                float fromBottom = (uResolution.y - fragCoord.y) / rimHeight;
                if (fromBottom >= 0.0 && fromBottom < 1.0 && uRimParams.y > 0.002) {
                    float3 rimRgb;
                    float rimA;
                    if (fromBottom < 0.45) {
                        float k = fromBottom / 0.45;
                        rimRgb = mix(uRimColorBottom.rgb, uRimColorMid.rgb, k);
                        rimA = uRimParams.y * mix(1.0, 0.38, k);
                    } else {
                        float k = (fromBottom - 0.45) / 0.55;
                        rimRgb = uRimColorMid.rgb;
                        rimA = uRimParams.y * mix(0.38, 0.0, k);
                    }
                    float3 rimSrc = rimRgb * rimA;
                    col = rimSrc + col * (1.0 - rimSrc);
                }

                float topK = clamp(fragCoord.y / max(uRimParams.z, 1.0), 0.0, 1.0);
                col = mix(uBgColor.rgb, col, topK);

                float n1 = fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453);
                float n2 = fract(sin(dot(fragCoord + float2(1.7, 3.1), float2(39.346, 11.135))) * 43758.5453);
                float dither = (n1 + n2 - 1.0) * uRimParams.w;
                col = clamp(col + dither, 0.0, 1.0);

                return half4(half3(col), 1.0);
            }
        """
    }
}

private class LowResBitmapGlowRenderer(
    backgroundColor: Color,
    lobeColors: List<Color>,
    rimBottomColor: Color,
    rimTopColor: Color,
) : GlowRenderer {

    private val bgInt = backgroundColor.toArgb()
    private val bgTransparentInt = bgInt and 0x00FFFFFF

    private val offscreenBitmap = Bitmap.createBitmap(BUF_W, BUF_H, Bitmap.Config.ARGB_8888)
    private val offscreenCanvas = Canvas(offscreenBitmap)
    private val lobeSprites: Array<Bitmap> = Array(AmbientRadioGlowEngine.LOBE_COUNT) { idx ->
        createLobeSprite(lobeColors[idx])
    }

    private val smokePaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val glowPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
    }

    private val rimShader = LinearGradient(
        0f, 1f, 0f, 0f,
        intArrayOf(
            rimBottomColor.copy(alpha = 1f).toArgb(),
            rimTopColor.copy(alpha = 0.38f).toArgb(),
            rimTopColor.copy(alpha = 0f).toArgb(),
        ),
        floatArrayOf(0f, 0.45f, 1f),
        Shader.TileMode.CLAMP,
    )
    private val rimPaint = Paint().apply {
        shader = rimShader
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
    }

    private val topFadeShader = LinearGradient(
        0f, 0f, 0f, 1f,
        intArrayOf(bgInt, bgTransparentInt),
        floatArrayOf(0f, 1f),
        Shader.TileMode.CLAMP,
    )
    private val topFadePaint = Paint().apply {
        shader = topFadeShader
    }

    private val blitPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private val shaderMatrix = Matrix()
    private val srcRect = Rect(0, 0, BUF_W, BUF_H)
    private val dstRectF = RectF()
    private val lobeDstRectF = RectF()

    override fun draw(
        drawScope: DrawScope,
        engine: AmbientRadioGlowEngine,
    ) {
        val width = drawScope.size.width
        val height = drawScope.size.height
        val nativeCanvas = drawScope.drawContext.canvas.nativeCanvas
        val bw = BUF_W.toFloat()
        val bh = BUF_H.toFloat()

        offscreenCanvas.drawColor(bgInt)

        for (i in 0 until AmbientRadioGlowEngine.LOBE_COUNT) {
            val alpha = engine.lobeAlpha[i]
            if (alpha <= 0.004f) continue
            val cx = engine.lobeCxNorm[i] * bw
            val cy = engine.lobeCyNorm[i] * bh
            val rx = engine.lobeRxNorm[i] * bw
            val ry = engine.lobeRyNorm[i] * bh
            lobeDstRectF.set(cx - rx, cy - ry, cx + rx, cy + ry)

            val paint = if (AmbientRadioGlowEngine.LOBES[i].isAmber) glowPaint else smokePaint
            paint.alpha = (alpha * 255f).roundToInt().coerceIn(0, 255)
            offscreenCanvas.drawBitmap(lobeSprites[i], null, lobeDstRectF, paint)
        }

        val rimA = engine.rimAlpha
        if (rimA > 0.004f) {
            val rimH = (engine.rimHeightFrac * bh).coerceAtLeast(3f)
            val rimTop = bh - rimH
            shaderMatrix.setScale(1f, rimH)
            shaderMatrix.postTranslate(0f, rimTop)
            rimShader.setLocalMatrix(shaderMatrix)
            rimPaint.alpha = (rimA * 255f).roundToInt().coerceIn(0, 255)
            offscreenCanvas.drawRect(0f, rimTop, bw, bh, rimPaint)
        }

        val topFadeH = (engine.topFadeFrac * bh).coerceAtLeast(1f)
        shaderMatrix.setScale(1f, topFadeH)
        topFadeShader.setLocalMatrix(shaderMatrix)
        offscreenCanvas.drawRect(0f, 0f, bw, topFadeH, topFadePaint)

        dstRectF.set(0f, 0f, width, height)
        nativeCanvas.drawBitmap(offscreenBitmap, srcRect, dstRectF, blitPaint)
    }

    override fun dispose() {
        offscreenBitmap.recycle()
        for (sprite in lobeSprites) {
            sprite.recycle()
        }
    }

    companion object {
        private const val BUF_W = 160
        private const val BUF_H = 90
        private const val SPRITE_SIZE = 96

        private fun createLobeSprite(color: Color): Bitmap {
            val bmp = Bitmap.createBitmap(SPRITE_SIZE, SPRITE_SIZE, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            val r = (color.red * 255f).roundToInt().coerceIn(0, 255)
            val g = (color.green * 255f).roundToInt().coerceIn(0, 255)
            val b = (color.blue * 255f).roundToInt().coerceIn(0, 255)
            val half = SPRITE_SIZE / 2f
            val grad = RadialGradient(
                half, half, half,
                intArrayOf(
                    android.graphics.Color.argb(255, r, g, b),
                    android.graphics.Color.argb(140, r, g, b),
                    android.graphics.Color.argb(41, r, g, b),
                    android.graphics.Color.argb(0, r, g, b),
                ),
                floatArrayOf(0f, 0.38f, 0.72f, 1f),
                Shader.TileMode.CLAMP,
            )
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = grad }
            c.drawCircle(half, half, half, p)
            return bmp
        }
    }
}
