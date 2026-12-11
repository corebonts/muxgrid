package io.github.corebonts.muxgrid.core.model

import java.time.Instant
import java.time.ZoneId
import java.util.regex.PatternSyntaxException

data class AutorecMatchItem(
    val event: EpgEvent,
    val channel: Channel?,
    val scheduledByThisRule: Boolean,
    val linkedDvrState: DvrState?,
)

sealed interface AutorecPreviewResult {
    data class InvalidRegex(val message: String) : AutorecPreviewResult

    data class Ready(
        val matches: List<AutorecMatchItem>,
        val scheduledByRuleCount: Int,
        val isTooBroad: Boolean = false,
        val hasDuplicateOrLimitCaveat: Boolean = false,
    ) : AutorecPreviewResult
}

/**
 * Pure-JVM EPG preview matcher mirroring Tvheadend's `dvr_autorec_cmp()` in `src/dvr/dvr_autorec.c`.
 *
 * Evaluates upcoming/airing broadcasts in the synced EPG window against an [AutorecDraft] or
 * [AutorecEntry] using the server's [ZoneId] for weekday and time-window checks.
 */
object AutorecMatcher {

    fun preview(
        draft: AutorecDraft,
        epgByChannel: Map<Long, List<EpgEvent>>,
        channelsById: Map<Long, Channel>,
        dvrEntries: Map<Long, DvrEntry>,
        nowEpochSec: Long,
        serverZoneId: ZoneId,
        existingRuleId: String? = null,
    ): AutorecPreviewResult {
        val pattern = draft.encodedTitlePattern
        val compiledRegex: Regex? = if (!draft.isSeriesLink && pattern.isNotEmpty()) {
            try {
                Regex(pattern, RegexOption.IGNORE_CASE)
            } catch (e: PatternSyntaxException) {
                return AutorecPreviewResult.InvalidRegex(e.description ?: e.message ?: "Invalid regular expression")
            }
        } else {
            null
        }

        val scheduledByRuleCount = if (existingRuleId != null) {
            dvrEntries.values.count {
                it.autorecId == existingRuleId &&
                    (it.state == DvrState.SCHEDULED || it.state == DvrState.RECORDING)
            }
        } else {
            0
        }

        if (draft.daysOfWeek == 0) {
            return AutorecPreviewResult.Ready(
                matches = emptyList(),
                scheduledByRuleCount = scheduledByRuleCount,
                isTooBroad = false,
                hasDuplicateOrLimitCaveat = false,
            )
        }

        if (!draft.hasAnyFilter) {
            return AutorecPreviewResult.Ready(
                matches = emptyList(),
                scheduledByRuleCount = scheduledByRuleCount,
                isTooBroad = true,
                hasDuplicateOrLimitCaveat = false,
            )
        }

        val dvrByEventId = HashMap<Long, DvrEntry>()
        val dvrByChannel = HashMap<Long, MutableList<DvrEntry>>()
        for (entry in dvrEntries.values) {
            entry.eventId?.let { evId ->
                val existing = dvrByEventId[evId]
                if (existing == null || dvrPriorityRank(entry.state) > dvrPriorityRank(existing.state)) {
                    dvrByEventId[evId] = entry
                }
            }
            if (entry.state == DvrState.SCHEDULED || entry.state == DvrState.RECORDING) {
                dvrByChannel.getOrPut(entry.channelId) { ArrayList() }.add(entry)
            }
        }

        val candidateLists: Collection<List<EpgEvent>> = if (draft.channelId != null) {
            listOfNotNull(epgByChannel[draft.channelId])
        } else {
            epgByChannel.values
        }

        val matched = ArrayList<AutorecMatchItem>()
        for (events in candidateLists) {
            for (event in events) {
                // Tvheadend only schedules current or upcoming broadcasts
                if (event.stopEpochSec <= nowEpochSec) continue
                if (!matchesEvent(draft, compiledRegex, event, serverZoneId)) continue

                val linkedDvr = findLinkedDvr(event, dvrEntries, dvrByEventId, dvrByChannel)
                val scheduledByThisRule = existingRuleId != null &&
                    linkedDvr != null &&
                    linkedDvr.autorecId == existingRuleId &&
                    (linkedDvr.state == DvrState.SCHEDULED || linkedDvr.state == DvrState.RECORDING)

                matched.add(
                    AutorecMatchItem(
                        event = event,
                        channel = channelsById[event.channelId],
                        scheduledByThisRule = scheduledByThisRule,
                        linkedDvrState = linkedDvr?.state,
                    ),
                )
            }
        }

        matched.sortWith(
            compareBy<AutorecMatchItem> { it.event.startEpochSec }
                .thenBy { it.channel?.number ?: Int.MAX_VALUE }
                .thenBy { it.event.id },
        )

        val hasCaveat = draft.dupDetect != AutorecDupDetect.ALL ||
            draft.maxCount > 0 ||
            draft.broadcastType != AutorecBroadcastType.ALL

        return AutorecPreviewResult.Ready(
            matches = matched,
            scheduledByRuleCount = scheduledByRuleCount,
            isTooBroad = false,
            hasDuplicateOrLimitCaveat = hasCaveat,
        )
    }

    fun preview(
        entry: AutorecEntry,
        epgByChannel: Map<Long, List<EpgEvent>>,
        channelsById: Map<Long, Channel>,
        dvrEntries: Map<Long, DvrEntry>,
        nowEpochSec: Long,
        serverZoneId: ZoneId,
    ): AutorecPreviewResult = preview(
        draft = entry.toDraft(),
        epgByChannel = epgByChannel,
        channelsById = channelsById,
        dvrEntries = dvrEntries,
        nowEpochSec = nowEpochSec,
        serverZoneId = serverZoneId,
        existingRuleId = entry.id,
    )

    internal fun matchesEvent(
        draft: AutorecDraft,
        compiledRegex: Regex?,
        event: EpgEvent,
        serverZoneId: ZoneId,
    ): Boolean {
        if (draft.channelId != null && event.channelId != draft.channelId) {
            return false
        }

        if (draft.isSeriesLink) {
            if (event.serieslinkUri.isNullOrBlank() || event.serieslinkUri != draft.serieslinkUri) {
                return false
            }
        }

        when (draft.broadcastType) {
            AutorecBroadcastType.ALL -> Unit
            AutorecBroadcastType.NEW_OR_UNKNOWN -> if (event.isRepeat) return false
            AutorecBroadcastType.NEW -> if (!event.isNew) return false
            AutorecBroadcastType.REPEAT -> if (!event.isRepeat) return false
        }

        val durationSec = (event.stopEpochSec - event.startEpochSec).coerceAtLeast(0L)
        if (draft.minDurationSec > 0 && durationSec < draft.minDurationSec) {
            return false
        }
        if (draft.maxDurationSec > 0 && durationSec > draft.maxDurationSec) {
            return false
        }

        val needsZonedStart = draft.hasTimeWindow || draft.daysOfWeek != AutorecDays.EVERY_DAY
        if (needsZonedStart) {
            val zonedStart = Instant.ofEpochSecond(event.startEpochSec).atZone(serverZoneId)
            if (draft.daysOfWeek != AutorecDays.EVERY_DAY) {
                val dayBit = 1 shl (zonedStart.dayOfWeek.value - 1)
                if ((draft.daysOfWeek and dayBit) == 0) {
                    return false
                }
            }
            if (draft.hasTimeWindow) {
                val startMin = draft.startMin!!
                val endMin = draft.startWindowMin!!
                val evMin = zonedStart.hour * 60 + zonedStart.minute
                val inWindow = if (startMin > endMin) {
                    evMin >= startMin || evMin <= endMin
                } else {
                    evMin in startMin..endMin
                }
                if (!inWindow) return false
            }
        }

        // Per dvr_autorec_cmp: skip title regex when matching by serieslinkUri
        if (!draft.isSeriesLink && compiledRegex != null) {
            val textMatched = when {
                draft.mergetext -> {
                    val merged = listOfNotNull(
                        event.title.takeIf { it.isNotBlank() },
                        event.subtitle?.takeIf { it.isNotBlank() },
                        event.summary?.takeIf { it.isNotBlank() },
                        event.description?.takeIf { it.isNotBlank() },
                    ).joinToString(" ")
                    merged.isNotEmpty() && compiledRegex.containsMatchIn(merged)
                }
                draft.fulltext -> {
                    compiledRegex.containsMatchIn(event.title) ||
                        (!event.subtitle.isNullOrEmpty() && compiledRegex.containsMatchIn(event.subtitle)) ||
                        (!event.summary.isNullOrEmpty() && compiledRegex.containsMatchIn(event.summary)) ||
                        (!event.description.isNullOrEmpty() && compiledRegex.containsMatchIn(event.description))
                }
                else -> compiledRegex.containsMatchIn(event.title)
            }
            if (!textMatched) return false
        }

        return true
    }

    private fun findLinkedDvr(
        event: EpgEvent,
        dvrEntries: Map<Long, DvrEntry>,
        dvrByEventId: Map<Long, DvrEntry>,
        dvrByChannel: Map<Long, List<DvrEntry>>,
    ): DvrEntry? {
        event.dvrId?.let { id -> dvrEntries[id]?.let { return it } }
        dvrByEventId[event.id]?.let { return it }
        return dvrByChannel[event.channelId]?.firstOrNull { entry ->
            kotlin.math.abs(entry.startEpochSec - event.startEpochSec) <= 300L &&
                entry.title.equals(event.title, ignoreCase = true)
        }
    }

    private fun dvrPriorityRank(state: DvrState): Int = when (state) {
        DvrState.RECORDING -> 4
        DvrState.SCHEDULED -> 3
        DvrState.COMPLETED -> 2
        DvrState.MISSED -> 1
        DvrState.INVALID -> 0
    }
}
