package io.github.corebonts.muxgrid.feature.mobile

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.corebonts.muxgrid.core.designsystem.R as DesignR
import io.github.corebonts.muxgrid.core.designsystem.rememberLocalizedDateLabels
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import io.github.corebonts.muxgrid.core.data.PiconModel
import io.github.corebonts.muxgrid.core.designsystem.BroadcastPagerTabRow
import io.github.corebonts.muxgrid.core.designsystem.BulkRemovalSummary
import io.github.corebonts.muxgrid.core.designsystem.ChannelPiconBadge
import io.github.corebonts.muxgrid.core.designsystem.DvrConfirmKind
import io.github.corebonts.muxgrid.core.designsystem.DvrQuickSelectPreset
import io.github.corebonts.muxgrid.core.designsystem.DvrSeriesGroup
import io.github.corebonts.muxgrid.core.designsystem.DvrStateBadge
import io.github.corebonts.muxgrid.core.designsystem.GroupSelectionState
import io.github.corebonts.muxgrid.core.designsystem.LiveProgressBar
import io.github.corebonts.muxgrid.core.designsystem.MobileTopBarHeight
import io.github.corebonts.muxgrid.core.designsystem.MuxGridAlphas
import io.github.corebonts.muxgrid.core.designsystem.MuxGridBorders
import io.github.corebonts.muxgrid.core.designsystem.MuxGridColors
import io.github.corebonts.muxgrid.core.designsystem.MuxGridCompactButton
import io.github.corebonts.muxgrid.core.designsystem.MuxGridConfirmDialog
import io.github.corebonts.muxgrid.core.designsystem.MuxGridDetailModalLayout
import io.github.corebonts.muxgrid.core.designsystem.MuxGridDivider
import io.github.corebonts.muxgrid.core.designsystem.MuxGridIcons
import io.github.corebonts.muxgrid.core.designsystem.MuxGridModalSheet
import io.github.corebonts.muxgrid.core.designsystem.MuxGridPrimaryActionButton
import io.github.corebonts.muxgrid.core.designsystem.MuxGridSecondaryButton
import io.github.corebonts.muxgrid.core.designsystem.MuxGridShapes
import io.github.corebonts.muxgrid.core.designsystem.MuxGridSyncingState
import io.github.corebonts.muxgrid.core.designsystem.MuxGridType
import io.github.corebonts.muxgrid.core.designsystem.bulkRemovalConfirmSpec
import io.github.corebonts.muxgrid.core.designsystem.muxGridCardSurface
import io.github.corebonts.muxgrid.core.designsystem.dvrConfirmSpec
import io.github.corebonts.muxgrid.core.designsystem.formatDurationMinutes
import io.github.corebonts.muxgrid.core.designsystem.formatDurationMs
import io.github.corebonts.muxgrid.core.designsystem.formatEpochDayHm
import io.github.corebonts.muxgrid.core.designsystem.formatFileSize
import io.github.corebonts.muxgrid.core.designsystem.formatProgramModalMeta
import io.github.corebonts.muxgrid.core.designsystem.groupCompletedDvrEntries
import io.github.corebonts.muxgrid.core.designsystem.isBulkRemovable
import io.github.corebonts.muxgrid.core.designsystem.matchingIdsForPreset
import io.github.corebonts.muxgrid.core.designsystem.resolveModalSubtitleAndDescription
import io.github.corebonts.muxgrid.core.designsystem.selectionState
import io.github.corebonts.muxgrid.core.designsystem.summarizeBulkRemoval
import io.github.corebonts.muxgrid.core.designsystem.syncStatusMessage
import io.github.corebonts.muxgrid.core.designsystem.toggleGroupSelection
import io.github.corebonts.muxgrid.core.model.AutorecDraft
import io.github.corebonts.muxgrid.core.model.AutorecEntry
import io.github.corebonts.muxgrid.core.model.BatchDvrRemovalResult
import io.github.corebonts.muxgrid.core.model.Channel
import io.github.corebonts.muxgrid.core.model.ConnectionState
import io.github.corebonts.muxgrid.core.model.DvrEntry
import io.github.corebonts.muxgrid.core.model.DvrState
import io.github.corebonts.muxgrid.core.model.EpgEvent
import kotlinx.coroutines.launch
import java.time.ZoneId

private enum class RecordingsFilter(@StringRes val labelRes: Int) {
    ALL(DesignR.string.recordings_tab_all),
    COMPLETED(DesignR.string.recordings_tab_completed),
    SCHEDULED(DesignR.string.recordings_tab_scheduled),
    RULES(DesignR.string.recordings_tab_rules),
}

@Composable
internal fun MobileRecordingsScreen(
    connectionState: ConnectionState,
    dvrEntries: Map<Long, DvrEntry>,
    autorecEntries: List<AutorecEntry>,
    epgByChannel: Map<Long, List<EpgEvent>>,
    channels: List<Channel>,
    nowEpochSec: Long,
    serverZoneId: ZoneId,
    imageLoader: ImageLoader,
    bottomContentPadding: Dp = 84.dp,
    onWatchLiveChannel: (Channel) -> Unit,
    onPlayRecording: (DvrEntry, Channel?, Long) -> Unit,
    onStopRecording: suspend (Long) -> Result<Unit>,
    onCancelRecording: suspend (Long) -> Result<Unit>,
    onDeleteRecording: suspend (Long) -> Result<Unit>,
    onRemoveRecordings: suspend (List<DvrEntry>, (Int, Int) -> Unit) -> BatchDvrRemovalResult,
    onToggleWatched: suspend (Long, Boolean) -> Result<Unit>,
    onOpenAutorecEditor: (MobileAutorecEditorRequest) -> Unit,
    onToggleAutorecEnabled: suspend (AutorecEntry, Boolean) -> Result<Unit>,
    onDeleteAutorec: suspend (String) -> Result<Unit>,
) {
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { RecordingsFilter.entries.size },
    )
    var expandedGroupKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var actionEntryId by remember { mutableStateOf<Long?>(null) }
    var actionGroupKey by remember { mutableStateOf<String?>(null) }
    var actionRuleId by remember { mutableStateOf<String?>(null) }
    var pendingConfirm by remember { mutableStateOf<Pair<DvrConfirmKind, DvrEntry>?>(null) }
    var pendingBulkRemoval by remember { mutableStateOf<Pair<List<DvrEntry>, String?>?>(null) }
    var pendingDeleteRule by remember { mutableStateOf<AutorecEntry?>(null) }
    var togglingRuleIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var sheetBusy by remember { mutableStateOf(false) }
    var sheetError by remember { mutableStateOf<String?>(null) }
    var actionFeedback by remember { mutableStateOf<String?>(null) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var batchProgress by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val channelById = remember(channels) { channels.associateBy { it.id } }
    val autorecById = remember(autorecEntries) { autorecEntries.associateBy { it.id } }
    val scheduledCountByRule = remember(dvrEntries) {
        val counts = HashMap<String, Int>()
        for (entry in dvrEntries.values) {
            val ruleId = entry.autorecId ?: continue
            if (entry.state == DvrState.SCHEDULED || entry.state == DvrState.RECORDING) {
                counts[ruleId] = (counts[ruleId] ?: 0) + 1
            }
        }
        counts
    }
    val allList = remember(dvrEntries) { dvrEntries.values.toList() }

    val recordingNow = remember(allList) {
        allList.filter { it.state == DvrState.RECORDING }.sortedBy { it.startEpochSec }
    }
    val scheduled = remember(allList) {
        allList.filter { it.state == DvrState.SCHEDULED }.sortedBy { it.startEpochSec }
    }
    val untitledFallback = stringResource(DesignR.string.common_untitled_recording)
    val completedGroups = remember(allList, untitledFallback) {
        groupCompletedDvrEntries(allList, untitledFallback = untitledFallback)
    }
    val failed = remember(allList) {
        allList.filter { it.state == DvrState.MISSED || it.state == DvrState.INVALID }
            .sortedByDescending { it.startEpochSec }
    }

    val currentFilter = RecordingsFilter.entries[pagerState.currentPage]
    val currentTabRemovableEntries = remember(allList, currentFilter) {
        when (currentFilter) {
            RecordingsFilter.ALL -> allList.filter { it.isBulkRemovable() }
            RecordingsFilter.COMPLETED -> allList.filter { it.state == DvrState.COMPLETED }
            RecordingsFilter.SCHEDULED -> allList.filter { it.state == DvrState.SCHEDULED }
            RecordingsFilter.RULES -> emptyList()
        }
    }
    val selectedEntries = remember(selectedIds, dvrEntries) {
        selectedIds.mapNotNull { id -> dvrEntries[id]?.takeIf { it.isBulkRemovable() } }
    }
    val selectedSummary = remember(selectedEntries) { summarizeBulkRemoval(selectedEntries) }

    LaunchedEffect(dvrEntries) {
        if (selectedIds.isNotEmpty()) {
            val valid = selectedIds.filterTo(LinkedHashSet()) { id ->
                dvrEntries[id]?.isBulkRemovable() == true
            }
            if (valid.size != selectedIds.size) {
                selectedIds = valid
            }
        }
    }
    LaunchedEffect(currentFilter, currentTabRemovableEntries.isEmpty()) {
        if (isSelectionMode && (currentFilter == RecordingsFilter.RULES || currentTabRemovableEntries.isEmpty())) {
            isSelectionMode = false
            selectedIds = emptySet()
        }
    }

    BackHandler(enabled = isSelectionMode && batchProgress == null) {
        isSelectionMode = false
        selectedIds = emptySet()
    }

    fun toggleEntrySelection(entryId: Long) {
        selectedIds = if (entryId in selectedIds) selectedIds - entryId else selectedIds + entryId
    }

    fun enterSelectionWith(ids: Set<Long>) {
        actionFeedback = null
        isSelectionMode = true
        selectedIds = ids
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isSelectionMode) {
            MobileSelectionTopBar(
                summary = selectedSummary,
                scopeEntries = currentTabRemovableEntries,
                selectedIds = selectedIds,
                nowEpochSec = nowEpochSec,
                busy = batchProgress != null,
                onExit = {
                    isSelectionMode = false
                    selectedIds = emptySet()
                },
                onUpdateSelection = { next -> selectedIds = next },
                onRequestDelete = {
                    if (selectedSummary.totalCount > 0) {
                        pendingBulkRemoval = selectedSummary.entries to null
                    }
                },
            )
        } else {
            // Underline filter tabs matching Live & Guide + compact Select & '+' buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(MobileTopBarHeight),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BroadcastPagerTabRow(
                    tabs = RecordingsFilter.entries,
                    pagerState = pagerState,
                    labelFor = { stringResource(it.labelRes) },
                    modifier = Modifier.weight(1f),
                )
                if (currentFilter != RecordingsFilter.RULES && currentTabRemovableEntries.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .padding(end = 2.dp)
                            .size(36.dp)
                            .clip(MuxGridShapes.Sm)
                            .clickable {
                                actionFeedback = null
                                isSelectionMode = true
                                selectedIds = emptySet()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MuxGridIcons.Checklist,
                            contentDescription = stringResource(DesignR.string.recordings_select),
                            tint = MuxGridColors.TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .size(36.dp)
                        .clip(MuxGridShapes.Sm)
                        .clickable {
                            onOpenAutorecEditor(
                                MobileAutorecEditorRequest(
                                    existingId = null,
                                    initialDraft = AutorecDraft(),
                                ),
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MuxGridIcons.Add,
                        contentDescription = stringResource(DesignR.string.autorec_new_rule),
                        tint = MuxGridColors.AccentSoft,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        MuxGridDivider()

        batchProgress?.let { (done, total) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MuxGridColors.CardSurfaceElevated)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(DesignR.string.recordings_batch_progress, done, total),
                    style = MuxGridType.TabularSmall,
                    color = MuxGridColors.AccentSoft,
                )
                LinearProgressIndicator(
                    progress = { if (total > 0) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f },
                    color = MuxGridColors.Accent,
                    trackColor = MuxGridColors.CardBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                )
            }
            MuxGridDivider()
        }

        actionFeedback?.let { msg ->
            Text(
                text = msg,
                color = MuxGridColors.CoralLive,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }

        val toggleFailedMsg = stringResource(DesignR.string.autorec_error_toggle_failed)

        HorizontalPager(
            state = pagerState,
            key = { page -> RecordingsFilter.entries[page].name },
            beyondViewportPageCount = 1,
            userScrollEnabled = !isSelectionMode,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val filter = RecordingsFilter.entries[page]
            if (filter == RecordingsFilter.RULES) {
                if (autorecEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = MuxGridIcons.Repeat,
                                contentDescription = null,
                                tint = MuxGridColors.TextMuted,
                                modifier = Modifier.size(34.dp),
                            )
                            Text(
                                text = stringResource(DesignR.string.autorec_empty),
                                style = MuxGridType.Title,
                                fontSize = 16.sp,
                            )
                            Text(
                                text = stringResource(DesignR.string.autorec_empty_hint),
                                style = MuxGridType.CardSubtitle,
                                color = MuxGridColors.TextMuted,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                            Spacer(Modifier.height(4.dp))
                            MuxGridPrimaryActionButton(
                                text = stringResource(DesignR.string.autorec_create_rule),
                                leadingIcon = MuxGridIcons.Add,
                                onClick = {
                                    onOpenAutorecEditor(
                                        MobileAutorecEditorRequest(
                                            existingId = null,
                                            initialDraft = AutorecDraft(),
                                        ),
                                    )
                                },
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 6.dp, bottom = bottomContentPadding),
                    ) {
                        items(autorecEntries, key = { "rule_${it.id}" }) { rule ->
                            MobileAutorecRuleRow(
                                entry = rule,
                                channel = rule.channelId?.let { channelById[it] },
                                scheduledCount = scheduledCountByRule[rule.id] ?: 0,
                                busy = rule.id in togglingRuleIds,
                                imageLoader = imageLoader,
                                onClick = {
                                    sheetError = null
                                    actionRuleId = rule.id
                                },
                                onToggleEnabled = { nextEnabled ->
                                    scope.launch {
                                        togglingRuleIds = togglingRuleIds + rule.id
                                        actionFeedback = null
                                        try {
                                            onToggleAutorecEnabled(rule, nextEnabled)
                                                .onFailure { err ->
                                                    actionFeedback = err.message ?: toggleFailedMsg
                                                }
                                        } finally {
                                            togglingRuleIds = togglingRuleIds - rule.id
                                        }
                                    }
                                },
                            )
                            MuxGridDivider(modifier = Modifier.padding(start = 72.dp, end = 16.dp))
                        }
                    }
                }
                return@HorizontalPager
            }

            val showRecordingNow = recordingNow.isNotEmpty() && filter != RecordingsFilter.COMPLETED
            val showCompleted = completedGroups.isNotEmpty() && filter != RecordingsFilter.SCHEDULED
            val showScheduled = scheduled.isNotEmpty() && filter != RecordingsFilter.COMPLETED
            val showFailed = failed.isNotEmpty() && filter == RecordingsFilter.ALL

            if (!showRecordingNow && !showCompleted && !showScheduled && !showFailed) {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item {
                        val (emptyText, showSpinner) = syncStatusMessage(
                            connectionState = connectionState,
                            emptyLabel = stringResource(DesignR.string.recordings_empty),
                        )
                        MuxGridSyncingState(
                            message = emptyText,
                            showSpinner = showSpinner,
                            isTv = false,
                            modifier = Modifier.fillParentMaxSize(),
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 6.dp, bottom = bottomContentPadding),
                ) {
                    if (showRecordingNow) {
                        item(key = "hdr_rec_now") {
                            SectionHeader(stringResource(DesignR.string.recordings_section_recording_now))
                        }
                        items(recordingNow, key = { "rec_${it.id}" }) { entry ->
                            val ch = channelById[entry.channelId]
                            RecordingNowCard(
                                entry = entry,
                                channel = ch,
                                nowEpochSec = nowEpochSec,
                                imageLoader = imageLoader,
                                dimmed = isSelectionMode,
                                enabled = !isSelectionMode,
                                onResumeOrWatchFromStart = {
                                    onPlayRecording(entry, ch, entry.effectiveStartSec)
                                },
                                onStartOver = {
                                    onPlayRecording(entry, ch, 0L)
                                },
                                onStop = {
                                    pendingConfirm = DvrConfirmKind.STOP_AND_SAVE to entry
                                },
                                onOpenMenu = {
                                    sheetError = null
                                    actionEntryId = entry.id
                                },
                            )
                        }
                    }

                    if (showCompleted) {
                        item(key = "hdr_completed") {
                            SectionHeader(stringResource(DesignR.string.recordings_section_completed))
                        }
                        items(completedGroups, key = { "grp_${it.key}" }) { group ->
                            if (group.entries.size == 1) {
                                val entry = group.entries.first()
                                CompletedRecordingRow(
                                    entry = entry,
                                    channel = channelById[entry.channelId],
                                    nowEpochSec = nowEpochSec,
                                    imageLoader = imageLoader,
                                    selectionMode = isSelectionMode,
                                    selected = entry.id in selectedIds,
                                    onResumeOrPlay = {
                                        onPlayRecording(entry, channelById[entry.channelId], entry.effectiveStartSec)
                                    },
                                    onOpenMenu = {
                                        sheetError = null
                                        actionEntryId = entry.id
                                    },
                                    onToggleSelect = { toggleEntrySelection(entry.id) },
                                    onEnterSelectionMode = { enterSelectionWith(setOf(entry.id)) },
                                )
                                MuxGridDivider(modifier = Modifier.padding(start = 72.dp, end = 16.dp))
                            } else {
                                val expanded = group.key in expandedGroupKeys
                                SeriesGroupRow(
                                    group = group,
                                    expanded = expanded,
                                    channelById = channelById,
                                    nowEpochSec = nowEpochSec,
                                    imageLoader = imageLoader,
                                    selectionMode = isSelectionMode,
                                    selectedIds = selectedIds,
                                    onToggleExpand = {
                                        expandedGroupKeys = if (expanded) {
                                            expandedGroupKeys - group.key
                                        } else {
                                            expandedGroupKeys + group.key
                                        }
                                    },
                                    onPlayEntry = { entry, startSec ->
                                        onPlayRecording(entry, channelById[entry.channelId], startSec)
                                    },
                                    onOpenMenu = {
                                        sheetError = null
                                        actionEntryId = it.id
                                    },
                                    onOpenGroupMenu = {
                                        sheetError = null
                                        actionGroupKey = group.key
                                    },
                                    onToggleGroupSelect = {
                                        selectedIds = toggleGroupSelection(selectedIds, group)
                                    },
                                    onToggleEntrySelect = { entry -> toggleEntrySelection(entry.id) },
                                    onEnterGroupSelectionMode = {
                                        enterSelectionWith(group.entries.mapTo(LinkedHashSet()) { it.id })
                                    },
                                    onEnterEntrySelectionMode = { entry ->
                                        enterSelectionWith(setOf(entry.id))
                                    },
                                )
                                MuxGridDivider(modifier = Modifier.padding(start = 72.dp, end = 16.dp))
                            }
                        }
                    }

                    if (showScheduled) {
                        item(key = "hdr_scheduled") {
                            SectionHeader(stringResource(DesignR.string.recordings_section_scheduled))
                        }
                        items(scheduled, key = { "sched_${it.id}" }) { entry ->
                            ScheduledTimerRow(
                                entry = entry,
                                channel = channelById[entry.channelId],
                                nowEpochSec = nowEpochSec,
                                imageLoader = imageLoader,
                                selectionMode = isSelectionMode,
                                selected = entry.id in selectedIds,
                                onOpenMenu = {
                                    sheetError = null
                                    actionEntryId = entry.id
                                },
                                onCancel = {
                                    pendingConfirm = DvrConfirmKind.CANCEL_TIMER to entry
                                },
                                onToggleSelect = { toggleEntrySelection(entry.id) },
                                onEnterSelectionMode = { enterSelectionWith(setOf(entry.id)) },
                            )
                            MuxGridDivider(modifier = Modifier.padding(start = 72.dp, end = 16.dp))
                        }
                    }

                    if (showFailed) {
                        item(key = "hdr_failed") {
                            SectionHeader(stringResource(DesignR.string.recordings_section_missed_failed))
                        }
                        items(failed, key = { "fail_${it.id}" }) { entry ->
                            FailedRecordingRow(
                                entry = entry,
                                channel = channelById[entry.channelId],
                                nowEpochSec = nowEpochSec,
                                imageLoader = imageLoader,
                                selectionMode = isSelectionMode,
                                selected = entry.id in selectedIds,
                                onOpenMenu = {
                                    sheetError = null
                                    actionEntryId = entry.id
                                },
                                onDelete = { pendingConfirm = DvrConfirmKind.DELETE_RECORDING to entry },
                                onToggleSelect = { toggleEntrySelection(entry.id) },
                                onEnterSelectionMode = { enterSelectionWith(setOf(entry.id)) },
                            )
                            MuxGridDivider(modifier = Modifier.padding(start = 72.dp, end = 16.dp))
                        }
                    }
                }
            }
        }
    }

    val actionEntry = actionEntryId?.let { dvrEntries[it] }
    actionEntry?.let { entry ->
        val ch = channelById[entry.channelId]
        val isLiveWindow = nowEpochSec in entry.startEpochSec until entry.stopEpochSec
        val (subtitleText, bodyText) = resolveModalSubtitleAndDescription(
            subtitle = entry.subtitle,
            description = entry.description,
        )
        MuxGridModalSheet(
            onDismissRequest = { if (!sheetBusy) actionEntryId = null },
        ) {
            MuxGridDetailModalLayout(
                detailsContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (ch != null) {
                            ChannelPiconBadge(
                                channelNumber = ch.formattedNumber,
                                channelName = ch.name,
                                piconModel = ch.icon?.let { PiconModel(ch.id, it) },
                                imageLoader = imageLoader,
                                size = 44.dp,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.title, style = MuxGridType.Title, fontSize = 18.sp)
                            val meta = formatProgramModalMeta(
                                channelName = ch?.name,
                                startEpochSec = entry.startEpochSec,
                                stopEpochSec = entry.stopEpochSec,
                                nowEpochSec = nowEpochSec,
                                dataSizeBytes = entry.dataSize,
                                labels = rememberLocalizedDateLabels(),
                            )
                            Text(meta, style = MuxGridType.TabularSmall)
                        }
                        DvrStateBadge(
                            state = if (entry.isFileMissing) DvrState.INVALID else entry.state,
                            isWatched = entry.isWatched,
                        )
                    }

                    if (entry.state == DvrState.RECORDING) {
                        val dur = entry.durationSec.coerceAtLeast(1L)
                        val elapsed = (nowEpochSec - entry.startEpochSec).coerceIn(0L, dur)
                        val remMins = ((entry.stopEpochSec - nowEpochSec).coerceAtLeast(0L) + 59L) / 60L
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(DesignR.string.recordings_recording_now_elapsed, formatDurationMs(elapsed * 1000L)),
                                    color = MuxGridColors.CoralLive,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = stringResource(DesignR.string.time_minutes_left, remMins.toInt()),
                                    style = MuxGridType.TabularSmall,
                                    color = MuxGridColors.TextSecondary,
                                )
                            }
                            LiveProgressBar(
                                progress = entry.recordingProgressFraction(nowEpochSec),
                                fillColor = MuxGridColors.CoralLive,
                                height = 3.dp,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    } else if (entry.state == DvrState.COMPLETED && entry.hasResumePosition && !entry.isFileMissing) {
                        val remMins = ((entry.durationSec - entry.playPositionSec).coerceAtLeast(0L) + 59L) / 60L
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(DesignR.string.recordings_resume_at, formatDurationMs(entry.playPositionSec * 1000L)),
                                    style = MuxGridType.TabularSmall,
                                    color = MuxGridColors.AccentSoft,
                                )
                                Text(
                                    text = stringResource(DesignR.string.time_minutes_left, remMins.toInt()),
                                    style = MuxGridType.TabularSmall,
                                    color = MuxGridColors.TextSecondary,
                                )
                            }
                            LiveProgressBar(
                                progress = entry.resumeProgressFraction(),
                                height = 3.dp,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    if (subtitleText != null) {
                        Text(
                            text = subtitleText,
                            style = MuxGridType.CardTitle,
                            color = MuxGridColors.AccentSoft,
                        )
                    }

                    if (bodyText != null) {
                        Text(
                            text = bodyText,
                            style = MuxGridType.CardSubtitle,
                            color = MuxGridColors.TextPrimary.copy(alpha = MuxGridAlphas.SynopsisText),
                            lineHeight = 19.sp,
                        )
                    }

                    val owningRule = entry.autorecId?.let { autorecById[it] }
                    if (owningRule != null) {
                        AutorecStatusPill(
                            label = stringResource(DesignR.string.autorec_managed_by, owningRule.displayName),
                            color = MuxGridColors.AccentSoft,
                        )
                    }

                    if (!entry.error.isNullOrBlank()) {
                        Text(
                            text = entry.error!!,
                            color = MuxGridColors.CoralLive,
                            fontSize = 13.sp,
                        )
                    }

                    sheetError?.let { err ->
                        Text(text = err, color = MuxGridColors.CoralLive, fontSize = 13.sp)
                    }
                },
                actionsContent = {
                    when (entry.state) {
                        DvrState.RECORDING -> {
                            MuxGridPrimaryActionButton(
                                text = stringResource(
                                    if (entry.hasResumePosition) DesignR.string.recordings_resume_chase_play else DesignR.string.recordings_watch_from_start,
                                ),
                                leadingIcon = if (entry.hasResumePosition) MuxGridIcons.Play else MuxGridIcons.Replay,
                                enabled = !sheetBusy,
                                onClick = {
                                    actionEntryId = null
                                    onPlayRecording(entry, ch, entry.effectiveStartSec)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (entry.hasResumePosition) {
                                MuxGridSecondaryButton(
                                    text = stringResource(DesignR.string.recordings_start_over),
                                    leadingIcon = MuxGridIcons.Replay,
                                    enabled = !sheetBusy,
                                    onClick = {
                                        actionEntryId = null
                                        onPlayRecording(entry, ch, 0L)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (ch != null) {
                                MuxGridSecondaryButton(
                                    text = stringResource(DesignR.string.live_watch_live),
                                    leadingIcon = MuxGridIcons.Live,
                                    enabled = !sheetBusy,
                                    onClick = {
                                        actionEntryId = null
                                        onWatchLiveChannel(ch)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            MuxGridSecondaryButton(
                                text = stringResource(DesignR.string.recordings_stop_and_save),
                                leadingIcon = MuxGridIcons.Stop,
                                enabled = !sheetBusy,
                                onClick = {
                                    pendingConfirm = DvrConfirmKind.STOP_AND_SAVE to entry
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            MuxGridSecondaryButton(
                                text = stringResource(DesignR.string.recordings_abort_recording),
                                leadingIcon = MuxGridIcons.Cancel,
                                contentColor = MuxGridColors.CoralLive,
                                enabled = !sheetBusy,
                                onClick = {
                                    pendingConfirm = DvrConfirmKind.ABORT_RECORDING to entry
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        DvrState.COMPLETED -> {
                            if (!entry.isFileMissing) {
                                MuxGridPrimaryActionButton(
                                    text = stringResource(
                                        if (entry.hasResumePosition) DesignR.string.recordings_resume_recording else DesignR.string.recordings_play_recording,
                                    ),
                                    leadingIcon = MuxGridIcons.Play,
                                    enabled = !sheetBusy,
                                    onClick = {
                                        actionEntryId = null
                                        onPlayRecording(entry, ch, entry.effectiveStartSec)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                if (entry.hasResumePosition) {
                                    MuxGridSecondaryButton(
                                        text = stringResource(DesignR.string.recordings_start_over),
                                        leadingIcon = MuxGridIcons.Replay,
                                        enabled = !sheetBusy,
                                        onClick = {
                                            actionEntryId = null
                                            onPlayRecording(entry, ch, 0L)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                val watchedErrorMsg = stringResource(DesignR.string.recordings_error_watched_failed)
                                MuxGridSecondaryButton(
                                    text = stringResource(
                                        if (entry.isWatched) DesignR.string.recordings_mark_unwatched else DesignR.string.recordings_mark_watched,
                                    ),
                                    leadingIcon = MuxGridIcons.CheckCircle,
                                    enabled = !sheetBusy,
                                    onClick = {
                                        scope.launch {
                                            sheetBusy = true
                                            sheetError = null
                                            try {
                                                onToggleWatched(entry.id, !entry.isWatched)
                                                    .onSuccess { actionEntryId = null }
                                                    .onFailure { sheetError = it.message ?: watchedErrorMsg }
                                            } finally {
                                                sheetBusy = false
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            MuxGridSecondaryButton(
                                text = stringResource(DesignR.string.recordings_delete_recording),
                                leadingIcon = MuxGridIcons.Delete,
                                contentColor = MuxGridColors.CoralLive,
                                enabled = !sheetBusy,
                                onClick = {
                                    pendingConfirm = DvrConfirmKind.DELETE_RECORDING to entry
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        DvrState.SCHEDULED -> {
                            if (ch != null) {
                                MuxGridPrimaryActionButton(
                                    text = stringResource(if (isLiveWindow) DesignR.string.live_watch_live else DesignR.string.live_watch_channel),
                                    leadingIcon = MuxGridIcons.Play,
                                    enabled = !sheetBusy,
                                    onClick = {
                                        actionEntryId = null
                                        onWatchLiveChannel(ch)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            MuxGridSecondaryButton(
                                text = stringResource(DesignR.string.recordings_cancel_timer),
                                leadingIcon = MuxGridIcons.Cancel,
                                contentColor = MuxGridColors.CoralLive,
                                enabled = !sheetBusy,
                                onClick = {
                                    pendingConfirm = DvrConfirmKind.CANCEL_TIMER to entry
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        DvrState.MISSED, DvrState.INVALID -> {
                            if (ch != null) {
                                MuxGridPrimaryActionButton(
                                    text = stringResource(DesignR.string.live_watch_channel),
                                    leadingIcon = MuxGridIcons.Play,
                                    enabled = !sheetBusy,
                                    onClick = {
                                        actionEntryId = null
                                        onWatchLiveChannel(ch)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            MuxGridSecondaryButton(
                                text = stringResource(DesignR.string.recordings_delete_recording),
                                leadingIcon = MuxGridIcons.Delete,
                                contentColor = MuxGridColors.CoralLive,
                                enabled = !sheetBusy,
                                onClick = {
                                    pendingConfirm = DvrConfirmKind.DELETE_RECORDING to entry
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    val owningRuleForAction = entry.autorecId?.let { autorecById[it] }
                    if (owningRuleForAction != null) {
                        MuxGridSecondaryButton(
                            text = stringResource(DesignR.string.autorec_action_manage_rule),
                            leadingIcon = MuxGridIcons.Repeat,
                            contentColor = MuxGridColors.AccentSoft,
                            enabled = !sheetBusy,
                            onClick = {
                                actionEntryId = null
                                onOpenAutorecEditor(
                                    MobileAutorecEditorRequest(
                                        existingId = owningRuleForAction.id,
                                        initialDraft = owningRuleForAction.toDraft(),
                                        availableSerieslinkUri = owningRuleForAction.serieslinkUri,
                                    ),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else if (entry.title.isNotBlank()) {
                        MuxGridSecondaryButton(
                            text = stringResource(DesignR.string.autorec_action_auto_record),
                            leadingIcon = MuxGridIcons.Repeat,
                            enabled = !sheetBusy,
                            onClick = {
                                actionEntryId = null
                                onOpenAutorecEditor(
                                    MobileAutorecEditorRequest(
                                        existingId = null,
                                        initialDraft = AutorecDraft.fromDvrEntry(entry),
                                        sourceEventStartEpochSec = entry.startEpochSec.takeIf { it > 0L },
                                    ),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
            )
        }
    }

    val actionRule = actionRuleId?.let { autorecById[it] }
    actionRule?.let { rule ->
        val toggleErrorMsg = stringResource(DesignR.string.autorec_error_toggle_failed)
        MobileAutorecDetailSheet(
            entry = rule,
            channels = channels,
            epgByChannel = epgByChannel,
            dvrEntries = dvrEntries,
            nowEpochSec = nowEpochSec,
            serverZoneId = serverZoneId,
            imageLoader = imageLoader,
            busy = sheetBusy,
            errorText = sheetError,
            onDismiss = { actionRuleId = null },
            onEdit = {
                actionRuleId = null
                onOpenAutorecEditor(
                    MobileAutorecEditorRequest(
                        existingId = rule.id,
                        initialDraft = rule.toDraft(),
                        availableSerieslinkUri = rule.serieslinkUri,
                    ),
                )
            },
            onToggleEnabled = {
                scope.launch {
                    sheetBusy = true
                    sheetError = null
                    try {
                        onToggleAutorecEnabled(rule, !rule.enabled)
                            .onFailure { sheetError = it.message ?: toggleErrorMsg }
                    } finally {
                        sheetBusy = false
                    }
                }
            },
            onDelete = {
                pendingDeleteRule = rule
            },
        )
    }

    pendingDeleteRule?.let { rule ->
        val spec = dvrConfirmSpec(DvrConfirmKind.DELETE_AUTOREC, rule.displayName)
        MuxGridConfirmDialog(
            title = spec.title,
            message = spec.message,
            confirmLabel = spec.confirmLabel,
            isDestructive = spec.isDestructive,
            enabled = !sheetBusy,
            onDismiss = { pendingDeleteRule = null },
            onConfirm = {
                val targetId = rule.id
                pendingDeleteRule = null
                scope.launch {
                    sheetBusy = true
                    sheetError = null
                    actionFeedback = null
                    try {
                        onDeleteAutorec(targetId)
                            .onSuccess { actionRuleId = null }
                            .onFailure { err ->
                                val msg = err.message ?: spec.failureFallbackMessage
                                if (actionRuleId != null) {
                                    sheetError = msg
                                } else {
                                    actionFeedback = msg
                                }
                            }
                    } finally {
                        sheetBusy = false
                    }
                }
            },
        )
    }

    val actionGroup = actionGroupKey?.let { key -> completedGroups.firstOrNull { it.key == key } }
    actionGroup?.let { group ->
        val latest = group.entries.first()
        val ch = channelById[latest.channelId]
        val watched = group.watchedEntries
        val countLabel = pluralStringResource(
            DesignR.plurals.recordings_group_count,
            group.entries.size,
            group.entries.size,
        )
        val sizeLabel = formatFileSize(group.totalSizeBytes).takeIf { it.isNotEmpty() }
        val watchedLabel = if (watched.isNotEmpty()) {
            stringResource(DesignR.string.recordings_group_watched_count, watched.size)
        } else {
            null
        }
        val groupMeta = listOfNotNull(countLabel, sizeLabel, watchedLabel).joinToString(" · ")

        MuxGridModalSheet(
            onDismissRequest = { if (batchProgress == null) actionGroupKey = null },
        ) {
            MuxGridDetailModalLayout(
                detailsContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (ch != null) {
                            ChannelPiconBadge(
                                channelNumber = ch.formattedNumber,
                                channelName = ch.name,
                                piconModel = ch.icon?.let { PiconModel(ch.id, it) },
                                imageLoader = imageLoader,
                                size = 44.dp,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = group.title,
                                style = MuxGridType.Title,
                                fontSize = 18.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(groupMeta, style = MuxGridType.TabularSmall)
                        }
                    }
                },
                actionsContent = {
                    MuxGridSecondaryButton(
                        text = stringResource(DesignR.string.recordings_select_episodes),
                        leadingIcon = MuxGridIcons.Checklist,
                        enabled = batchProgress == null,
                        onClick = {
                            actionGroupKey = null
                            expandedGroupKeys = expandedGroupKeys + group.key
                            enterSelectionWith(group.entries.mapTo(LinkedHashSet()) { it.id })
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (watched.size in 1 until group.entries.size) {
                        MuxGridSecondaryButton(
                            text = stringResource(DesignR.string.recordings_delete_watched, watched.size),
                            leadingIcon = MuxGridIcons.Delete,
                            contentColor = MuxGridColors.CoralLive,
                            enabled = batchProgress == null,
                            onClick = {
                                pendingBulkRemoval = watched to group.title
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    MuxGridSecondaryButton(
                        text = stringResource(DesignR.string.recordings_delete_all_in_group, group.entries.size),
                        leadingIcon = MuxGridIcons.Delete,
                        contentColor = MuxGridColors.CoralLive,
                        enabled = batchProgress == null,
                        onClick = {
                            pendingBulkRemoval = group.entries to group.title
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
            )
        }
    }

    pendingBulkRemoval?.let { (entries, seriesTitle) ->
        val summary = remember(entries) { summarizeBulkRemoval(entries) }
        if (summary.totalCount == 0) {
            pendingBulkRemoval = null
        } else {
            val spec = bulkRemovalConfirmSpec(summary, seriesTitle = seriesTitle)
            val fallbackError = spec.failureFallbackMessage
            val partialFmt = stringResource(DesignR.string.recordings_batch_partial_failure)
            val allFailedFmt = stringResource(DesignR.string.recordings_batch_all_failed)
            MuxGridConfirmDialog(
                title = spec.title,
                message = spec.message,
                confirmLabel = spec.confirmLabel,
                isDestructive = spec.isDestructive,
                enabled = batchProgress == null,
                onDismiss = { pendingBulkRemoval = null },
                onConfirm = {
                    val targets = summary.entries
                    pendingBulkRemoval = null
                    actionGroupKey = null
                    scope.launch {
                        batchProgress = 0 to targets.size
                        actionFeedback = null
                        try {
                            val result = onRemoveRecordings(targets) { done, total ->
                                batchProgress = done to total
                            }
                            if (result.isCompleteSuccess) {
                                isSelectionMode = false
                                selectedIds = emptySet()
                            } else {
                                val errDetail = result.firstErrorMessage ?: fallbackError
                                actionFeedback = if (result.succeededCount == 0) {
                                    String.format(allFailedFmt, result.failedCount, errDetail)
                                } else {
                                    String.format(
                                        partialFmt,
                                        result.succeededCount,
                                        result.requestedCount,
                                        result.failedCount,
                                        errDetail,
                                    )
                                }
                                if (isSelectionMode) {
                                    selectedIds = result.failedIds.toSet()
                                }
                            }
                        } finally {
                            batchProgress = null
                        }
                    }
                },
            )
        }
    }

    pendingConfirm?.let { (kind, entry) ->
        val spec = dvrConfirmSpec(kind, entry.title)
        MuxGridConfirmDialog(
            title = spec.title,
            message = spec.message,
            confirmLabel = spec.confirmLabel,
            isDestructive = spec.isDestructive,
            enabled = !sheetBusy,
            onDismiss = { pendingConfirm = null },
            onConfirm = {
                val targetId = entry.id
                pendingConfirm = null
                scope.launch {
                    sheetBusy = true
                    sheetError = null
                    actionFeedback = null
                    try {
                        val result = when (kind) {
                            DvrConfirmKind.STOP_AND_SAVE -> onStopRecording(targetId)
                            DvrConfirmKind.ABORT_RECORDING, DvrConfirmKind.CANCEL_TIMER -> onCancelRecording(targetId)
                            DvrConfirmKind.DELETE_RECORDING -> onDeleteRecording(targetId)
                            DvrConfirmKind.DELETE_AUTOREC -> Result.success(Unit)
                        }
                        result
                            .onSuccess { actionEntryId = null }
                            .onFailure { err ->
                                val msg = err.message ?: spec.failureFallbackMessage
                                if (actionEntryId != null) {
                                    sheetError = msg
                                } else {
                                    actionFeedback = msg
                                }
                            }
                    } finally {
                        sheetBusy = false
                    }
                }
            },
        )
    }
}

@Composable
private fun MobileSelectionTopBar(
    summary: BulkRemovalSummary,
    scopeEntries: List<DvrEntry>,
    selectedIds: Set<Long>,
    nowEpochSec: Long,
    busy: Boolean,
    onExit: () -> Unit,
    onUpdateSelection: (Set<Long>) -> Unit,
    onRequestDelete: () -> Unit,
) {
    val allIds = remember(scopeEntries) {
        matchingIdsForPreset(scopeEntries, DvrQuickSelectPreset.ALL, nowEpochSec)
    }
    val watchedIds = remember(scopeEntries, nowEpochSec) {
        matchingIdsForPreset(scopeEntries, DvrQuickSelectPreset.WATCHED, nowEpochSec)
    }
    val older7dIds = remember(scopeEntries, nowEpochSec) {
        matchingIdsForPreset(scopeEntries, DvrQuickSelectPreset.OLDER_THAN_7_DAYS, nowEpochSec)
    }
    val older30dIds = remember(scopeEntries, nowEpochSec) {
        matchingIdsForPreset(scopeEntries, DvrQuickSelectPreset.OLDER_THAN_30_DAYS, nowEpochSec)
    }
    val older90dIds = remember(scopeEntries, nowEpochSec) {
        matchingIdsForPreset(scopeEntries, DvrQuickSelectPreset.OLDER_THAN_90_DAYS, nowEpochSec)
    }
    val failedIds = remember(scopeEntries, nowEpochSec) {
        matchingIdsForPreset(scopeEntries, DvrQuickSelectPreset.FAILED_OR_MISSING, nowEpochSec)
    }

    val allSelected = allIds.isNotEmpty() && selectedIds.containsAll(allIds)
    val selectedSizeText = formatFileSize(summary.totalBytes).takeIf { it.isNotEmpty() }
    val statusText = if (selectedSizeText != null && summary.totalCount > 0) {
        "${stringResource(DesignR.string.recordings_selected_count, summary.totalCount)} · $selectedSizeText"
    } else {
        stringResource(DesignR.string.recordings_selected_count, summary.totalCount)
    }
    val deleteLabel = if (summary.timerCount > 0 && summary.recordingCount == 0) {
        stringResource(DesignR.string.recordings_remove_action)
    } else if (summary.timerCount > 0) {
        stringResource(DesignR.string.recordings_remove_action)
    } else {
        stringResource(DesignR.string.recordings_delete_action)
    }

    fun togglePreset(matching: Set<Long>) {
        if (matching.isEmpty()) return
        onUpdateSelection(
            if (selectedIds.containsAll(matching)) selectedIds - matching else selectedIds + matching,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MuxGridColors.CardSurfaceElevated),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(MobileTopBarHeight)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(MuxGridShapes.Sm)
                    .clickable(enabled = !busy, onClick = onExit),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MuxGridIcons.Close,
                    contentDescription = stringResource(DesignR.string.common_close),
                    tint = MuxGridColors.TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = statusText,
                style = MuxGridType.CardTitle,
                color = if (summary.totalCount > 0) MuxGridColors.TextPrimary else MuxGridColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            val canDelete = summary.totalCount > 0 && !busy
            Row(
                modifier = Modifier
                    .clip(MuxGridShapes.Control)
                    .background(
                        if (canDelete) MuxGridColors.CoralLive.copy(alpha = 0.18f) else Color.Transparent,
                    )
                    .border(
                        width = MuxGridBorders.Hairline,
                        color = if (canDelete) MuxGridColors.CoralLive.copy(alpha = 0.55f) else MuxGridColors.CardBorder,
                        shape = MuxGridShapes.Control,
                    )
                    .clickable(enabled = canDelete, onClick = onRequestDelete)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = MuxGridIcons.Delete,
                    contentDescription = null,
                    tint = if (canDelete) MuxGridColors.CoralLive else MuxGridColors.TextMuted.copy(alpha = MuxGridAlphas.Disabled),
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = deleteLabel,
                    color = if (canDelete) MuxGridColors.CoralLive else MuxGridColors.TextMuted.copy(alpha = MuxGridAlphas.Disabled),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        MuxGridDivider()
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item(key = "preset_all") {
                MobilePresetChip(
                    label = "${stringResource(DesignR.string.recordings_tab_all)} (${allIds.size})",
                    selected = allSelected,
                    enabled = !busy && allIds.isNotEmpty(),
                    onClick = {
                        onUpdateSelection(if (allSelected) emptySet() else allIds)
                    },
                )
            }
            if (watchedIds.isNotEmpty()) {
                item(key = "preset_watched") {
                    MobilePresetChip(
                        label = "${stringResource(DesignR.string.recordings_preset_watched)} (${watchedIds.size})",
                        selected = selectedIds.containsAll(watchedIds),
                        enabled = !busy,
                        onClick = { togglePreset(watchedIds) },
                    )
                }
            }
            if (older7dIds.isNotEmpty()) {
                item(key = "preset_7d") {
                    MobilePresetChip(
                        label = "${stringResource(DesignR.string.recordings_preset_older_7d)} (${older7dIds.size})",
                        selected = selectedIds.containsAll(older7dIds),
                        enabled = !busy,
                        onClick = { togglePreset(older7dIds) },
                    )
                }
            }
            if (older30dIds.isNotEmpty()) {
                item(key = "preset_30d") {
                    MobilePresetChip(
                        label = "${stringResource(DesignR.string.recordings_preset_older_30d)} (${older30dIds.size})",
                        selected = selectedIds.containsAll(older30dIds),
                        enabled = !busy,
                        onClick = { togglePreset(older30dIds) },
                    )
                }
            }
            if (older90dIds.isNotEmpty()) {
                item(key = "preset_90d") {
                    MobilePresetChip(
                        label = "${stringResource(DesignR.string.recordings_preset_older_90d)} (${older90dIds.size})",
                        selected = selectedIds.containsAll(older90dIds),
                        enabled = !busy,
                        onClick = { togglePreset(older90dIds) },
                    )
                }
            }
            if (failedIds.isNotEmpty()) {
                item(key = "preset_failed") {
                    MobilePresetChip(
                        label = "${stringResource(DesignR.string.recordings_preset_failed)} (${failedIds.size})",
                        selected = selectedIds.containsAll(failedIds),
                        enabled = !busy,
                        onClick = { togglePreset(failedIds) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MobilePresetChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val container = if (selected) MuxGridColors.Accent.copy(alpha = 0.22f) else MuxGridColors.CardSurface
    val borderColor = if (selected) MuxGridColors.Accent else MuxGridColors.CardBorder
    val contentColor = if (selected) MuxGridColors.AccentSoft else MuxGridColors.TextSecondary
    Box(
        modifier = Modifier
            .clip(MuxGridShapes.Control)
            .background(container)
            .border(MuxGridBorders.Hairline, borderColor, MuxGridShapes.Control)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun MobileSelectionCheckbox(
    state: GroupSelectionState,
    modifier: Modifier = Modifier,
) {
    val filled = state != GroupSelectionState.NONE
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(MuxGridShapes.Badge)
            .background(
                when (state) {
                    GroupSelectionState.ALL -> MuxGridColors.Accent
                    GroupSelectionState.PARTIAL -> MuxGridColors.Accent.copy(alpha = 0.30f)
                    GroupSelectionState.NONE -> Color.Transparent
                },
            )
            .border(
                width = 1.5.dp,
                color = if (filled) MuxGridColors.Accent else MuxGridColors.TextMuted.copy(alpha = 0.65f),
                shape = MuxGridShapes.Badge,
            ),
        contentAlignment = Alignment.Center,
    ) {
        when (state) {
            GroupSelectionState.ALL -> Icon(
                imageVector = MuxGridIcons.Check,
                contentDescription = null,
                tint = MuxGridColors.OnAccent,
                modifier = Modifier.size(15.dp),
            )
            GroupSelectionState.PARTIAL -> Box(
                modifier = Modifier
                    .width(10.dp)
                    .height(2.dp)
                    .background(MuxGridColors.AccentSoft),
            )
            GroupSelectionState.NONE -> Unit
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MuxGridType.Eyebrow,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecordingNowCard(
    entry: DvrEntry,
    channel: Channel?,
    nowEpochSec: Long,
    imageLoader: ImageLoader,
    dimmed: Boolean = false,
    enabled: Boolean = true,
    onResumeOrWatchFromStart: () -> Unit,
    onStartOver: () -> Unit,
    onStop: () -> Unit,
    onOpenMenu: () -> Unit,
) {
    val shape = MuxGridShapes.Card
    val dur = entry.durationSec.coerceAtLeast(1L)
    val elapsed = (nowEpochSec - entry.startEpochSec).coerceIn(0L, dur)
    val progress = entry.recordingProgressFraction(nowEpochSec)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (dimmed) 0.50f else 1f)
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .height(IntrinsicSize.Min)
            .muxGridCardSurface(containerColor = MuxGridColors.CardSurfaceElevated)
            .combinedClickable(
                enabled = enabled,
                onClick = onOpenMenu,
                onLongClick = onOpenMenu,
            ),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(MuxGridColors.CoralLive),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (channel != null) {
                    ChannelPiconBadge(
                        channelNumber = channel.formattedNumber,
                        channelName = channel.name,
                        piconModel = channel.icon?.let { PiconModel(channel.id, it) },
                        imageLoader = imageLoader,
                        size = 44.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.title, style = MuxGridType.CardTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${channel?.name ?: stringResource(DesignR.string.common_channel)} · ${formatDurationMs(elapsed * 1000L)} / ${formatDurationMs(dur * 1000L)}",
                        style = MuxGridType.TabularSmall,
                    )
                }
                DvrStateBadge(state = entry.state)
            }
            LiveProgressBar(
                progress = progress,
                fillColor = MuxGridColors.CoralLive,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MuxGridCompactButton(
                    text = stringResource(
                        if (entry.hasResumePosition) DesignR.string.recordings_resume_chase_play else DesignR.string.recordings_watch_from_start,
                    ),
                    leadingIcon = if (entry.hasResumePosition) MuxGridIcons.Play else MuxGridIcons.Replay,
                    containerColor = MuxGridColors.Accent,
                    contentColor = MuxGridColors.OnAccent,
                    onClick = { if (enabled) onResumeOrWatchFromStart() },
                )
                if (entry.hasResumePosition) {
                    MuxGridCompactButton(
                        text = stringResource(DesignR.string.recordings_start_over),
                        leadingIcon = MuxGridIcons.Replay,
                        containerColor = MuxGridColors.CardSurface,
                        contentColor = MuxGridColors.TextPrimary,
                        onClick = { if (enabled) onStartOver() },
                    )
                }
                MuxGridCompactButton(
                    text = stringResource(DesignR.string.recordings_stop_and_save),
                    leadingIcon = MuxGridIcons.Stop,
                    containerColor = Color.Transparent,
                    contentColor = MuxGridColors.TextPrimary,
                    onClick = { if (enabled) onStop() },
                )
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(MuxGridShapes.Control)
                        .clickable(enabled = enabled, onClick = onOpenMenu)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MuxGridIcons.MoreHoriz,
                        contentDescription = stringResource(DesignR.string.player_options_short),
                        tint = MuxGridColors.TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompletedRecordingRow(
    entry: DvrEntry,
    channel: Channel?,
    nowEpochSec: Long,
    imageLoader: ImageLoader,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onResumeOrPlay: () -> Unit,
    onOpenMenu: () -> Unit,
    onToggleSelect: () -> Unit = {},
    onEnterSelectionMode: () -> Unit = onOpenMenu,
    startPadding: Dp = 16.dp,
) {
    val dateLabels = rememberLocalizedDateLabels()
    val sizeLabel = formatFileSize(entry.dataSize)
    val metaParts = listOfNotNull(
        channel?.name,
        formatEpochDayHm(entry.startEpochSec, nowEpochSec, labels = dateLabels),
        if (entry.hasResumePosition && !entry.isFileMissing) {
            val remaining = (entry.durationSec - entry.playPositionSec).coerceAtLeast(0L)
            stringResource(DesignR.string.time_minutes_left, (remaining / 60L).toInt())
        } else {
            formatDurationMinutes(entry.startEpochSec, entry.stopEpochSec)
        },
        sizeLabel.takeIf { it.isNotEmpty() },
        entry.error?.takeIf { it.isNotBlank() },
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selectionMode && selected) MuxGridColors.Accent.copy(alpha = 0.10f) else Color.Transparent)
            .combinedClickable(
                onClick = {
                    if (selectionMode) {
                        onToggleSelect()
                    } else if (!entry.isFileMissing) {
                        onResumeOrPlay()
                    } else {
                        onOpenMenu()
                    }
                },
                onLongClick = {
                    if (selectionMode) onToggleSelect() else onEnterSelectionMode()
                },
            )
            .padding(start = startPadding, end = 16.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectionMode) {
            MobileSelectionCheckbox(
                state = if (selected) GroupSelectionState.ALL else GroupSelectionState.NONE,
            )
            Spacer(Modifier.width(12.dp))
        }
        if (channel != null) {
            ChannelPiconBadge(
                channelNumber = channel.formattedNumber,
                channelName = channel.name,
                piconModel = channel.icon?.let { PiconModel(channel.id, it) },
                imageLoader = imageLoader,
                size = 44.dp,
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = entry.title,
                    style = MuxGridType.CardTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (entry.isFileMissing) {
                    DvrStateBadge(state = DvrState.INVALID)
                } else if (entry.isWatched) {
                    DvrStateBadge(state = DvrState.COMPLETED, isWatched = true)
                }
            }
            if (!entry.subtitle.isNullOrBlank()) {
                Text(
                    text = entry.subtitle!!,
                    style = MuxGridType.CardSubtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = metaParts.joinToString(" · "),
                style = MuxGridType.TabularSmall,
                color = if (entry.isFileMissing) MuxGridColors.CoralLive else MuxGridColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (entry.hasResumePosition && !entry.isFileMissing) {
                Spacer(Modifier.height(2.dp))
                LiveProgressBar(
                    progress = entry.resumeProgressFraction(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (!selectionMode) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(MuxGridShapes.Control)
                    .clickable(onClick = onOpenMenu)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MuxGridIcons.MoreHoriz,
                    contentDescription = stringResource(DesignR.string.player_options_short),
                    tint = MuxGridColors.TextSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SeriesGroupRow(
    group: DvrSeriesGroup,
    expanded: Boolean,
    channelById: Map<Long, Channel>,
    nowEpochSec: Long,
    imageLoader: ImageLoader,
    selectionMode: Boolean = false,
    selectedIds: Set<Long> = emptySet(),
    onToggleExpand: () -> Unit,
    onPlayEntry: (DvrEntry, Long) -> Unit,
    onOpenMenu: (DvrEntry) -> Unit,
    onOpenGroupMenu: () -> Unit,
    onToggleGroupSelect: () -> Unit,
    onToggleEntrySelect: (DvrEntry) -> Unit,
    onEnterGroupSelectionMode: () -> Unit,
    onEnterEntrySelectionMode: (DvrEntry) -> Unit,
) {
    val latest = group.entries.first()
    val channel = channelById[latest.channelId]
    val unwatchedCount = group.entries.count { !it.isWatched }
    val groupSelection = group.selectionState(selectedIds)
    val selectedInGroupCount = if (selectionMode) {
        group.entries.count { it.id in selectedIds }
    } else {
        0
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (selectionMode && groupSelection != GroupSelectionState.NONE) {
                        MuxGridColors.Accent.copy(alpha = 0.10f)
                    } else {
                        Color.Transparent
                    },
                )
                .combinedClickable(
                    onClick = {
                        if (selectionMode) onToggleGroupSelect() else onToggleExpand()
                    },
                    onLongClick = {
                        if (selectionMode) onToggleGroupSelect() else onEnterGroupSelectionMode()
                    },
                )
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selectionMode) {
                MobileSelectionCheckbox(state = groupSelection)
                Spacer(Modifier.width(12.dp))
            }
            if (channel != null) {
                ChannelPiconBadge(
                    channelNumber = channel.formattedNumber,
                    channelName = channel.name,
                    piconModel = channel.icon?.let { PiconModel(channel.id, it) },
                    imageLoader = imageLoader,
                    size = 44.dp,
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(group.title, style = MuxGridType.CardTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val countLabel = pluralStringResource(
                    DesignR.plurals.recordings_group_count,
                    group.entries.size,
                    group.entries.size,
                )
                val latestLabel = formatEpochDayHm(latest.startEpochSec, nowEpochSec, labels = rememberLocalizedDateLabels())
                Text(
                    text = stringResource(DesignR.string.recordings_group_summary, countLabel, latestLabel),
                    style = MuxGridType.TabularSmall,
                    color = MuxGridColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selectionMode) {
                if (selectedInGroupCount in 1 until group.entries.size) {
                    Text(
                        text = "$selectedInGroupCount/${group.entries.size}",
                        color = MuxGridColors.AccentSoft,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(MuxGridShapes.Badge)
                            .background(MuxGridColors.Accent.copy(alpha = 0.16f))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(MuxGridShapes.Control)
                        .clickable(onClick = onToggleExpand),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (expanded) MuxGridIcons.ExpandLess else MuxGridIcons.ExpandMore,
                        contentDescription = stringResource(if (expanded) DesignR.string.a11y_collapse else DesignR.string.a11y_expand),
                        tint = MuxGridColors.TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                if (unwatchedCount > 0) {
                    Text(
                        text = stringResource(DesignR.string.recordings_group_new_count, unwatchedCount),
                        color = MuxGridColors.AccentSoft,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(MuxGridShapes.Badge)
                            .background(MuxGridColors.Accent.copy(alpha = 0.16f))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Box(
                    modifier = Modifier
                        .clip(MuxGridShapes.Control)
                        .clickable(onClick = onOpenGroupMenu)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MuxGridIcons.MoreHoriz,
                        contentDescription = stringResource(DesignR.string.player_options_short),
                        tint = MuxGridColors.TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Icon(
                    imageVector = if (expanded) MuxGridIcons.ExpandLess else MuxGridIcons.ExpandMore,
                    contentDescription = stringResource(if (expanded) DesignR.string.a11y_collapse else DesignR.string.a11y_expand),
                    tint = MuxGridColors.TextSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (expanded) {
            Column(modifier = Modifier.background(MuxGridColors.CardSurfaceAlt)) {
                group.entries.forEach { entry ->
                    MuxGridDivider(modifier = Modifier.padding(start = 28.dp, end = 16.dp))
                    CompletedRecordingRow(
                        entry = entry,
                        channel = channelById[entry.channelId],
                        nowEpochSec = nowEpochSec,
                        imageLoader = imageLoader,
                        selectionMode = selectionMode,
                        selected = entry.id in selectedIds,
                        startPadding = 28.dp,
                        onResumeOrPlay = {
                            onPlayEntry(entry, entry.effectiveStartSec)
                        },
                        onOpenMenu = { onOpenMenu(entry) },
                        onToggleSelect = { onToggleEntrySelect(entry) },
                        onEnterSelectionMode = { onEnterEntrySelectionMode(entry) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScheduledTimerRow(
    entry: DvrEntry,
    channel: Channel?,
    nowEpochSec: Long,
    imageLoader: ImageLoader,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onOpenMenu: () -> Unit,
    onCancel: () -> Unit,
    onToggleSelect: () -> Unit = {},
    onEnterSelectionMode: () -> Unit = onOpenMenu,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selectionMode && selected) MuxGridColors.Accent.copy(alpha = 0.10f) else Color.Transparent)
            .combinedClickable(
                onClick = { if (selectionMode) onToggleSelect() else onOpenMenu() },
                onLongClick = { if (selectionMode) onToggleSelect() else onEnterSelectionMode() },
            )
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectionMode) {
            MobileSelectionCheckbox(
                state = if (selected) GroupSelectionState.ALL else GroupSelectionState.NONE,
            )
            Spacer(Modifier.width(12.dp))
        }
        if (channel != null) {
            ChannelPiconBadge(
                channelNumber = channel.formattedNumber,
                channelName = channel.name,
                piconModel = channel.icon?.let { PiconModel(channel.id, it) },
                imageLoader = imageLoader,
                size = 44.dp,
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(entry.title, style = MuxGridType.CardTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!entry.subtitle.isNullOrBlank()) {
                Text(
                    text = entry.subtitle!!,
                    style = MuxGridType.CardSubtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = formatProgramModalMeta(
                    channelName = channel?.name,
                    startEpochSec = entry.startEpochSec,
                    stopEpochSec = entry.stopEpochSec,
                    nowEpochSec = nowEpochSec,
                    labels = rememberLocalizedDateLabels(),
                ),
                style = MuxGridType.TabularSmall,
                color = MuxGridColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!selectionMode) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(MuxGridShapes.Sm)
                    .background(MuxGridColors.CardSurface)
                    .clickable(onClick = onCancel)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(MuxGridIcons.Cancel, contentDescription = null, tint = MuxGridColors.CoralLive, modifier = Modifier.size(14.dp))
                    Text(stringResource(DesignR.string.recordings_cancel_timer), color = MuxGridColors.CoralLive, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FailedRecordingRow(
    entry: DvrEntry,
    channel: Channel?,
    nowEpochSec: Long,
    imageLoader: ImageLoader,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onOpenMenu: () -> Unit,
    onDelete: () -> Unit,
    onToggleSelect: () -> Unit = {},
    onEnterSelectionMode: () -> Unit = onOpenMenu,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selectionMode && selected) MuxGridColors.Accent.copy(alpha = 0.10f) else Color.Transparent)
            .combinedClickable(
                onClick = { if (selectionMode) onToggleSelect() else onOpenMenu() },
                onLongClick = { if (selectionMode) onToggleSelect() else onEnterSelectionMode() },
            )
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectionMode) {
            MobileSelectionCheckbox(
                state = if (selected) GroupSelectionState.ALL else GroupSelectionState.NONE,
            )
            Spacer(Modifier.width(12.dp))
        }
        if (channel != null) {
            ChannelPiconBadge(
                channelNumber = channel.formattedNumber,
                channelName = channel.name,
                piconModel = channel.icon?.let { PiconModel(channel.id, it) },
                imageLoader = imageLoader,
                size = 44.dp,
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = entry.title,
                    style = MuxGridType.CardTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                DvrStateBadge(state = entry.state)
            }
            Text(
                text = listOfNotNull(
                    channel?.name,
                    formatEpochDayHm(entry.startEpochSec, nowEpochSec, labels = rememberLocalizedDateLabels()),
                    entry.error?.takeIf { it.isNotBlank() },
                ).joinToString(" · "),
                style = MuxGridType.TabularSmall,
                color = MuxGridColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!selectionMode) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(MuxGridShapes.Sm)
                    .clickable(onClick = onDelete)
                    .padding(8.dp),
            ) {
                Icon(MuxGridIcons.Delete, contentDescription = stringResource(DesignR.string.recordings_delete_recording), tint = MuxGridColors.CoralLive, modifier = Modifier.size(18.dp))
            }
        }
    }
}
