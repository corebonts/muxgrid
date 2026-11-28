package io.github.corebonts.muxgrid.feature.tv

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEvent
import io.github.corebonts.muxgrid.core.designsystem.DebugEnvironmentSnapshot
import io.github.corebonts.muxgrid.core.model.AppBuildInfo
import io.github.corebonts.muxgrid.core.model.ConnectionState
import io.github.corebonts.muxgrid.core.model.HwDecPreset
import io.github.corebonts.muxgrid.core.model.ServerDiagnosticsReport
import io.github.corebonts.muxgrid.core.model.ThemeMode
import io.github.corebonts.muxgrid.core.model.TimeshiftWindow
import io.github.corebonts.muxgrid.core.player.PlaybackEngine

internal enum class TvKeyAction {
    CONFIRM,
    BACK,
    HARD_EXIT,
    DPAD_LEFT,
    DPAD_RIGHT,
    DPAD_UP,
    DPAD_DOWN,
    CHANNEL_UP,
    CHANNEL_DOWN,
    PLAY_PAUSE,
    REWIND,
    FAST_FORWARD,
    TOGGLE_FULLSCREEN,
    TOGGLE_TRACKS,
    TOGGLE_INFO,
    TAB_1,
    TAB_2,
    TAB_3,
    TAB_4,
    SEARCH,
}

@Stable
internal interface TvLanguageController {
    val currentTag: String
    fun setLanguageTag(tag: String)
}

internal expect fun platformUptimeMs(): Long

internal expect fun platformElapsedRealtimeMs(): Long

internal expect fun platformIsDesktop(): Boolean

internal expect fun platformKeyEventDownTimeMs(keyEvent: KeyEvent): Long

internal expect fun platformKeyEventRepeatCount(keyEvent: KeyEvent): Int

internal expect fun platformKeyAction(keyEvent: KeyEvent): TvKeyAction?

internal expect fun platformIsDialogConfirmKey(keyEvent: KeyEvent): Boolean

@Composable
internal expect fun rememberPlatformUiActive(): Boolean

@Composable
internal expect fun OnPlatformBackgrounded(onBackground: () -> Unit)

@Composable
internal expect fun rememberTvLanguageController(): TvLanguageController

@Composable
internal expect fun rememberTvDebugSnapshotCollector(): suspend (
    appInfo: AppBuildInfo,
    connectionState: ConnectionState,
    hwDecPreset: HwDecPreset,
    timeshiftWindow: TimeshiftWindow,
    themeMode: ThemeMode,
    serverDiagnostics: ServerDiagnosticsReport?,
) -> DebugEnvironmentSnapshot

@Composable
internal expect fun rememberTvToastNotifier(): (String) -> Unit

@Composable
internal expect fun PlatformPlayerStage(
    playbackEngine: PlaybackEngine,
    showVideo: Boolean,
    modifier: Modifier = Modifier,
    controlsModifier: Modifier = Modifier,
    onPointerMove: () -> Unit = {},
    onPointerClick: () -> Unit = {},
    onPointerDoubleClick: () -> Unit = {},
    onPlayerKeyEvent: (KeyEvent) -> Boolean = { false },
    overlayContent: @Composable BoxScope.() -> Unit,
)
