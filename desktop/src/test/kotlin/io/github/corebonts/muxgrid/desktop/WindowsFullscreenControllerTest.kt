package io.github.corebonts.muxgrid.desktop

import com.sun.jna.platform.win32.WinUser
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WindowsFullscreenControllerTest {

    @Test
    fun `stripFullscreenFrameStyles removes window chrome and maximize flag while preserving visibility`() {
        val decoratedMaximized =
            WinUser.WS_VISIBLE or
                WinUser.WS_CLIPSIBLINGS or
                WinUser.WS_CLIPCHILDREN or
                WinUser.WS_OVERLAPPEDWINDOW or
                WinUser.WS_MAXIMIZE

        val stripped = WindowsFullscreenController.stripFullscreenFrameStyles(decoratedMaximized)

        assertEquals(
            WinUser.WS_VISIBLE or WinUser.WS_CLIPSIBLINGS or WinUser.WS_CLIPCHILDREN,
            stripped,
        )
    }

    @Test
    fun `stripFullscreenExStyles removes edge styles while preserving unrelated extended styles`() {
        val exStyle = 0x00040000 or 0x00000100 or 0x00000200 or 0x00000001 or 0x00020000

        val stripped = WindowsFullscreenController.stripFullscreenExStyles(exStyle)

        assertEquals(0x00040000, stripped)
    }
}
