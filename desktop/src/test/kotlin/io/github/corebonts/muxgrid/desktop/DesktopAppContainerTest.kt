package io.github.corebonts.muxgrid.desktop

import io.github.corebonts.muxgrid.core.data.DesktopDirectories
import io.github.corebonts.muxgrid.core.model.HwDecPreset
import io.github.corebonts.muxgrid.core.model.TimeshiftWindow
import io.github.corebonts.muxgrid.core.player.MpvEventListener
import io.github.corebonts.muxgrid.core.player.MpvFormat
import io.github.corebonts.muxgrid.core.player.MpvNativeClient
import io.github.corebonts.muxgrid.core.player.MpvNodeValue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DesktopAppContainerTest {

    private class FakeMpvClient : MpvNativeClient {
        override val isInitialized: Boolean = true
        override fun setOptionString(name: String, value: String): Int = 0
        override fun setPropertyString(name: String, value: String): Int = 0
        override fun setPropertyBoolean(name: String, value: Boolean): Int = 0
        override fun setPropertyInt(name: String, value: Int): Int = 0
        override fun setPropertyLong(name: String, value: Long): Int = 0
        override fun setPropertyDouble(name: String, value: Double): Int = 0
        override fun getPropertyString(name: String): String? = null
        override fun getPropertyBoolean(name: String): Boolean? = null
        override fun getPropertyLong(name: String): Long? = null
        override fun getPropertyDouble(name: String): Double? = null
        override fun getPropertyNode(name: String): MpvNodeValue? = null
        override fun observeProperty(name: String, format: MpvFormat) = Unit
        override fun command(vararg args: String): Int = 0
        override fun setEventListener(listener: MpvEventListener?) = Unit
        override fun close() = Unit
    }

    @Test
    fun `container initializes desktop defaults and persists locale`(@TempDir dir: File) = runBlocking {
        val container = DesktopAppContainer(
            directories = DesktopDirectories(
                configDir = File(dir, "config"),
                cacheDir = File(dir, "cache"),
            ),
            clientFactory = { FakeMpvClient() },
        )
        try {
            assertEquals(HwDecPreset.MEDIACODEC_COPY_BWDIF, container.repository.hwDecPreset.value)
            assertEquals(TimeshiftWindow.GB_2, container.repository.timeshiftWindow.value)
            assertEquals("", container.appLanguageTag.first())
            container.dataContext.setAppLanguageTag("hu")
            assertEquals("hu", container.appLanguageTag.first())
            assertEquals("desktop-experimental", DesktopBuildInfo.asAppBuildInfo().buildType)
        } finally {
            container.shutdown()
        }
    }
}
