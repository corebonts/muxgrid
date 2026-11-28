package io.github.corebonts.muxgrid.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

internal actual fun createCanvasBackdropRenderer(
    style: CanvasBackdropStyle,
    baseColor: Color,
    wash1: Color,
    wash2: Color,
    wash3: Color,
): CanvasBackdropRenderer = SkiaCanvasBackdropRenderer(style, baseColor, wash1, wash2, wash3)

private class SkiaCanvasBackdropRenderer(
    style: CanvasBackdropStyle,
    baseColor: Color,
    wash1: Color,
    wash2: Color,
    wash3: Color,
) : CanvasBackdropRenderer {

    private val builder = RuntimeShaderBuilder(EFFECT)
    private val paint = Paint().apply { isDither = true }
    private val modeFlag = if (style == CanvasBackdropStyle.MESH_GRADIENT) 1f else 0f

    private val bgR = baseColor.red
    private val bgG = baseColor.green
    private val bgB = baseColor.blue

    private val w1R = wash1.red
    private val w1G = wash1.green
    private val w1B = wash1.blue

    private val w2R = wash2.red
    private val w2G = wash2.green
    private val w2B = wash2.blue

    private val w3R = wash3.red
    private val w3G = wash3.green
    private val w3B = wash3.blue

    override fun draw(drawScope: DrawScope) {
        val width = drawScope.size.width
        val height = drawScope.size.height
        builder.uniform("uResolution", width, height)
        builder.uniform("uBgColor", bgR, bgG, bgB, 1f)
        builder.uniform("uWash1", w1R, w1G, w1B, modeFlag)
        builder.uniform("uWash2", w2R, w2G, w2B, DITHER_AMP)
        builder.uniform("uWash3", w3R, w3G, w3B, 1f)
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
                uniform float4 uWash1;
                uniform float4 uWash2;
                uniform float4 uWash3;

                float smoothLobe(float2 uv, float2 center, float2 radius) {
                    float2 d = (uv - center) / radius;
                    float dist = length(d);
                    if (dist >= 1.0) return 0.0;
                    float k = 1.0 - dist;
                    float s = k * k * (3.0 - 2.0 * k);
                    return s * s;
                }

                float3 screenBlend(float3 baseCol, float3 lobeCol, float alpha) {
                    float3 src = lobeCol * clamp(alpha, 0.0, 1.0);
                    return src + baseCol * (1.0 - src);
                }

                half4 main(float2 fragCoord) {
                    float2 uv = fragCoord / max(uResolution, float2(1.0, 1.0));
                    float isPortrait = uResolution.y > uResolution.x ? 1.0 : 0.0;
                    float3 col = uBgColor.rgb;

                    if (uWash1.a > 0.5) {
                        float2 cTeal = mix(float2(0.18, 0.72), float2(0.14, 0.78), isPortrait);
                        float2 rTeal = mix(float2(0.68, 0.64), float2(1.10, 0.56), isPortrait);

                        float2 cRose = mix(float2(0.56, 0.84), float2(0.58, 0.62), isPortrait);
                        float2 rRose = mix(float2(0.62, 0.58), float2(1.05, 0.54), isPortrait);

                        float2 cBlue = mix(float2(0.86, 0.34), float2(0.88, 0.24), isPortrait);
                        float2 rBlue = mix(float2(0.66, 0.68), float2(1.12, 0.58), isPortrait);

                        float2 cUpperTeal = mix(float2(0.28, 0.16), float2(0.18, 0.22), isPortrait);
                        float2 rUpperTeal = mix(float2(0.58, 0.52), float2(0.95, 0.46), isPortrait);

                        col = screenBlend(col, uWash1.rgb, 0.28 * smoothLobe(uv, cTeal, rTeal));
                        col = screenBlend(col, uWash2.rgb, 0.23 * smoothLobe(uv, cRose, rRose));
                        col = screenBlend(col, uWash3.rgb, 0.28 * smoothLobe(uv, cBlue, rBlue));
                        col = screenBlend(col, uWash1.rgb, 0.12 * smoothLobe(uv, cUpperTeal, rUpperTeal));
                    } else {
                        float2 cPrimary = mix(float2(0.16, 0.14), float2(0.22, 0.12), isPortrait);
                        float2 rPrimary = mix(float2(0.76, 0.72), float2(1.15, 0.62), isPortrait);

                        float2 cSecondary = mix(float2(0.84, 0.88), float2(0.82, 0.84), isPortrait);
                        float2 rSecondary = mix(float2(0.72, 0.72), float2(1.12, 0.64), isPortrait);

                        col = screenBlend(col, uWash1.rgb, 0.14 * smoothLobe(uv, cPrimary, rPrimary));
                        col = screenBlend(col, uWash2.rgb, 0.12 * smoothLobe(uv, cSecondary, rSecondary));
                    }

                    float n1 = fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453);
                    float n2 = fract(sin(dot(fragCoord + float2(1.7, 3.1), float2(39.346, 11.135))) * 43758.5453);
                    float dither = (n1 + n2 - 1.0) * uWash2.a;
                    col = clamp(col + dither, 0.0, 1.0);

                    return half4(half3(col), 1.0);
                }
                """.trimIndent(),
            )
        }
    }
}
