package io.github.corebonts.muxgrid.core.model

import java.time.Instant
import java.time.ZoneId

/**
 * HTSP weekday bitmask constants matching Tvheadend's `daysOfWeek` (`0x01` Mon .. `0x40` Sun).
 */
object AutorecDays {
    const val MONDAY = 0x01
    const val TUESDAY = 0x02
    const val WEDNESDAY = 0x04
    const val THURSDAY = 0x08
    const val FRIDAY = 0x10
    const val SATURDAY = 0x20
    const val SUNDAY = 0x40

    const val WEEKDAYS = MONDAY or TUESDAY or WEDNESDAY or THURSDAY or FRIDAY
    const val WEEKENDS = SATURDAY or SUNDAY
    const val EVERY_DAY = WEEKDAYS or WEEKENDS

    val ALL_BITS: List<Int> = listOf(
        MONDAY,
        TUESDAY,
        WEDNESDAY,
        THURSDAY,
        FRIDAY,
        SATURDAY,
        SUNDAY,
    )

    fun isSet(mask: Int, bit: Int): Boolean = (mask and bit) != 0

    fun toggle(mask: Int, bit: Int): Int = mask xor bit
}

/**
 * Tvheadend `DVR_AUTOREC_RECORD_*` duplicate detection policy values (`dupDetect` on HTSP wire).
 */
enum class AutorecDupDetect(val wireValue: Int) {
    DVR_PROFILE(15),
    ALL(0),
    UNIQUE(14),
    DIFFERENT_EPISODE(1),
    DIFFERENT_SUBTITLE(2),
    DIFFERENT_DESCRIPTION(3),
    ONCE_PER_DAY(5),
    ONCE_PER_WEEK(4),
    ONCE_PER_MONTH(12),
    ;

    companion object {
        fun fromWire(raw: Int?): AutorecDupDetect =
            entries.firstOrNull { it.wireValue == raw } ?: DVR_PROFILE
    }
}

/**
 * Tvheadend `DVR_AUTOREC_BTYPE_*` broadcast type filter values (`broadcastType` on HTSP wire).
 */
enum class AutorecBroadcastType(val wireValue: Int) {
    ALL(0),
    NEW_OR_UNKNOWN(1),
    NEW(3),
    REPEAT(2),
    ;

    companion object {
        fun fromWire(raw: Int?): AutorecBroadcastType =
            entries.firstOrNull { it.wireValue == raw } ?: ALL
    }
}

/**
 * Tvheadend `DVR_PRIO_*` recording priority values (`priority` on HTSP wire).
 */
enum class AutorecPriority(val wireValue: Int) {
    DEFAULT(6),
    IMPORTANT(0),
    HIGH(1),
    NORMAL(2),
    LOW(3),
    UNIMPORTANT(4),
    NOT_SET(5),
    ;

    companion object {
        val selectableEntries: List<AutorecPriority> = listOf(
            DEFAULT,
            IMPORTANT,
            HIGH,
            NORMAL,
            LOW,
            UNIMPORTANT,
        )

        fun fromWire(raw: Int?): AutorecPriority =
            entries.firstOrNull { it.wireValue == raw } ?: DEFAULT
    }
}

/**
 * User-friendly title matching mode mapped cleanly to/from Tvheadend's `title` regex field.
 */
enum class AutorecMatchMode {
    EXACT,
    CONTAINS,
    REGEX,
}

/**
 * Bidirectional codec converting user-friendly [AutorecMatchMode] queries to Tvheadend regex
 * patterns and back without mangling custom WebUI regular expressions.
 */
object AutorecPatternCodec {
    private val REGEX_META_CHARS = setOf(
        '\\', '.', '^', '$', '*', '+', '?', '(', ')', '[', ']', '{', '}', '|',
    )

    fun escapeLiteral(literal: String): String {
        if (literal.isEmpty()) return ""
        val sb = StringBuilder(literal.length + 8)
        for (ch in literal) {
            if (ch in REGEX_META_CHARS) {
                sb.append('\\')
            }
            sb.append(ch)
        }
        return sb.toString()
    }

    fun encode(query: String, mode: AutorecMatchMode): String {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return ""
        return when (mode) {
            AutorecMatchMode.EXACT -> "^${escapeLiteral(trimmed)}$"
            AutorecMatchMode.CONTAINS -> escapeLiteral(trimmed)
            AutorecMatchMode.REGEX -> trimmed
        }
    }

    fun decode(rawRegex: String): Pair<String, AutorecMatchMode> {
        if (rawRegex.isEmpty()) return "" to AutorecMatchMode.CONTAINS
        if (rawRegex.length > 2 && rawRegex.startsWith("^") && rawRegex.endsWith("$")) {
            val inner = rawRegex.substring(1, rawRegex.length - 1)
            val unescaped = tryUnescapeLiteral(inner)
            if (unescaped != null) {
                return unescaped to AutorecMatchMode.EXACT
            }
        }
        val unescaped = tryUnescapeLiteral(rawRegex)
        if (unescaped != null) {
            return unescaped to AutorecMatchMode.CONTAINS
        }
        return rawRegex to AutorecMatchMode.REGEX
    }

    private fun tryUnescapeLiteral(pattern: String): String? {
        val sb = StringBuilder(pattern.length)
        var i = 0
        while (i < pattern.length) {
            val ch = pattern[i]
            if (ch == '\\') {
                if (i + 1 >= pattern.length) return null
                val next = pattern[i + 1]
                if (next !in REGEX_META_CHARS) return null
                sb.append(next)
                i += 2
            } else if (ch in REGEX_META_CHARS) {
                return null
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }
}

/**
 * Tvheadend DVR configuration profile returned by HTSP `getDvrConfigs`.
 */
data class DvrConfigInfo(
    val uuid: String,
    val name: String,
    val comment: String = "",
)

/**
 * Tvheadend automatic recording rule (`autorecEntryAdd` / `autorecEntryUpdate`).
 */
data class AutorecEntry(
    val id: String,
    val enabled: Boolean = true,
    val name: String = "",
    val title: String = "",
    val fulltext: Boolean = false,
    val mergetext: Boolean = false,
    val channelId: Long? = null,
    val daysOfWeek: Int = AutorecDays.EVERY_DAY,
    val startMin: Int? = null,
    val startWindowMin: Int? = null,
    val minDurationSec: Int = 0,
    val maxDurationSec: Int = 0,
    val dupDetect: AutorecDupDetect = AutorecDupDetect.DVR_PROFILE,
    val broadcastType: AutorecBroadcastType = AutorecBroadcastType.ALL,
    val priority: AutorecPriority = AutorecPriority.DEFAULT,
    val startExtraMin: Long = 0L,
    val stopExtraMin: Long = 0L,
    val maxCount: Int = 0,
    val retentionDays: Int = 0,
    val removalDays: Int = 0,
    val directory: String = "",
    val comment: String = "",
    val serieslinkUri: String? = null,
    val configId: String? = null,
    val owner: String? = null,
    val creator: String? = null,
) {
    val hasTimeWindow: Boolean
        get() = startMin != null && startWindowMin != null &&
            startMin in 0 until MINUTES_PER_DAY &&
            startWindowMin in 0 until MINUTES_PER_DAY

    val isSeriesLink: Boolean
        get() = !serieslinkUri.isNullOrBlank()

    val decodedPattern: Pair<String, AutorecMatchMode>
        get() = AutorecPatternCodec.decode(title)

    val displayName: String
        get() = when {
            name.isNotBlank() -> name.trim()
            title.isNotBlank() -> decodedPattern.first.ifBlank { title.trim() }
            !serieslinkUri.isNullOrBlank() -> serieslinkUri
            else -> id.take(8)
        }

    fun toDraft(): AutorecDraft {
        val (decodedQuery, mode) = AutorecPatternCodec.decode(title)
        return AutorecDraft(
            enabled = enabled,
            name = name,
            titleQuery = decodedQuery,
            matchMode = mode,
            fulltext = fulltext,
            mergetext = mergetext,
            channelId = channelId,
            daysOfWeek = daysOfWeek,
            startMin = startMin?.takeIf { hasTimeWindow },
            startWindowMin = startWindowMin?.takeIf { hasTimeWindow },
            minDurationSec = minDurationSec.coerceAtLeast(0),
            maxDurationSec = maxDurationSec.coerceAtLeast(0),
            dupDetect = dupDetect,
            broadcastType = broadcastType,
            priority = priority,
            startExtraMin = startExtraMin.coerceAtLeast(0L),
            stopExtraMin = stopExtraMin.coerceAtLeast(0L),
            maxCount = maxCount.coerceAtLeast(0),
            retentionDays = retentionDays.coerceAtLeast(0),
            removalDays = removalDays.coerceAtLeast(0),
            directory = directory,
            comment = comment,
            serieslinkUri = serieslinkUri?.takeIf { it.isNotBlank() },
            configName = configId?.takeIf { it.isNotBlank() },
        )
    }

    companion object {
        const val MINUTES_PER_DAY = 24 * 60
    }
}

/**
 * Editable snapshot for creating or updating a Tvheadend autorec rule and evaluating live EPG preview.
 */
data class AutorecDraft(
    val enabled: Boolean = true,
    val name: String = "",
    val titleQuery: String = "",
    val matchMode: AutorecMatchMode = AutorecMatchMode.CONTAINS,
    val fulltext: Boolean = false,
    val mergetext: Boolean = false,
    val channelId: Long? = null,
    val daysOfWeek: Int = AutorecDays.EVERY_DAY,
    val startMin: Int? = null,
    val startWindowMin: Int? = null,
    val minDurationSec: Int = 0,
    val maxDurationSec: Int = 0,
    val dupDetect: AutorecDupDetect = AutorecDupDetect.DVR_PROFILE,
    val broadcastType: AutorecBroadcastType = AutorecBroadcastType.ALL,
    val priority: AutorecPriority = AutorecPriority.DEFAULT,
    val startExtraMin: Long = 0L,
    val stopExtraMin: Long = 0L,
    val maxCount: Int = 0,
    val retentionDays: Int = 0,
    val removalDays: Int = 0,
    val directory: String = "",
    val comment: String = "",
    val serieslinkUri: String? = null,
    val configName: String? = null,
) {
    val encodedTitlePattern: String
        get() = AutorecPatternCodec.encode(titleQuery, matchMode)

    val hasTimeWindow: Boolean
        get() = startMin != null && startWindowMin != null &&
            startMin in 0 until AutorecEntry.MINUTES_PER_DAY &&
            startWindowMin in 0 until AutorecEntry.MINUTES_PER_DAY

    val isSeriesLink: Boolean
        get() = !serieslinkUri.isNullOrBlank()

    val effectiveName: String
        get() = name.trim().ifBlank { titleQuery.trim() }

    /**
     * Returns whether this draft has at least one matching constraint (matching Tvheadend's
     * super-wildcard guard in `dvr_autorec_cmp`).
     */
    val hasAnyFilter: Boolean
        get() = channelId != null ||
            encodedTitlePattern.isNotEmpty() ||
            minDurationSec > 0 ||
            (maxDurationSec > 0 && maxDurationSec <= 24 * 3600) ||
            !serieslinkUri.isNullOrBlank()

    companion object {
        /**
         * Creates an easy-to-use default draft pre-filled from a specific EPG broadcast:
         * Exact title match on the broadcast's channel, every day, any time (with [aroundStartMin]
         * available for one-tap ±30m time window restriction).
         */
        fun fromEpgEvent(
            event: EpgEvent,
            useSeriesLinkIfAvailable: Boolean = false,
        ): AutorecDraft {
            val cleanTitle = event.title.trim()
            val seriesLink = if (useSeriesLinkIfAvailable) event.serieslinkUri?.takeIf { it.isNotBlank() } else null
            return AutorecDraft(
                enabled = true,
                name = cleanTitle,
                titleQuery = cleanTitle,
                matchMode = AutorecMatchMode.EXACT,
                fulltext = false,
                channelId = event.channelId,
                daysOfWeek = AutorecDays.EVERY_DAY,
                serieslinkUri = seriesLink,
            )
        }

        /**
         * Creates a default draft pre-filled from an existing one-off DVR recording's title/channel.
         */
        fun fromDvrEntry(entry: DvrEntry): AutorecDraft {
            val cleanTitle = entry.title.trim()
            return AutorecDraft(
                enabled = true,
                name = cleanTitle,
                titleQuery = cleanTitle,
                matchMode = AutorecMatchMode.EXACT,
                fulltext = false,
                channelId = entry.channelId.takeIf { it > 0L },
                daysOfWeek = AutorecDays.EVERY_DAY,
            )
        }

        /**
         * Computes a `[startMin, startWindowMin]` pair centered around [eventStartEpochSec]
         * with `±halfWindowMinutes` (clamped cleanly across midnight).
         */
        fun timeWindowAround(
            eventStartEpochSec: Long,
            zoneId: ZoneId,
            halfWindowMinutes: Int = 30,
        ): Pair<Int, Int> {
            val zoned = Instant.ofEpochSecond(eventStartEpochSec).atZone(zoneId)
            val centerMin = zoned.hour * 60 + zoned.minute
            val total = AutorecEntry.MINUTES_PER_DAY
            val start = ((centerMin - halfWindowMinutes) % total + total) % total
            val end = ((centerMin + halfWindowMinutes) % total + total) % total
            return start to end
        }
    }
}
