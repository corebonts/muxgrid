package io.github.corebonts.muxgrid.feature.mobile

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import io.github.corebonts.muxgrid.core.data.PiconModel
import io.github.corebonts.muxgrid.core.designsystem.ChannelPiconBadge
import io.github.corebonts.muxgrid.core.designsystem.DvrStateBadge
import io.github.corebonts.muxgrid.core.designsystem.MuxGridAlphas
import io.github.corebonts.muxgrid.core.designsystem.MuxGridBorders
import io.github.corebonts.muxgrid.core.designsystem.MuxGridColors
import io.github.corebonts.muxgrid.core.designsystem.MuxGridDetailModalLayout
import io.github.corebonts.muxgrid.core.designsystem.MuxGridDivider
import io.github.corebonts.muxgrid.core.designsystem.MuxGridIcons
import io.github.corebonts.muxgrid.core.designsystem.MuxGridModalSheet
import io.github.corebonts.muxgrid.core.designsystem.MuxGridPrimaryActionButton
import io.github.corebonts.muxgrid.core.designsystem.MuxGridRadioOptionRow
import io.github.corebonts.muxgrid.core.designsystem.MuxGridSecondaryButton
import io.github.corebonts.muxgrid.core.designsystem.MuxGridSegmentedControl
import io.github.corebonts.muxgrid.core.designsystem.MuxGridShapes
import io.github.corebonts.muxgrid.core.designsystem.MuxGridSwitch
import io.github.corebonts.muxgrid.core.designsystem.MuxGridType
import io.github.corebonts.muxgrid.core.designsystem.displayLabel
import io.github.corebonts.muxgrid.core.designsystem.formatAutorecDays
import io.github.corebonts.muxgrid.core.designsystem.formatAutorecDurationRange
import io.github.corebonts.muxgrid.core.designsystem.formatAutorecSummaryLine
import io.github.corebonts.muxgrid.core.designsystem.formatAutorecTimeWindow
import io.github.corebonts.muxgrid.core.designsystem.formatEpochDayHm
import io.github.corebonts.muxgrid.core.designsystem.formatEpochHm
import io.github.corebonts.muxgrid.core.designsystem.formatMinutesOfDay
import io.github.corebonts.muxgrid.core.designsystem.localizedLabel
import io.github.corebonts.muxgrid.core.designsystem.rememberLocalizedAutorecDayLabels
import io.github.corebonts.muxgrid.core.designsystem.rememberLocalizedDateLabels
import io.github.corebonts.muxgrid.core.designsystem.resolveDvrConfigDisplayLabel
import io.github.corebonts.muxgrid.core.model.AutorecBroadcastType
import io.github.corebonts.muxgrid.core.model.AutorecDays
import io.github.corebonts.muxgrid.core.model.AutorecDraft
import io.github.corebonts.muxgrid.core.model.AutorecDupDetect
import io.github.corebonts.muxgrid.core.model.AutorecEntry
import io.github.corebonts.muxgrid.core.model.AutorecMatchItem
import io.github.corebonts.muxgrid.core.model.AutorecMatchMode
import io.github.corebonts.muxgrid.core.model.AutorecMatcher
import io.github.corebonts.muxgrid.core.model.AutorecPreviewResult
import io.github.corebonts.muxgrid.core.model.AutorecPriority
import io.github.corebonts.muxgrid.core.model.Channel
import io.github.corebonts.muxgrid.core.model.DvrConfigInfo
import io.github.corebonts.muxgrid.core.model.DvrEntry
import io.github.corebonts.muxgrid.core.model.DvrState
import io.github.corebonts.muxgrid.core.model.EpgEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId
import io.github.corebonts.muxgrid.core.designsystem.R as DesignR

internal data class MobileAutorecEditorRequest(
    val existingId: String? = null,
    val initialDraft: AutorecDraft,
    val sourceEventStartEpochSec: Long? = null,
    val availableSerieslinkUri: String? = null,
)

private val DURATION_STEP_MINUTES = listOf(0, 5, 10, 15, 20, 30, 45, 60, 90, 120, 150, 180, 240)
private val PADDING_STEP_MINUTES = listOf(0L, 1L, 2L, 3L, 5L, 10L, 15L, 20L, 30L)
private val MAX_COUNT_STEPS = listOf(0, 1, 2, 3, 5, 10, 15, 20, 30, 50)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MobileAutorecRuleRow(
    entry: AutorecEntry,
    channel: Channel?,
    scheduledCount: Int,
    busy: Boolean,
    imageLoader: ImageLoader,
    onClick: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
) {
    val dayLabels = rememberLocalizedAutorecDayLabels()
    val anyChannelLabel = stringResource(DesignR.string.autorec_any_channel)
    val summary = remember(entry.channelId, channel?.name, entry.daysOfWeek, entry.startMin, entry.startWindowMin, dayLabels, anyChannelLabel) {
        formatAutorecSummaryLine(
            channelName = channel?.name,
            anyChannelLabel = anyChannelLabel,
            daysMask = entry.daysOfWeek,
            startMin = entry.startMin,
            startWindowMin = entry.startWindowMin,
            dayLabels = dayLabels,
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.alpha(if (entry.enabled) 1f else 0.55f)) {
            if (channel != null) {
                ChannelPiconBadge(
                    channelNumber = channel.formattedNumber,
                    channelName = channel.name,
                    piconModel = channel.icon?.let { PiconModel(channel.id, it) },
                    imageLoader = imageLoader,
                    size = 44.dp,
                )
            } else {
                AnyChannelBadge(size = 44.dp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .alpha(if (entry.enabled) 1f else 0.62f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = entry.displayName,
                    style = MuxGridType.CardTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!entry.enabled) {
                    AutorecStatusPill(
                        label = stringResource(DesignR.string.autorec_status_paused),
                        color = MuxGridColors.TextMuted,
                    )
                } else if (scheduledCount > 0) {
                    AutorecStatusPill(
                        label = pluralStringResource(
                            DesignR.plurals.autorec_scheduled_count,
                            scheduledCount,
                            scheduledCount,
                        ),
                        color = MuxGridColors.AccentSoft,
                    )
                }
            }
            Text(
                text = summary,
                style = MuxGridType.TabularSmall,
                color = MuxGridColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val secondaryHint = when {
                entry.isSeriesLink -> stringResource(DesignR.string.autorec_series_link_badge)
                entry.title.isNotBlank() && !entry.decodedPattern.first.equals(entry.displayName, ignoreCase = true) ->
                    stringResource(DesignR.string.autorec_pattern_label, entry.title)
                entry.decodedPattern.second == AutorecMatchMode.REGEX ->
                    stringResource(DesignR.string.autorec_pattern_label, entry.title)
                else -> null
            }
            if (secondaryHint != null) {
                Text(
                    text = secondaryHint,
                    style = MuxGridType.CardSubtitle,
                    fontSize = 11.5.sp,
                    color = MuxGridColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        MuxGridSwitch(
            checked = entry.enabled,
            onCheckedChange = if (!busy) onToggleEnabled else null,
        )
    }
}

@Composable
internal fun AnyChannelBadge(
    size: androidx.compose.ui.unit.Dp = 44.dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .background(MuxGridColors.PiconSurface, MuxGridShapes.Sm)
            .border(MuxGridBorders.Divider, MuxGridColors.HairlineBorder, MuxGridShapes.Sm),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = MuxGridIcons.Repeat,
            contentDescription = null,
            tint = MuxGridColors.AccentSoft,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
internal fun AutorecStatusPill(
    label: String,
    color: androidx.compose.ui.graphics.Color,
) {
    Text(
        text = label,
        color = color,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        modifier = Modifier
            .clip(MuxGridShapes.Badge)
            .background(color.copy(alpha = MuxGridAlphas.TintFill))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
internal fun MobileAutorecDetailSheet(
    entry: AutorecEntry,
    channels: List<Channel>,
    epgByChannel: Map<Long, List<EpgEvent>>,
    dvrEntries: Map<Long, DvrEntry>,
    nowEpochSec: Long,
    serverZoneId: ZoneId,
    imageLoader: ImageLoader,
    busy: Boolean,
    errorText: String?,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onToggleEnabled: () -> Unit,
    onDelete: () -> Unit,
) {
    val channelById = remember(channels) { channels.associateBy { it.id } }
    val channel = entry.channelId?.let { channelById[it] }
    val dayLabels = rememberLocalizedAutorecDayLabels()
    val anyChannelLabel = stringResource(DesignR.string.autorec_any_channel)
    val anyTimeLabel = stringResource(DesignR.string.autorec_time_any)

    var previewResult by remember(entry.id) { mutableStateOf<AutorecPreviewResult?>(null) }
    LaunchedEffect(entry, epgByChannel, channels, dvrEntries, nowEpochSec / 60L, serverZoneId) {
        previewResult = withContext(Dispatchers.Default) {
            AutorecMatcher.preview(
                entry = entry,
                epgByChannel = epgByChannel,
                channelsById = channelById,
                dvrEntries = dvrEntries,
                nowEpochSec = nowEpochSec,
                serverZoneId = serverZoneId,
            )
        }
    }

    MuxGridModalSheet(
        onDismissRequest = { if (!busy) onDismiss() },
    ) {
        MuxGridDetailModalLayout(
            detailsContent = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (channel != null) {
                        ChannelPiconBadge(
                            channelNumber = channel.formattedNumber,
                            channelName = channel.name,
                            piconModel = channel.icon?.let { PiconModel(channel.id, it) },
                            imageLoader = imageLoader,
                            size = 44.dp,
                        )
                    } else {
                        AnyChannelBadge(size = 44.dp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.displayName, style = MuxGridType.Title, fontSize = 18.sp)
                        val meta = listOf(
                            channel?.name ?: anyChannelLabel,
                            formatAutorecDays(entry.daysOfWeek, dayLabels),
                            formatAutorecTimeWindow(entry.startMin, entry.startWindowMin, anyTimeLabel),
                        ).joinToString(" · ")
                        Text(meta, style = MuxGridType.TabularSmall)
                    }
                    AutorecStatusPill(
                        label = stringResource(if (entry.enabled) DesignR.string.autorec_status_active else DesignR.string.autorec_status_paused),
                        color = if (entry.enabled) MuxGridColors.EmeraldOk else MuxGridColors.TextMuted,
                    )
                }

                // Compact rule details summary
                val detailTags = buildList {
                    if (entry.isSeriesLink) {
                        add(stringResource(DesignR.string.autorec_series_link_badge))
                    } else if (entry.title.isNotBlank()) {
                        add(stringResource(DesignR.string.autorec_pattern_label, entry.title))
                    }
                    if (entry.fulltext) add(stringResource(DesignR.string.autorec_field_fulltext))
                    if (entry.dupDetect != AutorecDupDetect.DVR_PROFILE) add(entry.dupDetect.localizedLabel())
                    if (entry.broadcastType != AutorecBroadcastType.ALL) add(entry.broadcastType.localizedLabel())
                    formatAutorecDurationRange(entry.minDurationSec, entry.maxDurationSec)?.let { add(it) }
                    if (entry.maxCount > 0) add("${stringResource(DesignR.string.autorec_field_max_count)}: ${entry.maxCount}")
                    if (entry.comment.isNotBlank()) add(entry.comment)
                }
                if (detailTags.isNotEmpty()) {
                    Text(
                        text = detailTags.joinToString(" · "),
                        style = MuxGridType.CardSubtitle,
                        color = MuxGridColors.TextSecondary,
                    )
                }

                errorText?.let { err ->
                    Text(text = err, color = MuxGridColors.CoralLive, fontSize = 13.sp)
                }

                MobileAutorecPreviewCard(
                    preview = previewResult,
                    isPaused = !entry.enabled,
                    nowEpochSec = nowEpochSec,
                    serverZoneId = serverZoneId,
                    imageLoader = imageLoader,
                )
            },
            actionsContent = {
                MuxGridPrimaryActionButton(
                    text = stringResource(DesignR.string.autorec_edit_rule),
                    leadingIcon = MuxGridIcons.Edit,
                    enabled = !busy,
                    onClick = onEdit,
                    modifier = Modifier.fillMaxWidth(),
                )
                MuxGridSecondaryButton(
                    text = stringResource(if (entry.enabled) DesignR.string.autorec_pause_rule else DesignR.string.autorec_resume_rule),
                    leadingIcon = if (entry.enabled) MuxGridIcons.Pause else MuxGridIcons.Play,
                    enabled = !busy,
                    onClick = onToggleEnabled,
                    modifier = Modifier.fillMaxWidth(),
                )
                MuxGridSecondaryButton(
                    text = stringResource(DesignR.string.autorec_delete_rule),
                    leadingIcon = MuxGridIcons.Delete,
                    contentColor = MuxGridColors.CoralLive,
                    enabled = !busy,
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
        )
    }
}

@Composable
internal fun MobileAutorecEditorSheet(
    request: MobileAutorecEditorRequest,
    channels: List<Channel>,
    epgByChannel: Map<Long, List<EpgEvent>>,
    dvrEntries: Map<Long, DvrEntry>,
    nowEpochSec: Long,
    serverZoneId: ZoneId,
    imageLoader: ImageLoader,
    onLoadDvrConfigs: suspend () -> Result<List<DvrConfigInfo>>,
    onSave: suspend (existingId: String?, draft: AutorecDraft) -> Result<Unit>,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val isEditing = request.existingId != null
    val channelById = remember(channels) { channels.associateBy { it.id } }
    val dayLabels = rememberLocalizedAutorecDayLabels()

    var draft by remember(request) { mutableStateOf(request.initialDraft) }
    var showMoreOptions by remember(request) { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    var showChannelPicker by remember { mutableStateOf(false) }
    var showDupPicker by remember { mutableStateOf(false) }
    var showBroadcastTypePicker by remember { mutableStateOf(false) }
    var showPriorityPicker by remember { mutableStateOf(false) }
    var showDvrConfigPicker by remember { mutableStateOf(false) }
    var dvrConfigs by remember { mutableStateOf<List<DvrConfigInfo>>(emptyList()) }

    LaunchedEffect(Unit) {
        dvrConfigs = onLoadDvrConfigs().getOrDefault(emptyList())
    }

    var previewResult by remember { mutableStateOf<AutorecPreviewResult?>(null) }
    LaunchedEffect(draft, epgByChannel, channels, dvrEntries, nowEpochSec / 60L, serverZoneId) {
        delay(120L)
        previewResult = withContext(Dispatchers.Default) {
            AutorecMatcher.preview(
                draft = draft,
                epgByChannel = epgByChannel,
                channelsById = channelById,
                dvrEntries = dvrEntries,
                nowEpochSec = nowEpochSec,
                serverZoneId = serverZoneId,
                existingRuleId = request.existingId,
            )
        }
    }

    val emptyCriteriaMsg = stringResource(DesignR.string.autorec_error_empty_criteria)
    val noDaysMsg = stringResource(DesignR.string.autorec_error_no_days)
    val saveFailedMsg = stringResource(DesignR.string.autorec_error_save_failed)
    val invalidRegexTemplate = stringResource(DesignR.string.autorec_error_invalid_regex, "%s")

    MuxGridModalSheet(
        onDismissRequest = { if (!saving) onDismiss() },
        contentSpacing = 14.dp,
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(if (isEditing) DesignR.string.autorec_edit_rule else DesignR.string.autorec_create_rule),
                style = MuxGridType.Title,
                fontSize = 18.sp,
            )
            if (isEditing) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(if (draft.enabled) DesignR.string.autorec_status_active else DesignR.string.autorec_status_paused),
                        style = MuxGridType.TabularSmall,
                        color = if (draft.enabled) MuxGridColors.EmeraldOk else MuxGridColors.TextMuted,
                    )
                    MuxGridSwitch(
                        checked = draft.enabled,
                        onCheckedChange = if (!saving) { { draft = draft.copy(enabled = it) } } else null,
                    )
                }
            }
        }

        // Optional Series Link toggle when broadcast exposes serieslinkUri
        if (!request.availableSerieslinkUri.isNullOrBlank()) {
            EditorToggleRow(
                title = stringResource(DesignR.string.autorec_field_series_link),
                subtitle = stringResource(DesignR.string.autorec_field_series_link_desc),
                checked = draft.isSeriesLink,
                enabled = !saving,
                onCheckedChange = { useLink ->
                    draft = draft.copy(serieslinkUri = if (useLink) request.availableSerieslinkUri else null)
                    errorText = null
                },
            )
        }

        // Title / Pattern + Match Mode + Fulltext
        if (!draft.isSeriesLink) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EditorFieldLabel(stringResource(DesignR.string.autorec_field_title))
                MobileTextInputBox(
                    value = draft.titleQuery,
                    onValueChange = {
                        draft = draft.copy(titleQuery = it)
                        errorText = null
                    },
                    placeholder = stringResource(DesignR.string.autorec_field_title_placeholder),
                    enabled = !saving,
                )
                MuxGridSegmentedControl(
                    options = listOf(AutorecMatchMode.EXACT, AutorecMatchMode.CONTAINS, AutorecMatchMode.REGEX),
                    selectedOption = draft.matchMode,
                    labelFor = { it.localizedLabel() },
                    onSelect = {
                        draft = draft.copy(matchMode = it)
                        errorText = null
                    },
                )
                EditorToggleRow(
                    title = stringResource(DesignR.string.autorec_field_fulltext),
                    subtitle = stringResource(DesignR.string.autorec_field_fulltext_desc),
                    checked = draft.fulltext,
                    enabled = !saving,
                    onCheckedChange = { draft = draft.copy(fulltext = it) },
                )
            }
        }

        // Channel selector
        val selectedChannel = draft.channelId?.let { channelById[it] }
        EditorSelectorRow(
            label = stringResource(DesignR.string.autorec_field_channel),
            value = selectedChannel?.let { "${it.formattedNumber} · ${it.name}" }
                ?: stringResource(DesignR.string.autorec_any_channel),
            enabled = !saving,
            onClick = { showChannelPicker = true },
        )

        // Days of Week
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EditorFieldLabel(stringResource(DesignR.string.autorec_field_days))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DayPresetChip(
                    label = stringResource(DesignR.string.autorec_days_every_day),
                    selected = draft.daysOfWeek == AutorecDays.EVERY_DAY,
                    onClick = { draft = draft.copy(daysOfWeek = AutorecDays.EVERY_DAY) },
                    modifier = Modifier.weight(1f),
                )
                DayPresetChip(
                    label = stringResource(DesignR.string.autorec_days_weekdays),
                    selected = draft.daysOfWeek == AutorecDays.WEEKDAYS,
                    onClick = { draft = draft.copy(daysOfWeek = AutorecDays.WEEKDAYS) },
                    modifier = Modifier.weight(1f),
                )
                DayPresetChip(
                    label = stringResource(DesignR.string.autorec_days_weekends),
                    selected = draft.daysOfWeek == AutorecDays.WEEKENDS,
                    onClick = { draft = draft.copy(daysOfWeek = AutorecDays.WEEKENDS) },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AutorecDays.ALL_BITS.forEachIndexed { idx, bit ->
                    val active = AutorecDays.isSet(draft.daysOfWeek, bit)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(MuxGridShapes.Sm)
                            .background(if (active) MuxGridColors.Accent else MuxGridColors.CardSurface)
                            .border(
                                width = MuxGridBorders.Hairline,
                                color = if (active) MuxGridColors.Accent else MuxGridColors.CardBorder,
                                shape = MuxGridShapes.Sm,
                            )
                            .clickable(enabled = !saving) {
                                draft = draft.copy(daysOfWeek = AutorecDays.toggle(draft.daysOfWeek, bit))
                                errorText = null
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = dayLabels.shortDays[idx],
                            color = if (active) MuxGridColors.OnAccent else MuxGridColors.TextSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Start Time Window
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EditorFieldLabel(stringResource(DesignR.string.autorec_field_time_window))
            MuxGridSegmentedControl(
                options = listOf(false, true),
                selectedOption = draft.hasTimeWindow,
                labelFor = { hasWin ->
                    stringResource(if (hasWin) DesignR.string.autorec_time_window else DesignR.string.autorec_time_any)
                },
                onSelect = { enableWin ->
                    draft = if (enableWin) {
                        val (s, e) = request.sourceEventStartEpochSec?.let {
                            AutorecDraft.timeWindowAround(it, serverZoneId, halfWindowMinutes = 30)
                        } ?: (19 * 60 to 22 * 60)
                        draft.copy(startMin = s, startWindowMin = e)
                    } else {
                        draft.copy(startMin = null, startWindowMin = null)
                    }
                },
            )
            if (request.sourceEventStartEpochSec != null && !draft.hasTimeWindow) {
                val airHm = remember(request.sourceEventStartEpochSec, serverZoneId) {
                    formatEpochHm(request.sourceEventStartEpochSec, serverZoneId)
                }
                Box(
                    modifier = Modifier
                        .clip(MuxGridShapes.Sm)
                        .background(MuxGridColors.CardSurface)
                        .border(MuxGridBorders.Hairline, MuxGridColors.CardBorder, MuxGridShapes.Sm)
                        .clickable(enabled = !saving) {
                            val (s, e) = AutorecDraft.timeWindowAround(request.sourceEventStartEpochSec, serverZoneId, 30)
                            draft = draft.copy(startMin = s, startWindowMin = e)
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(DesignR.string.autorec_time_around_preset, airHm),
                        style = MuxGridType.TabularSmall,
                        color = MuxGridColors.AccentSoft,
                    )
                }
            }
            if (draft.hasTimeWindow) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TimeMinuteStepperCard(
                        label = stringResource(DesignR.string.autorec_time_from),
                        minutes = draft.startMin ?: 0,
                        enabled = !saving,
                        onChange = { next -> draft = draft.copy(startMin = next) },
                        modifier = Modifier.weight(1f),
                    )
                    TimeMinuteStepperCard(
                        label = stringResource(DesignR.string.autorec_time_to),
                        minutes = draft.startWindowMin ?: 0,
                        enabled = !saving,
                        onChange = { next -> draft = draft.copy(startWindowMin = next) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Duplicate Handling
        EditorSelectorRow(
            label = stringResource(DesignR.string.autorec_field_dup_detect),
            value = draft.dupDetect.localizedLabel(),
            enabled = !saving,
            onClick = { showDupPicker = true },
        )

        // Collapsible More Options
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MuxGridShapes.Card)
                .background(MuxGridColors.CardSurfaceAlt)
                .border(MuxGridBorders.Hairline, MuxGridColors.CardBorder, MuxGridShapes.Card),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showMoreOptions = !showMoreOptions }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = MuxGridIcons.Tune,
                    contentDescription = null,
                    tint = MuxGridColors.AccentSoft,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(DesignR.string.autorec_more_options),
                    style = MuxGridType.CardTitle,
                    fontSize = 13.5.sp,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = if (showMoreOptions) MuxGridIcons.ExpandLess else MuxGridIcons.ExpandMore,
                    contentDescription = null,
                    tint = MuxGridColors.TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (showMoreOptions) {
                MuxGridDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Rule Name
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        EditorFieldLabel(stringResource(DesignR.string.autorec_field_rule_name))
                        MobileTextInputBox(
                            value = draft.name,
                            onValueChange = { draft = draft.copy(name = it) },
                            placeholder = stringResource(DesignR.string.autorec_field_rule_name_placeholder),
                            enabled = !saving,
                        )
                    }

                    // Broadcast Type
                    EditorSelectorRow(
                        label = stringResource(DesignR.string.autorec_field_broadcast_type),
                        value = draft.broadcastType.localizedLabel(),
                        enabled = !saving,
                        onClick = { showBroadcastTypePicker = true },
                    )

                    // Min / Max Duration
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        EditorFieldLabel(stringResource(DesignR.string.autorec_field_duration))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IntOptionStepperCard(
                                label = stringResource(DesignR.string.autorec_duration_min),
                                value = draft.minDurationSec / 60,
                                steps = DURATION_STEP_MINUTES,
                                formatValue = { mins ->
                                    if (mins <= 0) stringResource(DesignR.string.autorec_duration_any)
                                    else stringResource(DesignR.string.autorec_duration_minutes_short, mins)
                                },
                                enabled = !saving,
                                onChange = { mins -> draft = draft.copy(minDurationSec = mins * 60) },
                                modifier = Modifier.weight(1f),
                            )
                            IntOptionStepperCard(
                                label = stringResource(DesignR.string.autorec_duration_max),
                                value = draft.maxDurationSec / 60,
                                steps = DURATION_STEP_MINUTES,
                                formatValue = { mins ->
                                    if (mins <= 0) stringResource(DesignR.string.autorec_duration_any)
                                    else stringResource(DesignR.string.autorec_duration_minutes_short, mins)
                                },
                                enabled = !saving,
                                onChange = { mins -> draft = draft.copy(maxDurationSec = mins * 60) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Extra Padding (Start / Stop minutes)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        EditorFieldLabel(stringResource(DesignR.string.autorec_field_padding))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LongOptionStepperCard(
                                label = stringResource(DesignR.string.autorec_padding_start),
                                value = draft.startExtraMin,
                                steps = PADDING_STEP_MINUTES,
                                formatValue = { mins ->
                                    if (mins <= 0L) stringResource(DesignR.string.autorec_padding_default)
                                    else stringResource(DesignR.string.autorec_duration_minutes_short, mins.toInt())
                                },
                                enabled = !saving,
                                onChange = { mins -> draft = draft.copy(startExtraMin = mins) },
                                modifier = Modifier.weight(1f),
                            )
                            LongOptionStepperCard(
                                label = stringResource(DesignR.string.autorec_padding_stop),
                                value = draft.stopExtraMin,
                                steps = PADDING_STEP_MINUTES,
                                formatValue = { mins ->
                                    if (mins <= 0L) stringResource(DesignR.string.autorec_padding_default)
                                    else stringResource(DesignR.string.autorec_duration_minutes_short, mins.toInt())
                                },
                                enabled = !saving,
                                onChange = { mins -> draft = draft.copy(stopExtraMin = mins) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Priority
                    EditorSelectorRow(
                        label = stringResource(DesignR.string.autorec_field_priority),
                        value = draft.priority.localizedLabel(),
                        enabled = !saving,
                        onClick = { showPriorityPicker = true },
                    )

                    // Max Recordings
                    IntOptionStepperCard(
                        label = stringResource(DesignR.string.autorec_field_max_count),
                        value = draft.maxCount,
                        steps = MAX_COUNT_STEPS,
                        formatValue = { count ->
                            if (count <= 0) stringResource(DesignR.string.autorec_unlimited) else count.toString()
                        },
                        enabled = !saving,
                        onChange = { count -> draft = draft.copy(maxCount = count) },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // DVR Profile (only shown when server actually offers >1 DVR profile)
                    if (dvrConfigs.size > 1) {
                        val defaultLabel = stringResource(DesignR.string.autorec_dvr_profile_default)
                        EditorSelectorRow(
                            label = stringResource(DesignR.string.autorec_field_dvr_profile),
                            value = resolveDvrConfigDisplayLabel(draft.configName, dvrConfigs, defaultLabel),
                            enabled = !saving,
                            onClick = { showDvrConfigPicker = true },
                        )
                    }

                    // Subdirectory & Comment
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        EditorFieldLabel(stringResource(DesignR.string.autorec_field_directory))
                        MobileTextInputBox(
                            value = draft.directory,
                            onValueChange = { draft = draft.copy(directory = it) },
                            placeholder = "",
                            enabled = !saving,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        EditorFieldLabel(stringResource(DesignR.string.autorec_field_comment))
                        MobileTextInputBox(
                            value = draft.comment,
                            onValueChange = { draft = draft.copy(comment = it) },
                            placeholder = "",
                            enabled = !saving,
                        )
                    }
                }
            }
        }

        // Live Match Preview
        MobileAutorecPreviewCard(
            preview = previewResult,
            isPaused = !draft.enabled,
            nowEpochSec = nowEpochSec,
            serverZoneId = serverZoneId,
            imageLoader = imageLoader,
        )

        errorText?.let { err ->
            Text(text = err, color = MuxGridColors.CoralLive, fontSize = 13.sp)
        }

        // Action Buttons
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MuxGridPrimaryActionButton(
                text = when {
                    saving -> stringResource(DesignR.string.autorec_saving)
                    isEditing -> stringResource(DesignR.string.autorec_save_changes)
                    else -> stringResource(DesignR.string.autorec_create_rule)
                },
                leadingIcon = MuxGridIcons.Check,
                enabled = !saving,
                onClick = {
                    val regexErr = previewResult as? AutorecPreviewResult.InvalidRegex
                    when {
                        regexErr != null -> errorText = invalidRegexTemplate.format(regexErr.message)
                        draft.daysOfWeek == 0 -> errorText = noDaysMsg
                        !draft.hasAnyFilter -> errorText = emptyCriteriaMsg
                        else -> {
                            scope.launch {
                                saving = true
                                errorText = null
                                try {
                                    onSave(request.existingId, draft)
                                        .onSuccess { onDismiss() }
                                        .onFailure { errorText = it.message ?: saveFailedMsg }
                                } finally {
                                    saving = false
                                }
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            MuxGridSecondaryButton(
                text = stringResource(DesignR.string.common_cancel),
                enabled = !saving,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    // Channel Picker Dialog
    if (showChannelPicker) {
        MobileChannelPickerDialog(
            channels = channels,
            selectedChannelId = draft.channelId,
            imageLoader = imageLoader,
            onSelect = { chId ->
                draft = draft.copy(channelId = chId)
                errorText = null
                showChannelPicker = false
            },
            onDismiss = { showChannelPicker = false },
        )
    }

    if (showDupPicker) {
        MobileOptionPickerDialog(
            title = stringResource(DesignR.string.autorec_field_dup_detect),
            options = AutorecDupDetect.entries,
            selected = draft.dupDetect,
            labelFor = { it.localizedLabel() },
            onSelect = {
                draft = draft.copy(dupDetect = it)
                showDupPicker = false
            },
            onDismiss = { showDupPicker = false },
        )
    }

    if (showBroadcastTypePicker) {
        MobileOptionPickerDialog(
            title = stringResource(DesignR.string.autorec_field_broadcast_type),
            options = AutorecBroadcastType.entries,
            selected = draft.broadcastType,
            labelFor = { it.localizedLabel() },
            onSelect = {
                draft = draft.copy(broadcastType = it)
                showBroadcastTypePicker = false
            },
            onDismiss = { showBroadcastTypePicker = false },
        )
    }

    if (showPriorityPicker) {
        MobileOptionPickerDialog(
            title = stringResource(DesignR.string.autorec_field_priority),
            options = AutorecPriority.selectableEntries,
            selected = if (draft.priority == AutorecPriority.NOT_SET) AutorecPriority.DEFAULT else draft.priority,
            labelFor = { it.localizedLabel() },
            onSelect = {
                draft = draft.copy(priority = it)
                showPriorityPicker = false
            },
            onDismiss = { showPriorityPicker = false },
        )
    }

    if (showDvrConfigPicker) {
        val defaultLabel = stringResource(DesignR.string.autorec_dvr_profile_default)
        val hasUnnamedDefault = dvrConfigs.any { it.name.isBlank() }
        val options = (if (hasUnnamedDefault) emptyList() else listOf("")) + dvrConfigs.map { it.uuid }
        val selectedUuid = when {
            draft.configName.isNullOrBlank() -> dvrConfigs.firstOrNull { it.name.isBlank() }?.uuid ?: ""
            else -> dvrConfigs.firstOrNull { it.uuid == draft.configName || it.name == draft.configName }?.uuid
                ?: draft.configName.orEmpty()
        }
        MobileOptionPickerDialog(
            title = stringResource(DesignR.string.autorec_field_dvr_profile),
            options = options,
            selected = selectedUuid,
            labelFor = { uuid ->
                if (uuid.isEmpty()) {
                    defaultLabel
                } else {
                    dvrConfigs.firstOrNull { it.uuid == uuid }?.displayLabel(defaultLabel) ?: defaultLabel
                }
            },
            onSelect = { uuid ->
                draft = draft.copy(configName = uuid.takeIf { it.isNotBlank() })
                showDvrConfigPicker = false
            },
            onDismiss = { showDvrConfigPicker = false },
        )
    }
}

@Composable
internal fun MobileAutorecPreviewCard(
    preview: AutorecPreviewResult?,
    isPaused: Boolean,
    nowEpochSec: Long,
    serverZoneId: ZoneId,
    imageLoader: ImageLoader,
) {
    var expandedAll by remember { mutableStateOf(false) }
    val dateLabels = rememberLocalizedDateLabels()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MuxGridShapes.Card)
            .background(MuxGridColors.CardSurface)
            .border(MuxGridBorders.Hairline, MuxGridColors.CardBorder, MuxGridShapes.Card)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(DesignR.string.autorec_preview_title),
                style = MuxGridType.Eyebrow,
            )
            if (preview is AutorecPreviewResult.Ready && !preview.isTooBroad) {
                AutorecStatusPill(
                    label = pluralStringResource(
                        DesignR.plurals.autorec_preview_match_count,
                        preview.matches.size,
                        preview.matches.size,
                    ),
                    color = if (preview.matches.isNotEmpty()) MuxGridColors.AccentSoft else MuxGridColors.TextMuted,
                )
            }
        }

        when (preview) {
            null -> Unit
            is AutorecPreviewResult.InvalidRegex -> {
                Text(
                    text = stringResource(DesignR.string.autorec_error_invalid_regex, preview.message),
                    color = MuxGridColors.CoralLive,
                    fontSize = 12.sp,
                )
            }
            is AutorecPreviewResult.Ready -> {
                if (isPaused) {
                    Text(
                        text = stringResource(DesignR.string.autorec_preview_paused_note),
                        style = MuxGridType.CardSubtitle,
                        fontSize = 11.5.sp,
                        color = MuxGridColors.AmberWarn,
                    )
                }
                when {
                    preview.isTooBroad -> {
                        Text(
                            text = stringResource(DesignR.string.autorec_preview_too_broad),
                            style = MuxGridType.CardSubtitle,
                            fontSize = 12.sp,
                            color = MuxGridColors.TextMuted,
                        )
                    }
                    preview.matches.isEmpty() -> {
                        Text(
                            text = stringResource(DesignR.string.autorec_preview_no_matches),
                            style = MuxGridType.CardSubtitle,
                            fontSize = 12.sp,
                            color = MuxGridColors.TextMuted,
                        )
                    }
                    else -> {
                        val visible = if (expandedAll) preview.matches else preview.matches.take(5)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            visible.forEach { item ->
                                MobilePreviewMatchRow(
                                    item = item,
                                    nowEpochSec = nowEpochSec,
                                    serverZoneId = serverZoneId,
                                    dateLabels = dateLabels,
                                    imageLoader = imageLoader,
                                )
                            }
                        }
                        if (preview.matches.size > 5) {
                            Text(
                                text = stringResource(
                                    if (expandedAll) DesignR.string.autorec_preview_show_less else DesignR.string.autorec_preview_show_all,
                                    preview.matches.size,
                                ),
                                color = MuxGridColors.AccentSoft,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(MuxGridShapes.Sm)
                                    .clickable { expandedAll = !expandedAll }
                                    .padding(vertical = 4.dp),
                            )
                        }
                        if (preview.hasDuplicateOrLimitCaveat) {
                            Text(
                                text = stringResource(DesignR.string.autorec_preview_caveat_note),
                                style = MuxGridType.CardSubtitle,
                                fontSize = 11.sp,
                                color = MuxGridColors.TextMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MobilePreviewMatchRow(
    item: AutorecMatchItem,
    nowEpochSec: Long,
    serverZoneId: ZoneId,
    dateLabels: io.github.corebonts.muxgrid.core.designsystem.LocalizedDateLabels,
    imageLoader: ImageLoader,
) {
    val ch = item.channel
    val linkedState = item.linkedDvrState
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MuxGridShapes.Sm)
            .background(MuxGridColors.CardSurfaceAlt)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (ch != null) {
            ChannelPiconBadge(
                channelNumber = ch.formattedNumber,
                channelName = ch.name,
                piconModel = ch.icon?.let { PiconModel(ch.id, it) },
                imageLoader = imageLoader,
                size = 28.dp,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = item.event.title,
                style = MuxGridType.CardTitle,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val dayHm = formatEpochDayHm(item.event.startEpochSec, nowEpochSec, serverZoneId, dateLabels)
            val stopHm = formatEpochHm(item.event.stopEpochSec, serverZoneId)
            val meta = listOfNotNull(ch?.name, "$dayHm–$stopHm").joinToString(" · ")
            Text(
                text = meta,
                style = MuxGridType.TabularSmall,
                fontSize = 11.sp,
                color = MuxGridColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (item.scheduledByThisRule) {
            DvrStateBadge(state = linkedState ?: DvrState.SCHEDULED)
        } else if (linkedState == DvrState.RECORDING || linkedState == DvrState.SCHEDULED) {
            DvrStateBadge(state = linkedState)
        }
    }
}

@Composable
private fun EditorFieldLabel(text: String) {
    Text(
        text = text,
        style = MuxGridType.CardTitle,
        fontSize = 12.5.sp,
        color = MuxGridColors.TextSecondary,
    )
}

@Composable
private fun MobileTextInputBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    enabled: Boolean,
) {
    val style = TextStyle(
        color = MuxGridColors.TextPrimary,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clip(MuxGridShapes.Control)
            .background(MuxGridColors.CardSurface)
            .border(MuxGridBorders.Hairline, MuxGridColors.CardBorder, MuxGridShapes.Control)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = style,
            cursorBrush = SolidColor(MuxGridColors.AccentSoft),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = style.copy(color = MuxGridColors.TextMuted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                inner()
            },
        )
    }
}

@Composable
private fun EditorToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MuxGridShapes.Control)
            .background(MuxGridColors.CardSurface)
            .border(MuxGridBorders.Hairline, MuxGridColors.CardBorder, MuxGridShapes.Control)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MuxGridType.CardTitle, fontSize = 13.sp)
            Text(text = subtitle, style = MuxGridType.CardSubtitle, fontSize = 11.5.sp)
        }
        MuxGridSwitch(checked = checked, onCheckedChange = if (enabled) onCheckedChange else null)
    }
}

@Composable
private fun EditorSelectorRow(
    label: String,
    value: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MuxGridShapes.Control)
            .background(MuxGridColors.CardSurface)
            .border(MuxGridBorders.Hairline, MuxGridColors.CardBorder, MuxGridShapes.Control)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MuxGridType.CardSubtitle,
                fontSize = 11.5.sp,
                color = MuxGridColors.TextMuted,
            )
            Text(
                text = value,
                style = MuxGridType.CardTitle,
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = MuxGridIcons.ChevronRight,
            contentDescription = null,
            tint = MuxGridColors.TextSecondary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun DayPresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(30.dp)
            .clip(MuxGridShapes.Sm)
            .background(if (selected) MuxGridColors.AccentContainer else MuxGridColors.CardSurface)
            .border(
                width = MuxGridBorders.Hairline,
                color = if (selected) MuxGridColors.Accent else MuxGridColors.CardBorder,
                shape = MuxGridShapes.Sm,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) MuxGridColors.AccentSoft else MuxGridColors.TextSecondary,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TimeMinuteStepperCard(
    label: String,
    minutes: Int,
    enabled: Boolean,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    fun shift(deltaMin: Int) {
        val total = AutorecEntry.MINUTES_PER_DAY
        onChange(((minutes + deltaMin) % total + total) % total)
    }

    Column(
        modifier = modifier
            .clip(MuxGridShapes.Control)
            .background(MuxGridColors.CardSurface)
            .border(MuxGridBorders.Hairline, MuxGridColors.CardBorder, MuxGridShapes.Control)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text = label, style = MuxGridType.CardSubtitle, fontSize = 11.sp, color = MuxGridColors.TextMuted)
        Text(text = formatMinutesOfDay(minutes), style = MuxGridType.Title, fontSize = 16.sp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            MiniStepPill("−1h", enabled, { shift(-60) }, Modifier.weight(1f))
            MiniStepPill("−15", enabled, { shift(-15) }, Modifier.weight(1f))
            MiniStepPill("+15", enabled, { shift(15) }, Modifier.weight(1f))
            MiniStepPill("+1h", enabled, { shift(60) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun IntOptionStepperCard(
    label: String,
    value: Int,
    steps: List<Int>,
    formatValue: @Composable (Int) -> String,
    enabled: Boolean,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentIdx = steps.indexOfLast { it <= value }.coerceAtLeast(0)
    val canDec = currentIdx > 0 || value > steps.first()
    val canInc = currentIdx < steps.lastIndex
    Column(
        modifier = modifier
            .clip(MuxGridShapes.Control)
            .background(MuxGridColors.CardSurface)
            .border(MuxGridBorders.Hairline, MuxGridColors.CardBorder, MuxGridShapes.Control)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text = label, style = MuxGridType.CardSubtitle, fontSize = 11.sp, color = MuxGridColors.TextMuted)
        Text(text = formatValue(value), style = MuxGridType.CardTitle, fontSize = 13.5.sp, maxLines = 1)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MiniStepPill(
                label = "−",
                enabled = enabled && canDec,
                onClick = {
                    val next = if (value > steps[currentIdx]) steps[currentIdx] else steps[(currentIdx - 1).coerceAtLeast(0)]
                    onChange(next)
                },
                modifier = Modifier.weight(1f),
            )
            MiniStepPill(
                label = "+",
                enabled = enabled && canInc,
                onClick = { onChange(steps[(currentIdx + 1).coerceAtMost(steps.lastIndex)]) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun LongOptionStepperCard(
    label: String,
    value: Long,
    steps: List<Long>,
    formatValue: @Composable (Long) -> String,
    enabled: Boolean,
    onChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentIdx = steps.indexOfLast { it <= value }.coerceAtLeast(0)
    val canDec = currentIdx > 0 || value > steps.first()
    val canInc = currentIdx < steps.lastIndex
    Column(
        modifier = modifier
            .clip(MuxGridShapes.Control)
            .background(MuxGridColors.CardSurface)
            .border(MuxGridBorders.Hairline, MuxGridColors.CardBorder, MuxGridShapes.Control)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text = label, style = MuxGridType.CardSubtitle, fontSize = 11.sp, color = MuxGridColors.TextMuted)
        Text(text = formatValue(value), style = MuxGridType.CardTitle, fontSize = 13.5.sp, maxLines = 1)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MiniStepPill(
                label = "−",
                enabled = enabled && canDec,
                onClick = {
                    val next = if (value > steps[currentIdx]) steps[currentIdx] else steps[(currentIdx - 1).coerceAtLeast(0)]
                    onChange(next)
                },
                modifier = Modifier.weight(1f),
            )
            MiniStepPill(
                label = "+",
                enabled = enabled && canInc,
                onClick = { onChange(steps[(currentIdx + 1).coerceAtMost(steps.lastIndex)]) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MiniStepPill(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(28.dp)
            .clip(MuxGridShapes.Sm)
            .background(MuxGridColors.CardSurfaceElevated.copy(alpha = if (enabled) 1f else 0.4f))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (enabled) MuxGridColors.TextPrimary else MuxGridColors.TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun MobileChannelPickerDialog(
    channels: List<Channel>,
    selectedChannelId: Long?,
    imageLoader: ImageLoader,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    var filter by remember { mutableStateOf("") }
    val filtered = remember(channels, filter) {
        val q = filter.trim()
        if (q.isEmpty()) channels
        else channels.filter {
            it.name.contains(q, ignoreCase = true) || it.formattedNumber.contains(q, ignoreCase = true)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MuxGridShapes.Dialog,
        containerColor = MuxGridColors.ModalSurface,
        titleContentColor = MuxGridColors.TextPrimary,
        textContentColor = MuxGridColors.TextSecondary,
        title = { Text(stringResource(DesignR.string.autorec_pick_channel_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MobileTextInputBox(
                    value = filter,
                    onValueChange = { filter = it },
                    placeholder = stringResource(DesignR.string.autorec_pick_channel_search),
                    enabled = true,
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (filter.isBlank()) {
                        item(key = "any_channel") {
                            MuxGridRadioOptionRow(
                                label = stringResource(DesignR.string.autorec_any_channel),
                                selected = selectedChannelId == null,
                                onClick = { onSelect(null) },
                            )
                        }
                    }
                    items(filtered, key = { it.id }) { ch ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MuxGridShapes.Sm)
                                .background(
                                    if (ch.id == selectedChannelId) MuxGridColors.AccentContainer else MuxGridColors.CardSurface,
                                )
                                .clickable { onSelect(ch.id) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ChannelPiconBadge(
                                channelNumber = ch.formattedNumber,
                                channelName = ch.name,
                                piconModel = ch.icon?.let { PiconModel(ch.id, it) },
                                imageLoader = imageLoader,
                                size = 28.dp,
                            )
                            Text(
                                text = "${ch.formattedNumber} · ${ch.name}",
                                color = MuxGridColors.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (ch.id == selectedChannelId) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (ch.id == selectedChannelId) {
                                Icon(
                                    imageVector = MuxGridIcons.Check,
                                    contentDescription = null,
                                    tint = MuxGridColors.Accent,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(DesignR.string.common_close), color = MuxGridColors.TextSecondary)
            }
        },
    )
}

@Composable
private fun <T> MobileOptionPickerDialog(
    title: String,
    options: List<T>,
    selected: T,
    labelFor: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MuxGridShapes.Dialog,
        containerColor = MuxGridColors.ModalSurface,
        titleContentColor = MuxGridColors.TextPrimary,
        textContentColor = MuxGridColors.TextSecondary,
        title = { Text(title) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(options) { option ->
                    MuxGridRadioOptionRow(
                        label = labelFor(option),
                        selected = option == selected,
                        onClick = { onSelect(option) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(DesignR.string.common_close), color = MuxGridColors.TextSecondary)
            }
        },
    )
}
