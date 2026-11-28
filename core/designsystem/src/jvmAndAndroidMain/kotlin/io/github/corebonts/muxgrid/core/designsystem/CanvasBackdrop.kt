package io.github.corebonts.muxgrid.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind

/**
 * Full-screen root canvas backdrop for the active [MuxGridPalette].
 *
 * - `CARBON` (`SOLID`): pure flat canvas fill with zero shader overhead.
 * - `AMBER` / `INDIGO` (`AMBIENT_WASH`): wide, subtle two-lobe wash over the base canvas.
 * - `AURORA` (`MESH_GRADIENT`): aspect-aware diagonal 4-lobe mesh (teal -> rose -> sapphire)
 *   rendered with cubic smoothstep falloff and 1.6/255 triangular-PDF dithering on API 33+ / SkSL,
 *   or a pre-rendered low-res bilinear-upscaled offscreen bitmap on API 28-32.
 */
@Composable
fun MuxGridCanvasBackdrop(
    isTv: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = LocalMuxGridColors.current
    val baseColor = if (isTv) palette.canvasTv else palette.canvasPhone

    if (palette.backdropStyle == CanvasBackdropStyle.SOLID) {
        Box(modifier = modifier.background(baseColor))
        return
    }

    val renderer = remember(
        palette.backdropStyle,
        baseColor,
        palette.backdropWash1,
        palette.backdropWash2,
        palette.backdropWash3,
    ) {
        createCanvasBackdropRenderer(
            style = palette.backdropStyle,
            baseColor = baseColor,
            wash1 = palette.backdropWash1,
            wash2 = palette.backdropWash2,
            wash3 = palette.backdropWash3,
        )
    }

    DisposableEffect(renderer) {
        onDispose { renderer.dispose() }
    }

    Box(
        modifier = modifier.drawBehind {
            if (size.width >= 1f && size.height >= 1f) {
                renderer.draw(this)
            }
        },
    )
}
