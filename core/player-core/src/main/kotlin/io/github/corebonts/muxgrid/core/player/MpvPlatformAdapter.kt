package io.github.corebonts.muxgrid.core.player

import io.github.corebonts.muxgrid.core.model.HwDecPreset
import io.github.corebonts.muxgrid.core.model.PlaybackStatus
import java.io.File

data class PlatformMemoryStats(
    val totalPssMb: Double? = null,
    val nativePssMb: Double? = null,
    val jvmUsedMb: Double,
    val jvmMaxMb: Double,
) {
    companion object {
        fun sampleJvmOnly(): PlatformMemoryStats {
            val rt = Runtime.getRuntime()
            val jvmUsedMb = (rt.totalMemory() - rt.freeMemory()).coerceAtLeast(0L) / (1024.0 * 1024.0)
            val jvmMaxMb = rt.maxMemory().coerceAtLeast(1L) / (1024.0 * 1024.0)
            return PlatformMemoryStats(
                totalPssMb = null,
                nativePssMb = null,
                jvmUsedMb = jvmUsedMb,
                jvmMaxMb = jvmMaxMb,
            )
        }
    }
}

/**
 * Platform adapter providing `libmpv` initialization, video target binding, hardware-decode presets,
 * storage/memory diagnostics, and platform playback locks for [BaseMpvPlaybackEngine].
 */
interface MpvPlatformAdapter {
    val cacheDir: File
    val configDir: File
    val forceVideoWindowOnAttach: Boolean get() = true
    val videoOutput: String get() = "gpu"

    fun createClient(): MpvNativeClient
    fun configureInitialOptions(client: MpvNativeClient)
    fun applyHwDecPreset(client: MpvNativeClient, preset: HwDecPreset)

    fun hasValidVideoTarget(): Boolean
    fun attachVideoOutput(client: MpvNativeClient)
    fun detachVideoOutput(client: MpvNativeClient)
    fun clearVideoTargetOnDestroy()

    fun availableDiskBytes(dir: File): Long = dir.usableSpace
    fun totalSystemMemoryBytes(): Long? = null
    fun sampleCpuTimeMs(): Long? = null
    fun sampleMemoryStats(): PlatformMemoryStats = PlatformMemoryStats.sampleJvmOnly()
    fun measureDiskCacheBytes(cacheRoot: File): Long? = null

    fun onPlaybackFocusStart(isRadio: Boolean) {}
    fun onPlaybackStatusChanged(status: PlaybackStatus, isPaused: Boolean, isRadio: Boolean) {}
    fun onPlaybackStopped() {}
    fun onDestroy() {}

    fun logDebug(tag: String, message: String) {}
    fun logInfo(tag: String, message: String) {}
    fun logWarn(tag: String, message: String, error: Throwable? = null) {}
}
