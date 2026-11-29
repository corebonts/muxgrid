package io.github.corebonts.muxgrid.desktop.player

import com.sun.jna.Native
import com.sun.jna.win32.StdCallLibrary
import io.github.corebonts.muxgrid.core.model.HwDecPreset
import io.github.corebonts.muxgrid.core.model.PlaybackStatus
import io.github.corebonts.muxgrid.core.player.MpvNativeClient
import io.github.corebonts.muxgrid.core.player.MpvPlatformAdapter
import io.github.corebonts.muxgrid.core.player.PlatformMemoryStats
import java.io.File
import java.lang.management.ManagementFactory
import java.nio.file.Files
import java.util.Locale
import java.util.concurrent.Executors

internal enum class DesktopOsFamily {
    WINDOWS,
    LINUX,
    OTHER,
    ;

    companion object {
        fun detect(osName: String = System.getProperty("os.name").orEmpty()): DesktopOsFamily {
            val lower = osName.lowercase(Locale.US)
            return when {
                "win" in lower -> WINDOWS
                "nux" in lower || "nix" in lower -> LINUX
                else -> OTHER
            }
        }
    }
}

internal interface WindowsSleepGuard {
    fun update(active: Boolean, keepDisplayAwake: Boolean)
    fun clear()
}

private interface Kernel32SleepApi : StdCallLibrary {
    @Suppress("FunctionName")
    fun SetThreadExecutionState(esFlags: Int): Int

    companion object {
        const val ES_SYSTEM_REQUIRED = 0x00000001
        const val ES_DISPLAY_REQUIRED = 0x00000002
        const val ES_CONTINUOUS = 0x80000000.toInt()
    }
}

private class JnaWindowsSleepGuard : WindowsSleepGuard {
    // Win32 SetThreadExecutionState tracks per-thread execution state, so always invoke from one thread.
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "muxgrid-win-sleep-guard").apply { isDaemon = true }
    }
    private val api: Kernel32SleepApi? = runCatching {
        Native.load("kernel32", Kernel32SleepApi::class.java)
    }.getOrNull()

    override fun update(active: Boolean, keepDisplayAwake: Boolean) {
        val kernel = api ?: return
        val flags = if (active) {
            if (keepDisplayAwake) {
                Kernel32SleepApi.ES_CONTINUOUS or
                    Kernel32SleepApi.ES_SYSTEM_REQUIRED or
                    Kernel32SleepApi.ES_DISPLAY_REQUIRED
            } else {
                Kernel32SleepApi.ES_CONTINUOUS or Kernel32SleepApi.ES_SYSTEM_REQUIRED
            }
        } else {
            Kernel32SleepApi.ES_CONTINUOUS
        }
        runCatching {
            executor.execute {
                runCatching { kernel.SetThreadExecutionState(flags) }
            }
        }
    }

    override fun clear() {
        val kernel = api ?: return
        runCatching {
            executor.execute {
                runCatching { kernel.SetThreadExecutionState(Kernel32SleepApi.ES_CONTINUOUS) }
            }
        }
        executor.shutdown()
    }
}

internal class DesktopMpvPlatformAdapter(
    baseCacheDir: File,
    baseConfigDir: File,
    private val osFamily: DesktopOsFamily = DesktopOsFamily.detect(),
    private val clientFactory: ((((String, String) -> Unit) -> Unit)) -> MpvNativeClient = { preInit ->
        DesktopMpvClient(configurePreInitOptions = preInit)
    },
    private val sleepGuard: WindowsSleepGuard? = if (osFamily == DesktopOsFamily.WINDOWS) {
        JnaWindowsSleepGuard()
    } else {
        null
    },
) : MpvPlatformAdapter {

    override val cacheDir: File = File(baseCacheDir, "mpv-cache")
    override val configDir: File = File(baseConfigDir, "mpv")
    override val forceVideoWindowOnAttach: Boolean = osFamily != DesktopOsFamily.LINUX
    override val videoOutput: String = if (osFamily == DesktopOsFamily.LINUX) "libmpv" else "gpu"

    @Volatile
    private var currentWid: Long = 0L

    @Volatile
    private var widAttachedToMpv: Boolean = false

    private var softwareTargetAttached = false

    @Volatile
    private var softwareClient: DesktopMpvClient? = null

    override fun createClient(): MpvNativeClient = clientFactory { setOpt ->
        preInitOptions(osFamily).forEach { (k, v) -> setOpt(k, v) }
    }.also {
        if (osFamily == DesktopOsFamily.LINUX) softwareClient = it as? DesktopMpvClient
    }

    fun setSoftwareTarget(attached: Boolean) {
        softwareTargetAttached = attached
    }

    fun renderSoftwareFrame(width: Int, height: Int) = softwareClient?.renderFrame(width, height)

    override fun configureInitialOptions(client: MpvNativeClient) {
        if (osFamily == DesktopOsFamily.WINDOWS) {
            client.setOptionString("vo", videoOutput)
            client.setOptionString("gpu-api", "d3d11")
        } else {
            client.setOptionString("vo", videoOutput)
        }
    }

    override fun applyHwDecPreset(client: MpvNativeClient, preset: HwDecPreset) {
        val pairs = hwDecOptions(osFamily, preset)
        pairs.forEach { (prop, value) ->
            client.setPropertyString(prop, value)
        }
    }

    fun setWindowId(client: MpvNativeClient?, wid: Long) {
        if (client != null && widAttachedToMpv && currentWid != 0L && currentWid != wid) {
            client.setPropertyLong("wid", 0L)
            widAttachedToMpv = false
        }
        currentWid = wid
    }

    fun clearWindowId(client: MpvNativeClient?) {
        currentWid = 0L
        if (client != null && widAttachedToMpv) {
            client.setPropertyLong("wid", 0L)
        }
        widAttachedToMpv = false
    }

    override fun hasValidVideoTarget(): Boolean = currentWid != 0L || softwareTargetAttached

    override fun attachVideoOutput(client: MpvNativeClient) {
        val wid = currentWid
        if (wid == 0L) return
        if (!widAttachedToMpv) {
            client.setPropertyLong("wid", wid)
            widAttachedToMpv = true
        }
    }

    override fun detachVideoOutput(client: MpvNativeClient) {
        if (widAttachedToMpv) {
            client.setPropertyLong("wid", 0L)
            widAttachedToMpv = false
        }
    }

    override fun clearVideoTargetOnDestroy() {
        currentWid = 0L
        widAttachedToMpv = false
        softwareTargetAttached = false
        softwareClient = null
    }

    override fun sampleCpuTimeMs(): Long? = runCatching {
        val bean = ManagementFactory.getOperatingSystemMXBean()
        val method = bean.javaClass.getMethod("getProcessCpuTime")
        val ns = (method.invoke(bean) as? Long) ?: return null
        if (ns >= 0L) ns / 1_000_000L else null
    }.getOrNull()

    override fun sampleMemoryStats(): PlatformMemoryStats = PlatformMemoryStats.sampleJvmOnly()

    override fun measureDiskCacheBytes(cacheRoot: File): Long? {
        if (!cacheRoot.exists() || Files.isSymbolicLink(cacheRoot.toPath())) return 0L
        var total = 0L
        val stack = ArrayDeque<File>()
        stack.addLast(cacheRoot)
        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            val children = current.listFiles() ?: continue
            for (child in children) {
                if (Files.isSymbolicLink(child.toPath())) continue
                if (child.isDirectory) {
                    stack.addLast(child)
                } else if (child.isFile) {
                    total += child.length().coerceAtLeast(0L)
                }
            }
        }
        return total
    }

    override fun onPlaybackStatusChanged(status: PlaybackStatus, isPaused: Boolean, isRadio: Boolean) {
        val active = !isPaused && (status == PlaybackStatus.PLAYING || status == PlaybackStatus.BUFFERING)
        sleepGuard?.update(active = active, keepDisplayAwake = active && !isRadio)
    }

    override fun onPlaybackStopped() {
        sleepGuard?.update(active = false, keepDisplayAwake = false)
    }

    override fun onDestroy() {
        sleepGuard?.clear()
    }

    override fun logDebug(tag: String, message: String) {
        if (DEBUG_LOG_ENABLED) println("[D][$tag] $message")
    }

    override fun logInfo(tag: String, message: String) {
        println("[I][$tag] $message")
    }

    override fun logWarn(tag: String, message: String, error: Throwable?) {
        System.err.println("[W][$tag] $message${error?.let { ": ${it.message}" }.orEmpty()}")
    }

    companion object {
        private val DEBUG_LOG_ENABLED = java.lang.Boolean.getBoolean("muxgrid.desktop.debug")

        internal fun preInitOptions(osFamily: DesktopOsFamily): List<Pair<String, String>> = when (osFamily) {
            DesktopOsFamily.WINDOWS -> listOf(
                "vo" to "gpu",
                "gpu-api" to "d3d11",
                "d3d11-warp" to "no",
            )
            DesktopOsFamily.LINUX -> listOf(
                "vo" to "libmpv",
            )
            DesktopOsFamily.OTHER -> listOf(
                "vo" to "gpu",
            )
        }

        internal fun hwDecOptions(
            osFamily: DesktopOsFamily,
            preset: HwDecPreset,
        ): List<Pair<String, String>> = when (osFamily) {
            DesktopOsFamily.WINDOWS -> when (preset) {
                HwDecPreset.MEDIACODEC_ZERO_COPY -> listOf(
                    "deinterlace" to "no",
                    "hwdec" to "d3d11va",
                )
                HwDecPreset.MEDIACODEC_COPY_BWDIF -> listOf(
                    "hwdec" to "d3d11va-copy",
                    "deinterlace" to "yes",
                )
            }
            DesktopOsFamily.LINUX, DesktopOsFamily.OTHER -> when (preset) {
                HwDecPreset.MEDIACODEC_ZERO_COPY -> listOf(
                    "deinterlace" to "no",
                    "hwdec" to "auto-safe",
                )
                HwDecPreset.MEDIACODEC_COPY_BWDIF -> listOf(
                    "hwdec" to "auto-copy",
                    "deinterlace" to "yes",
                )
            }
        }
    }
}
