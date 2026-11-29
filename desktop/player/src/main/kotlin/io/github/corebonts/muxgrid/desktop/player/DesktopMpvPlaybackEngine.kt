package io.github.corebonts.muxgrid.desktop.player

import io.github.corebonts.muxgrid.core.model.DvrEntry
import io.github.corebonts.muxgrid.core.model.GrowingDvrFile
import io.github.corebonts.muxgrid.core.model.StreamTicket
import io.github.corebonts.muxgrid.core.model.SubtitlePreference
import io.github.corebonts.muxgrid.core.model.TimeshiftWindow
import io.github.corebonts.muxgrid.core.player.BaseMpvPlaybackEngine
import io.github.corebonts.muxgrid.core.player.MpvNativeClient
import java.io.File

internal interface DesktopWindowHost {
    fun attachWindowId(wid: Long)
    fun detachWindowId()
}

/**
 * Desktop JVM [io.github.corebonts.muxgrid.core.player.PlaybackEngine] backed by native `libmpv`
 * over JNA, embedding into an AWT `Canvas` (`wid`) with Windows D3D11VA hardware acceleration.
 */
class DesktopMpvPlaybackEngine internal constructor(
    private val desktopAdapter: DesktopMpvPlatformAdapter,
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
    adapter = desktopAdapter,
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
), DesktopWindowHost {

    constructor(
        cacheDir: File,
        configDir: File,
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
        initialTimeshiftWindow: TimeshiftWindow = TimeshiftWindow.GB_2,
        initialSubtitlePreference: SubtitlePreference = SubtitlePreference(),
        initialRadioAmbientGlowEnabled: Boolean = true,
        onSubtitlePreferenceChanged: (SubtitlePreference) -> Unit = {},
        conflictFinder: (channelId: Long) -> Pair<DvrEntry, String?>?,
        clientFactory: ((((String, String) -> Unit) -> Unit) -> MpvNativeClient)? = null,
    ) : this(
        desktopAdapter = DesktopMpvPlatformAdapter(
            baseCacheDir = cacheDir,
            baseConfigDir = configDir,
            clientFactory = clientFactory ?: { preInit ->
                DesktopMpvClient(configurePreInitOptions = preInit)
            },
        ),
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

    override fun attachWindowId(wid: Long) {
        if (wid == 0L) return
        attachVideoTarget { instance ->
            desktopAdapter.setWindowId(instance, wid)
        }
    }

    override fun detachWindowId() {
        detachVideoTargetBlocking { instance ->
            desktopAdapter.clearWindowId(instance)
        }
    }

    internal fun attachRenderedVideo() {
        attachVideoTarget { desktopAdapter.setSoftwareTarget(true) }
    }

    internal fun detachRenderedVideo() {
        detachVideoTargetBlocking { desktopAdapter.setSoftwareTarget(false) }
    }

    internal fun renderFrame(width: Int, height: Int) = desktopAdapter.renderSoftwareFrame(width, height)
}
