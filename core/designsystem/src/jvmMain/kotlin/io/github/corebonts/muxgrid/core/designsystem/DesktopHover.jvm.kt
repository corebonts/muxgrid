package io.github.corebonts.muxgrid.core.designsystem

import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.Dp

@Composable
actual fun Modifier.desktopHover(cornerRadius: Dp, enabled: Boolean): Modifier {
    if (!enabled) return this

    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val hoverColor = MuxGridColors.TextPrimary.copy(alpha = 0.18f)
    return hoverable(interactionSource)
        .pointerHoverIcon(PointerIcon.Hand)
        .drawWithContent {
            drawContent()
            if (hovered) {
                drawRoundRect(hoverColor, cornerRadius = CornerRadius(cornerRadius.toPx()))
            }
        }
}
