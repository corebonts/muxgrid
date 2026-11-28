package io.github.corebonts.muxgrid.core.data

import io.github.corebonts.muxgrid.core.model.PlaybackState
import io.github.corebonts.muxgrid.core.model.PlaybackStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Tracks active DVR playback state and reports resume position / completion back to Tvheadend.
 */
class DvrProgressTracker(
    private val scope: CoroutineScope,
    private val stateFlow: StateFlow<PlaybackState>,
    private val reportProgress: suspend (
        dvrId: Long,
        positionSec: Long,
        durationSec: Long,
        markCompleted: Boolean,
    ) -> Unit,
    private val tickIntervalMs: Long = 10_000L,
) {
    private var activeTrackedDvrId: Long? = null
    private var reportedCompletion: Boolean = false
    private var lastTrackedPosSec: Long = 0L
    private var lastTrackedDurSec: Long = 0L
    private var progressTickJob: Job? = null

    fun start(): Job = scope.launch {
        stateFlow.collect { state ->
            onStateChanged(state)
        }
    }

    internal fun onStateChanged(state: PlaybackState) {
        val dvrId = state.dvrEntryId
        if (dvrId != activeTrackedDvrId) {
            val prevId = activeTrackedDvrId
            val prevPos = lastTrackedPosSec
            val prevDur = lastTrackedDurSec
            val prevCompleted = reportedCompletion
            if (prevId != null && !prevCompleted && prevPos > 0L) {
                scope.launch {
                    runCatchingNonFatal {
                        reportProgress(prevId, prevPos, prevDur, false)
                    }
                }
            }
            activeTrackedDvrId = dvrId
            reportedCompletion = false
            lastTrackedPosSec = state.positionMs / 1000L
            lastTrackedDurSec = state.durationMs / 1000L
            progressTickJob?.cancel()
            progressTickJob = null
        }

        if (dvrId != null) {
            if (state.positionMs > 0L) {
                lastTrackedPosSec = state.positionMs / 1000L
            }
            if (state.durationMs > 0L) {
                lastTrackedDurSec = state.durationMs / 1000L
            }
            if (state.isCompleted) {
                progressTickJob?.cancel()
                progressTickJob = null
                if (!reportedCompletion) {
                    reportedCompletion = true
                    val finalPos = lastTrackedDurSec.coerceAtLeast(lastTrackedPosSec)
                    val finalDur = lastTrackedDurSec
                    scope.launch {
                        runCatchingNonFatal {
                            reportProgress(dvrId, finalPos, finalDur, true)
                        }
                    }
                }
            } else {
                reportedCompletion = false
                if (state.status == PlaybackStatus.PLAYING && progressTickJob == null) {
                    val job = scope.launch {
                        try {
                            while (isActive) {
                                delay(tickIntervalMs)
                                val current = stateFlow.value
                                val curDvrId = current.dvrEntryId ?: break
                                if (current.status == PlaybackStatus.PLAYING) {
                                    runCatchingNonFatal {
                                        reportProgress(
                                            curDvrId,
                                            current.positionMs / 1000L,
                                            current.durationMs / 1000L,
                                            false,
                                        )
                                    }
                                }
                            }
                        } finally {
                            if (progressTickJob === coroutineContext[Job]) {
                                progressTickJob = null
                            }
                        }
                    }
                    if (job.isActive) {
                        progressTickJob = job
                    }
                } else if (state.status != PlaybackStatus.PLAYING && progressTickJob != null) {
                    progressTickJob?.cancel()
                    progressTickJob = null
                }
            }
        }
    }

    fun flush() {
        val dvrId = activeTrackedDvrId ?: return
        if (reportedCompletion) return
        val current = stateFlow.value
        val posSec = (current.positionMs / 1000L).takeIf { it > 0L } ?: lastTrackedPosSec
        val durSec = (current.durationMs / 1000L).takeIf { it > 0L } ?: lastTrackedDurSec
        if (posSec > 0L) {
            scope.launch {
                runCatchingNonFatal {
                    reportProgress(dvrId, posSec, durSec, false)
                }
            }
        }
    }

    private suspend inline fun runCatchingNonFatal(block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }
}
