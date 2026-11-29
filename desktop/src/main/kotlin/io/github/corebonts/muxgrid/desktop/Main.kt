package io.github.corebonts.muxgrid.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.corebonts.muxgrid.core.data.DesktopWindowPlacement
import io.github.corebonts.muxgrid.core.designsystem.DesktopBackStack
import io.github.corebonts.muxgrid.core.designsystem.LocalDesktopBackStack
import io.github.corebonts.muxgrid.core.designsystem.LocalDesktopCacheDir
import io.github.corebonts.muxgrid.core.designsystem.LocalDesktopLocaleTag
import io.github.corebonts.muxgrid.core.designsystem.LocalDesktopSetLocaleTag
import io.github.corebonts.muxgrid.core.designsystem.LocalDesktopToastSink
import io.github.corebonts.muxgrid.core.designsystem.LocalDesktopWindowActive
import io.github.corebonts.muxgrid.core.designsystem.MuxGridBorders
import io.github.corebonts.muxgrid.core.designsystem.MuxGridColors
import io.github.corebonts.muxgrid.core.designsystem.MuxGridShapes
import io.github.corebonts.muxgrid.core.designsystem.MuxGridTheme
import io.github.corebonts.muxgrid.core.player.PlaybackEngine
import io.github.corebonts.muxgrid.desktop.player.DesktopVideoStage
import io.github.corebonts.muxgrid.feature.tv.DesktopPlayerStageRenderer
import io.github.corebonts.muxgrid.feature.tv.LocalDesktopPlayerStageRenderer
import io.github.corebonts.muxgrid.feature.tv.TvRoot
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.awt.Dimension
import java.awt.EventQueue
import java.awt.KeyboardFocusManager
import java.awt.Window as AwtWindow
import java.awt.Color as AwtColor
import java.beans.PropertyChangeListener
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import kotlin.math.roundToInt

fun main() {
    val container = DesktopAppContainer()
    installCrashRecorder(container.configDir)

    val initialPlacement = runBlocking {
        runCatching { container.windowPlacement.first() }.getOrDefault(DesktopWindowPlacement())
    }

    application {
        val windowState = rememberWindowState(
            placement = when {
                initialPlacement.isFullscreen -> WindowPlacement.Fullscreen
                initialPlacement.isMaximized -> WindowPlacement.Maximized
                else -> WindowPlacement.Floating
            },
            position = if (initialPlacement.x != null && initialPlacement.y != null) {
                WindowPosition.Absolute(initialPlacement.x!!.dp, initialPlacement.y!!.dp)
            } else {
                WindowPosition.PlatformDefault
            },
            width = initialPlacement.width.coerceAtLeast(640).dp,
            height = initialPlacement.height.coerceAtLeast(360).dp,
        )

        val backStack = remember { DesktopBackStack() }

        fun toggleFullscreen() {
            windowState.placement = if (windowState.placement == WindowPlacement.Fullscreen) {
                WindowPlacement.Floating
            } else {
                WindowPlacement.Fullscreen
            }
        }

        fun handleWindowKeyEvent(event: KeyEvent): Boolean {
            if (event.type != KeyEventType.KeyDown) return false
            return when {
                event.key == Key.F11 || (event.key == Key.Enter && event.isAltPressed) -> {
                    toggleFullscreen()
                    true
                }
                event.key == Key.Escape -> backStack.dispatchBack()
                else -> false
            }
        }

        fun persistAndExit() {
            val pos = windowState.position
            val x = (pos as? WindowPosition.Absolute)?.x?.value?.roundToInt()
            val y = (pos as? WindowPosition.Absolute)?.y?.value?.roundToInt()
            runBlocking {
                runCatching {
                    container.saveWindowPlacement(
                        DesktopWindowPlacement(
                            x = x,
                            y = y,
                            width = windowState.size.width.value.roundToInt().coerceAtLeast(640),
                            height = windowState.size.height.value.roundToInt().coerceAtLeast(360),
                            isMaximized = windowState.placement == WindowPlacement.Maximized,
                            isFullscreen = windowState.placement == WindowPlacement.Fullscreen,
                        ),
                    )
                }
            }
            container.shutdown()
            exitApplication()
        }

        Window(
            onCloseRequest = ::persistAndExit,
            state = windowState,
            title = "MuxGrid (Experimental)",
            onPreviewKeyEvent = ::handleWindowKeyEvent,
        ) {
            LaunchedEffect(window) {
                window.minimumSize = Dimension(800, 480)
                window.background = AwtColor.BLACK
                window.contentPane.background = AwtColor.BLACK
                window.layeredPane.background = AwtColor.BLACK
            }

            // Persist placement changes in background without blocking the UI thread
            var lastNonMaxWidth by remember { mutableStateOf(initialPlacement.width) }
            var lastNonMaxHeight by remember { mutableStateOf(initialPlacement.height) }
            LaunchedEffect(windowState.size, windowState.position, windowState.placement) {
                if (windowState.placement == WindowPlacement.Floating) {
                    val w = windowState.size.width.value.roundToInt()
                    val h = windowState.size.height.value.roundToInt()
                    if (w >= 640 && h >= 360) {
                        lastNonMaxWidth = w
                        lastNonMaxHeight = h
                    }
                }
                delay(400)
                val pos = windowState.position
                container.saveWindowPlacement(
                    DesktopWindowPlacement(
                        x = (pos as? WindowPosition.Absolute)?.x?.value?.roundToInt(),
                        y = (pos as? WindowPosition.Absolute)?.y?.value?.roundToInt(),
                        width = lastNonMaxWidth,
                        height = lastNonMaxHeight,
                        isMaximized = windowState.placement == WindowPlacement.Maximized,
                        isFullscreen = windowState.placement == WindowPlacement.Fullscreen,
                    ),
                )
            }

            val localeTag by container.appLanguageTag.collectAsState(initial = "")
            val themeMode by container.repository.themeMode.collectAsState()
            val windowActive = rememberWindowGroupActive(window)
            var activeToast by remember { mutableStateOf<String?>(null) }
            var toastNonce by remember { mutableStateOf(0) }

            LaunchedEffect(toastNonce) {
                if (activeToast != null) {
                    delay(2_600)
                    activeToast = null
                }
            }

            val playerStageRenderer = remember(window) {
                object : DesktopPlayerStageRenderer {
                    @Composable
                    override fun RenderStage(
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
                        DesktopVideoStage(
                            playbackEngine = playbackEngine,
                            ownerWindow = window,
                            showVideo = showVideo,
                            modifier = modifier,
                            controlsModifier = controlsModifier,
                            onPointerMove = onPointerMove,
                            onPointerClick = onPointerClick,
                            onPointerDoubleClick = onPointerDoubleClick,
                            onPlayerKeyEvent = onPlayerKeyEvent,
                            onWindowKeyEvent = ::handleWindowKeyEvent,
                            overlayContent = overlayContent,
                        )
                    }
                }
            }

            CompositionLocalProvider(
                LocalDesktopLocaleTag provides localeTag,
                LocalDesktopSetLocaleTag provides { container.setAppLanguageTag(it) },
                LocalDesktopWindowActive provides windowActive,
                LocalDesktopToastSink provides { msg ->
                    activeToast = msg
                    toastNonce++
                },
                LocalDesktopBackStack provides backStack,
                LocalDesktopCacheDir provides container.cacheDir,
                LocalDesktopPlayerStageRenderer provides playerStageRenderer,
            ) {
                MuxGridTheme(themeMode = themeMode) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        TvRoot(
                            repository = container.repository,
                            playbackEngine = container.playbackEngine,
                            appInfo = DesktopBuildInfo.asAppBuildInfo(),
                            onToggleFullscreen = ::toggleFullscreen,
                        )
                        DesktopToastOverlay(
                            message = activeToast,
                            bottomPadding = 28.dp,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberWindowGroupActive(window: AwtWindow): Boolean {
    val focusManager = remember { KeyboardFocusManager.getCurrentKeyboardFocusManager() }
    fun hasFocus() = generateSequence(focusManager.focusedWindow) { it.owner }.any { it === window }
    var active by remember(window) { mutableStateOf(hasFocus()) }

    DisposableEffect(window, focusManager) {
        val listener = PropertyChangeListener {
            // A transfer to or from the owned player window can briefly leave no focused window.
            EventQueue.invokeLater { active = hasFocus() }
        }
        focusManager.addPropertyChangeListener("focusedWindow", listener)
        active = hasFocus()
        onDispose { focusManager.removePropertyChangeListener("focusedWindow", listener) }
    }
    return active
}

@Composable
private fun DesktopToastOverlay(
    message: String?,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.padding(bottom = bottomPadding),
    ) {
        Box(
            modifier = Modifier
                .clip(MuxGridShapes.Pill)
                .background(MuxGridColors.ModalSurface)
                .border(MuxGridBorders.Hairline, MuxGridColors.CardBorder, MuxGridShapes.Pill)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(
                text = message.orEmpty(),
                color = MuxGridColors.TextPrimary,
                fontSize = 13.sp,
            )
        }
    }
}

private fun installCrashRecorder(configDir: File) {
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        runCatching {
            configDir.mkdirs()
            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            File(configDir, "last_crash.txt").writeText(
                "Thread: ${thread.name}\n$sw",
                Charsets.UTF_8,
            )
        }
        previous?.uncaughtException(thread, throwable)
    }
}
