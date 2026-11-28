package io.github.corebonts.muxgrid.desktop

import io.github.corebonts.muxgrid.core.data.DesktopDirectories
import io.github.corebonts.muxgrid.core.data.DesktopPlatformDataContext
import io.github.corebonts.muxgrid.core.data.DesktopWindowPlacement
import io.github.corebonts.muxgrid.core.data.DvrProgressTracker
import io.github.corebonts.muxgrid.core.data.TvheadendRepository
import io.github.corebonts.muxgrid.core.model.FormFactor
import io.github.corebonts.muxgrid.core.player.MpvNativeClient
import io.github.corebonts.muxgrid.desktop.player.DesktopMpvPlaybackEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.File

internal class DesktopAppContainer(
    directories: DesktopDirectories = DesktopDirectories.resolveDefault(),
    clientFactory: ((((String, String) -> Unit) -> Unit) -> MpvNativeClient)? = null,
) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val dataContext = DesktopPlatformDataContext(directories = directories)

    val repository = TvheadendRepository(
        platformContext = dataContext,
        formFactor = FormFactor.DESKTOP,
        scope = scope,
    )

    val playbackEngine = DesktopMpvPlaybackEngine(
        cacheDir = dataContext.directories.cacheDir,
        configDir = dataContext.directories.configDir,
        serverBaseUrlProvider = { repository.currentServerHttpBaseUrl() },
        ticketProvider = { channelId -> repository.getLiveTicket(channelId) },
        dvrTicketProvider = { dvrId -> repository.getDvrTicket(dvrId) },
        growingFileOpener = { dvrId -> repository.openGrowingDvrFile(dvrId) },
        dvrEntryProvider = { dvrId -> repository.getDvrEntry(dvrId) },
        nowEpochSecProvider = { repository.currentServerEpochSec() },
        initialTimeshiftWindow = repository.timeshiftWindow.value,
        initialSubtitlePreference = repository.subtitlePreference.value,
        initialRadioAmbientGlowEnabled = repository.radioAmbientGlowEnabled.value,
        onSubtitlePreferenceChanged = { pref ->
            scope.launch { repository.setSubtitlePreference(pref) }
        },
        conflictFinder = { channelId -> repository.findConflictingRecording(channelId) },
        clientFactory = clientFactory,
    )

    private val dvrProgressTracker = DvrProgressTracker(
        scope = scope,
        stateFlow = playbackEngine.state,
        reportProgress = { dvrId, posSec, durSec, markCompleted ->
            repository.reportDvrPlaybackProgress(
                dvrId = dvrId,
                positionSec = posSec,
                durationSec = durSec,
                markCompleted = markCompleted,
            )
        },
    )

    val appLanguageTag: Flow<String> get() = dataContext.appLanguageTag
    val windowPlacement: Flow<DesktopWindowPlacement> get() = dataContext.windowPlacement
    val cacheDir: File get() = dataContext.directories.cacheDir
    val configDir: File get() = dataContext.directories.configDir

    init {
        repository.setForeground(isForeground = true, keepAliveInBackground = false)
        dvrProgressTracker.start()
        scope.launch {
            repository.timeshiftWindow.collectLatest { window ->
                playbackEngine.setTimeshiftWindow(window)
            }
        }
        scope.launch {
            repository.subtitlePreference.collectLatest { pref ->
                playbackEngine.setSubtitlePreference(pref)
            }
        }
        scope.launch {
            repository.radioAmbientGlowEnabled.collectLatest { enabled ->
                playbackEngine.setRadioAmbientGlowEnabled(enabled)
            }
        }
    }

    fun setAppLanguageTag(tag: String) {
        scope.launch {
            dataContext.setAppLanguageTag(tag)
        }
    }

    suspend fun saveWindowPlacement(placement: DesktopWindowPlacement) {
        dataContext.saveWindowPlacement(placement)
    }

    fun shutdown() {
        runCatching { playbackEngine.destroy() }
        runCatching { repository.setForeground(isForeground = false, keepAliveInBackground = false) }
        scope.cancel()
    }
}
