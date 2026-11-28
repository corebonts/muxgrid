package io.github.corebonts.muxgrid.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

internal actual fun createGlowRenderer(
    backgroundColor: Color,
    lobeColors: List<Color>,
    rimBottomColor: Color,
    rimTopColor: Color,
): GlowRenderer = SkiaGlowRenderer(backgroundColor, lobeColors, rimBottomColor, rimTopColor)

private class SkiaGlowRenderer(
    backgroundColor: Color,
    lobeColors: List<Color>,
    private val rimBottomColor: Color,
    private val rimTopColor: Color,
) : GlowRenderer {

    private val builder = RuntimeShaderBuilder(EFFECT)
    private val paint = Paint().apply { isDither = true }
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

    override fun draw(drawScope: DrawScope, engine: AmbientRadioGlowEngine) {
        val width = drawScope.size.width
        val height = drawScope.size.height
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

        builder.uniform("uResolution", width, height)
        builder.uniform("uBgColor", bgR, bgG, bgB, 1f)
        builder.uniform("uRimColorBottom", rimBottomColor.red, rimBottomColor.green, rimBottomColor.blue, 1f)
        builder.uniform("uRimColorMid", rimTopColor.red, rimTopColor.green, rimTopColor.blue, 1f)
        builder.uniform("uLobeGeom", lobeGeom)
        builder.uniform("uLobeColor", lobeColor)
        builder.uniform("uRimParams", rimHeightPx, engine.rimAlpha, topFadePx, DITHER_AMP)

        paint.shader = builder.makeShader()
        drawScope.drawContext.canvas.nativeCanvas.drawRect(Rect.makeWH(width, height), paint)
    }

    override fun dispose() {
        paint.close()
    }

    companion object {
        private const val DITHER_AMP = 1.6f / 255f

        private val EFFECT: RuntimeEffect by lazy {
            RuntimeEffect.makeForShader(
                """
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
                """.trimIndent(),
            )
        }
    }
}
