package io.github.corebonts.muxgrid.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import io.github.corebonts.muxgrid.core.model.AudioLevels
import io.github.corebonts.muxgrid.core.model.PlaybackStatus

private const val ACTIVE_FRAME_INTERVAL_NS = 33_333_333L // ~30 fps
private const val CALM_FRAME_INTERVAL_NS = 66_666_666L   // ~15 fps once paused & settled

/**
 * Low-overhead, bottom-anchored ambient audio glow inheriting the active theme's `radioGlow1..3`
 * palette tokens.
 *
 * Uses a single-pass AGSL [RuntimeShader] on API 33+ (and SkSL on Desktop), or a pre-allocated
 * 160x90 bilinear-upscaled offscreen buffer on API 28–32, running strictly in Compose's draw
 * phase with zero recompositions and zero per-frame heap allocations.
 */
@Composable
fun AmbientRadioGlow(
    audioLevelsProvider: () -> AudioLevels,
    playbackStatus: PlaybackStatus,
    isPaused: Boolean,
    modifier: Modifier = Modifier,
    reactivity: Float = 1.0f,
    glowHeight: Float = 0.55f,
    amberWarmth: Float = 0.75f,
    smoothness: Float = 0.94f,
    backgroundColor: Color = DefaultBackdropColor,
    glowColor1: Color = MuxGridColors.RadioGlow1,
    glowColor2: Color = MuxGridColors.RadioGlow2,
    glowColor3: Color = MuxGridColors.RadioGlow3,
) {
    val engine = remember(reactivity, glowHeight, amberWarmth, smoothness) {
        AmbientRadioGlowEngine(
            reactivity = reactivity,
            glowHeight = glowHeight,
            amberWarmth = amberWarmth,
            smoothness = smoothness,
        ).apply {
            step(0f, audioLevelsProvider(), playbackStatus, isPaused)
        }
    }

    val lobeColors = remember(glowColor1, glowColor2, glowColor3) {
        buildThemedLobeColors(glowColor1, glowColor2, glowColor3)
    }

    val renderer = remember(backgroundColor, lobeColors) {
        createGlowRenderer(
            backgroundColor = backgroundColor,
            lobeColors = lobeColors,
            rimBottomColor = glowColor1,
            rimTopColor = glowColor2,
        )
    }

    DisposableEffect(renderer) {
        onDispose { renderer.dispose() }
    }

    val currentLevelsProvider by rememberUpdatedState(audioLevelsProvider)
    val currentStatus by rememberUpdatedState(playbackStatus)
    val currentPaused by rememberUpdatedState(isPaused)
    val frameTick = remember { mutableLongStateOf(0L) }

    LaunchedEffectWhileActive(engine, null) {
        var lastStepNanos = 0L
        while (true) {
            withFrameNanos { nowNanos ->
                val minIntervalNs = if (engine.isSettledCalm) {
                    CALM_FRAME_INTERVAL_NS
                } else {
                    ACTIVE_FRAME_INTERVAL_NS
                }
                if (lastStepNanos == 0L || (nowNanos - lastStepNanos) >= minIntervalNs) {
                    val dtSec = if (lastStepNanos == 0L) {
                        1f / 30f
                    } else {
                        (nowNanos - lastStepNanos) / 1_000_000_000f
                    }
                    lastStepNanos = nowNanos
                    engine.step(
                        dtSec = dtSec,
                        targetLevels = currentLevelsProvider(),
                        status = currentStatus,
                        isPaused = currentPaused,
                    )
                    frameTick.longValue = nowNanos
                }
            }
        }
    }

    Box(
        modifier = modifier.drawBehind {
            // Read frameTick strictly inside drawBehind so Compose skips recomposition & layout.
            @Suppress("UNUSED_EXPRESSION")
            frameTick.longValue
            if (size.width >= 1f && size.height >= 1f) {
                renderer.draw(this, engine)
            }
        },
    )
}

private val DefaultBackdropColor = Color(0xFF040405)

private fun buildThemedLobeColors(
    glow1: Color,
    glow2: Color,
    glow3: Color,
): List<Color> {
    val deepBase0 = lerp(Color(0xFF1D1D22), glow3, 0.25f)
    val deepBase1 = lerp(Color(0xFF282628), glow2, 0.18f)
    val deepBase2 = lerp(Color(0xFF333030), glow1, 0.14f)

    // When glow3 is luminous (Aurora sapphire #2C62E0, Indigo #4C1D95), let it drive lobe 3 directly;
    // when glow3 is near-neutral charcoal (Carbon #26262E), keep lobe 3 warm via glow2.
    val lowLobe = if (glow3.luminance() > 0.04f) glow3 else lerp(glow2, glow3, 0.30f)
    val midLobe = glow2
    val highLobe = glow1
    val coreLobe = lerp(glow1, Color.White, 0.22f)

    return listOf(
        deepBase0,
        deepBase1,
        deepBase2,
        lowLobe,
        midLobe,
        highLobe,
        coreLobe,
    )
}
