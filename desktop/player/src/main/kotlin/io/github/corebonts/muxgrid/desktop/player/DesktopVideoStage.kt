package io.github.corebonts.muxgrid.desktop.player

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.ComposeDialog
import androidx.compose.ui.awt.SwingDialog
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntSize
import com.sun.jna.Native
import com.sun.jna.Platform
import io.github.corebonts.muxgrid.core.player.PlaybackEngine
import java.awt.Canvas
import java.awt.Dialog
import java.awt.Rectangle
import java.awt.Window
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.awt.event.HierarchyBoundsAdapter
import java.awt.event.HierarchyEvent
import java.awt.event.HierarchyListener
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import javax.swing.WindowConstants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import java.awt.Color as AwtColor

/**
 * libmpv creates a native child window inside the Canvas. Keep an owned Compose window above it
 * for the entire video session so the HUD and its input share one window through visibility changes.
 */
@Composable
@OptIn(ExperimentalComposeUiApi::class)
fun DesktopVideoStage(
    playbackEngine: PlaybackEngine,
    ownerWindow: Window,
    showVideo: Boolean,
    modifier: Modifier,
    controlsModifier: Modifier,
    onPointerMove: () -> Unit,
    onPointerClick: () -> Unit,
    onPointerDoubleClick: () -> Unit,
    onPlayerKeyEvent: (KeyEvent) -> Boolean,
    onWindowKeyEvent: (KeyEvent) -> Boolean,
    overlayContent: @Composable BoxScope.() -> Unit,
) {
    val currentOnClick by rememberUpdatedState(onPointerClick)
    val currentOnDoubleClick by rememberUpdatedState(onPointerDoubleClick)
    val controlsInput = Modifier
        .fillMaxSize()
        .onPointerEvent(PointerEventType.Enter) { onPointerMove() }
        .onPointerEvent(PointerEventType.Move) { onPointerMove() }
        .pointerInput(Unit) {
            detectTapGestures(
                onTap = { currentOnClick() },
                onDoubleTap = { currentOnDoubleClick() },
            )
        }

    Box(modifier = modifier) {
        if (showVideo && Platform.isLinux() && playbackEngine is DesktopMpvPlaybackEngine) {
            RenderedVideo(playbackEngine)
            Box(
                modifier = controlsInput.onPreviewKeyEvent(onPlayerKeyEvent).then(controlsModifier),
                content = overlayContent,
            )
        } else if (showVideo) {
            EmbeddedVideo(
                host = playbackEngine as? DesktopWindowHost,
                ownerWindow = ownerWindow,
                onKeyEvent = { onWindowKeyEvent(it) || onPlayerKeyEvent(it) },
            ) {
                Box(
                    // Windows sends pointer hits through fully transparent layered-window pixels.
                    modifier = controlsInput.background(Color(0x02000000)).then(controlsModifier),
                    content = overlayContent,
                )
            }
        } else {
            Box(
                modifier = controlsInput.onPreviewKeyEvent(onPlayerKeyEvent).then(controlsModifier),
                content = overlayContent,
            )
        }
    }
}

@Composable
private fun RenderedVideo(engine: DesktopMpvPlaybackEngine) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    var frame by remember(engine) { mutableStateOf<ImageBitmap?>(null) }
    DisposableEffect(engine) {
        engine.attachRenderedVideo()
        onDispose { engine.detachRenderedVideo() }
    }
    LaunchedEffect(engine, size) {
        if (size.width == 0 || size.height == 0) return@LaunchedEffect
        // Bound the software scaler and the amount of pixel data copied to the UI each frame.
        val scale = minOf(1.0, 1280.0 / size.width, 720.0 / size.height)
        val width = (size.width * scale).roundToInt().coerceAtLeast(1)
        val height = (size.height * scale).roundToInt().coerceAtLeast(1)
        while (true) {
            withFrameNanos { }
            val next = withContext(Dispatchers.Default) { engine.renderFrame(width, height) }
            if (next != null) frame = next
        }
    }
    Box(Modifier.fillMaxSize().background(Color.Black).onSizeChanged { size = it }) {
        frame?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
    }
}

@Composable
private fun EmbeddedVideo(
    host: DesktopWindowHost?,
    ownerWindow: Window,
    onKeyEvent: (KeyEvent) -> Boolean,
    content: @Composable () -> Unit,
) {
    val canvas = remember(host) { MpvVideoCanvas(host) }
    var screenBounds by remember(canvas) { mutableStateOf<Rectangle?>(null) }

    fun updateBounds() {
        if (canvas.isShowing && canvas.width > 0 && canvas.height > 0) {
            val location = canvas.locationOnScreen
            screenBounds = Rectangle(location.x, location.y, canvas.width, canvas.height)
            canvas.attachPlayer()
        }
    }

    DisposableEffect(canvas) {
        val componentListener = object : ComponentAdapter() {
            override fun componentMoved(e: ComponentEvent) = updateBounds()
            override fun componentResized(e: ComponentEvent) = updateBounds()
            override fun componentShown(e: ComponentEvent) = updateBounds()
        }
        val hierarchyBoundsListener = object : HierarchyBoundsAdapter() {
            override fun ancestorMoved(e: HierarchyEvent) = updateBounds()
            override fun ancestorResized(e: HierarchyEvent) = updateBounds()
        }
        val hierarchyListener = HierarchyListener { event ->
            if (event.changeFlags and HierarchyEvent.SHOWING_CHANGED.toLong() != 0L) updateBounds()
        }
        canvas.addComponentListener(componentListener)
        canvas.addHierarchyBoundsListener(hierarchyBoundsListener)
        canvas.addHierarchyListener(hierarchyListener)
        updateBounds()
        onDispose {
            canvas.removeComponentListener(componentListener)
            canvas.removeHierarchyBoundsListener(hierarchyBoundsListener)
            canvas.removeHierarchyListener(hierarchyListener)
        }
    }

    SwingPanel(
        factory = { canvas },
        modifier = Modifier.fillMaxSize().background(Color.Black).onGloballyPositioned { updateBounds() },
    )

    val bounds = screenBounds
    SwingDialog(
        visible = bounds != null,
        onPreviewKeyEvent = onKeyEvent,
        create = {
            ComposeDialog(owner = ownerWindow, modalityType = Dialog.ModalityType.MODELESS).apply {
                isUndecorated = true
                isTransparent = true
                bounds?.let { this.bounds = it }
                isResizable = false
                isAutoRequestFocus = ownerWindow.isFocused
                defaultCloseOperation = WindowConstants.DO_NOTHING_ON_CLOSE
                addWindowListener(object : WindowAdapter() {
                    override fun windowClosing(e: WindowEvent) {
                        ownerWindow.dispatchEvent(WindowEvent(ownerWindow, WindowEvent.WINDOW_CLOSING))
                    }
                })
            }
        },
        dispose = { it.dispose() },
        update = { if (bounds != null && it.bounds != bounds) it.bounds = bounds },
    ) {
        content()
    }
}

private class MpvVideoCanvas(private val host: DesktopWindowHost?) : Canvas() {
    private var attached = false

    init {
        background = AwtColor.BLACK
        isFocusable = false
    }

    override fun addNotify() {
        // SwingPanel clears the Compose layer here, exposing its Swing wrapper before video fills it.
        parent.background = AwtColor.BLACK
        super.addNotify()
    }

    fun attachPlayer() {
        if (attached || host == null) return
        val wid = runCatching { Native.getComponentID(this) }.getOrDefault(0L)
        if (wid == 0L) return
        host.attachWindowId(wid)
        attached = true
    }

    override fun removeNotify() {
        if (attached) {
            host?.detachWindowId()
            attached = false
        }
        super.removeNotify()
    }
}
