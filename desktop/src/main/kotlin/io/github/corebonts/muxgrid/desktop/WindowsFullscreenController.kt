package io.github.corebonts.muxgrid.desktop

import com.sun.jna.Native
import com.sun.jna.Platform
import com.sun.jna.Pointer
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.platform.win32.WinUser
import java.awt.Window

/**
 * Toggles true borderless fullscreen on Windows by stripping the Win32 frame styles and sizing
 * the existing AWT window to its current monitor's full bounds.
 *
 * OpenJDK's `Win32GraphicsDevice.setFullScreenWindow` leaves native title-bar and border styles
 * intact on decorated `JFrame` instances (`ComposeWindow`), producing a "half-fullscreen" window
 * with the Windows frame still visible. Modifying the Win32 styles in place avoids disposing or
 * recreating `ComposeWindow` (which would disrupt the embedded libmpv canvas and overlay dialog).
 */
internal class WindowsFullscreenController {
    private data class SavedWindowState(
        val style: Int,
        val exStyle: Int,
        val placement: WinUser.WINDOWPLACEMENT,
    )

    private var savedState: SavedWindowState? = null

    val isActive: Boolean
        get() = savedState != null

    fun enter(window: Window): Boolean {
        if (!Platform.isWindows() || !window.isDisplayable) return false
        if (savedState != null) return true

        val hwnd = window.hwndOrNull() ?: return false
        val user32 = User32.INSTANCE

        val placement = WinUser.WINDOWPLACEMENT().apply { length = size() }
        if (!user32.GetWindowPlacement(hwnd, placement).booleanValue()) return false

        val style = user32.GetWindowLong(hwnd, WinUser.GWL_STYLE)
        val exStyle = user32.GetWindowLong(hwnd, WinUser.GWL_EXSTYLE)

        val monitor = user32.MonitorFromWindow(hwnd, WinUser.MONITOR_DEFAULTTONEAREST) ?: return false
        val monitorInfo = WinUser.MONITORINFO().apply { cbSize = size() }
        if (!user32.GetMonitorInfo(monitor, monitorInfo).booleanValue()) return false

        savedState = SavedWindowState(
            style = style,
            exStyle = exStyle,
            placement = placement,
        )

        val rect = monitorInfo.rcMonitor
        val width = rect.right - rect.left
        val height = rect.bottom - rect.top

        user32.SetWindowLong(hwnd, WinUser.GWL_STYLE, stripFullscreenFrameStyles(style))
        user32.SetWindowLong(hwnd, WinUser.GWL_EXSTYLE, stripFullscreenExStyles(exStyle))
        user32.SetWindowPos(
            hwnd,
            HWND_TOP,
            rect.left,
            rect.top,
            width,
            height,
            WinUser.SWP_NOOWNERZORDER or WinUser.SWP_FRAMECHANGED or WinUser.SWP_SHOWWINDOW,
        )
        window.revalidate()
        window.repaint()
        return true
    }

    fun exit(window: Window): Boolean {
        val state = savedState ?: return false
        savedState = null

        if (!Platform.isWindows() || !window.isDisplayable) return false
        val hwnd = window.hwndOrNull() ?: return false
        val user32 = User32.INSTANCE

        user32.SetWindowLong(hwnd, WinUser.GWL_STYLE, state.style)
        user32.SetWindowLong(hwnd, WinUser.GWL_EXSTYLE, state.exStyle)
        user32.SetWindowPlacement(hwnd, state.placement)
        user32.SetWindowPos(
            hwnd,
            null,
            0,
            0,
            0,
            0,
            WinUser.SWP_NOMOVE or
                WinUser.SWP_NOSIZE or
                WinUser.SWP_NOZORDER or
                WinUser.SWP_NOOWNERZORDER or
                WinUser.SWP_FRAMECHANGED,
        )
        window.revalidate()
        window.repaint()
        return true
    }

    private fun Window.hwndOrNull(): WinDef.HWND? {
        val pointer = runCatching { Native.getWindowPointer(this) }.getOrNull() ?: return null
        return WinDef.HWND(pointer)
    }

    companion object {
        private const val WS_EX_DLGMODALFRAME = 0x00000001
        private const val WS_EX_WINDOWEDGE = 0x00000100
        private const val WS_EX_CLIENTEDGE = 0x00000200
        private const val WS_EX_STATICEDGE = 0x00020000

        private const val FRAME_STYLE_MASK =
            WinUser.WS_OVERLAPPEDWINDOW or WinUser.WS_MAXIMIZE

        private const val FRAME_EX_STYLE_MASK =
            WS_EX_DLGMODALFRAME or WS_EX_WINDOWEDGE or WS_EX_CLIENTEDGE or WS_EX_STATICEDGE

        private val HWND_TOP = WinDef.HWND(Pointer.createConstant(0L))

        internal fun stripFullscreenFrameStyles(style: Int): Int =
            style and FRAME_STYLE_MASK.inv()

        internal fun stripFullscreenExStyles(exStyle: Int): Int =
            exStyle and FRAME_EX_STYLE_MASK.inv()
    }
}
