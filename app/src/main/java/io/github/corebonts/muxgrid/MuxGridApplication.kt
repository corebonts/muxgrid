package io.github.corebonts.muxgrid

import android.app.Application
import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import io.github.corebonts.muxgrid.core.data.DvrProgressTracker
import io.github.corebonts.muxgrid.core.data.TvheadendRepository
import io.github.corebonts.muxgrid.core.designsystem.isDebuggableBuild
import io.github.corebonts.muxgrid.core.model.FormFactor
import io.github.corebonts.muxgrid.core.player.MpvPlaybackEngine
import io.github.corebonts.muxgrid.core.player.PlaybackEngine
import io.github.corebonts.muxgrid.core.player.PlaybackSessionHost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File

internal const val LAST_CRASH_FILENAME = "last_crash.txt"

internal fun lastCrashFile(context: Context): File = File(context.filesDir, LAST_CRASH_FILENAME)

class MuxGridAppContainer(context: Context) {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val formFactor: FormFactor = detectFormFactor(context)

    val repository = TvheadendRepository(
        context = context.applicationContext,
        formFactor = formFactor,
        scope = applicationScope,
    )

    val playbackEngine: PlaybackEngine = MpvPlaybackEngine(
        context = context.applicationContext,
        serverBaseUrlProvider = { repository.currentServerHttpBaseUrl() },
        ticketProvider = { channelId -> repository.getLiveTicket(channelId) },
        dvrTicketProvider = { dvrId -> repository.getDvrTicket(dvrId) },
        growingFileOpener = { dvrId -> repository.openGrowingDvrFile(dvrId) },
        dvrEntryProvider = { dvrId -> repository.getDvrEntry(dvrId) },
        nowEpochSecProvider = { repository.currentServerEpochSec() },
        initialTimeshiftWindow = repository.timeshiftWindow.value,
        initialSubtitlePreference = repository.subtitlePreference.value,
        initialRadioAmbientGlowEnabled = repository.radioAmbientGlowEnabled.value,
        onSubtitlePreferenceChanged = { preference ->
            applicationScope.launch {
                runCatching { repository.setSubtitlePreference(preference) }
            }
        },
        conflictFinder = { channelId -> repository.findConflictingRecording(channelId) },
    )

    private val dvrProgressTracker = DvrProgressTracker(
        scope = applicationScope,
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

    init {
        PlaybackSessionHost.register(
            playbackEngine = playbackEngine,
            activityClass = MainActivity::class.java,
            notificationIconResId = R.drawable.ic_notification,
            canZap = { repository.channels.value.size > 1 },
            onZapNext = { zapBy(1) },
            onZapPrevious = { zapBy(-1) },
        )
        applicationScope.launch {
            repository.timeshiftWindow.collect { window ->
                playbackEngine.setTimeshiftWindow(window)
            }
        }
        applicationScope.launch {
            repository.subtitlePreference.collect { preference ->
                playbackEngine.setSubtitlePreference(preference)
            }
        }
        applicationScope.launch {
            repository.radioAmbientGlowEnabled.collect { enabled ->
                playbackEngine.setRadioAmbientGlowEnabled(enabled)
            }
        }
        dvrProgressTracker.start()
    }

    private fun zapBy(delta: Int) {
        val list = repository.channels.value
        if (list.isEmpty()) return
        val currentId = playbackEngine.state.value.channelId
        val idx = list.indexOfFirst { it.id == currentId }
        val nextIdx = if (idx < 0) 0 else (idx + delta + list.size) % list.size
        playbackEngine.playChannel(list[nextIdx], repository.hwDecPreset.value)
    }

    fun flushDvrProgress() {
        dvrProgressTracker.flush()
    }

    fun close() {
        playbackEngine.destroy()
        applicationScope.cancel()
    }

    companion object {
        fun detectFormFactor(context: Context): FormFactor {
            val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
            val isTvUi = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
            val hasLeanback = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
            return if (isTvUi || hasLeanback) FormFactor.TV else FormFactor.PHONE
        }
    }
}

class MuxGridApplication : Application() {
    lateinit var container: MuxGridAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        if (isDebuggableBuild()) {
            installCrashRecorder()
        }
        container = MuxGridAppContainer(this)
    }

    private fun installCrashRecorder() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val trace = android.util.Log.getStackTraceString(throwable)
                lastCrashFile(this).writeText(
                    "Thread: ${thread.name}\n$trace",
                )
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    override fun onTerminate() {
        container.close()
        super.onTerminate()
    }
}
