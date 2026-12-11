package io.github.corebonts.muxgrid.core.htsp

import io.github.corebonts.muxgrid.core.model.AutorecBroadcastType
import io.github.corebonts.muxgrid.core.model.AutorecDays
import io.github.corebonts.muxgrid.core.model.AutorecDupDetect
import io.github.corebonts.muxgrid.core.model.AutorecEntry
import io.github.corebonts.muxgrid.core.model.AutorecPriority
import io.github.corebonts.muxgrid.core.model.Channel
import io.github.corebonts.muxgrid.core.model.ChannelTag
import io.github.corebonts.muxgrid.core.model.DvrEntry
import io.github.corebonts.muxgrid.core.model.DvrState
import io.github.corebonts.muxgrid.core.model.EpgEvent
import io.github.corebonts.muxgrid.core.model.StreamTicket
import java.io.IOException

open class HtspException(message: String, cause: Throwable? = null) : IOException(message, cause)

class HtspAuthException(message: String) : HtspException(message)

class HtspNoAccessException(message: String) : HtspException(message)

typealias TicketResult = StreamTicket

data class SysTimeResult(
    val timeEpochSec: Long,
    val timezone: String?,
    val gmtOffsetSec: Long,
)

data class HtspFileInfo(
    val handleId: Long,
    val size: Long,
    val mtime: Long,
)

enum class ProbeOutcome {
    GRANTED,
    NO_ACCESS,
    UNSUPPORTED,
    ERROR,
}

data class HtspPortProbeResult(
    val reachable: Boolean,
    val serverName: String? = null,
    val serverVersion: String? = null,
    val htspVersion: Int? = null,
    val serverCapabilities: List<String> = emptyList(),
    val error: String? = null,
)

data class HtspCapabilityProbeResult(
    val connected: Boolean,
    val authSucceeded: Boolean,
    val isAuthError: Boolean = false,
    val connectionError: String? = null,
    val serverName: String = "Tvheadend",
    val serverVersion: String = "",
    val htspVersion: Int? = null,
    val serverCapabilities: List<String> = emptyList(),
    val streamingOutcome: ProbeOutcome = ProbeOutcome.ERROR,
    val dvrOutcome: ProbeOutcome = ProbeOutcome.ERROR,
    val passProfilePresent: Boolean? = null,
    val availableProfiles: List<String> = emptyList(),
    val clockOffsetMs: Long? = null,
    val freeDiskBytes: Long? = null,
    val totalDiskBytes: Long? = null,
    val diskSpaceError: String? = null,
)

data class ChannelUpdateDelta(
    val id: Long,
    val number: Int? = null,
    val numberMinor: Int? = null,
    val name: String? = null,
    val icon: String? = null,
    val hasIconField: Boolean = false,
    val tagIds: List<Long>? = null,
    val isRadio: Boolean? = null,
    val eventId: Long? = null,
    val hasEventIdField: Boolean = false,
    val nextEventId: Long? = null,
    val hasNextEventIdField: Boolean = false,
)

data class TagUpdateDelta(
    val id: Long,
    val name: String? = null,
    val icon: String? = null,
    val index: Int? = null,
    val memberChannelIds: Set<Long>? = null,
)

data class EventUpdateDelta(
    val id: Long,
    val channelId: Long? = null,
    val startEpochSec: Long? = null,
    val stopEpochSec: Long? = null,
    val title: String? = null,
    val subtitle: String? = null,
    val summary: String? = null,
    val description: String? = null,
    val nextEventId: Long? = null,
    val dvrId: Long? = null,
    val hasDvrIdField: Boolean = false,
    val serieslinkUri: String? = null,
    val hasSerieslinkUriField: Boolean = false,
    val isNew: Boolean? = null,
    val isRepeat: Boolean? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
)

data class DvrEntryUpdateDelta(
    val id: Long,
    val channelId: Long? = null,
    val startEpochSec: Long? = null,
    val stopEpochSec: Long? = null,
    val title: String? = null,
    val subtitle: String? = null,
    val description: String? = null,
    val state: DvrState? = null,
    val error: String? = null,
    val hasErrorField: Boolean = false,
    val dataSize: Long? = null,
    val playPositionSec: Long? = null,
    val playCount: Int? = null,
    val autorecId: String? = null,
    val hasAutorecIdField: Boolean = false,
    val eventId: Long? = null,
    val hasEventIdField: Boolean = false,
)

sealed interface HtspPushEvent {
    data object SyncStarting : HtspPushEvent
    data object InitialSyncCompleted : HtspPushEvent

    data class TagAdd(val tag: ChannelTag) : HtspPushEvent
    data class TagUpdate(val delta: TagUpdateDelta) : HtspPushEvent
    data class TagDelete(val tagId: Long) : HtspPushEvent

    data class ChannelAdd(val channel: Channel) : HtspPushEvent
    data class ChannelUpdate(val delta: ChannelUpdateDelta) : HtspPushEvent
    data class ChannelDelete(val channelId: Long) : HtspPushEvent

    data class EventAdd(val event: EpgEvent) : HtspPushEvent
    data class EventUpdate(val delta: EventUpdateDelta) : HtspPushEvent
    data class EventDelete(val eventId: Long) : HtspPushEvent

    data class DvrEntryAdd(val entry: DvrEntry) : HtspPushEvent
    data class DvrEntryUpdate(val delta: DvrEntryUpdateDelta) : HtspPushEvent
    data class DvrEntryDelete(val entryId: Long) : HtspPushEvent

    data class AutorecEntryAdd(val entry: AutorecEntry) : HtspPushEvent
    data class AutorecEntryUpdate(val entry: AutorecEntry) : HtspPushEvent
    data class AutorecEntryDelete(val entryId: String) : HtspPushEvent
}

internal object HtspMessageParser {

    fun parsePushEvent(method: String, msg: HtsMap): HtspPushEvent? = when (method) {
        "initialSyncCompleted" -> HtspPushEvent.InitialSyncCompleted
        "tagAdd" -> {
            val id = msg.getLong("tagId") ?: return null
            val name = msg.getString("tagName") ?: return null
            HtspPushEvent.TagAdd(
                ChannelTag(
                    id = id,
                    name = name,
                    icon = msg.getString("tagIcon"),
                    index = msg.getInt("tagIndex") ?: 0,
                    memberChannelIds = msg.getLongList("tagMembers").toSet(),
                ),
            )
        }
        "tagUpdate" -> {
            val id = msg.getLong("tagId") ?: return null
            HtspPushEvent.TagUpdate(
                TagUpdateDelta(
                    id = id,
                    name = msg.getString("tagName"),
                    icon = msg.getString("tagIcon"),
                    index = msg.getInt("tagIndex"),
                    memberChannelIds = if (msg.containsKey("tagMembers")) msg.getLongList("tagMembers").toSet() else null,
                ),
            )
        }
        "tagDelete" -> msg.getLong("tagId")?.let { HtspPushEvent.TagDelete(it) }
        "channelAdd" -> {
            val id = msg.getLong("channelId") ?: return null
            val services = msg.getMapList("services")
            val isRadio = services.any { svc ->
                svc.getString("type").equals("Radio", ignoreCase = true) ||
                    svc.getLong("content") == 2L
            }
            HtspPushEvent.ChannelAdd(
                Channel(
                    id = id,
                    number = msg.getInt("channelNumber") ?: 0,
                    numberMinor = msg.getInt("channelNumberMinor") ?: 0,
                    name = msg.getString("channelName") ?: "",
                    icon = msg.getString("channelIcon"),
                    tagIds = msg.getLongList("tags"),
                    isRadio = isRadio,
                    eventId = msg.getLong("eventId"),
                    nextEventId = msg.getLong("nextEventId"),
                ),
            )
        }
        "channelUpdate" -> {
            val id = msg.getLong("channelId") ?: return null
            val hasServices = msg.containsKey("services")
            val isRadio = if (hasServices) {
                msg.getMapList("services").any { svc ->
                    svc.getString("type").equals("Radio", ignoreCase = true) ||
                        svc.getLong("content") == 2L
                }
            } else {
                null
            }
            HtspPushEvent.ChannelUpdate(
                ChannelUpdateDelta(
                    id = id,
                    number = msg.getInt("channelNumber"),
                    numberMinor = msg.getInt("channelNumberMinor"),
                    name = msg.getString("channelName"),
                    icon = msg.getString("channelIcon"),
                    hasIconField = msg.containsKey("channelIcon"),
                    tagIds = if (msg.containsKey("tags")) msg.getLongList("tags") else null,
                    isRadio = isRadio,
                    eventId = msg.getLong("eventId"),
                    hasEventIdField = msg.containsKey("eventId"),
                    nextEventId = msg.getLong("nextEventId"),
                    hasNextEventIdField = msg.containsKey("nextEventId"),
                ),
            )
        }
        "channelDelete" -> msg.getLong("channelId")?.let { HtspPushEvent.ChannelDelete(it) }
        "eventAdd" -> {
            val id = msg.getLong("eventId") ?: return null
            val channelId = msg.getLong("channelId") ?: return null
            val start = msg.getLong("start") ?: return null
            val stop = msg.getLong("stop") ?: return null
            HtspPushEvent.EventAdd(
                EpgEvent(
                    id = id,
                    channelId = channelId,
                    startEpochSec = start,
                    stopEpochSec = stop,
                    title = msg.getString("title") ?: "",
                    subtitle = msg.getString("subtitle"),
                    summary = msg.getString("summary"),
                    description = msg.getString("description"),
                    nextEventId = msg.getLong("nextEventId"),
                    dvrId = msg.getLong("dvrId")?.takeIf { it > 0L },
                    serieslinkUri = msg.getString("serieslinkUri")?.takeIf { it.isNotBlank() },
                    isNew = msg.getBoolean("isNew") == true,
                    isRepeat = msg.getBoolean("isRepeat") == true,
                    seasonNumber = msg.getInt("seasonNumber")?.takeIf { it > 0 },
                    episodeNumber = msg.getInt("episodeNumber")?.takeIf { it > 0 },
                ),
            )
        }
        "eventUpdate" -> {
            val id = msg.getLong("eventId") ?: return null
            HtspPushEvent.EventUpdate(
                EventUpdateDelta(
                    id = id,
                    channelId = msg.getLong("channelId"),
                    startEpochSec = msg.getLong("start"),
                    stopEpochSec = msg.getLong("stop"),
                    title = msg.getString("title"),
                    subtitle = msg.getString("subtitle"),
                    summary = msg.getString("summary"),
                    description = msg.getString("description"),
                    nextEventId = msg.getLong("nextEventId"),
                    dvrId = msg.getLong("dvrId")?.takeIf { it > 0L },
                    hasDvrIdField = msg.containsKey("dvrId"),
                    serieslinkUri = msg.getString("serieslinkUri")?.takeIf { it.isNotBlank() },
                    hasSerieslinkUriField = msg.containsKey("serieslinkUri"),
                    isNew = if (msg.containsKey("isNew")) msg.getBoolean("isNew") == true else null,
                    isRepeat = if (msg.containsKey("isRepeat")) msg.getBoolean("isRepeat") == true else null,
                    seasonNumber = msg.getInt("seasonNumber")?.takeIf { it > 0 },
                    episodeNumber = msg.getInt("episodeNumber")?.takeIf { it > 0 },
                ),
            )
        }
        "eventDelete" -> msg.getLong("eventId")?.let { HtspPushEvent.EventDelete(it) }
        "dvrEntryAdd" -> {
            val id = msg.getLong("id") ?: return null
            HtspPushEvent.DvrEntryAdd(
                DvrEntry(
                    id = id,
                    channelId = msg.getLong("channel") ?: 0L,
                    startEpochSec = msg.getLong("start") ?: 0L,
                    stopEpochSec = msg.getLong("stop") ?: 0L,
                    title = msg.getString("title") ?: "",
                    subtitle = msg.getString("subtitle"),
                    description = msg.getString("description"),
                    state = DvrState.fromHtsp(msg.getString("state")),
                    error = msg.getString("error"),
                    dataSize = msg.getLong("dataSize") ?: 0L,
                    playPositionSec = msg.getLong("playposition") ?: 0L,
                    playCount = msg.getInt("playcount") ?: 0,
                    autorecId = msg.getString("autorecId")?.takeIf { it.isNotBlank() },
                    eventId = msg.getLong("eventId")?.takeIf { it > 0L },
                ),
            )
        }
        "dvrEntryUpdate" -> {
            val id = msg.getLong("id") ?: return null
            HtspPushEvent.DvrEntryUpdate(
                DvrEntryUpdateDelta(
                    id = id,
                    channelId = msg.getLong("channel"),
                    startEpochSec = msg.getLong("start"),
                    stopEpochSec = msg.getLong("stop"),
                    title = msg.getString("title"),
                    subtitle = msg.getString("subtitle"),
                    description = msg.getString("description"),
                    state = msg.getString("state")?.let { DvrState.fromHtsp(it) },
                    error = msg.getString("error"),
                    hasErrorField = msg.containsKey("error"),
                    dataSize = msg.getLong("dataSize"),
                    playPositionSec = msg.getLong("playposition"),
                    playCount = msg.getInt("playcount"),
                    autorecId = msg.getString("autorecId")?.takeIf { it.isNotBlank() },
                    hasAutorecIdField = msg.containsKey("autorecId"),
                    eventId = msg.getLong("eventId")?.takeIf { it > 0L },
                    hasEventIdField = msg.containsKey("eventId"),
                ),
            )
        }
        "dvrEntryDelete" -> msg.getLong("id")?.let { HtspPushEvent.DvrEntryDelete(it) }
        "autorecEntryAdd" -> parseAutorecEntry(msg)?.let { HtspPushEvent.AutorecEntryAdd(it) }
        "autorecEntryUpdate" -> parseAutorecEntry(msg)?.let { HtspPushEvent.AutorecEntryUpdate(it) }
        "autorecEntryDelete" -> msg.getString("id")?.takeIf { it.isNotBlank() }?.let {
            HtspPushEvent.AutorecEntryDelete(it)
        }
        else -> null
    }

    private fun parseAutorecEntry(msg: HtsMap): AutorecEntry? {
        val id = msg.getString("id")?.takeIf { it.isNotBlank() } ?: return null
        val rawStart = msg.getInt("start")
        val rawStartWindow = msg.getInt("startWindow")
        val validWindow = rawStart != null && rawStartWindow != null &&
            rawStart in 0 until AutorecEntry.MINUTES_PER_DAY &&
            rawStartWindow in 0 until AutorecEntry.MINUTES_PER_DAY

        return AutorecEntry(
            id = id,
            enabled = msg.getBoolean("enabled") ?: true,
            name = msg.getString("name") ?: "",
            title = msg.getString("title") ?: "",
            fulltext = msg.getBoolean("fulltext") == true,
            mergetext = msg.getBoolean("mergetext") == true,
            channelId = msg.getLong("channel")?.takeIf { it >= 0L },
            daysOfWeek = msg.getInt("daysOfWeek") ?: AutorecDays.EVERY_DAY,
            startMin = if (validWindow) rawStart else null,
            startWindowMin = if (validWindow) rawStartWindow else null,
            minDurationSec = (msg.getInt("minDuration") ?: msg.getInt("minduration") ?: 0).coerceAtLeast(0),
            maxDurationSec = (msg.getInt("maxDuration") ?: msg.getInt("maxduration") ?: 0).coerceAtLeast(0),
            dupDetect = AutorecDupDetect.fromWire(msg.getInt("dupDetect")),
            broadcastType = AutorecBroadcastType.fromWire(msg.getInt("broadcastType")),
            priority = AutorecPriority.fromWire(msg.getInt("priority")),
            startExtraMin = (msg.getLong("startExtra") ?: 0L).coerceAtLeast(0L),
            stopExtraMin = (msg.getLong("stopExtra") ?: 0L).coerceAtLeast(0L),
            maxCount = (msg.getInt("maxCount") ?: 0).coerceAtLeast(0),
            retentionDays = (msg.getInt("retention") ?: 0).coerceAtLeast(0),
            removalDays = (msg.getInt("removal") ?: 0).coerceAtLeast(0),
            directory = msg.getString("directory") ?: "",
            comment = msg.getString("comment") ?: "",
            serieslinkUri = msg.getString("serieslinkUri")?.takeIf { it.isNotBlank() },
            configId = msg.getString("configId")?.takeIf { it.isNotBlank() },
            owner = msg.getString("owner")?.takeIf { it.isNotBlank() },
            creator = msg.getString("creator")?.takeIf { it.isNotBlank() },
        )
    }
}
