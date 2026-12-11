package io.github.corebonts.muxgrid.feature.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import io.github.corebonts.muxgrid.core.data.PiconModel
import io.github.corebonts.muxgrid.core.designsystem.ChannelPiconBadge
import io.github.corebonts.muxgrid.core.designsystem.DvrStateBadge
import io.github.corebonts.muxgrid.core.designsystem.LocalizedDateLabels
import io.github.corebonts.muxgrid.core.designsystem.MuxGridAlphas
import io.github.corebonts.muxgrid.core.designsystem.MuxGridBorders
import io.github.corebonts.muxgrid.core.designsystem.MuxGridColors
import io.github.corebonts.muxgrid.core.designsystem.MuxGridDetailModalLayout
import io.github.corebonts.muxgrid.core.designsystem.MuxGridDivider
import io.github.corebonts.muxgrid.core.designsystem.MuxGridIcons
import io.github.corebonts.muxgrid.core.designsystem.MuxGridRadii
import io.github.corebonts.muxgrid.core.designsystem.MuxGridRadioOptionRow
import io.github.corebonts.muxgrid.core.designsystem.MuxGridRes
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
import io.github.corebonts.muxgrid.core.designsystem.muxPluralStringResource
import io.github.corebonts.muxgrid.core.designsystem.muxStringResource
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

internal const val TV_AUTOREC_SHELF_KEY = "tv_autorec"

internal data class TvAutorecEditorRequest(
    val existingId: String? = null,
    val initialDraft: AutorecDraft,
    val sourceEventStartEpochSec: Long? = null,
    val availableSerieslinkUri: String? = null,
)

private val TV_DURATION_STEPS = listOf(0, 5, 10, 15, 20, 30, 45, 60, 90, 120, 150, 180, 240)
private val TV_PADDING_STEPS = listOf(0L, 1L, 2L, 3L, 5L, 10L, 15L, 20L, 30L)
private val TV_MAX_COUNT_STEPS = listOf(0, 1, 2, 3, 5, 10, 15, 20, 30, 50)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TvAutorecShelf(
    title: String,
    rules: List<AutorecEntry>,
    rowState: LazyListState,
    channelById: Map<Long, Channel>,
    scheduledCountByRule: Map<String, Int>,
    imageLoader: ImageLoader,
    cardFocusRequesters: MutableMap<String, FocusRequester>,
    onFocusRule: (AutorecEntry) -> Unit,
    onClickRule: (AutorecEntry) -> Unit,
) {
    val dayLabels = rememberLocalizedAutorecDayLabels()
    val anyChannelLabel = muxStringResource(MuxGridRes.string.autorec_any_channel)
    val activeLabel = muxStringResource(MuxGridRes.string.autorec_status_active)
    val pausedLabel = muxStringResource(MuxGridRes.string.autorec_status_paused)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MuxGridType.Eyebrow,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        LazyRow(
            state = rowState,
            modifier = Modifier
                .focusGroup()
                .focusRestorer(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
        ) {
            items(
                items = rules,
                key = { it.id },
                contentType = { "autorec_card" },
            ) { rule ->
                val ch = rule.channelId?.let { channelById[it] }
                val focusKey = "${TV_AUTOREC_SHELF_KEY}_${rule.id}"
                val cardFocusRequester = remember(focusKey) { FocusRequester() }
                val piconModel = remember(ch?.id, ch?.icon) {
                    ch?.icon?.let { PiconModel(ch.id, it) }
                }
                val isFocusedState = remember(focusKey) { mutableStateOf(false) }
                val summary = remember(rule.channelId, ch?.name, rule.daysOfWeek, rule.startMin, rule.startWindowMin, dayLabels, anyChannelLabel) {
                    formatAutorecSummaryLine(
                        channelName = ch?.name,
                        anyChannelLabel = anyChannelLabel,
                        daysMask = rule.daysOfWeek,
                        startMin = rule.startMin,
                        startWindowMin = rule.startWindowMin,
                        dayLabels = dayLabels,
                    )
                }
                val scheduledCount = scheduledCountByRule[rule.id] ?: 0

                DisposableEffect(focusKey) {
                    cardFocusRequesters[focusKey] = cardFocusRequester
                    onDispose {
                        if (cardFocusRequesters[focusKey] === cardFocusRequester) {
                            cardFocusRequesters.remove(focusKey)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .width(292.dp)
                        .tvFocusableSurface(
                            focusedState = isFocusedState,
                            cornerRadius = MuxGridRadii.Card,
                            containerColor = MuxGridColors.CardSurface,
                            focusedContainerColor = MuxGridColors.CardSurfaceElevated,
                            focusBorderColor = MuxGridColors.FocusBorder,
                            focusBorderWidth = MuxGridBorders.FocusedCard,
                            unfocusedBorderColor = MuxGridColors.CardBorder,
                            unfocusedBorderWidth = MuxGridBorders.Hairline,
                            topHighlightColor = MuxGridColors.CardTopHighlight,
                            focusedScale = 1.015f,
                        )
                        .focusRequester(cardFocusRequester)
                        .onFocusChanged { state ->
                            val focused = state.isFocused
                            if (isFocusedState.value != focused) isFocusedState.value = focused
                            if (focused) onFocusRule(rule)
                        }
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = { onClickRule(rule) },
                        )
                        .clearAndSetSemantics {
                            role = Role.Button
                            contentDescription = rule.displayName
                        }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.alpha(if (rule.enabled) 1f else 0.6f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (ch != null) {
                            ChannelPiconBadge(
                                channelNumber = ch.formattedNumber,
                                channelName = ch.name,
                                piconModel = piconModel,
                                imageLoader = imageLoader,
                                size = 40.dp,
                            )
                        } else {
                            TvAnyChannelBadge(size = 40.dp)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = rule.displayName,
                                style = MuxGridType.CardTitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = summary,
                                style = MuxGridType.TabularSmall,
                                color = MuxGridColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val badgeColor = if (rule.enabled) MuxGridColors.EmeraldOk else MuxGridColors.TextMuted
                        Text(
                            text = if (rule.enabled) activeLabel else pausedLabel,
                            color = badgeColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .background(badgeColor.copy(alpha = MuxGridAlphas.TintFill), MuxGridShapes.Badge)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                        if (scheduledCount > 0) {
                            Text(
                                text = muxPluralStringResource(
                                    MuxGridRes.plurals.autorec_scheduled_count,
                                    scheduledCount,
                                    scheduledCount,
                                ),
                                color = MuxGridColors.AccentSoft,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .background(MuxGridColors.AccentSoft.copy(alpha = MuxGridAlphas.TintFill), MuxGridShapes.Badge)
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TvAnyChannelBadge(
    size: androidx.compose.ui.unit.Dp = 40.dp,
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
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
internal fun TvAutorecDetailDialog(
    entry: AutorecEntry,
    channels: List<Channel>,
    epgByChannel: Map<Long, List<EpgEvent>>,
    dvrEntries: Map<Long, DvrEntry>,
    nowEpochSec: Long,
    serverZoneId: ZoneId,
    imageLoader: ImageLoader,
    busy: Boolean,
    errorText: String?,
    hasConfirmOpen: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onToggleEnabled: () -> Unit,
    onDelete: () -> Unit,
) {
    val channelById = remember(channels) { channels.associateBy { it.id } }
    val channel = entry.channelId?.let { channelById[it] }
    val dayLabels = rememberLocalizedAutorecDayLabels()
    val anyChannelLabel = muxStringResource(MuxGridRes.string.autorec_any_channel)
    val anyTimeLabel = muxStringResource(MuxGridRes.string.autorec_time_any)
    val primaryFocusRequester = remember { FocusRequester() }

    LaunchedEffect(entry.id, hasConfirmOpen) {
        if (!hasConfirmOpen) {
            withFrameNanos { }
            runCatching { primaryFocusRequester.requestFocus() }
        }
    }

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

    TvModalDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        minWidth = 600.dp,
        maxWidth = 760.dp,
        maxHeight = 480.dp,
        scrollable = false,
    ) {
        MuxGridDetailModalLayout(
            isSplitLayout = true,
            actionsColumnWidth = 220.dp,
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
                        TvAnyChannelBadge(size = 44.dp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.displayName, style = MuxGridType.Title, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val meta = listOf(
                            channel?.name ?: anyChannelLabel,
                            formatAutorecDays(entry.daysOfWeek, dayLabels),
                            formatAutorecTimeWindow(entry.startMin, entry.startWindowMin, anyTimeLabel),
                        ).joinToString(" · ")
                        Text(meta, style = MuxGridType.TabularSmall)
                    }
                    val statusColor = if (entry.enabled) MuxGridColors.EmeraldOk else MuxGridColors.TextMuted
                    Text(
                        text = muxStringResource(if (entry.enabled) MuxGridRes.string.autorec_status_active else MuxGridRes.string.autorec_status_paused),
                        color = statusColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .background(statusColor.copy(alpha = MuxGridAlphas.TintFill), MuxGridShapes.Badge)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }

                val detailTags = buildList {
                    if (entry.isSeriesLink) {
                        add(muxStringResource(MuxGridRes.string.autorec_series_link_badge))
                    } else if (entry.title.isNotBlank()) {
                        add(muxStringResource(MuxGridRes.string.autorec_pattern_label, entry.title))
                    }
                    if (entry.fulltext) add(muxStringResource(MuxGridRes.string.autorec_field_fulltext))
                    if (entry.dupDetect != AutorecDupDetect.DVR_PROFILE) add(entry.dupDetect.localizedLabel())
                    if (entry.broadcastType != AutorecBroadcastType.ALL) add(entry.broadcastType.localizedLabel())
                    formatAutorecDurationRange(entry.minDurationSec, entry.maxDurationSec)?.let { add(it) }
                    if (entry.maxCount > 0) add("${muxStringResource(MuxGridRes.string.autorec_field_max_count)}: ${entry.maxCount}")
                }
                if (detailTags.isNotEmpty()) {
                    Text(
                        text = detailTags.joinToString(" · "),
                        style = MuxGridType.CardSubtitle,
                        color = MuxGridColors.TextSecondary,
                    )
                }

                errorText?.let { err ->
                    Text(err, color = MuxGridColors.CoralLive, fontSize = 13.sp)
                }

                TvAutorecPreviewPanel(
                    preview = previewResult,
                    isPaused = !entry.enabled,
                    nowEpochSec = nowEpochSec,
                    serverZoneId = serverZoneId,
                    imageLoader = imageLoader,
                    modifier = Modifier.weight(1f, fill = false),
                    maxListHeight = 220.dp,
                )
            },
            actionsContent = {
                Button(
                    enabled = !busy,
                    onClick = onEdit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(primaryFocusRequester),
                    shape = tvButtonShape(),
                    colors = tvPrimaryButtonColors(),
                ) {
                    Icon(MuxGridIcons.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(muxStringResource(MuxGridRes.string.autorec_edit_rule), fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
                Button(
                    enabled = !busy,
                    onClick = onToggleEnabled,
                    modifier = Modifier.fillMaxWidth(),
                    shape = tvButtonShape(),
                    colors = tvDialogSecondaryButtonColors(),
                ) {
                    Icon(
                        imageVector = if (entry.enabled) MuxGridIcons.Pause else MuxGridIcons.Play,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = muxStringResource(if (entry.enabled) MuxGridRes.string.autorec_pause_rule else MuxGridRes.string.autorec_resume_rule),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Button(
                    enabled = !busy,
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth(),
                    shape = tvButtonShape(),
                    colors = tvDialogDestructiveButtonColors(),
                ) {
                    Icon(MuxGridIcons.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(muxStringResource(MuxGridRes.string.autorec_delete_rule), maxLines = 1, softWrap = false)
                }
                Button(
                    enabled = !busy,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = tvButtonShape(),
                    colors = tvDialogSecondaryButtonColors(),
                ) {
                    Icon(MuxGridIcons.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(muxStringResource(MuxGridRes.string.common_close), maxLines = 1, softWrap = false)
                }
            },
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun TvAutorecEditorDialog(
    request: TvAutorecEditorRequest,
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
    val saveFocusRequester = remember { FocusRequester() }
    val formScrollState = rememberScrollState()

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

    val subDialogOpen = showChannelPicker || showDupPicker || showBroadcastTypePicker || showPriorityPicker || showDvrConfigPicker

    LaunchedEffect(Unit) {
        dvrConfigs = onLoadDvrConfigs().getOrDefault(emptyList())
    }

    LaunchedEffect(subDialogOpen) {
        if (!subDialogOpen) {
            withFrameNanos { }
            runCatching { saveFocusRequester.requestFocus() }
        }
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

    val emptyCriteriaMsg = muxStringResource(MuxGridRes.string.autorec_error_empty_criteria)
    val noDaysMsg = muxStringResource(MuxGridRes.string.autorec_error_no_days)
    val saveFailedMsg = muxStringResource(MuxGridRes.string.autorec_error_save_failed)
    val invalidRegexTemplate = muxStringResource(MuxGridRes.string.autorec_error_invalid_regex, "%s")

    TvModalDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        minWidth = 760.dp,
        maxWidth = 900.dp,
        maxHeight = 500.dp,
        scrollable = false,
    ) {
        // Dialog header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = muxStringResource(if (isEditing) MuxGridRes.string.autorec_edit_rule else MuxGridRes.string.autorec_create_rule),
                style = MuxGridType.Title,
                fontSize = 18.sp,
            )
            if (isEditing) {
                TvEditorToggleChip(
                    label = muxStringResource(if (draft.enabled) MuxGridRes.string.autorec_status_active else MuxGridRes.string.autorec_status_paused),
                    checked = draft.enabled,
                    enabled = !saving,
                    onToggle = { draft = draft.copy(enabled = !draft.enabled) },
                )
            }
        }

        // Two-pane split: Scrollable Form (Left) + Always-visible Live Match Preview & Actions (Right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.Top,
        ) {
            // Left Pane: Form Controls
            Column(
                modifier = Modifier
                    .weight(1.2f)
                    .verticalScroll(formScrollState)
                    .padding(end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!request.availableSerieslinkUri.isNullOrBlank()) {
                    TvEditorSwitchRow(
                        title = muxStringResource(MuxGridRes.string.autorec_field_series_link),
                        subtitle = muxStringResource(MuxGridRes.string.autorec_field_series_link_desc),
                        checked = draft.isSeriesLink,
                        enabled = !saving,
                        onToggle = {
                            draft = draft.copy(
                                serieslinkUri = if (draft.isSeriesLink) null else request.availableSerieslinkUri,
                            )
                            errorText = null
                        },
                    )
                }

                if (!draft.isSeriesLink) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = muxStringResource(MuxGridRes.string.autorec_field_title),
                            style = MuxGridType.CardSubtitle,
                            fontSize = 12.sp,
                            color = MuxGridColors.TextSecondary,
                        )
                        TvTextInputBox(
                            value = draft.titleQuery,
                            onValueChange = {
                                draft = draft.copy(titleQuery = it)
                                errorText = null
                            },
                            placeholder = muxStringResource(MuxGridRes.string.autorec_field_title_placeholder),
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
                            isTv = true,
                        )
                        TvEditorSwitchRow(
                            title = muxStringResource(MuxGridRes.string.autorec_field_fulltext),
                            subtitle = muxStringResource(MuxGridRes.string.autorec_field_fulltext_desc),
                            checked = draft.fulltext,
                            enabled = !saving,
                            onToggle = { draft = draft.copy(fulltext = !draft.fulltext) },
                        )
                    }
                }

                // Channel selector
                val selectedChannel = draft.channelId?.let { channelById[it] }
                TvEditorSelectorRow(
                    label = muxStringResource(MuxGridRes.string.autorec_field_channel),
                    value = selectedChannel?.let { "${it.formattedNumber} · ${it.name}" }
                        ?: muxStringResource(MuxGridRes.string.autorec_any_channel),
                    enabled = !saving,
                    onClick = { showChannelPicker = true },
                )

                // Days of Week
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = muxStringResource(MuxGridRes.string.autorec_field_days),
                        style = MuxGridType.CardSubtitle,
                        fontSize = 12.sp,
                        color = MuxGridColors.TextSecondary,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusGroup()
                            .focusRestorer(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TvFilterChip(
                            label = muxStringResource(MuxGridRes.string.autorec_days_every_day),
                            selected = draft.daysOfWeek == AutorecDays.EVERY_DAY,
                            onClick = { draft = draft.copy(daysOfWeek = AutorecDays.EVERY_DAY) },
                        )
                        TvFilterChip(
                            label = muxStringResource(MuxGridRes.string.autorec_days_weekdays),
                            selected = draft.daysOfWeek == AutorecDays.WEEKDAYS,
                            onClick = { draft = draft.copy(daysOfWeek = AutorecDays.WEEKDAYS) },
                        )
                        TvFilterChip(
                            label = muxStringResource(MuxGridRes.string.autorec_days_weekends),
                            selected = draft.daysOfWeek == AutorecDays.WEEKENDS,
                            onClick = { draft = draft.copy(daysOfWeek = AutorecDays.WEEKENDS) },
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusGroup()
                            .focusRestorer(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AutorecDays.ALL_BITS.forEachIndexed { idx, bit ->
                            val active = AutorecDays.isSet(draft.daysOfWeek, bit)
                            TvDayToggleChip(
                                label = dayLabels.shortDays[idx],
                                selected = active,
                                enabled = !saving,
                                onClick = {
                                    draft = draft.copy(daysOfWeek = AutorecDays.toggle(draft.daysOfWeek, bit))
                                    errorText = null
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Start Time Window
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = muxStringResource(MuxGridRes.string.autorec_field_time_window),
                        style = MuxGridType.CardSubtitle,
                        fontSize = 12.sp,
                        color = MuxGridColors.TextSecondary,
                    )
                    MuxGridSegmentedControl(
                        options = listOf(false, true),
                        selectedOption = draft.hasTimeWindow,
                        labelFor = { hasWin ->
                            muxStringResource(if (hasWin) MuxGridRes.string.autorec_time_window else MuxGridRes.string.autorec_time_any)
                        },
                        onSelect = { enableWin ->
                            draft = if (enableWin) {
                                val (s, e) = request.sourceEventStartEpochSec?.let {
                                    AutorecDraft.timeWindowAround(it, serverZoneId, 30)
                                } ?: (19 * 60 to 22 * 60)
                                draft.copy(startMin = s, startWindowMin = e)
                            } else {
                                draft.copy(startMin = null, startWindowMin = null)
                            }
                        },
                        isTv = true,
                    )
                    if (request.sourceEventStartEpochSec != null && !draft.hasTimeWindow) {
                        val airHm = remember(request.sourceEventStartEpochSec, serverZoneId) {
                            formatEpochHm(request.sourceEventStartEpochSec, serverZoneId)
                        }
                        TvFilterChip(
                            label = muxStringResource(MuxGridRes.string.autorec_time_around_preset, airHm),
                            selected = false,
                            unselectedContainerColor = MuxGridColors.CardSurface,
                            unselectedContentColor = MuxGridColors.AccentSoft,
                            onClick = {
                                val (s, e) = AutorecDraft.timeWindowAround(request.sourceEventStartEpochSec, serverZoneId, 30)
                                draft = draft.copy(startMin = s, startWindowMin = e)
                            },
                        )
                    }
                    if (draft.hasTimeWindow) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TvTimeStepperCard(
                                label = muxStringResource(MuxGridRes.string.autorec_time_from),
                                minutes = draft.startMin ?: 0,
                                enabled = !saving,
                                onChange = { draft = draft.copy(startMin = it) },
                                modifier = Modifier.weight(1f),
                            )
                            TvTimeStepperCard(
                                label = muxStringResource(MuxGridRes.string.autorec_time_to),
                                minutes = draft.startWindowMin ?: 0,
                                enabled = !saving,
                                onChange = { draft = draft.copy(startWindowMin = it) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Duplicate Handling
                TvEditorSelectorRow(
                    label = muxStringResource(MuxGridRes.string.autorec_field_dup_detect),
                    value = draft.dupDetect.localizedLabel(),
                    enabled = !saving,
                    onClick = { showDupPicker = true },
                )

                // Collapsible More Options
                TvEditorSelectorRow(
                    label = muxStringResource(MuxGridRes.string.autorec_more_options),
                    value = if (showMoreOptions) muxStringResource(MuxGridRes.string.a11y_collapse)
                    else muxStringResource(MuxGridRes.string.a11y_expand),
                    enabled = !saving,
                    leadingIcon = MuxGridIcons.Tune,
                    trailingIcon = if (showMoreOptions) MuxGridIcons.ExpandLess else MuxGridIcons.ExpandMore,
                    onClick = { showMoreOptions = !showMoreOptions },
                )

                if (showMoreOptions) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MuxGridColors.CardSurfaceAlt, MuxGridShapes.Card)
                            .border(MuxGridBorders.Hairline, MuxGridColors.CardBorder, MuxGridShapes.Card)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = muxStringResource(MuxGridRes.string.autorec_field_rule_name),
                                style = MuxGridType.CardSubtitle,
                                fontSize = 11.5.sp,
                            )
                            TvTextInputBox(
                                value = draft.name,
                                onValueChange = { draft = draft.copy(name = it) },
                                placeholder = muxStringResource(MuxGridRes.string.autorec_field_rule_name_placeholder),
                                enabled = !saving,
                            )
                        }

                        TvEditorSelectorRow(
                            label = muxStringResource(MuxGridRes.string.autorec_field_broadcast_type),
                            value = draft.broadcastType.localizedLabel(),
                            enabled = !saving,
                            onClick = { showBroadcastTypePicker = true },
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TvIntStepperCard(
                                label = "${muxStringResource(MuxGridRes.string.autorec_field_duration)} (${muxStringResource(MuxGridRes.string.autorec_duration_min)})",
                                value = draft.minDurationSec / 60,
                                steps = TV_DURATION_STEPS,
                                formatValue = { mins ->
                                    if (mins <= 0) muxStringResource(MuxGridRes.string.autorec_duration_any)
                                    else muxStringResource(MuxGridRes.string.autorec_duration_minutes_short, mins)
                                },
                                enabled = !saving,
                                onChange = { mins -> draft = draft.copy(minDurationSec = mins * 60) },
                                modifier = Modifier.weight(1f),
                            )
                            TvIntStepperCard(
                                label = "${muxStringResource(MuxGridRes.string.autorec_field_duration)} (${muxStringResource(MuxGridRes.string.autorec_duration_max)})",
                                value = draft.maxDurationSec / 60,
                                steps = TV_DURATION_STEPS,
                                formatValue = { mins ->
                                    if (mins <= 0) muxStringResource(MuxGridRes.string.autorec_duration_any)
                                    else muxStringResource(MuxGridRes.string.autorec_duration_minutes_short, mins)
                                },
                                enabled = !saving,
                                onChange = { mins -> draft = draft.copy(maxDurationSec = mins * 60) },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TvLongStepperCard(
                                label = "${muxStringResource(MuxGridRes.string.autorec_field_padding)} (${muxStringResource(MuxGridRes.string.autorec_padding_start)})",
                                value = draft.startExtraMin,
                                steps = TV_PADDING_STEPS,
                                formatValue = { mins ->
                                    if (mins <= 0L) muxStringResource(MuxGridRes.string.autorec_padding_default)
                                    else muxStringResource(MuxGridRes.string.autorec_duration_minutes_short, mins.toInt())
                                },
                                enabled = !saving,
                                onChange = { mins -> draft = draft.copy(startExtraMin = mins) },
                                modifier = Modifier.weight(1f),
                            )
                            TvLongStepperCard(
                                label = "${muxStringResource(MuxGridRes.string.autorec_field_padding)} (${muxStringResource(MuxGridRes.string.autorec_padding_stop)})",
                                value = draft.stopExtraMin,
                                steps = TV_PADDING_STEPS,
                                formatValue = { mins ->
                                    if (mins <= 0L) muxStringResource(MuxGridRes.string.autorec_padding_default)
                                    else muxStringResource(MuxGridRes.string.autorec_duration_minutes_short, mins.toInt())
                                },
                                enabled = !saving,
                                onChange = { mins -> draft = draft.copy(stopExtraMin = mins) },
                                modifier = Modifier.weight(1f),
                            )
                        }

                        TvEditorSelectorRow(
                            label = muxStringResource(MuxGridRes.string.autorec_field_priority),
                            value = draft.priority.localizedLabel(),
                            enabled = !saving,
                            onClick = { showPriorityPicker = true },
                        )

                        TvIntStepperCard(
                            label = muxStringResource(MuxGridRes.string.autorec_field_max_count),
                            value = draft.maxCount,
                            steps = TV_MAX_COUNT_STEPS,
                            formatValue = { count ->
                                if (count <= 0) muxStringResource(MuxGridRes.string.autorec_unlimited) else count.toString()
                            },
                            enabled = !saving,
                            onChange = { count -> draft = draft.copy(maxCount = count) },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        if (dvrConfigs.size > 1) {
                            val defaultLabel = muxStringResource(MuxGridRes.string.autorec_dvr_profile_default)
                            TvEditorSelectorRow(
                                label = muxStringResource(MuxGridRes.string.autorec_field_dvr_profile),
                                value = resolveDvrConfigDisplayLabel(draft.configName, dvrConfigs, defaultLabel),
                                enabled = !saving,
                                onClick = { showDvrConfigPicker = true },
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = muxStringResource(MuxGridRes.string.autorec_field_directory),
                                style = MuxGridType.CardSubtitle,
                                fontSize = 11.5.sp,
                            )
                            TvTextInputBox(
                                value = draft.directory,
                                onValueChange = { draft = draft.copy(directory = it) },
                                placeholder = "",
                                enabled = !saving,
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = muxStringResource(MuxGridRes.string.autorec_field_comment),
                                style = MuxGridType.CardSubtitle,
                                fontSize = 11.5.sp,
                            )
                            TvTextInputBox(
                                value = draft.comment,
                                onValueChange = { draft = draft.copy(comment = it) },
                                placeholder = "",
                                enabled = !saving,
                            )
                        }
                    }
                }
            }

            // Right Pane: Always-visible Live Match Preview + Save/Cancel
            Column(
                modifier = Modifier.weight(0.95f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TvAutorecPreviewPanel(
                    preview = previewResult,
                    isPaused = !draft.enabled,
                    nowEpochSec = nowEpochSec,
                    serverZoneId = serverZoneId,
                    imageLoader = imageLoader,
                    modifier = Modifier.weight(1f, fill = false),
                )

                errorText?.let { err ->
                    Text(err, color = MuxGridColors.CoralLive, fontSize = 12.5.sp)
                }

                Button(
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(saveFocusRequester),
                    shape = tvButtonShape(),
                    colors = tvPrimaryButtonColors(),
                ) {
                    Icon(MuxGridIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            saving -> muxStringResource(MuxGridRes.string.autorec_saving)
                            isEditing -> muxStringResource(MuxGridRes.string.autorec_save_changes)
                            else -> muxStringResource(MuxGridRes.string.autorec_create_rule)
                        },
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
                Button(
                    enabled = !saving,
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = tvButtonShape(),
                    colors = tvDialogSecondaryButtonColors(),
                ) {
                    Text(muxStringResource(MuxGridRes.string.common_cancel), maxLines = 1, softWrap = false)
                }
            }
        }
    }

    if (showChannelPicker) {
        TvAutorecChannelPickerDialog(
            channels = channels,
            selectedChannelId = draft.channelId,
            onSelect = { chId ->
                draft = draft.copy(channelId = chId)
                errorText = null
                showChannelPicker = false
            },
            onDismiss = { showChannelPicker = false },
        )
    }

    if (showDupPicker) {
        TvAutorecOptionPickerDialog(
            title = muxStringResource(MuxGridRes.string.autorec_field_dup_detect),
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
        TvAutorecOptionPickerDialog(
            title = muxStringResource(MuxGridRes.string.autorec_field_broadcast_type),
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
        TvAutorecOptionPickerDialog(
            title = muxStringResource(MuxGridRes.string.autorec_field_priority),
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
        val defaultLabel = muxStringResource(MuxGridRes.string.autorec_dvr_profile_default)
        val hasUnnamedDefault = dvrConfigs.any { it.name.isBlank() }
        val options = (if (hasUnnamedDefault) emptyList() else listOf("")) + dvrConfigs.map { it.uuid }
        val selectedUuid = when {
            draft.configName.isNullOrBlank() -> dvrConfigs.firstOrNull { it.name.isBlank() }?.uuid ?: ""
            else -> dvrConfigs.firstOrNull { it.uuid == draft.configName || it.name == draft.configName }?.uuid
                ?: draft.configName.orEmpty()
        }
        TvAutorecOptionPickerDialog(
            title = muxStringResource(MuxGridRes.string.autorec_field_dvr_profile),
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
internal fun TvAutorecPreviewPanel(
    preview: AutorecPreviewResult?,
    isPaused: Boolean,
    nowEpochSec: Long,
    serverZoneId: ZoneId,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
    maxListHeight: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified,
) {
    val scope = rememberCoroutineScope()
    val dateLabels = rememberLocalizedDateLabels()
    val listScrollState = rememberScrollState()
    var listFocused by remember { mutableStateOf(false) }
    val scrollStepPx = with(LocalDensity.current) { 56.dp.toPx() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MuxGridColors.CardSurface, MuxGridShapes.Card)
            .border(MuxGridBorders.Hairline, MuxGridColors.CardBorder, MuxGridShapes.Card)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = muxStringResource(MuxGridRes.string.autorec_preview_title),
                style = MuxGridType.Eyebrow,
            )
            if (preview is AutorecPreviewResult.Ready && !preview.isTooBroad) {
                val pillColor = if (preview.matches.isNotEmpty()) MuxGridColors.AccentSoft else MuxGridColors.TextMuted
                Text(
                    text = muxPluralStringResource(
                        MuxGridRes.plurals.autorec_preview_match_count,
                        preview.matches.size,
                        preview.matches.size,
                    ),
                    color = pillColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .background(pillColor.copy(alpha = MuxGridAlphas.TintFill), MuxGridShapes.Badge)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }

        when (preview) {
            null -> Unit
            is AutorecPreviewResult.InvalidRegex -> {
                Text(
                    text = muxStringResource(MuxGridRes.string.autorec_error_invalid_regex, preview.message),
                    color = MuxGridColors.CoralLive,
                    fontSize = 12.sp,
                )
            }
            is AutorecPreviewResult.Ready -> {
                if (isPaused) {
                    Text(
                        text = muxStringResource(MuxGridRes.string.autorec_preview_paused_note),
                        style = MuxGridType.CardSubtitle,
                        fontSize = 11.5.sp,
                        color = MuxGridColors.AmberWarn,
                    )
                }
                when {
                    preview.isTooBroad -> {
                        Text(
                            text = muxStringResource(MuxGridRes.string.autorec_preview_too_broad),
                            style = MuxGridType.CardSubtitle,
                            fontSize = 12.sp,
                            color = MuxGridColors.TextMuted,
                        )
                    }
                    preview.matches.isEmpty() -> {
                        Text(
                            text = muxStringResource(MuxGridRes.string.autorec_preview_no_matches),
                            style = MuxGridType.CardSubtitle,
                            fontSize = 12.sp,
                            color = MuxGridColors.TextMuted,
                        )
                    }
                    else -> {
                        val canScroll = listScrollState.maxValue > 0
                        val showFocusBorder = listFocused && canScroll
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .let {
                                    if (maxListHeight != androidx.compose.ui.unit.Dp.Unspecified) {
                                        it.heightIn(max = maxListHeight)
                                    } else {
                                        it
                                    }
                                }
                                .border(
                                    width = if (showFocusBorder) MuxGridBorders.Focused else 0.dp,
                                    color = if (showFocusBorder) MuxGridColors.FocusBorder else Color.Transparent,
                                    shape = MuxGridShapes.Sm,
                                )
                                .onFocusChanged { listFocused = it.isFocused }
                                .onPreviewKeyEvent { ev ->
                                    if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                    when (ev.key) {
                                        Key.DirectionDown -> {
                                            if (!listScrollState.canScrollForward) return@onPreviewKeyEvent false
                                            scope.launch { listScrollState.scrollBy(scrollStepPx) }
                                            true
                                        }
                                        Key.DirectionUp -> {
                                            if (!listScrollState.canScrollBackward) return@onPreviewKeyEvent false
                                            scope.launch { listScrollState.scrollBy(-scrollStepPx) }
                                            true
                                        }
                                        else -> false
                                    }
                                }
                                .focusable(enabled = canScroll)
                                .verticalScroll(listScrollState)
                                .padding(if (canScroll) 2.dp else 0.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            preview.matches.take(25).forEach { item ->
                                TvPreviewMatchRow(
                                    item = item,
                                    nowEpochSec = nowEpochSec,
                                    serverZoneId = serverZoneId,
                                    dateLabels = dateLabels,
                                    imageLoader = imageLoader,
                                )
                            }
                        }
                        if (preview.hasDuplicateOrLimitCaveat) {
                            Text(
                                text = muxStringResource(MuxGridRes.string.autorec_preview_caveat_note),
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
private fun TvPreviewMatchRow(
    item: AutorecMatchItem,
    nowEpochSec: Long,
    serverZoneId: ZoneId,
    dateLabels: LocalizedDateLabels,
    imageLoader: ImageLoader,
) {
    val ch = item.channel
    val linkedState = item.linkedDvrState
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MuxGridColors.CardSurfaceAlt, MuxGridShapes.Sm)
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
                size = 26.dp,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = item.event.title,
                style = MuxGridType.CardTitle,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val dayHm = formatEpochDayHm(item.event.startEpochSec, nowEpochSec, serverZoneId, dateLabels)
            val stopHm = formatEpochHm(item.event.stopEpochSec, serverZoneId)
            val meta = listOfNotNull(ch?.name, "$dayHm–$stopHm").joinToString(" · ")
            Text(
                text = meta,
                style = MuxGridType.TabularSmall,
                fontSize = 10.5.sp,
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
private fun TvTextInputBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    enabled: Boolean,
) {
    val focusedState = remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val style = TextStyle(
        color = MuxGridColors.TextPrimary,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 38.dp)
            .tvFocusableSurface(
                focusedState = focusedState,
                cornerRadius = MuxGridRadii.Control,
                containerColor = MuxGridColors.CardSurface,
                focusedContainerColor = MuxGridColors.CardSurfaceElevated,
                focusBorderColor = MuxGridColors.FocusBorder,
                focusBorderWidth = MuxGridBorders.Focused,
                unfocusedBorderColor = MuxGridColors.CardBorder,
                unfocusedBorderWidth = MuxGridBorders.Hairline,
            )
            .padding(horizontal = 10.dp, vertical = 9.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = style,
            cursorBrush = SolidColor(MuxGridColors.AccentSoft),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(
                onNext = {
                    keyboardController?.hide()
                    if (!focusManager.moveFocus(FocusDirection.Down)) {
                        focusManager.moveFocus(FocusDirection.Right)
                    }
                },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (keyEvent.key) {
                        Key.DirectionUp -> {
                            keyboardController?.hide()
                            focusManager.moveFocus(FocusDirection.Up)
                            true
                        }
                        Key.DirectionDown -> {
                            keyboardController?.hide()
                            if (!focusManager.moveFocus(FocusDirection.Down)) {
                                focusManager.moveFocus(FocusDirection.Right)
                            }
                            true
                        }
                        else -> false
                    }
                }
                .onFocusChanged { if (focusedState.value != it.isFocused) focusedState.value = it.isFocused },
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
private fun TvEditorToggleChip(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    val focusedState = remember { mutableStateOf(false) }
    val fg = if (focusedState.value) MuxGridColors.OnFocusBorder else if (checked) MuxGridColors.EmeraldOk else MuxGridColors.TextMuted
    Row(
        modifier = Modifier
            .tvFocusableSurface(
                focusedState = focusedState,
                cornerRadius = MuxGridRadii.Control,
                containerColor = MuxGridColors.CardSurface,
                focusedContainerColor = MuxGridColors.FocusBorder,
                focusBorderColor = MuxGridColors.FocusBorder,
                focusBorderWidth = MuxGridBorders.Focused,
                unfocusedBorderColor = MuxGridColors.CardBorder,
                unfocusedBorderWidth = MuxGridBorders.Hairline,
            )
            .onFocusChanged { if (focusedState.value != it.isFocused) focusedState.value = it.isFocused }
            .clickable(
                enabled = enabled,
                interactionSource = null,
                indication = null,
                onClick = onToggle,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        MuxGridSwitch(checked = checked, onCheckedChange = if (enabled) { { onToggle() } } else null)
    }
}

@Composable
private fun TvEditorSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    val focusedState = remember { mutableStateOf(false) }
    val titleColor = if (focusedState.value) MuxGridColors.OnFocusBorder else MuxGridColors.TextPrimary
    val subColor = if (focusedState.value) MuxGridColors.OnFocusBorder.copy(alpha = 0.8f) else MuxGridColors.TextMuted
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusableSurface(
                focusedState = focusedState,
                cornerRadius = MuxGridRadii.Control,
                containerColor = MuxGridColors.CardSurface,
                focusedContainerColor = MuxGridColors.FocusBorder,
                focusBorderColor = MuxGridColors.FocusBorder,
                focusBorderWidth = MuxGridBorders.Focused,
                unfocusedBorderColor = MuxGridColors.CardBorder,
                unfocusedBorderWidth = MuxGridBorders.Hairline,
            )
            .onFocusChanged { if (focusedState.value != it.isFocused) focusedState.value = it.isFocused }
            .clickable(
                enabled = enabled,
                interactionSource = null,
                indication = null,
                onClick = onToggle,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(text = title, color = titleColor, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, color = subColor, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        MuxGridSwitch(checked = checked, onCheckedChange = if (enabled) { { onToggle() } } else null)
    }
}

@Composable
private fun TvEditorSelectorRow(
    label: String,
    value: String,
    enabled: Boolean,
    onClick: () -> Unit,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector = MuxGridIcons.ChevronRight,
) {
    val focusedState = remember { mutableStateOf(false) }
    val titleColor = if (focusedState.value) MuxGridColors.OnFocusBorder else MuxGridColors.TextPrimary
    val subColor = if (focusedState.value) MuxGridColors.OnFocusBorder.copy(alpha = 0.8f) else MuxGridColors.TextMuted
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusableSurface(
                focusedState = focusedState,
                cornerRadius = MuxGridRadii.Control,
                containerColor = MuxGridColors.CardSurface,
                focusedContainerColor = MuxGridColors.FocusBorder,
                focusBorderColor = MuxGridColors.FocusBorder,
                focusBorderWidth = MuxGridBorders.Focused,
                unfocusedBorderColor = MuxGridColors.CardBorder,
                unfocusedBorderWidth = MuxGridBorders.Hairline,
            )
            .onFocusChanged { if (focusedState.value != it.isFocused) focusedState.value = it.isFocused }
            .clickable(
                enabled = enabled,
                interactionSource = null,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (focusedState.value) MuxGridColors.OnFocusBorder else MuxGridColors.AccentSoft,
                modifier = Modifier.size(16.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(text = label, color = subColor, fontSize = 11.sp)
            Text(text = value, color = titleColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(
            imageVector = trailingIcon,
            contentDescription = null,
            tint = titleColor,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun TvDayToggleChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusedState = remember { mutableStateOf(false) }
    val fg = when {
        focusedState.value -> MuxGridColors.OnFocusBorder
        selected -> MuxGridColors.OnAccent
        else -> MuxGridColors.TextSecondary
    }
    Box(
        modifier = modifier
            .height(30.dp)
            .tvFocusableSurface(
                focusedState = focusedState,
                cornerRadius = MuxGridRadii.Sm,
                containerColor = if (selected) MuxGridColors.Accent else MuxGridColors.CardSurface,
                focusedContainerColor = MuxGridColors.FocusBorder,
                focusBorderColor = MuxGridColors.FocusBorder,
                focusBorderWidth = MuxGridBorders.Focused,
                unfocusedBorderColor = if (selected) MuxGridColors.Accent else MuxGridColors.CardBorder,
                unfocusedBorderWidth = MuxGridBorders.Hairline,
            )
            .onFocusChanged { if (focusedState.value != it.isFocused) focusedState.value = it.isFocused }
            .clickable(
                enabled = enabled,
                interactionSource = null,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 11.sp,
            fontWeight = if (selected || focusedState.value) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun TvTimeStepperCard(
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
            .background(MuxGridColors.CardSurface, MuxGridShapes.Control)
            .border(MuxGridBorders.Hairline, MuxGridColors.CardBorder, MuxGridShapes.Control)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(text = label, color = MuxGridColors.TextMuted, fontSize = 11.sp)
        Text(text = formatMinutesOfDay(minutes), style = MuxGridType.Title, fontSize = 15.sp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TvMiniStepButton("−1h", enabled, { shift(-60) }, Modifier.weight(1f))
            TvMiniStepButton("−15", enabled, { shift(-15) }, Modifier.weight(1f))
            TvMiniStepButton("+15", enabled, { shift(15) }, Modifier.weight(1f))
            TvMiniStepButton("+1h", enabled, { shift(60) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun TvIntStepperCard(
    label: String,
    value: Int,
    steps: List<Int>,
    formatValue: @Composable (Int) -> String,
    enabled: Boolean,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val idx = steps.indexOfLast { it <= value }.coerceAtLeast(0)
    val canDec = idx > 0 || value > steps.first()
    val canInc = idx < steps.lastIndex
    Column(
        modifier = modifier
            .background(MuxGridColors.CardSurface, MuxGridShapes.Control)
            .border(MuxGridBorders.Hairline, MuxGridColors.CardBorder, MuxGridShapes.Control)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(text = label, color = MuxGridColors.TextMuted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(text = formatValue(value), style = MuxGridType.CardTitle, fontSize = 13.sp, maxLines = 1)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TvMiniStepButton(
                label = "−",
                enabled = enabled && canDec,
                onClick = {
                    val next = if (value > steps[idx]) steps[idx] else steps[(idx - 1).coerceAtLeast(0)]
                    onChange(next)
                },
                modifier = Modifier.weight(1f),
            )
            TvMiniStepButton(
                label = "+",
                enabled = enabled && canInc,
                onClick = { onChange(steps[(idx + 1).coerceAtMost(steps.lastIndex)]) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TvLongStepperCard(
    label: String,
    value: Long,
    steps: List<Long>,
    formatValue: @Composable (Long) -> String,
    enabled: Boolean,
    onChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val idx = steps.indexOfLast { it <= value }.coerceAtLeast(0)
    val canDec = idx > 0 || value > steps.first()
    val canInc = idx < steps.lastIndex
    Column(
        modifier = modifier
            .background(MuxGridColors.CardSurface, MuxGridShapes.Control)
            .border(MuxGridBorders.Hairline, MuxGridColors.CardBorder, MuxGridShapes.Control)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(text = label, color = MuxGridColors.TextMuted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(text = formatValue(value), style = MuxGridType.CardTitle, fontSize = 13.sp, maxLines = 1)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TvMiniStepButton(
                label = "−",
                enabled = enabled && canDec,
                onClick = {
                    val next = if (value > steps[idx]) steps[idx] else steps[(idx - 1).coerceAtLeast(0)]
                    onChange(next)
                },
                modifier = Modifier.weight(1f),
            )
            TvMiniStepButton(
                label = "+",
                enabled = enabled && canInc,
                onClick = { onChange(steps[(idx + 1).coerceAtMost(steps.lastIndex)]) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TvMiniStepButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusedState = remember { mutableStateOf(false) }
    val fg = when {
        !enabled -> MuxGridColors.TextMuted.copy(alpha = 0.5f)
        focusedState.value -> MuxGridColors.OnFocusBorder
        else -> MuxGridColors.TextPrimary
    }
    Box(
        modifier = modifier
            .height(26.dp)
            .tvFocusableSurface(
                focusedState = focusedState,
                cornerRadius = MuxGridRadii.Sm,
                containerColor = MuxGridColors.CardSurfaceElevated.copy(alpha = if (enabled) 1f else 0.35f),
                focusedContainerColor = MuxGridColors.FocusBorder,
                focusBorderColor = if (enabled) MuxGridColors.FocusBorder else Color.Transparent,
                focusBorderWidth = if (enabled) MuxGridBorders.Focused else 0.dp,
                enabled = enabled,
            )
            .onFocusChanged { if (focusedState.value != it.isFocused) focusedState.value = it.isFocused }
            .clickable(
                enabled = enabled,
                interactionSource = null,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, color = fg, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun TvAutorecChannelPickerDialog(
    channels: List<Channel>,
    selectedChannelId: Long?,
    onSelect: (Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { initialFocusRequester.requestFocus() }
    }
    TvModalDialog(
        onDismissRequest = onDismiss,
        minWidth = 420.dp,
        maxWidth = 520.dp,
        maxHeight = 460.dp,
        scrollable = false,
    ) {
        Text(
            text = muxStringResource(MuxGridRes.string.autorec_pick_channel_title),
            style = MuxGridType.Title,
            fontSize = 17.sp,
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 340.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item(key = "any_channel") {
                MuxGridRadioOptionRow(
                    label = muxStringResource(MuxGridRes.string.autorec_any_channel),
                    selected = selectedChannelId == null,
                    onClick = { onSelect(null) },
                    isTv = true,
                    modifier = if (selectedChannelId == null) Modifier.focusRequester(initialFocusRequester) else Modifier,
                )
            }
            items(channels, key = { it.id }) { ch ->
                MuxGridRadioOptionRow(
                    label = "${ch.formattedNumber} · ${ch.name}",
                    selected = ch.id == selectedChannelId,
                    onClick = { onSelect(ch.id) },
                    isTv = true,
                    modifier = if (ch.id == selectedChannelId) Modifier.focusRequester(initialFocusRequester) else Modifier,
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(onClick = onDismiss, shape = tvButtonShape(), colors = tvDialogSecondaryButtonColors()) {
                Text(muxStringResource(MuxGridRes.string.common_close), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun <T> TvAutorecOptionPickerDialog(
    title: String,
    options: List<T>,
    selected: T,
    labelFor: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { initialFocusRequester.requestFocus() }
    }
    TvModalDialog(
        onDismissRequest = onDismiss,
        minWidth = 400.dp,
        maxWidth = 480.dp,
        maxHeight = 460.dp,
        scrollable = false,
    ) {
        Text(text = title, style = MuxGridType.Title, fontSize = 17.sp)
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(options) { option ->
                val isSelected = option == selected
                MuxGridRadioOptionRow(
                    label = labelFor(option),
                    selected = isSelected,
                    onClick = { onSelect(option) },
                    isTv = true,
                    modifier = if (isSelected) Modifier.focusRequester(initialFocusRequester) else Modifier,
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(onClick = onDismiss, shape = tvButtonShape(), colors = tvDialogSecondaryButtonColors()) {
                Text(muxStringResource(MuxGridRes.string.common_close), maxLines = 1, softWrap = false)
            }
        }
    }
}
