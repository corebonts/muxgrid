package io.github.corebonts.muxgrid.core.player

import io.github.corebonts.muxgrid.core.model.Channel
import io.github.corebonts.muxgrid.core.model.DvrEntry
import io.github.corebonts.muxgrid.core.model.DvrState
import io.github.corebonts.muxgrid.core.model.GrowingDvrFile
import io.github.corebonts.muxgrid.core.model.HwDecPreset
import io.github.corebonts.muxgrid.core.model.PlaybackStatus
import io.github.corebonts.muxgrid.core.model.StreamTicket
import io.github.corebonts.muxgrid.core.model.TimeshiftWindow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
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
        @Volatile var cacheStateNode: MpvNodeValue? = null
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
        override fun getPropertyNode(name: String): MpvNodeValue? =
            if (name == "demuxer-cache-state") cacheStateNode else null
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
        private val totalRamBytes: Long? = null,
        var availableDisk: Long = 10L * 1024L * 1024L * 1024L,
    ) : MpvPlatformAdapter {
        override val cacheDir: File = File(root, "cache")
        override val configDir: File = File(root, "config")
        var validTarget = true

        override fun availableDiskBytes(dir: File): Long = availableDisk
        override fun totalSystemMemoryBytes(): Long? = totalRamBytes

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

    @Test
    fun `resolveSafeDemuxerRamPerDirBytes scales down for low-RAM TVs`() {
        val mib = 1024L * 1024L
        assertEquals(32L * mib, resolveSafeDemuxerRamPerDirBytes(2_048L * mib))
        assertEquals(32L * mib, resolveSafeDemuxerRamPerDirBytes(2_560L * mib))
        assertEquals(48L * mib, resolveSafeDemuxerRamPerDirBytes(4_096L * mib))
        assertEquals(64L * mib, resolveSafeDemuxerRamPerDirBytes(8_192L * mib))
        assertEquals(64L * mib, resolveSafeDemuxerRamPerDirBytes(null))
    }

    @Test
    fun `computeTimeshiftPauseFillRatio accounts for disk cache usage under cache-on-disk`() {
        val mib = 1024L * 1024L
        val ratio = computeTimeshiftPauseFillRatio(
            cacheOnDisk = true,
            fwBytes = 4L * mib, // small metadata size
            diskCacheBytes = 990L * mib,
            ramCapPerDirBytes = 32L * mib,
            diskBudgetTotalBytes = 1_024L * mib,
        )
        assertTrue(ratio > 0.96, "Expected disk ratio to dominate, got $ratio")

        val ramOnlyRatio = computeTimeshiftPauseFillRatio(
            cacheOnDisk = false,
            fwBytes = 16L * mib,
            diskCacheBytes = 990L * mib,
            ramCapPerDirBytes = 32L * mib,
            diskBudgetTotalBytes = 1_024L * mib,
        )
        assertEquals(0.5, ramOnlyRatio, 0.001)
    }

    @Test
    fun `shouldDisableDiskCacheOnGrowth triggers on budget reached or low storage`() {
        val mib = 1024L * 1024L
        val reserve = 512L * mib
        assertNull(
            shouldDisableDiskCacheOnGrowth(
                diskCacheBytes = 500L * mib,
                diskBudgetTotalBytes = 1_024L * mib,
                availableDiskBytes = 4_000L * mib,
                diskSafetyReserveBytes = reserve,
            ),
        )
        assertEquals(
            DiskCacheGuardTrigger.BUDGET_REACHED,
            shouldDisableDiskCacheOnGrowth(
                diskCacheBytes = 1_024L * mib,
                diskBudgetTotalBytes = 1_024L * mib,
                availableDiskBytes = 4_000L * mib,
                diskSafetyReserveBytes = reserve,
            ),
        )
        assertEquals(
            DiskCacheGuardTrigger.LOW_STORAGE,
            shouldDisableDiskCacheOnGrowth(
                diskCacheBytes = 200L * mib,
                diskBudgetTotalBytes = 1_024L * mib,
                availableDiskBytes = 500L * mib,
                diskSafetyReserveBytes = reserve,
            ),
        )
    }

    @Test
    fun `live timeshift caps demuxer RAM metadata on 2GB TV and disables disk cache at budget`(@TempDir tempDir: Path) {
        val mib = 1024L * 1024L
        val fakeClient = FakeMpvClient()
        val adapter = FakeAdapter(
            root = tempDir.toFile(),
            client = fakeClient,
            totalRamBytes = 2_048L * mib,
            availableDisk = 5_500L * mib,
        )
        val engine = BaseMpvPlaybackEngine(
            adapter = adapter,
            serverBaseUrlProvider = { "http://127.0.0.1:9981" },
            ticketProvider = { StreamTicket("stream/channel/$it", "t") },
            initialTimeshiftWindow = TimeshiftWindow.GB_1,
            conflictFinder = { null },
        )

        try {
            val channel = Channel(id = 7L, number = 7, name = "News HD")
            engine.playChannel(channel, HwDecPreset.MEDIACODEC_ZERO_COPY)

            val deadlineLoad = System.currentTimeMillis() + 3_000L
            while (fakeClient.commands.none { it.firstOrNull() == "loadfile" } && System.currentTimeMillis() < deadlineLoad) {
                Thread.sleep(10)
            }
            assertEquals("yes", fakeClient.properties["cache-on-disk"])
            assertEquals("32MiB", fakeClient.properties["demuxer-max-bytes"])
            assertEquals("32MiB", fakeClient.properties["demuxer-max-back-bytes"])

            fakeClient.listener?.onEvent(MpvEventId.START_FILE, null)
            fakeClient.listener?.onEvent(MpvEventId.FILE_LOADED, null)
            val deadlinePlaying = System.currentTimeMillis() + 3_000L
            while (engine.state.value.status != PlaybackStatus.PLAYING && System.currentTimeMillis() < deadlinePlaying) {
                Thread.sleep(10)
            }
            assertEquals(PlaybackStatus.PLAYING, engine.state.value.status)

            // Simulate append-only disk cache reaching the 1 GB TimeshiftWindow.GB_1 budget.
            fakeClient.cacheStateNode = MpvNodeValue.MapValue(
                mapOf(
                    "fw-bytes" to MpvNodeValue.IntValue(2L * mib),
                    "file-cache-bytes" to MpvNodeValue.IntValue(1_024L * mib),
                    "seekable-ranges" to MpvNodeValue.ArrayValue(
                        listOf(
                            MpvNodeValue.MapValue(
                                mapOf(
                                    "start" to MpvNodeValue.DoubleValue(0.0),
                                    "end" to MpvNodeValue.DoubleValue(900.0),
                                ),
                            ),
                        ),
                    ),
                ),
            )

            val deadlineGuard = System.currentTimeMillis() + 3_000L
            while (fakeClient.properties["cache-on-disk"] != "no" && System.currentTimeMillis() < deadlineGuard) {
                Thread.sleep(25)
            }
            assertEquals(
                "no",
                fakeClient.properties["cache-on-disk"],
                "Expected cache-on-disk to switch off seamlessly once disk budget is reached",
            )
            assertEquals(PlaybackStatus.PLAYING, engine.state.value.status)
        } finally {
            engine.destroy()
        }
    }
}
