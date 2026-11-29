package io.github.corebonts.muxgrid.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp

fun interface MuxStringResolver {
    fun get(id: MuxStringId): String
}

@Composable
expect fun Modifier.desktopHover(cornerRadius: Dp, enabled: Boolean = true): Modifier

@Composable
expect fun rememberMuxStringResolver(): MuxStringResolver

@Composable
expect fun PlatformBackHandler(
    enabled: Boolean = true,
    onBack: () -> Unit,
)

@Composable
expect fun rememberClipboardCopier(): (label: String, text: String, toastMessage: String?) -> Unit

@Composable
expect fun defaultDetailModalSplitLayout(): Boolean

@Composable
expect fun LaunchedEffectWhileActive(
    key1: Any?,
    key2: Any?,
    block: suspend () -> Unit,
)

internal interface CanvasBackdropRenderer {
    fun draw(drawScope: DrawScope)
    fun dispose()
}

internal expect fun createCanvasBackdropRenderer(
    style: CanvasBackdropStyle,
    baseColor: Color,
    wash1: Color,
    wash2: Color,
    wash3: Color,
): CanvasBackdropRenderer

internal interface GlowRenderer {
    fun draw(drawScope: DrawScope, engine: AmbientRadioGlowEngine)
    fun dispose()
}

internal expect fun createGlowRenderer(
    backgroundColor: Color,
    lobeColors: List<Color>,
    rimBottomColor: Color,
    rimTopColor: Color,
): GlowRenderer
