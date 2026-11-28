package io.github.corebonts.muxgrid.feature.tv

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import io.github.corebonts.muxgrid.core.designsystem.DebugEnvironmentSnapshot
import io.github.corebonts.muxgrid.core.designsystem.LocalDesktopCacheDir
import io.github.corebonts.muxgrid.core.designsystem.LocalDesktopLocaleTag
import io.github.corebonts.muxgrid.core.designsystem.LocalDesktopSetLocaleTag
import io.github.corebonts.muxgrid.core.designsystem.LocalDesktopToastSink
import io.github.corebonts.muxgrid.core.designsystem.LocalDesktopWindowActive
import io.github.corebonts.muxgrid.core.designsystem.collectDesktopDebugEnvironmentSnapshot
import io.github.corebonts.muxgrid.core.model.AppBuildInfo
import io.github.corebonts.muxgrid.core.model.ConnectionState
import io.github.corebonts.muxgrid.core.model.HwDecPreset
import io.github.corebonts.muxgrid.core.model.ServerDiagnosticsReport
import io.github.corebonts.muxgrid.core.model.ThemeMode
import io.github.corebonts.muxgrid.core.model.TimeshiftWindow
import io.github.corebonts.muxgrid.core.player.PlaybackEngine

interface DesktopPlayerStageRenderer {
    @Composable
    fun RenderStage(
        playbackEngine: PlaybackEngine,
        showVideo: Boolean,
        modifier: Modifier,
        controlsModifier: Modifier,
        onPointerMove: () -> Unit,
        onPointerClick: () -> Unit,
        onPointerDoubleClick: () -> Unit,
        onPlayerKeyEvent: (KeyEvent) -> Boolean,
        overlayContent: @Composable BoxScope.() -> Unit,
    )
}

val LocalDesktopPlayerStageRenderer = staticCompositionLocalOf<DesktopPlayerStageRenderer?> { null }

private val JVM_PROCESS_ORIGIN_NS = System.nanoTime()

internal actual fun platformUptimeMs(): Long =
    (System.nanoTime() - JVM_PROCESS_ORIGIN_NS) / 1_000_000L

internal actual fun platformElapsedRealtimeMs(): Long =
    (System.nanoTime() - JVM_PROCESS_ORIGIN_NS) / 1_000_000L

internal actual fun platformIsDesktop(): Boolean = true

internal actual fun platformKeyEventDownTimeMs(keyEvent: KeyEvent): Long =
    platformUptimeMs()

internal actual fun platformKeyEventRepeatCount(keyEvent: KeyEvent): Int = 0

internal actual fun platformKeyAction(keyEvent: KeyEvent): TvKeyAction? =
    when (keyEvent.key) {
        Key.Enter, Key.NumPadEnter -> TvKeyAction.CONFIRM
        Key.Escape, Key.Backspace -> TvKeyAction.BACK
        Key.DirectionLeft -> TvKeyAction.DPAD_LEFT
        Key.DirectionRight -> TvKeyAction.DPAD_RIGHT
        Key.DirectionUp -> TvKeyAction.DPAD_UP
        Key.DirectionDown -> TvKeyAction.DPAD_DOWN
        Key.PageUp, Key.ChannelUp -> TvKeyAction.CHANNEL_UP
        Key.PageDown, Key.ChannelDown -> TvKeyAction.CHANNEL_DOWN
        Key.Spacebar, Key.K, Key.MediaPlayPause, Key.MediaPlay, Key.MediaPause -> TvKeyAction.PLAY_PAUSE
        Key.MediaRewind, Key.J -> TvKeyAction.REWIND
        Key.MediaFastForward, Key.L -> TvKeyAction.FAST_FORWARD
        Key.F, Key.F11 -> TvKeyAction.TOGGLE_FULLSCREEN
        Key.S -> TvKeyAction.TOGGLE_TRACKS
        Key.I -> TvKeyAction.TOGGLE_INFO
        Key.One -> TvKeyAction.TAB_1
        Key.Two -> TvKeyAction.TAB_2
        Key.Three -> TvKeyAction.TAB_3
        Key.Four -> TvKeyAction.TAB_4
        Key.Slash -> TvKeyAction.SEARCH
        else -> null
    }

internal actual fun platformIsDialogConfirmKey(keyEvent: KeyEvent): Boolean =
    when (keyEvent.key) {
        Key.Enter, Key.NumPadEnter, Key.Spacebar -> true
        else -> false
    }

@Composable
internal actual fun rememberPlatformUiActive(): Boolean = LocalDesktopWindowActive.current

@Composable
internal actual fun OnPlatformBackgrounded(onBackground: () -> Unit) {
    val active = LocalDesktopWindowActive.current
    val currentOnBackground = rememberUpdatedState(onBackground)
    LaunchedEffect(active) {
        if (!active) currentOnBackground.value()
    }
}

@Composable
internal actual fun rememberTvLanguageController(): TvLanguageController {
    val current = LocalDesktopLocaleTag.current
    val setter = LocalDesktopSetLocaleTag.current
    return remember(current, setter) {
        object : TvLanguageController {
            override val currentTag: String
                get() = current

            override fun setLanguageTag(tag: String) {
                setter(tag)
            }
        }
    }
}

@Composable
internal actual fun rememberTvDebugSnapshotCollector(): suspend (
    appInfo: AppBuildInfo,
    connectionState: ConnectionState,
    hwDecPreset: HwDecPreset,
    timeshiftWindow: TimeshiftWindow,
    themeMode: ThemeMode,
    serverDiagnostics: ServerDiagnosticsReport?,
) -> DebugEnvironmentSnapshot {
    val cacheDir = LocalDesktopCacheDir.current
    return remember(cacheDir) {
        { appInfo, connectionState, hwDecPreset, timeshiftWindow, themeMode, serverDiagnostics ->
            collectDesktopDebugEnvironmentSnapshot(
                appInfo = appInfo,
                cacheDir = cacheDir,
                connectionState = connectionState,
                hwDecPreset = hwDecPreset,
                timeshiftWindow = timeshiftWindow,
                themeMode = themeMode,
                serverDiagnostics = serverDiagnostics,
            )
        }
    }
}

@Composable
internal actual fun rememberTvToastNotifier(): (String) -> Unit = LocalDesktopToastSink.current

@Composable
internal actual fun PlatformPlayerStage(
    playbackEngine: PlaybackEngine,
    showVideo: Boolean,
    modifier: Modifier,
    controlsModifier: Modifier,
    onPointerMove: () -> Unit,
    onPointerClick: () -> Unit,
    onPointerDoubleClick: () -> Unit,
    onPlayerKeyEvent: (KeyEvent) -> Boolean,
    overlayContent: @Composable BoxScope.() -> Unit,
) {
    val renderer = LocalDesktopPlayerStageRenderer.current
    if (renderer != null) {
        renderer.RenderStage(
            playbackEngine = playbackEngine,
            showVideo = showVideo,
            modifier = modifier,
            controlsModifier = controlsModifier,
            onPointerMove = onPointerMove,
            onPointerClick = onPointerClick,
            onPointerDoubleClick = onPointerDoubleClick,
            onPlayerKeyEvent = onPlayerKeyEvent,
            overlayContent = overlayContent,
        )
    } else {
        Box(modifier = modifier) {
            Box(
                modifier = Modifier.fillMaxSize().onPreviewKeyEvent(onPlayerKeyEvent).then(controlsModifier),
                content = overlayContent,
            )
        }
    }
}
