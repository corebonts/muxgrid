package io.github.corebonts.muxgrid.core.player

import io.github.corebonts.muxgrid.core.model.Channel
import io.github.corebonts.muxgrid.core.model.DvrEntry
import io.github.corebonts.muxgrid.core.model.DvrState
import io.github.corebonts.muxgrid.core.model.GrowingDvrFile
import io.github.corebonts.muxgrid.core.model.HwDecPreset
import io.github.corebonts.muxgrid.core.model.PlaybackStatus
import io.github.corebonts.muxgrid.core.model.StreamTicket
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Path
import java.util.concurrent.CopyOnWriteArrayList

class BaseMpvPlaybackEngineTest {

    private class FakeMpvClient : MpvNativeClient {
        override var isInitialized: Boolean = true
        val commands = CopyOnWriteArrayList<List<String>>()
        val properties = HashMap<String, Any?>()
        var listener: MpvEventListener? = null
        var closed = false

        override fun setOptionString(name: String, value: String): Int = 0
        override fun setPropertyString(name: String, value: String): Int {
            properties[name] = value
            return 0
        }
        override fun setPropertyBoolean(name: String, value: Boolean): Int {
            properties[name] = value
            return 0
        }
        override fun setPropertyInt(name: String, value: Int): Int {
            properties[name] = value.toLong()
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
        override fun getPropertyLong(name: String): Long? = properties[name] as? Long
        override fun getPropertyDouble(name: String): Double? = properties[name] as? Double
        override fun getPropertyNode(name: String): MpvNodeValue? = null
        override fun observeProperty(name: String, format: MpvFormat) = Unit
        override fun command(vararg args: String): Int {
            commands.add(args.toList())
            return 0
        }
        override fun setEventListener(listener: MpvEventListener?) {
            this.listener = listener
        }
        override fun close() {
            closed = true
            isInitialized = false
        }
    }

    private class FakeAdapter(
        root: File,
        private val client: FakeMpvClient,
    ) : MpvPlatformAdapter {
        override val cacheDir: File = File(root, "cache")
        override val configDir: File = File(root, "config")
        var validTarget = true

        override fun createClient(): MpvNativeClient = client
        override fun configureInitialOptions(client: MpvNativeClient) = Unit
        override fun applyHwDecPreset(client: MpvNativeClient, preset: HwDecPreset) {
            client.setPropertyString("hwdec", preset.name)
        }
        override fun hasValidVideoTarget(): Boolean = validTarget
        override fun attachVideoOutput(client: MpvNativeClient) = Unit
        override fun detachVideoOutput(client: MpvNativeClient) = Unit
        override fun clearVideoTargetOnDestroy() {
            validTarget = false
        }
    }

    private fun buildSyntheticMkvBytes(clusterTimesMs: List<Long>): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte(), 0x84.toByte(), 0x01, 0x02, 0x03, 0x04))
        out.write(byteArrayOf(0x2A, 0xD7.toByte(), 0xB1.toByte(), 0x83.toByte(), 0x0F, 0x42, 0x40))
        out.write(ByteArray(32) { 0x55 })
        for (ts in clusterTimesMs) {
            out.write(
                byteArrayOf(
                    0x1F, 0x43, 0xB6.toByte(), 0x75,
                    0x01, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(),
                    0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(),
                ),
            )
            out.write(0xE7)
            out.write(0x84)
            out.write(((ts ushr 24) and 0xFF).toInt())
            out.write(((ts ushr 16) and 0xFF).toInt())
            out.write(((ts ushr 8) and 0xFF).toInt())
            out.write((ts and 0xFF).toInt())
            out.write(0xA3)
            out.write(ByteArray(4096) { 0x22 })
        }
        return out.toByteArray()
    }

    @Test
    fun `growing recording seek outside buffer triggers MKV binary search splice`(@TempDir tempDir: Path) {
        val mkvBytes = buildSyntheticMkvBytes((0..120).map { it * 1_000L })
        val fakeClient = FakeMpvClient()
        val adapter = FakeAdapter(tempDir.toFile(), fakeClient)
        val engine = BaseMpvPlaybackEngine(
            adapter = adapter,
            serverBaseUrlProvider = { "http://127.0.0.1:9981" },
            ticketProvider = { StreamTicket("stream/channel/$it", "t") },
            growingFileOpener = {
                object : GrowingDvrFile {
                    override val initialSize: Long = mkvBytes.size.toLong()
                    override suspend fun statSize(): Long = mkvBytes.size.toLong()
                    override suspend fun read(offset: Long, size: Int): ByteArray {
                        val start = offset.toInt().coerceIn(0, mkvBytes.size)
                        val end = (start + size).coerceIn(start, mkvBytes.size)
                        return mkvBytes.copyOfRange(start, end)
                    }
                    override fun close() = Unit
                }
            },
            nowEpochSecProvider = { 1_200L },
            conflictFinder = { null },
        )

        try {
            val dvr = DvrEntry(
                id = 55L,
                channelId = 1L,
                startEpochSec = 1_000L,
                stopEpochSec = 2_000L,
                title = "Live Show",
                state = DvrState.RECORDING,
            )
            val channel = Channel(id = 1L, number = 1, name = "One")
            engine.playDvrEntry(dvr, channel, HwDecPreset.MEDIACODEC_COPY_BWDIF, startPositionSec = 0L)

            val deadlineLoad = System.currentTimeMillis() + 3_000L
            while (fakeClient.commands.none { it.firstOrNull() == "loadfile" } && System.currentTimeMillis() < deadlineLoad) {
                Thread.sleep(10)
            }
            assertTrue(fakeClient.commands.any { it.firstOrNull() == "loadfile" })
            fakeClient.listener?.onEvent(MpvEventId.START_FILE, null)
            fakeClient.listener?.onEvent(MpvEventId.FILE_LOADED, null)
            val deadlinePlaying = System.currentTimeMillis() + 3_000L
            while (engine.state.value.status != PlaybackStatus.PLAYING && System.currentTimeMillis() < deadlinePlaying) {
                Thread.sleep(10)
            }
            assertEquals(PlaybackStatus.PLAYING, engine.state.value.status, "Expected PLAYING after FILE_LOADED")
            fakeClient.listener?.onPropertyChanged("time-pos", 2.0)
            assertEquals(2_000L, engine.state.value.positionMs, "Expected time-pos update to 2000ms")
            fakeClient.commands.clear()

            engine.seekTo(90_000L)
            val deadlineSeek = System.currentTimeMillis() + 3_000L
            while (fakeClient.commands.none { it.firstOrNull() == "loadfile" && it.getOrNull(2) == "replace" } &&
                System.currentTimeMillis() < deadlineSeek
            ) {
                Thread.sleep(10)
            }
            val replaceCmd = fakeClient.commands.firstOrNull { it.firstOrNull() == "loadfile" && it.getOrNull(2) == "replace" }
            assertTrue(
                replaceCmd != null,
                "Expected spliced loadfile replace command, got ${fakeClient.commands}, state=${engine.state.value}",
            )
            assertTrue(replaceCmd!![1].contains("spliceOffset="), "Expected spliceOffset query param in ${replaceCmd[1]}")
            assertFalse(replaceCmd[1].contains("spliceOffset=0"), "Expected non-zero spliceOffset in ${replaceCmd[1]}")
            assertEquals(PlaybackStatus.BUFFERING, engine.state.value.status)
            assertTrue(engine.state.value.isSeeking)
        } finally {
            engine.destroy()
        }
    }
}
