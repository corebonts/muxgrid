package io.github.corebonts.muxgrid.core.player

import android.app.ActivityManager
import android.content.Context
import android.os.Debug
import android.os.Process
import android.os.StatFs
import android.system.Os
import android.system.OsConstants
import android.util.Log
import android.view.Surface
import io.github.corebonts.muxgrid.core.model.Channel
import io.github.corebonts.muxgrid.core.model.DvrEntry
import io.github.corebonts.muxgrid.core.model.GrowingDvrFile
import io.github.corebonts.muxgrid.core.model.HwDecPreset
import io.github.corebonts.muxgrid.core.model.PlaybackStatus
import io.github.corebonts.muxgrid.core.model.StreamTicket
import io.github.corebonts.muxgrid.core.model.SubtitlePreference
import io.github.corebonts.muxgrid.core.model.TimeshiftWindow
import `is`.xyz.mpv.MPV
import `is`.xyz.mpv.MPVNode
import java.io.File
import java.nio.file.Files

internal interface AndroidSurfaceHost {
    fun attachSurface(surface: Surface, width: Int, height: Int)
    fun updateSurfaceSize(width: Int, height: Int)
    fun detachSurface()
}

private class AndroidMpvClient(
    private val delegate: MPV,
) : MpvNativeClient {

    private var activeObserver: MPV.EventObserver? = null

    override val isInitialized: Boolean
        get() = delegate.isInitialized

    override fun setOptionString(name: String, value: String): Int =
        delegate.setOptionString(name, value)

    override fun setPropertyString(name: String, value: String): Int =
        delegate.setPropertyString(name, value)

    override fun setPropertyBoolean(name: String, value: Boolean): Int =
        delegate.setPropertyBoolean(name, value)

    override fun setPropertyInt(name: String, value: Int): Int =
        delegate.setPropertyInt(name, value)

    override fun setPropertyLong(name: String, value: Long): Int =
        delegate.setPropertyLong(name, value)

    override fun setPropertyDouble(name: String, value: Double): Int =
        delegate.setPropertyDouble(name, value)

    override fun getPropertyString(name: String): String? =
        delegate.getPropertyString(name)

    override fun getPropertyBoolean(name: String): Boolean? =
        delegate.getPropertyBoolean(name)

    override fun getPropertyLong(name: String): Long? =
        delegate.getPropertyLong(name)

    override fun getPropertyDouble(name: String): Double? =
        delegate.getPropertyDouble(name)

    override fun getPropertyNode(name: String): MpvNodeValue? =
        delegate.getPropertyNode(name)?.toMpvNodeValue()

    override fun observeProperty(name: String, format: MpvFormat) {
        val nativeFmt = when (format) {
            MpvFormat.FLAG -> MPV.mpvFormat.MPV_FORMAT_FLAG
            MpvFormat.INT64 -> MPV.mpvFormat.MPV_FORMAT_INT64
            MpvFormat.DOUBLE -> MPV.mpvFormat.MPV_FORMAT_DOUBLE
            MpvFormat.STRING -> MPV.mpvFormat.MPV_FORMAT_STRING
        }
        delegate.observeProperty(name, nativeFmt)
    }

    override fun command(vararg args: String): Int =
        delegate.command(*args)

    fun attachSurface(surface: Surface) {
        delegate.attachSurface(surface)
    }

    fun detachSurface() {
        delegate.detachSurface()
    }

    override fun setEventListener(listener: MpvEventListener?) {
        activeObserver?.let { prev ->
            runCatching { delegate.removeObserver(prev) }
        }
        activeObserver = null
        if (listener == null) return
        val observer = object : MPV.EventObserver {
            override fun eventProperty(property: String) = listener.onPropertyChanged(property)
            override fun eventProperty(property: String, value: Long) = listener.onPropertyChanged(property, value)
            override fun eventProperty(property: String, value: Boolean) = listener.onPropertyChanged(property, value)
            override fun eventProperty(property: String, value: String) = listener.onPropertyChanged(property, value)
            override fun eventProperty(property: String, value: Double) = listener.onPropertyChanged(property, value)
            override fun eventProperty(property: String, value: MPVNode) = Unit
            override fun event(eventId: Int, data: MPVNode) {
                val mapped = when (eventId) {
                    MPV.mpvEvent.MPV_EVENT_SHUTDOWN -> MpvEventId.SHUTDOWN
                    MPV.mpvEvent.MPV_EVENT_START_FILE -> MpvEventId.START_FILE
                    MPV.mpvEvent.MPV_EVENT_FILE_LOADED -> MpvEventId.FILE_LOADED
                    MPV.mpvEvent.MPV_EVENT_PLAYBACK_RESTART -> MpvEventId.PLAYBACK_RESTART
                    MPV.mpvEvent.MPV_EVENT_AUDIO_RECONFIG -> MpvEventId.AUDIO_RECONFIG
                    MPV.mpvEvent.MPV_EVENT_VIDEO_RECONFIG -> MpvEventId.VIDEO_RECONFIG
                    MPV.mpvEvent.MPV_EVENT_END_FILE -> MpvEventId.END_FILE
                    else -> MpvEventId.OTHER
                }
                listener.onEvent(mapped, data.toMpvNodeValue())
            }
        }
        activeObserver = observer
        delegate.addObserver(observer)
    }

    override fun close() {
        delegate.close()
    }

    private fun MPVNode.toMpvNodeValue(): MpvNodeValue = when (this) {
        is MPVNode.StringNode -> MpvNodeValue.StringValue(value)
        is MPVNode.IntNode -> MpvNodeValue.IntValue(value)
        is MPVNode.DoubleNode -> MpvNodeValue.DoubleValue(value)
        is MPVNode.BooleanNode -> MpvNodeValue.BooleanValue(value)
        is MPVNode.ArrayNode -> MpvNodeValue.ArrayValue(value.map { it.toMpvNodeValue() })
        is MPVNode.MapNode -> MpvNodeValue.MapValue(value.mapValues { (_, v) -> v.toMpvNodeValue() })
        else -> MpvNodeValue.None
    }
}

private class AndroidMpvPlatformAdapter(
    context: Context,
) : MpvPlatformAdapter {

    private val appContext = context.applicationContext
    override val cacheDir: File = File(appContext.cacheDir, "mpv-cache")
    override val configDir: File = File(appContext.filesDir, "mpv")

    @Volatile
    private var engineRef: BaseMpvPlaybackEngine? = null

    @Volatile
    private var attachedSurface: Surface? = null
    private var attachedSurfaceWidth: Int = 0
    private var attachedSurfaceHeight: Int = 0
    private var surfaceAttachedToMpv: Boolean = false

    private val platformLocks = PlaybackPlatformLocks(
        context = appContext,
        onPauseRequested = { engineRef?.setPaused(true) },
        onResumeRequested = { engineRef?.setPaused(false) },
        onDuckChanged = { ducked -> engineRef?.setDuckVolume(ducked) },
    )

    fun bindEngine(engine: BaseMpvPlaybackEngine) {
        engineRef = engine
    }

    override fun createClient(): MpvNativeClient =
        AndroidMpvClient(MPV(appContext, configDir.absolutePath, cacheDir.absolutePath))

    override fun configureInitialOptions(client: MpvNativeClient) {
        client.setOptionString("vo", "gpu")
        client.setOptionString("gpu-context", "android")
        client.setOptionString("opengl-es", "yes")
    }

    override fun applyHwDecPreset(client: MpvNativeClient, preset: HwDecPreset) {
        when (preset) {
            HwDecPreset.MEDIACODEC_ZERO_COPY -> {
                client.setPropertyString("deinterlace", "no")
                client.setPropertyString("hwdec", "mediacodec")
            }
            HwDecPreset.MEDIACODEC_COPY_BWDIF -> {
                client.setPropertyString("hwdec", "mediacodec-copy")
                client.setPropertyString("deinterlace", "yes")
            }
        }
    }

    fun setSurface(client: MpvNativeClient?, surface: Surface, width: Int, height: Int) {
        val androidClient = client as? AndroidMpvClient
        if (androidClient != null && attachedSurface != null && attachedSurface !== surface && surfaceAttachedToMpv) {
            androidClient.detachSurface()
            surfaceAttachedToMpv = false
        }
        attachedSurface = surface
        attachedSurfaceWidth = width
        attachedSurfaceHeight = height
    }

    fun updateSurfaceSize(client: MpvNativeClient, width: Int, height: Int) {
        attachedSurfaceWidth = width
        attachedSurfaceHeight = height
        if (surfaceAttachedToMpv) {
            client.setPropertyString("android-surface-size", "${width}x${height}")
        }
    }

    fun clearSurface(client: MpvNativeClient?) {
        attachedSurface = null
        attachedSurfaceWidth = 0
        attachedSurfaceHeight = 0
        val androidClient = client as? AndroidMpvClient
        if (androidClient != null && surfaceAttachedToMpv) {
            androidClient.detachSurface()
        }
        surfaceAttachedToMpv = false
    }

    override fun hasValidVideoTarget(): Boolean {
        val surface = attachedSurface
        return surface != null && surface.isValid
    }

    override fun attachVideoOutput(client: MpvNativeClient) {
        val surface = attachedSurface ?: return
        val androidClient = client as? AndroidMpvClient ?: return
        if (!surfaceAttachedToMpv) {
            androidClient.attachSurface(surface)
            surfaceAttachedToMpv = true
        }
        // Configure surface dimensions before enabling vid=auto so mpv initializes against the live Surface.
        if (attachedSurfaceWidth > 0 && attachedSurfaceHeight > 0) {
            client.setPropertyString("android-surface-size", "${attachedSurfaceWidth}x${attachedSurfaceHeight}")
        }
    }

    override fun detachVideoOutput(client: MpvNativeClient) {
        val androidClient = client as? AndroidMpvClient
        if (androidClient != null && surfaceAttachedToMpv) {
            androidClient.detachSurface()
        }
        surfaceAttachedToMpv = false
    }

    override fun clearVideoTargetOnDestroy() {
        attachedSurface = null
        attachedSurfaceWidth = 0
        attachedSurfaceHeight = 0
        surfaceAttachedToMpv = false
    }

    override fun availableDiskBytes(dir: File): Long =
        StatFs(dir.absolutePath).availableBytes

    private val cachedTotalSystemMemoryBytes: Long? by lazy {
        runCatching {
            val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return@runCatching null
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            info.totalMem.takeIf { it > 0L }
        }.getOrNull()
    }

    override fun totalSystemMemoryBytes(): Long? = cachedTotalSystemMemoryBytes

    override fun sampleCpuTimeMs(): Long = Process.getElapsedCpuTime()

    override fun sampleMemoryStats(): PlatformMemoryStats {
        val memInfo = runCatching {
            Debug.MemoryInfo().also { Debug.getMemoryInfo(it) }
        }.getOrNull()
        val jvm = PlatformMemoryStats.sampleJvmOnly()
        return jvm.copy(
            totalPssMb = memInfo?.totalPss?.takeIf { it > 0 }?.div(1024.0),
            nativePssMb = memInfo?.nativePss?.takeIf { it > 0 }?.div(1024.0),
        )
    }

    /**
     * Measures disk space used by mpv's cache directory, including unlinked temporary files
     * held open via `/proc/self/fd` (mpv unlinks `cache-on-disk` files immediately on creation).
     */
    override fun measureDiskCacheBytes(cacheRoot: File): Long {
        val seenInodes = HashSet<Pair<Long, Long>>()
        var total = 0L
        if (cacheRoot.exists() && !Files.isSymbolicLink(cacheRoot.toPath())) {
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
                        val st = runCatching { Os.stat(child.absolutePath) }.getOrNull()
                        if (st != null) {
                            if (seenInodes.add(st.st_dev to st.st_ino)) {
                                total += st.st_size.coerceAtLeast(0L)
                            }
                        } else {
                            total += child.length().coerceAtLeast(0L)
                        }
                    }
                }
            }
        }
        val cachePrefix = cacheRoot.absolutePath.trimEnd('/') + "/"
        val fdDir = File("/proc/self/fd")
        val fds = runCatching { fdDir.listFiles() }.getOrNull()
        if (fds != null) {
            for (fd in fds) {
                val target = runCatching { Os.readlink(fd.absolutePath) }.getOrNull() ?: continue
                if (!target.startsWith(cachePrefix)) continue
                val st = runCatching { Os.stat(fd.absolutePath) }.getOrNull() ?: continue
                if (OsConstants.S_ISREG(st.st_mode) && seenInodes.add(st.st_dev to st.st_ino)) {
                    total += st.st_size.coerceAtLeast(0L)
                }
            }
        }
        return total
    }

    override fun onPlaybackFocusStart(isRadio: Boolean) {
        platformLocks.requestFocusForStart(isRadio = isRadio)
    }

    override fun onPlaybackStatusChanged(status: PlaybackStatus, isPaused: Boolean, isRadio: Boolean) {
        if (status == PlaybackStatus.BUFFERING || status == PlaybackStatus.PLAYING) {
            PlaybackSessionHost.ensureServiceStarted(appContext)
        }
        val active = !isPaused &&
            (status == PlaybackStatus.PLAYING || status == PlaybackStatus.BUFFERING)
        platformLocks.onPlaybackActive(isRadio = isRadio, isPlayingOrBuffering = active)
    }

    override fun onPlaybackStopped() {
        platformLocks.onPlaybackStopped()
    }

    override fun onDestroy() {
        platformLocks.destroy()
    }

    override fun logDebug(tag: String, message: String) {
        Log.d(tag, message)
    }

    override fun logInfo(tag: String, message: String) {
        Log.i(tag, message)
    }

    override fun logWarn(tag: String, message: String, error: Throwable?) {
        if (error != null) Log.w(tag, message, error) else Log.w(tag, message)
    }
}

/**
 * Android [PlaybackEngine] backed by `libmpv` (`mpv-android-lib`), `SurfaceView`,
 * [LocalMediaProxy], and [PlaybackPlatformLocks].
 */
class MpvPlaybackEngine private constructor(
    private val androidAdapter: AndroidMpvPlatformAdapter,
    serverBaseUrlProvider: () -> String?,
    ticketProvider: suspend (channelId: Long) -> StreamTicket,
    dvrTicketProvider: suspend (dvrId: Long) -> StreamTicket,
    growingFileOpener: suspend (dvrId: Long) -> GrowingDvrFile,
    dvrEntryProvider: (dvrId: Long) -> DvrEntry?,
    nowEpochSecProvider: () -> Long,
    initialTimeshiftWindow: TimeshiftWindow,
    initialSubtitlePreference: SubtitlePreference,
    initialRadioAmbientGlowEnabled: Boolean,
    onSubtitlePreferenceChanged: (SubtitlePreference) -> Unit,
    conflictFinder: (channelId: Long) -> Pair<DvrEntry, String?>?,
) : BaseMpvPlaybackEngine(
    adapter = androidAdapter,
    serverBaseUrlProvider = serverBaseUrlProvider,
    ticketProvider = ticketProvider,
    dvrTicketProvider = dvrTicketProvider,
    growingFileOpener = growingFileOpener,
    dvrEntryProvider = dvrEntryProvider,
    nowEpochSecProvider = nowEpochSecProvider,
    initialTimeshiftWindow = initialTimeshiftWindow,
    initialSubtitlePreference = initialSubtitlePreference,
    initialRadioAmbientGlowEnabled = initialRadioAmbientGlowEnabled,
    onSubtitlePreferenceChanged = onSubtitlePreferenceChanged,
    conflictFinder = conflictFinder,
), AndroidSurfaceHost {

    constructor(
        context: Context,
        serverBaseUrlProvider: () -> String?,
        ticketProvider: suspend (channelId: Long) -> StreamTicket,
        dvrTicketProvider: suspend (dvrId: Long) -> StreamTicket = {
            throw UnsupportedOperationException("DVR ticket provider is not configured")
        },
        growingFileOpener: suspend (dvrId: Long) -> GrowingDvrFile = {
            throw UnsupportedOperationException("Growing DVR file opener is not configured")
        },
        dvrEntryProvider: (dvrId: Long) -> DvrEntry? = { null },
        nowEpochSecProvider: () -> Long = { System.currentTimeMillis() / 1000L },
        initialTimeshiftWindow: TimeshiftWindow = TimeshiftWindow.GB_1,
        initialSubtitlePreference: SubtitlePreference = SubtitlePreference(),
        initialRadioAmbientGlowEnabled: Boolean = true,
        onSubtitlePreferenceChanged: (SubtitlePreference) -> Unit = {},
        conflictFinder: (channelId: Long) -> Pair<DvrEntry, String?>?,
    ) : this(
        androidAdapter = AndroidMpvPlatformAdapter(context),
        serverBaseUrlProvider = serverBaseUrlProvider,
        ticketProvider = ticketProvider,
        dvrTicketProvider = dvrTicketProvider,
        growingFileOpener = growingFileOpener,
        dvrEntryProvider = dvrEntryProvider,
        nowEpochSecProvider = nowEpochSecProvider,
        initialTimeshiftWindow = initialTimeshiftWindow,
        initialSubtitlePreference = initialSubtitlePreference,
        initialRadioAmbientGlowEnabled = initialRadioAmbientGlowEnabled,
        onSubtitlePreferenceChanged = onSubtitlePreferenceChanged,
        conflictFinder = conflictFinder,
    )

    init {
        androidAdapter.bindEngine(this)
    }

    override fun attachSurface(surface: Surface, width: Int, height: Int) {
        attachVideoTarget { instance ->
            androidAdapter.setSurface(instance, surface, width, height)
        }
    }

    override fun updateSurfaceSize(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        updateVideoTarget { instance ->
            androidAdapter.updateSurfaceSize(instance, width, height)
        }
    }

    override fun detachSurface() {
        detachVideoTargetBlocking { instance ->
            androidAdapter.clearSurface(instance)
        }
    }
}
