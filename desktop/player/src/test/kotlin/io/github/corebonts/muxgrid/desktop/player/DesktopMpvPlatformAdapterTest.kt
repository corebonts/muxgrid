package io.github.corebonts.muxgrid.desktop.player

import io.github.corebonts.muxgrid.core.model.HwDecPreset
import io.github.corebonts.muxgrid.core.model.StreamTicket
import io.github.corebonts.muxgrid.core.player.MpvEventId
import io.github.corebonts.muxgrid.core.player.MpvEventListener
import io.github.corebonts.muxgrid.core.player.MpvFormat
import io.github.corebonts.muxgrid.core.player.MpvNativeClient
import io.github.corebonts.muxgrid.core.player.MpvNodeValue
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DesktopMpvPlatformAdapterTest {

    private class FakeMpvClient : MpvNativeClient {
        val options = linkedMapOf<String, String>()
        val properties = linkedMapOf<String, Any>()
        val commands = mutableListOf<List<String>>()
        override val isInitialized: Boolean = true

        override fun setOptionString(name: String, value: String): Int {
            options[name] = value
            return 0
        }

        override fun setPropertyString(name: String, value: String): Int {
            properties[name] = value
            return 0
        }

        override fun setPropertyBoolean(name: String, value: Boolean): Int {
            properties[name] = value
            return 0
        }

        override fun setPropertyInt(name: String, value: Int): Int {
            properties[name] = value
            return 0
        }

        override fun setPropertyLong(name: String, value: Long): Int {
            properties[name] = value
            return 0
        }

        override fun setPropertyDouble(name: String, value: Double): Int {
            properties[name] = value
            return 0
        }

        override fun getPropertyString(name: String): String? = properties[name] as? String
        override fun getPropertyBoolean(name: String): Boolean? = properties[name] as? Boolean
        override fun getPropertyLong(name: String): Long? = (properties[name] as? Number)?.toLong()
        override fun getPropertyDouble(name: String): Double? = (properties[name] as? Number)?.toDouble()
        override fun getPropertyNode(name: String): MpvNodeValue? = null
        override fun observeProperty(name: String, format: MpvFormat) = Unit
        override fun command(vararg args: String): Int {
            commands.add(args.toList())
            return 0
        }

        override fun setEventListener(listener: MpvEventListener?) = Unit
        override fun close() = Unit
    }

    @Test
    fun `windows presets map to d3d11va and d3d11va-copy with bwdif deinterlace`(@TempDir dir: File) {
        val adapter = DesktopMpvPlatformAdapter(
            baseCacheDir = File(dir, "cache"),
            baseConfigDir = File(dir, "config"),
            osFamily = DesktopOsFamily.WINDOWS,
            clientFactory = { FakeMpvClient() },
            sleepGuard = null,
        )
        val client = FakeMpvClient()
        adapter.configureInitialOptions(client)
        assertEquals("gpu", client.options["vo"])
        assertEquals("d3d11", client.options["gpu-api"])

        adapter.applyHwDecPreset(client, HwDecPreset.MEDIACODEC_COPY_BWDIF)
        assertEquals("d3d11va-copy", client.properties["hwdec"])
        assertEquals("yes", client.properties["deinterlace"])

        adapter.applyHwDecPreset(client, HwDecPreset.MEDIACODEC_ZERO_COPY)
        assertEquals("d3d11va", client.properties["hwdec"])
        assertEquals("no", client.properties["deinterlace"])
    }

    @Test
    fun `linux selects the embedded rendering API`() {
        val options = DesktopMpvPlatformAdapter.preInitOptions(DesktopOsFamily.LINUX).toMap()
        assertEquals("libmpv", options["vo"])
    }

    @Test
    fun `linux presets map to auto-safe and auto-copy`(@TempDir dir: File) {
        val adapter = DesktopMpvPlatformAdapter(
            baseCacheDir = File(dir, "cache"),
            baseConfigDir = File(dir, "config"),
            osFamily = DesktopOsFamily.LINUX,
            clientFactory = { FakeMpvClient() },
            sleepGuard = null,
        )
        val client = FakeMpvClient()
        adapter.applyHwDecPreset(client, HwDecPreset.MEDIACODEC_COPY_BWDIF)
        assertEquals("auto-copy", client.properties["hwdec"])
        assertEquals("yes", client.properties["deinterlace"])
    }

    @Test
    fun `window handle lifecycle updates adapter video target`(@TempDir dir: File) {
        val adapter = DesktopMpvPlatformAdapter(
            baseCacheDir = File(dir, "cache"),
            baseConfigDir = File(dir, "config"),
            osFamily = DesktopOsFamily.LINUX,
            clientFactory = { FakeMpvClient() },
            sleepGuard = null,
        )
        val client = FakeMpvClient()
        assertFalse(adapter.hasValidVideoTarget())
        adapter.setWindowId(client, 123456L)
        assertTrue(adapter.hasValidVideoTarget())
        adapter.attachVideoOutput(client)
        assertEquals(123456L, client.properties["wid"])
        adapter.clearWindowId(client)
        assertFalse(adapter.hasValidVideoTarget())
        assertEquals(0L, client.properties["wid"])
    }

    @Test
    fun `mapEventId preserves end file and playback restart mapping`() {
        assertEquals(MpvEventId.END_FILE, DesktopMpvClient.mapEventId(MpvNativeEventId.END_FILE))
        assertEquals(MpvEventId.PLAYBACK_RESTART, DesktopMpvClient.mapEventId(MpvNativeEventId.PLAYBACK_RESTART))
        assertEquals(MpvEventId.FILE_LOADED, DesktopMpvClient.mapEventId(MpvNativeEventId.FILE_LOADED))
    }

    @Test
    fun `desktop engine constructs cleanly and attaches window id`(@TempDir dir: File) {
        val fakeClient = FakeMpvClient()
        val engine = DesktopMpvPlaybackEngine(
            cacheDir = File(dir, "cache"),
            configDir = File(dir, "config"),
            serverBaseUrlProvider = { "http://127.0.0.1:9981" },
            ticketProvider = { StreamTicket(path = "/stream/channel/1", ticket = "test-ticket") },
            conflictFinder = { null },
            clientFactory = { fakeClient },
        )
        engine.attachWindowId(4242L)
        engine.detachWindowId()
        engine.destroy()
    }
}
