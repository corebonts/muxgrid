package io.github.corebonts.muxgrid.core.designsystem

import androidx.compose.runtime.Composable
import io.github.corebonts.muxgrid.core.model.AutorecBroadcastType
import io.github.corebonts.muxgrid.core.model.AutorecDays
import io.github.corebonts.muxgrid.core.model.AutorecDupDetect
import io.github.corebonts.muxgrid.core.model.AutorecEntry
import io.github.corebonts.muxgrid.core.model.AutorecMatchMode
import io.github.corebonts.muxgrid.core.model.AutorecPriority
import io.github.corebonts.muxgrid.core.model.DvrConfigInfo

data class LocalizedAutorecDayLabels(
    val everyDay: String,
    val weekdays: String,
    val weekends: String,
    val none: String,
    val shortDays: List<String>, // Mon..Sun (7 items)
)

@Composable
fun rememberLocalizedAutorecDayLabels(): LocalizedAutorecDayLabels = LocalizedAutorecDayLabels(
    everyDay = muxStringResource(MuxGridRes.string.autorec_days_every_day),
    weekdays = muxStringResource(MuxGridRes.string.autorec_days_weekdays),
    weekends = muxStringResource(MuxGridRes.string.autorec_days_weekends),
    none = muxStringResource(MuxGridRes.string.autorec_days_none),
    shortDays = listOf(
        muxStringResource(MuxGridRes.string.autorec_day_mon_short),
        muxStringResource(MuxGridRes.string.autorec_day_tue_short),
        muxStringResource(MuxGridRes.string.autorec_day_wed_short),
        muxStringResource(MuxGridRes.string.autorec_day_thu_short),
        muxStringResource(MuxGridRes.string.autorec_day_fri_short),
        muxStringResource(MuxGridRes.string.autorec_day_sat_short),
        muxStringResource(MuxGridRes.string.autorec_day_sun_short),
    ),
)

fun formatMinutesOfDay(minutes: Int): String {
    val normalized = ((minutes % AutorecEntry.MINUTES_PER_DAY) + AutorecEntry.MINUTES_PER_DAY) % AutorecEntry.MINUTES_PER_DAY
    val h = normalized / 60
    val m = normalized % 60
    return "%02d:%02d".format(h, m)
}

fun formatAutorecDays(
    daysMask: Int,
    labels: LocalizedAutorecDayLabels,
): String {
    val clean = daysMask and AutorecDays.EVERY_DAY
    return when (clean) {
        0 -> labels.none
        AutorecDays.EVERY_DAY -> labels.everyDay
        AutorecDays.WEEKDAYS -> labels.weekdays
        AutorecDays.WEEKENDS -> labels.weekends
        else -> AutorecDays.ALL_BITS.mapIndexedNotNull { idx, bit ->
            if ((clean and bit) != 0) labels.shortDays.getOrNull(idx) else null
        }.joinToString(", ")
    }
}

fun formatAutorecTimeWindow(
    startMin: Int?,
    startWindowMin: Int?,
    anyTimeLabel: String,
): String {
    if (startMin == null || startWindowMin == null ||
        startMin !in 0 until AutorecEntry.MINUTES_PER_DAY ||
        startWindowMin !in 0 until AutorecEntry.MINUTES_PER_DAY
    ) {
        return anyTimeLabel
    }
    return "${formatMinutesOfDay(startMin)}–${formatMinutesOfDay(startWindowMin)}"
}

fun formatAutorecDurationRange(
    minDurationSec: Int,
    maxDurationSec: Int,
): String? {
    val minMin = minDurationSec / 60
    val maxMin = maxDurationSec / 60
    return when {
        minMin > 0 && maxMin > 0 -> "${minMin}–${maxMin} min"
        minMin > 0 -> "≥ $minMin min"
        maxMin > 0 -> "≤ $maxMin min"
        else -> null
    }
}

fun formatAutorecSummaryLine(
    channelName: String?,
    anyChannelLabel: String,
    daysMask: Int,
    startMin: Int?,
    startWindowMin: Int?,
    dayLabels: LocalizedAutorecDayLabels,
): String {
    val parts = ArrayList<String>(3)
    parts.add(channelName ?: anyChannelLabel)
    parts.add(formatAutorecDays(daysMask, dayLabels))
    if (startMin != null && startWindowMin != null &&
        startMin in 0 until AutorecEntry.MINUTES_PER_DAY &&
        startWindowMin in 0 until AutorecEntry.MINUTES_PER_DAY
    ) {
        parts.add("${formatMinutesOfDay(startMin)}–${formatMinutesOfDay(startWindowMin)}")
    }
    return parts.joinToString(" · ")
}

@Composable
fun AutorecMatchMode.localizedLabel(): String = when (this) {
    AutorecMatchMode.EXACT -> muxStringResource(MuxGridRes.string.autorec_match_exact)
    AutorecMatchMode.CONTAINS -> muxStringResource(MuxGridRes.string.autorec_match_contains)
    AutorecMatchMode.REGEX -> muxStringResource(MuxGridRes.string.autorec_match_regex)
}

@Composable
fun AutorecDupDetect.localizedLabel(): String = when (this) {
    AutorecDupDetect.DVR_PROFILE -> muxStringResource(MuxGridRes.string.autorec_dup_dvr_profile)
    AutorecDupDetect.ALL -> muxStringResource(MuxGridRes.string.autorec_dup_all)
    AutorecDupDetect.UNIQUE -> muxStringResource(MuxGridRes.string.autorec_dup_unique)
    AutorecDupDetect.DIFFERENT_EPISODE -> muxStringResource(MuxGridRes.string.autorec_dup_episode)
    AutorecDupDetect.DIFFERENT_SUBTITLE -> muxStringResource(MuxGridRes.string.autorec_dup_subtitle)
    AutorecDupDetect.DIFFERENT_DESCRIPTION -> muxStringResource(MuxGridRes.string.autorec_dup_description)
    AutorecDupDetect.ONCE_PER_DAY -> muxStringResource(MuxGridRes.string.autorec_dup_daily)
    AutorecDupDetect.ONCE_PER_WEEK -> muxStringResource(MuxGridRes.string.autorec_dup_weekly)
    AutorecDupDetect.ONCE_PER_MONTH -> muxStringResource(MuxGridRes.string.autorec_dup_monthly)
}

@Composable
fun AutorecBroadcastType.localizedLabel(): String = when (this) {
    AutorecBroadcastType.ALL -> muxStringResource(MuxGridRes.string.autorec_btype_all)
    AutorecBroadcastType.NEW_OR_UNKNOWN -> muxStringResource(MuxGridRes.string.autorec_btype_new_or_unknown)
    AutorecBroadcastType.NEW -> muxStringResource(MuxGridRes.string.autorec_btype_new)
    AutorecBroadcastType.REPEAT -> muxStringResource(MuxGridRes.string.autorec_btype_repeat)
}

@Composable
fun AutorecPriority.localizedLabel(): String = when (this) {
    AutorecPriority.DEFAULT, AutorecPriority.NOT_SET -> muxStringResource(MuxGridRes.string.autorec_prio_default)
    AutorecPriority.IMPORTANT -> muxStringResource(MuxGridRes.string.autorec_prio_important)
    AutorecPriority.HIGH -> muxStringResource(MuxGridRes.string.autorec_prio_high)
    AutorecPriority.NORMAL -> muxStringResource(MuxGridRes.string.autorec_prio_normal)
    AutorecPriority.LOW -> muxStringResource(MuxGridRes.string.autorec_prio_low)
    AutorecPriority.UNIMPORTANT -> muxStringResource(MuxGridRes.string.autorec_prio_unimportant)
}

fun DvrConfigInfo.displayLabel(defaultProfileLabel: String): String = when {
    name.isNotBlank() -> name.trim()
    comment.isNotBlank() -> comment.trim()
    else -> defaultProfileLabel
}

fun resolveDvrConfigDisplayLabel(
    selectedConfigIdOrName: String?,
    dvrConfigs: List<DvrConfigInfo>,
    defaultProfileLabel: String,
): String {
    val selected = selectedConfigIdOrName?.trim().orEmpty()
    if (selected.isEmpty()) return defaultProfileLabel
    val matched = dvrConfigs.firstOrNull { it.uuid == selected || (it.name.isNotBlank() && it.name == selected) }
    if (matched != null) return matched.displayLabel(defaultProfileLabel)
    // Never expose raw 32-char hex Tvheadend UUIDs in the UI
    val looksLikeUuid = selected.length == 32 && selected.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
    return if (looksLikeUuid) defaultProfileLabel else selected
}

