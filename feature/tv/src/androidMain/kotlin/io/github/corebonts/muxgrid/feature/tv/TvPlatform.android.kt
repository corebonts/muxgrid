package io.github.corebonts.muxgrid.feature.tv

import android.os.SystemClock
import android.view.KeyEvent as AndroidKeyEvent
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.corebonts.muxgrid.core.designsystem.AppLocaleManager
import io.github.corebonts.muxgrid.core.designsystem.DebugEnvironmentSnapshot
import io.github.corebonts.muxgrid.core.designsystem.collectDebugEnvironmentSnapshot
import io.github.corebonts.muxgrid.core.model.AppBuildInfo
import io.github.corebonts.muxgrid.core.model.ConnectionState
import io.github.corebonts.muxgrid.core.model.HwDecPreset
import io.github.corebonts.muxgrid.core.model.ServerDiagnosticsReport
import io.github.corebonts.muxgrid.core.model.ThemeMode
import io.github.corebonts.muxgrid.core.model.TimeshiftWindow
import io.github.corebonts.muxgrid.core.player.MuxGridVideoView
import io.github.corebonts.muxgrid.core.player.PlaybackEngine

internal actual fun platformUptimeMs(): Long = SystemClock.uptimeMillis()

internal actual fun platformElapsedRealtimeMs(): Long = SystemClock.elapsedRealtime()

internal actual fun platformIsDesktop(): Boolean = false

internal actual fun platformKeyEventDownTimeMs(keyEvent: KeyEvent): Long =
    keyEvent.nativeKeyEvent.downTime

internal actual fun platformKeyEventRepeatCount(keyEvent: KeyEvent): Int =
    keyEvent.nativeKeyEvent.repeatCount

internal actual fun platformKeyAction(keyEvent: KeyEvent): TvKeyAction? =
    when (keyEvent.nativeKeyEvent.keyCode) {
        AndroidKeyEvent.KEYCODE_DPAD_CENTER,
        AndroidKeyEvent.KEYCODE_ENTER,
        AndroidKeyEvent.KEYCODE_NUMPAD_ENTER,
        -> TvKeyAction.CONFIRM
        AndroidKeyEvent.KEYCODE_BACK,
        AndroidKeyEvent.KEYCODE_BUTTON_B,
        -> TvKeyAction.BACK
        AndroidKeyEvent.KEYCODE_ESCAPE -> TvKeyAction.HARD_EXIT
        AndroidKeyEvent.KEYCODE_DPAD_LEFT -> TvKeyAction.DPAD_LEFT
        AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> TvKeyAction.DPAD_RIGHT
        AndroidKeyEvent.KEYCODE_DPAD_UP -> TvKeyAction.DPAD_UP
        AndroidKeyEvent.KEYCODE_DPAD_DOWN -> TvKeyAction.DPAD_DOWN
        AndroidKeyEvent.KEYCODE_CHANNEL_UP,
        AndroidKeyEvent.KEYCODE_PAGE_UP,
        -> TvKeyAction.CHANNEL_UP
        AndroidKeyEvent.KEYCODE_CHANNEL_DOWN,
        AndroidKeyEvent.KEYCODE_PAGE_DOWN,
        -> TvKeyAction.CHANNEL_DOWN
        AndroidKeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
        AndroidKeyEvent.KEYCODE_MEDIA_PLAY,
        AndroidKeyEvent.KEYCODE_MEDIA_PAUSE,
        AndroidKeyEvent.KEYCODE_SPACE,
        AndroidKeyEvent.KEYCODE_K,
        -> TvKeyAction.PLAY_PAUSE
        AndroidKeyEvent.KEYCODE_MEDIA_REWIND -> TvKeyAction.REWIND
        AndroidKeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> TvKeyAction.FAST_FORWARD
        AndroidKeyEvent.KEYCODE_F, AndroidKeyEvent.KEYCODE_F11 -> TvKeyAction.TOGGLE_FULLSCREEN
        AndroidKeyEvent.KEYCODE_S -> TvKeyAction.TOGGLE_TRACKS
        AndroidKeyEvent.KEYCODE_I -> TvKeyAction.TOGGLE_INFO
        AndroidKeyEvent.KEYCODE_1 -> TvKeyAction.TAB_1
        AndroidKeyEvent.KEYCODE_2 -> TvKeyAction.TAB_2
        AndroidKeyEvent.KEYCODE_3 -> TvKeyAction.TAB_3
        AndroidKeyEvent.KEYCODE_4 -> TvKeyAction.TAB_4
        AndroidKeyEvent.KEYCODE_SLASH -> TvKeyAction.SEARCH
        else -> null
    }

internal actual fun platformIsDialogConfirmKey(keyEvent: KeyEvent): Boolean =
    when (keyEvent.nativeKeyEvent.keyCode) {
        AndroidKeyEvent.KEYCODE_DPAD_CENTER,
        AndroidKeyEvent.KEYCODE_ENTER,
        AndroidKeyEvent.KEYCODE_NUMPAD_ENTER,
        AndroidKeyEvent.KEYCODE_SPACE,
        AndroidKeyEvent.KEYCODE_BUTTON_A,
        -> true
        else -> false
    }

@Composable
internal actual fun rememberPlatformUiActive(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsState()
    return lifecycleState.isAtLeast(Lifecycle.State.STARTED)
}

@Composable
internal actual fun OnPlatformBackgrounded(onBackground: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnBackground by rememberUpdatedState(onBackground)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                currentOnBackground()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}

@Composable
internal actual fun rememberTvLanguageController(): TvLanguageController {
    val context = LocalContext.current
    return remember(context) {
        object : TvLanguageController {
            override val currentTag: String
                get() = AppLocaleManager.currentLanguageTag(context)

            override fun setLanguageTag(tag: String) {
                AppLocaleManager.setLanguageTag(context, tag)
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
    val context = LocalContext.current.applicationContext
    return remember(context) {
        { appInfo, connectionState, hwDecPreset, timeshiftWindow, themeMode, serverDiagnostics ->
            collectDebugEnvironmentSnapshot(
                context = context,
                appInfo = appInfo,
                isTv = true,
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
internal actual fun rememberTvToastNotifier(): (String) -> Unit {
    val context = LocalContext.current
    return remember(context) {
        { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() }
    }
}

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
    Box(modifier = modifier.onPreviewKeyEvent(onPlayerKeyEvent).then(controlsModifier)) {
        if (showVideo) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx -> MuxGridVideoView(ctx, playbackEngine) },
            )
        }
        Box(modifier = Modifier.fillMaxSize(), content = overlayContent)
    }
}
