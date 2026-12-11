package io.github.corebonts.muxgrid.feature.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import io.github.corebonts.muxgrid.core.designsystem.MuxGridRes
import io.github.corebonts.muxgrid.core.designsystem.PlatformBackHandler
import io.github.corebonts.muxgrid.core.designsystem.muxPluralStringResource
import io.github.corebonts.muxgrid.core.designsystem.muxStringResource
import io.github.corebonts.muxgrid.core.designsystem.rememberLocalizedDateLabels
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import coil3.ImageLoader
import io.github.corebonts.muxgrid.core.data.PiconModel
import io.github.corebonts.muxgrid.core.designsystem.BulkRemovalSummary
import io.github.corebonts.muxgrid.core.designsystem.ChannelPiconBadge
import io.github.corebonts.muxgrid.core.designsystem.DvrConfirmKind
import io.github.corebonts.muxgrid.core.designsystem.DvrQuickSelectPreset
import io.github.corebonts.muxgrid.core.designsystem.DvrStateBadge
import io.github.corebonts.muxgrid.core.designsystem.LiveProgressBar
import io.github.corebonts.muxgrid.core.designsystem.MuxGridAlphas
import io.github.corebonts.muxgrid.core.designsystem.MuxGridBorders
import io.github.corebonts.muxgrid.core.designsystem.MuxGridColors
import io.github.corebonts.muxgrid.core.designsystem.MuxGridDetailModalLayout
import io.github.corebonts.muxgrid.core.designsystem.MuxGridIcons
import io.github.corebonts.muxgrid.core.designsystem.MuxGridRadii
import io.github.corebonts.muxgrid.core.designsystem.MuxGridShapes
import io.github.corebonts.muxgrid.core.designsystem.MuxGridSyncingState
import io.github.corebonts.muxgrid.core.designsystem.MuxGridType
import io.github.corebonts.muxgrid.core.designsystem.bulkRemovalConfirmSpec
import io.github.corebonts.muxgrid.core.designsystem.dvrConfirmSpec
import io.github.corebonts.muxgrid.core.designsystem.findCompletedSeriesEpisodes
import io.github.corebonts.muxgrid.core.designsystem.formatDurationMinutes
import io.github.corebonts.muxgrid.core.designsystem.formatDurationMs
import io.github.corebonts.muxgrid.core.designsystem.formatEpochDayHm
import io.github.corebonts.muxgrid.core.designsystem.formatFileSize
import io.github.corebonts.muxgrid.core.designsystem.formatProgramModalMeta
import io.github.corebonts.muxgrid.core.designsystem.isBulkRemovable
import io.github.corebonts.muxgrid.core.designsystem.matchingIdsForPreset
import io.github.corebonts.muxgrid.core.designsystem.resolveModalSubtitleAndDescription
import io.github.corebonts.muxgrid.core.designsystem.summarizeBulkRemoval
import io.github.corebonts.muxgrid.core.designsystem.syncStatusMessage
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
internal fun TvRecordingsScreen(
    dvrEntries: Map<Long, DvrEntry>,
    autorecEntries: List<AutorecEntry>,
    epgByChannel: Map<Long, List<EpgEvent>>,
    channels: List<Channel>,
    connectionState: ConnectionState = ConnectionState.Disconnected,
    nowEpochSec: Long,
    serverZoneId: ZoneId,
    imageLoader: ImageLoader,
    listState: LazyListState = rememberLazyListState(),
    shelfStateFor: (String) -> LazyListState = { LazyListState() },
    focusMemory: TvFocusMemory = remember { TvFocusMemory() },
    focusRequestNonce: Int = 0,
    isSelectionMode: Boolean = false,
    onSetSelectionMode: (Boolean) -> Unit = {},
    onWatchLiveChannel: (Channel) -> Unit,
    onPlayRecording: (DvrEntry, Channel?, Long) -> Unit,
    onStopRecording: suspend (Long) -> Result<Unit>,
    onCancelRecording: suspend (Long) -> Result<Unit>,
    onDeleteRecording: suspend (Long) -> Result<Unit>,
    onRemoveRecordings: suspend (List<DvrEntry>, (Int, Int) -> Unit) -> BatchDvrRemovalResult,
    onToggleWatched: suspend (Long, Boolean) -> Result<Unit>,
    onOpenAutorecEditor: (TvAutorecEditorRequest) -> Unit,
    onToggleAutorecEnabled: suspend (AutorecEntry, Boolean) -> Result<Unit>,
    onDeleteAutorec: suspend (String) -> Result<Unit>,
) {
    val scope = rememberCoroutineScope()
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
    val allEntries = remember(dvrEntries) { dvrEntries.values.toList() }

    val recordingNow = remember(allEntries) {
        allEntries.filter { it.state == DvrState.RECORDING }.sortedBy { it.startEpochSec }
    }
    val continueWatching = remember(allEntries) {
        allEntries.filter { it.state == DvrState.COMPLETED && it.hasResumePosition }
            .sortedByDescending { it.startEpochSec }
    }
    val completed = remember(allEntries) {
        allEntries.filter { it.state == DvrState.COMPLETED }.sortedByDescending { it.startEpochSec }
    }
    val scheduled = remember(allEntries) {
        allEntries.filter { it.state == DvrState.SCHEDULED }.sortedBy { it.startEpochSec }
    }
    val failed = remember(allEntries) {
        allEntries.filter { it.state == DvrState.MISSED || it.state == DvrState.INVALID }
            .sortedByDescending { it.startEpochSec }
    }
    val removableEntries = remember(allEntries) {
        allEntries.filter { it.isBulkRemovable() }
    }

    val recNowHeader = muxStringResource(MuxGridRes.string.recordings_section_recording_now)
    val continueHeader = muxStringResource(MuxGridRes.string.recordings_shelf_continue_watching)
    val allRecsHeader = muxStringResource(MuxGridRes.string.recordings_shelf_all_recordings)
    val scheduledHeader = muxStringResource(MuxGridRes.string.recordings_shelf_scheduled_timers)
    val failedHeader = muxStringResource(MuxGridRes.string.recordings_section_missed_failed)
    val autorecHeader = muxStringResource(MuxGridRes.string.recordings_shelf_autorec_rules)
    val shelves = remember(
        recordingNow,
        continueWatching,
        completed,
        scheduled,
        failed,
        isSelectionMode,
        recNowHeader,
        continueHeader,
        allRecsHeader,
        scheduledHeader,
        failedHeader,
    ) {
        buildList {
            if (!isSelectionMode && recordingNow.isNotEmpty()) add(Triple("tv_rec_now", recNowHeader, recordingNow))
            if (continueWatching.isNotEmpty()) add(Triple("tv_continue", continueHeader, continueWatching))
            if (completed.isNotEmpty()) add(Triple("tv_completed", allRecsHeader, completed))
            if (scheduled.isNotEmpty()) add(Triple("tv_scheduled", scheduledHeader, scheduled))
            if (failed.isNotEmpty()) add(Triple("tv_failed", failedHeader, failed))
        }
    }

    var selectedEntryId by remember { mutableStateOf<Long?>(null) }
    var selectedRuleId by remember { mutableStateOf<String?>(null) }
    var wasDialogOpen by remember { mutableStateOf(false) }
    var wasSelectionMode by remember { mutableStateOf(false) }
    var pendingConfirm by remember { mutableStateOf<Pair<DvrConfirmKind, DvrEntry>?>(null) }
    var pendingBulkRemoval by remember { mutableStateOf<Pair<List<DvrEntry>, String?>?>(null) }
    var pendingSeriesChoice by remember { mutableStateOf<Pair<String, List<DvrEntry>>?>(null) }
    var pendingDeleteRule by remember { mutableStateOf<AutorecEntry?>(null) }
    var actionBusy by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var batchFeedback by remember { mutableStateOf<String?>(null) }
    var batchProgress by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var localFocusRestoreNonce by remember { mutableIntStateOf(0) }
    val cardFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    val emptyCreateFocusRequester = remember { FocusRequester() }
    val toolbarPrimaryFocusRequester = remember { FocusRequester() }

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

    LaunchedEffect(isSelectionMode, removableEntries.isEmpty()) {
        if (isSelectionMode && removableEntries.isEmpty()) {
            selectedIds = emptySet()
            onSetSelectionMode(false)
        }
    }

    LaunchedEffect(isSelectionMode) {
        if (isSelectionMode) {
            batchFeedback = null
            withFrameNanos { }
            runCatching { toolbarPrimaryFocusRequester.requestFocus() }
        } else if (wasSelectionMode) {
            selectedIds = emptySet()
            localFocusRestoreNonce++
        }
        wasSelectionMode = isSelectionMode
    }

    PlatformBackHandler(
        enabled = isSelectionMode && batchProgress == null && pendingBulkRemoval == null && pendingSeriesChoice == null,
    ) {
        selectedIds = emptySet()
        onSetSelectionMode(false)
    }

    LaunchedEffect(selectedEntryId, selectedRuleId) {
        val isOpen = selectedEntryId != null || selectedRuleId != null
        if (!isOpen && wasDialogOpen) {
            localFocusRestoreNonce++
        }
        wasDialogOpen = isOpen
    }

    fun resolveTarget(): Triple<Int, String, Int>? {
        if (shelves.isEmpty()) return null
        val lastFocusTarget = focusMemory.recordingTarget
        if (lastFocusTarget != null) {
            val exactShelfIdx = shelves.indexOfFirst { it.first == lastFocusTarget.shelfKey }
            if (exactShelfIdx >= 0) {
                val entryIdx = shelves[exactShelfIdx].third.indexOfFirst { it.id == lastFocusTarget.entryId }
                if (entryIdx >= 0) {
                    return Triple(exactShelfIdx, shelves[exactShelfIdx].first, entryIdx)
                }
            }
            shelves.forEachIndexed { shelfIdx, (shelfKey, _, entries) ->
                val entryIdx = entries.indexOfFirst { it.id == lastFocusTarget.entryId }
                if (entryIdx >= 0) {
                    return Triple(shelfIdx, shelfKey, entryIdx)
                }
            }
            if (exactShelfIdx >= 0 && shelves[exactShelfIdx].third.isNotEmpty()) {
                return Triple(exactShelfIdx, shelves[exactShelfIdx].first, 0)
            }
        }
        return Triple(0, shelves[0].first, 0)
    }

    LaunchedEffect(focusRequestNonce, localFocusRestoreNonce) {
        if (focusRequestNonce == 0 && localFocusRestoreNonce == 0) return@LaunchedEffect
        if (shelves.isEmpty() && autorecEntries.isEmpty()) {
            withFrameNanos { }
            runCatching { emptyCreateFocusRequester.requestFocus() }
            return@LaunchedEffect
        }
        val lastRuleId = focusMemory.autorecRuleId
        if (lastRuleId != null && autorecEntries.isNotEmpty()) {
            val ruleIdx = autorecEntries.indexOfFirst { it.id == lastRuleId }.takeIf { it >= 0 } ?: 0
            val ruleShelfIdx = shelves.size
            val ruleId = autorecEntries[ruleIdx].id
            val focusKey = "${TV_AUTOREC_SHELF_KEY}_$ruleId"
            val isShelfVisible = listState.layoutInfo.visibleItemsInfo.any { it.key == TV_AUTOREC_SHELF_KEY }
            if (!isShelfVisible) {
                runCatching { listState.scrollToItem(ruleShelfIdx) }
                withFrameNanos { }
            }
            val rowState = shelfStateFor(TV_AUTOREC_SHELF_KEY)
            if (rowState.layoutInfo.visibleItemsInfo.none { it.key == ruleId }) {
                runCatching { rowState.scrollToItem(ruleIdx) }
            }
            repeat(2) {
                withFrameNanos { }
                val requester = cardFocusRequesters[focusKey]
                if (requester != null && runCatching { requester.requestFocus() }.isSuccess) {
                    return@LaunchedEffect
                }
            }
        }

        val target = resolveTarget()
        if (target == null) {
            if (autorecEntries.isNotEmpty()) {
                val firstRule = autorecEntries.first()
                repeat(2) {
                    withFrameNanos { }
                    val req = cardFocusRequesters["${TV_AUTOREC_SHELF_KEY}_${firstRule.id}"]
                    if (req != null && runCatching { req.requestFocus() }.isSuccess) {
                        return@LaunchedEffect
                    }
                }
            }
            return@LaunchedEffect
        }
        val (shelfIdx, shelfKey, entryIdx) = target
        val targetEntry = shelves.getOrNull(shelfIdx)?.third?.getOrNull(entryIdx) ?: return@LaunchedEffect
        val focusKey = "${shelfKey}_${targetEntry.id}"

        val isShelfVisible = listState.layoutInfo.visibleItemsInfo.any { it.key == shelfKey }
        if (!isShelfVisible) {
            runCatching { listState.scrollToItem(shelfIdx) }
            withFrameNanos { }
        }
        val rowState = shelfStateFor(shelfKey)
        val isCardVisible = rowState.layoutInfo.visibleItemsInfo.any { it.key == targetEntry.id }
        if (!isCardVisible) {
            runCatching { rowState.scrollToItem(entryIdx) }
        }
        repeat(2) {
            withFrameNanos { }
            val requester = cardFocusRequesters[focusKey]
            if (requester != null && runCatching { requester.requestFocus() }.isSuccess) {
                return@LaunchedEffect
            }
        }
        val firstVisibleShelfKey = listState.layoutInfo.visibleItemsInfo.firstOrNull()?.key as? String
        if (firstVisibleShelfKey != null) {
            val firstCardId = shelfStateFor(firstVisibleShelfKey).layoutInfo.visibleItemsInfo.firstOrNull()?.key as? Long
            if (firstCardId != null) {
                cardFocusRequesters["${firstVisibleShelfKey}_$firstCardId"]?.let { runCatching { it.requestFocus() } }
            }
        }
    }

    if (shelves.isEmpty() && autorecEntries.isEmpty()) {
        val (emptyText, showSpinner) = syncStatusMessage(
            connectionState = connectionState,
            emptyLabel = muxStringResource(MuxGridRes.string.recordings_empty),
        )
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                MuxGridSyncingState(
                    message = emptyText,
                    showSpinner = showSpinner,
                    isTv = true,
                )
                if (!showSpinner) {
                    Button(
                        onClick = {
                            onOpenAutorecEditor(
                                TvAutorecEditorRequest(
                                    existingId = null,
                                    initialDraft = AutorecDraft(),
                                ),
                            )
                        },
                        modifier = Modifier.focusRequester(emptyCreateFocusRequester),
                        shape = tvButtonShape(),
                        colors = tvPrimaryButtonColors(),
                    ) {
                        Icon(MuxGridIcons.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = muxStringResource(MuxGridRes.string.autorec_create_rule),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isSelectionMode) {
            TvSelectionToolbar(
                summary = selectedSummary,
                scopeEntries = removableEntries,
                selectedIds = selectedIds,
                nowEpochSec = nowEpochSec,
                busy = batchProgress != null,
                primaryFocusRequester = toolbarPrimaryFocusRequester,
                onUpdateSelection = { next -> selectedIds = next },
                onRequestDelete = {
                    if (selectedSummary.totalCount > 0) {
                        pendingBulkRemoval = selectedSummary.entries to null
                    }
                },
                onExit = {
                    selectedIds = emptySet()
                    onSetSelectionMode(false)
                },
            )
            Spacer(Modifier.height(8.dp))
        }

        batchFeedback?.let { msg ->
            Text(
                text = msg,
                color = MuxGridColors.CoralLive,
                fontSize = 12.5.sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            shelves.forEach { (shelfKey, shelfTitle, shelfEntries) ->
                item(key = shelfKey, contentType = "recording_shelf") {
                    TvRecordingShelf(
                        shelfKey = shelfKey,
                        title = shelfTitle,
                        entries = shelfEntries,
                        rowState = shelfStateFor(shelfKey),
                        channelById = channelById,
                        nowEpochSec = nowEpochSec,
                        imageLoader = imageLoader,
                        cardFocusRequesters = cardFocusRequesters,
                        isSelectionMode = isSelectionMode,
                        selectedIds = selectedIds,
                        onFocusEntry = { entry ->
                            focusMemory.autorecRuleId = null
                            focusMemory.recordingTarget = TvRecordingFocusTarget(shelfKey, entry.id)
                        },
                        onClickEntry = { entry ->
                            focusMemory.autorecRuleId = null
                            focusMemory.recordingTarget = TvRecordingFocusTarget(shelfKey, entry.id)
                            if (isSelectionMode) {
                                if (entry.isBulkRemovable()) {
                                    selectedIds = if (entry.id in selectedIds) {
                                        selectedIds - entry.id
                                    } else {
                                        selectedIds + entry.id
                                    }
                                }
                            } else {
                                actionError = null
                                selectedEntryId = entry.id
                            }
                        },
                    )
                }
            }
            if (!isSelectionMode && autorecEntries.isNotEmpty()) {
                item(key = TV_AUTOREC_SHELF_KEY, contentType = "autorec_shelf") {
                    TvAutorecShelf(
                        title = autorecHeader,
                        rules = autorecEntries,
                        rowState = shelfStateFor(TV_AUTOREC_SHELF_KEY),
                        channelById = channelById,
                        scheduledCountByRule = scheduledCountByRule,
                        imageLoader = imageLoader,
                        cardFocusRequesters = cardFocusRequesters,
                        onFocusRule = { rule ->
                            focusMemory.autorecRuleId = rule.id
                        },
                        onClickRule = { rule ->
                            focusMemory.autorecRuleId = rule.id
                            actionError = null
                            selectedRuleId = rule.id
                        },
                    )
                }
            }
        }
    }

    val selectedEntry = selectedEntryId?.let { dvrEntries[it] }
    selectedEntry?.let { entry ->
        val ch = channelById[entry.channelId]
        val isLiveWindow = nowEpochSec in entry.startEpochSec until entry.stopEpochSec
        val primaryFocusRequester = remember { FocusRequester() }
        val seriesEpisodes = remember(allEntries, entry.id) {
            findCompletedSeriesEpisodes(allEntries, entry)
        }
        val (subtitleText, descText) = resolveModalSubtitleAndDescription(
            subtitle = entry.subtitle,
            description = entry.description,
        )
        LaunchedEffect(entry.id, pendingConfirm == null, pendingBulkRemoval == null, pendingSeriesChoice == null) {
            if (pendingConfirm == null && pendingBulkRemoval == null && pendingSeriesChoice == null) {
                runCatching { primaryFocusRequester.requestFocus() }
            }
        }

        TvModalDialog(
            onDismissRequest = { if (!actionBusy && batchProgress == null) selectedEntryId = null },
        ) {
            MuxGridDetailModalLayout(
                isSplitLayout = true,
                actionsColumnWidth = 244.dp,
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
                                    text = muxStringResource(MuxGridRes.string.recordings_recording_now_elapsed, formatDurationMs(elapsed * 1000L)),
                                    color = MuxGridColors.CoralLive,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = muxStringResource(MuxGridRes.string.time_minutes_left, remMins.toInt()),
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
                                    text = muxStringResource(MuxGridRes.string.recordings_resume_at, formatDurationMs(entry.playPositionSec * 1000L)),
                                    style = MuxGridType.TabularSmall,
                                    color = MuxGridColors.AccentSoft,
                                )
                                Text(
                                    text = muxStringResource(MuxGridRes.string.time_minutes_left, remMins.toInt()),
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

                    if (descText != null) {
                        TvScrollableDescriptionBox(
                            text = descText,
                            resetKey = entry.id,
                        )
                    }

                    val owningRule = entry.autorecId?.let { autorecById[it] }
                    if (owningRule != null) {
                        Text(
                            text = muxStringResource(MuxGridRes.string.autorec_managed_by, owningRule.displayName),
                            color = MuxGridColors.AccentSoft,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .background(MuxGridColors.AccentSoft.copy(alpha = MuxGridAlphas.TintFill), MuxGridShapes.Badge)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }

                    if (!entry.error.isNullOrBlank()) {
                        Text(
                            text = entry.error!!,
                            color = MuxGridColors.CoralLive,
                            fontSize = 13.sp,
                        )
                    }

                    actionError?.let { err ->
                        Text(err, color = MuxGridColors.CoralLive, fontSize = 13.sp)
                    }
                },
                actionsContent = {
                    when (entry.state) {
                        DvrState.RECORDING -> {
                            Button(
                                enabled = !actionBusy,
                                onClick = {
                                    selectedEntryId = null
                                    onPlayRecording(entry, ch, entry.effectiveStartSec)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(primaryFocusRequester),
                                shape = tvButtonShape(),
                                colors = tvPrimaryButtonColors(),
                            ) {
                                Icon(
                                    imageVector = if (entry.hasResumePosition) MuxGridIcons.Play else MuxGridIcons.Replay,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = muxStringResource(
                                        if (entry.hasResumePosition) MuxGridRes.string.recordings_resume_chase_play else MuxGridRes.string.recordings_watch_from_start,
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            if (entry.hasResumePosition) {
                                Button(
                                    enabled = !actionBusy,
                                    onClick = {
                                        selectedEntryId = null
                                        onPlayRecording(entry, ch, 0L)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = tvButtonShape(),
                                    colors = tvDialogSecondaryButtonColors(),
                                ) {
                                    Icon(MuxGridIcons.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(muxStringResource(MuxGridRes.string.recordings_start_over), maxLines = 1, softWrap = false)
                                }
                            }
                            if (ch != null) {
                                Button(
                                    enabled = !actionBusy,
                                    onClick = {
                                        selectedEntryId = null
                                        onWatchLiveChannel(ch)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = tvButtonShape(),
                                    colors = tvDialogSecondaryButtonColors(),
                                ) {
                                    Icon(MuxGridIcons.Live, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(muxStringResource(MuxGridRes.string.live_watch_live), maxLines = 1, softWrap = false)
                                }
                            }
                            Button(
                                enabled = !actionBusy,
                                onClick = { pendingConfirm = DvrConfirmKind.STOP_AND_SAVE to entry },
                                modifier = Modifier.fillMaxWidth(),
                                shape = tvButtonShape(),
                                colors = tvDialogSecondaryButtonColors(),
                            ) {
                                Icon(MuxGridIcons.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(muxStringResource(MuxGridRes.string.recordings_stop_and_save), maxLines = 1, softWrap = false)
                            }
                            Button(
                                enabled = !actionBusy,
                                onClick = { pendingConfirm = DvrConfirmKind.ABORT_RECORDING to entry },
                                modifier = Modifier.fillMaxWidth(),
                                shape = tvButtonShape(),
                                colors = tvDialogDestructiveButtonColors(),
                            ) {
                                Icon(MuxGridIcons.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(muxStringResource(MuxGridRes.string.recordings_abort_recording), maxLines = 1, softWrap = false)
                            }
                        }
                        DvrState.COMPLETED -> {
                            if (!entry.isFileMissing) {
                                Button(
                                    enabled = !actionBusy,
                                    onClick = {
                                        selectedEntryId = null
                                        onPlayRecording(entry, ch, entry.effectiveStartSec)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(primaryFocusRequester),
                                    shape = tvButtonShape(),
                                    colors = tvPrimaryButtonColors(),
                                ) {
                                    Icon(MuxGridIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = muxStringResource(
                                            if (entry.hasResumePosition) MuxGridRes.string.recordings_resume_recording else MuxGridRes.string.recordings_play_recording,
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                if (entry.hasResumePosition) {
                                    Button(
                                        enabled = !actionBusy,
                                        onClick = {
                                            selectedEntryId = null
                                            onPlayRecording(entry, ch, 0L)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = tvButtonShape(),
                                        colors = tvDialogSecondaryButtonColors(),
                                    ) {
                                        Icon(MuxGridIcons.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(muxStringResource(MuxGridRes.string.recordings_start_over), maxLines = 1, softWrap = false)
                                    }
                                }
                                val watchedErrorMsg = muxStringResource(MuxGridRes.string.recordings_error_watched_failed)
                                Button(
                                    enabled = !actionBusy,
                                    onClick = {
                                        scope.launch {
                                            actionBusy = true
                                            actionError = null
                                            try {
                                                onToggleWatched(entry.id, !entry.isWatched)
                                                    .onSuccess { selectedEntryId = null }
                                                    .onFailure { actionError = it.message ?: watchedErrorMsg }
                                            } finally {
                                                actionBusy = false
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = tvButtonShape(),
                                    colors = tvDialogSecondaryButtonColors(),
                                ) {
                                    Icon(MuxGridIcons.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = muxStringResource(
                                            if (entry.isWatched) MuxGridRes.string.recordings_mark_unwatched else MuxGridRes.string.recordings_mark_watched,
                                        ),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                            Button(
                                enabled = !actionBusy && batchProgress == null,
                                onClick = { pendingConfirm = DvrConfirmKind.DELETE_RECORDING to entry },
                                modifier = if (entry.isFileMissing) {
                                    Modifier
                                        .fillMaxWidth()
                                        .focusRequester(primaryFocusRequester)
                                } else {
                                    Modifier.fillMaxWidth()
                                },
                                shape = tvButtonShape(),
                                colors = tvDialogDestructiveButtonColors(),
                            ) {
                                Icon(MuxGridIcons.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = muxStringResource(MuxGridRes.string.recordings_delete_recording),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (seriesEpisodes.size > 1) {
                                Button(
                                    enabled = !actionBusy && batchProgress == null,
                                    onClick = {
                                        val watched = seriesEpisodes.filter { it.isWatched }
                                        if (watched.size in 1 until seriesEpisodes.size) {
                                            pendingSeriesChoice = entry.title to seriesEpisodes
                                        } else {
                                            pendingBulkRemoval = seriesEpisodes to entry.title
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = tvButtonShape(),
                                    colors = tvDialogDestructiveButtonColors(),
                                ) {
                                    Icon(MuxGridIcons.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = muxStringResource(MuxGridRes.string.recordings_delete_series, seriesEpisodes.size),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        DvrState.SCHEDULED -> {
                            if (ch != null) {
                                Button(
                                    enabled = !actionBusy,
                                    onClick = {
                                        selectedEntryId = null
                                        onWatchLiveChannel(ch)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(primaryFocusRequester),
                                    shape = tvButtonShape(),
                                    colors = tvPrimaryButtonColors(),
                                ) {
                                    Icon(MuxGridIcons.Play, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = muxStringResource(if (isLiveWindow) MuxGridRes.string.live_watch_live else MuxGridRes.string.live_watch_channel),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                            Button(
                                enabled = !actionBusy,
                                onClick = { pendingConfirm = DvrConfirmKind.CANCEL_TIMER to entry },
                                modifier = if (ch == null) {
                                    Modifier
                                        .fillMaxWidth()
                                        .focusRequester(primaryFocusRequester)
                                } else {
                                    Modifier.fillMaxWidth()
                                },
                                shape = tvButtonShape(),
                                colors = tvDialogDestructiveButtonColors(),
                            ) {
                                Icon(MuxGridIcons.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(muxStringResource(MuxGridRes.string.recordings_cancel_timer), maxLines = 1, softWrap = false)
                            }
                        }
                        DvrState.MISSED, DvrState.INVALID -> {
                            if (ch != null) {
                                Button(
                                    enabled = !actionBusy,
                                    onClick = {
                                        selectedEntryId = null
                                        onWatchLiveChannel(ch)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(primaryFocusRequester),
                                    shape = tvButtonShape(),
                                    colors = tvPrimaryButtonColors(),
                                ) {
                                    Icon(MuxGridIcons.Play, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(muxStringResource(MuxGridRes.string.live_watch_channel), fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                                }
                            }
                            Button(
                                enabled = !actionBusy,
                                onClick = { pendingConfirm = DvrConfirmKind.DELETE_RECORDING to entry },
                                modifier = if (ch == null) {
                                    Modifier
                                        .fillMaxWidth()
                                        .focusRequester(primaryFocusRequester)
                                } else {
                                    Modifier.fillMaxWidth()
                                },
                                shape = tvButtonShape(),
                                colors = tvDialogDestructiveButtonColors(),
                            ) {
                                Icon(MuxGridIcons.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(muxStringResource(MuxGridRes.string.recordings_delete_recording), maxLines = 1, softWrap = false)
                            }
                        }
                    }
                    val owningRuleForAction = entry.autorecId?.let { autorecById[it] }
                    if (owningRuleForAction != null) {
                        Button(
                            enabled = !actionBusy,
                            onClick = {
                                selectedEntryId = null
                                onOpenAutorecEditor(
                                    TvAutorecEditorRequest(
                                        existingId = owningRuleForAction.id,
                                        initialDraft = owningRuleForAction.toDraft(),
                                        availableSerieslinkUri = owningRuleForAction.serieslinkUri,
                                    ),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = tvButtonShape(),
                            colors = tvDialogSecondaryButtonColors(),
                        ) {
                            Icon(MuxGridIcons.Repeat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(muxStringResource(MuxGridRes.string.autorec_action_manage_rule), maxLines = 1, softWrap = false)
                        }
                    } else if (entry.title.isNotBlank()) {
                        Button(
                            enabled = !actionBusy,
                            onClick = {
                                selectedEntryId = null
                                onOpenAutorecEditor(
                                    TvAutorecEditorRequest(
                                        existingId = null,
                                        initialDraft = AutorecDraft.fromDvrEntry(entry),
                                        sourceEventStartEpochSec = entry.startEpochSec.takeIf { it > 0L },
                                    ),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = tvButtonShape(),
                            colors = tvDialogSecondaryButtonColors(),
                        ) {
                            Icon(MuxGridIcons.Repeat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(muxStringResource(MuxGridRes.string.autorec_action_auto_record), maxLines = 1, softWrap = false)
                        }
                    }
                    Button(
                        enabled = !actionBusy,
                        onClick = { selectedEntryId = null },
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

    val selectedRule = selectedRuleId?.let { autorecById[it] }
    selectedRule?.let { rule ->
        val toggleErrorMsg = muxStringResource(MuxGridRes.string.autorec_error_toggle_failed)
        TvAutorecDetailDialog(
            entry = rule,
            channels = channels,
            epgByChannel = epgByChannel,
            dvrEntries = dvrEntries,
            nowEpochSec = nowEpochSec,
            serverZoneId = serverZoneId,
            imageLoader = imageLoader,
            busy = actionBusy,
            errorText = actionError,
            hasConfirmOpen = pendingDeleteRule != null,
            onDismiss = { selectedRuleId = null },
            onEdit = {
                selectedRuleId = null
                onOpenAutorecEditor(
                    TvAutorecEditorRequest(
                        existingId = rule.id,
                        initialDraft = rule.toDraft(),
                        availableSerieslinkUri = rule.serieslinkUri,
                    ),
                )
            },
            onToggleEnabled = {
                scope.launch {
                    actionBusy = true
                    actionError = null
                    try {
                        onToggleAutorecEnabled(rule, !rule.enabled)
                            .onFailure { actionError = it.message ?: toggleErrorMsg }
                    } finally {
                        actionBusy = false
                    }
                }
            },
            onDelete = { pendingDeleteRule = rule },
        )
    }

    pendingDeleteRule?.let { rule ->
        val spec = dvrConfirmSpec(DvrConfirmKind.DELETE_AUTOREC, rule.displayName)
        TvConfirmDialog(
            title = spec.title,
            message = spec.message,
            confirmLabel = spec.confirmLabel,
            isDestructive = spec.isDestructive,
            enabled = !actionBusy,
            onDismiss = { pendingDeleteRule = null },
            onConfirm = {
                pendingDeleteRule = null
                scope.launch {
                    actionBusy = true
                    actionError = null
                    try {
                        onDeleteAutorec(rule.id)
                            .onSuccess { selectedRuleId = null }
                            .onFailure { err ->
                                actionError = err.message ?: spec.failureFallbackMessage
                            }
                    } finally {
                        actionBusy = false
                    }
                }
            },
        )
    }

    pendingSeriesChoice?.let { (seriesTitle, episodes) ->
        val watched = remember(episodes) { episodes.filter { it.isWatched } }
        val totalSummary = remember(episodes) { summarizeBulkRemoval(episodes) }
        val watchedSummary = remember(watched) { summarizeBulkRemoval(watched) }
        val cancelFocusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            runCatching { cancelFocusRequester.requestFocus() }
        }
        val countLabel = muxPluralStringResource(MuxGridRes.plurals.recordings_group_count, totalSummary.totalCount, totalSummary.totalCount)
        val totalSize = formatFileSize(totalSummary.totalBytes).takeIf { it.isNotEmpty() }
        val watchedLabel = muxStringResource(MuxGridRes.string.recordings_group_watched_count, watchedSummary.totalCount)
        val watchedSize = formatFileSize(watchedSummary.totalBytes).takeIf { it.isNotEmpty() }
        val watchedPart = if (watchedSize != null) "$watchedLabel ($watchedSize)" else watchedLabel
        val summaryLine = listOfNotNull(countLabel, totalSize, watchedPart).joinToString(" · ")

        TvModalDialog(
            onDismissRequest = { if (batchProgress == null) pendingSeriesChoice = null },
            minWidth = 400.dp,
            maxWidth = 540.dp,
            borderColor = MuxGridColors.CoralLive.copy(alpha = MuxGridAlphas.BorderSubtle),
        ) {
            Text(
                text = muxStringResource(MuxGridRes.string.recordings_confirm_series_title, seriesTitle),
                style = MuxGridType.Title,
                fontSize = 18.sp,
                color = MuxGridColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = summaryLine,
                style = MuxGridType.CardSubtitle,
                fontSize = 14.sp,
                color = MuxGridColors.TextSecondary,
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    enabled = batchProgress == null,
                    onClick = { pendingSeriesChoice = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(cancelFocusRequester),
                    shape = tvButtonShape(),
                    colors = tvDialogSecondaryButtonColors(),
                ) {
                    Text(muxStringResource(MuxGridRes.string.common_cancel), maxLines = 1, softWrap = false)
                }
                if (watched.isNotEmpty()) {
                    Button(
                        enabled = batchProgress == null,
                        onClick = {
                            pendingSeriesChoice = null
                            pendingBulkRemoval = watched to seriesTitle
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = tvButtonShape(),
                        colors = tvDialogDestructiveButtonColors(),
                    ) {
                        Icon(MuxGridIcons.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = muxStringResource(MuxGridRes.string.recordings_delete_watched, watched.size),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Button(
                    enabled = batchProgress == null,
                    onClick = {
                        pendingSeriesChoice = null
                        pendingBulkRemoval = episodes to seriesTitle
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = tvButtonShape(),
                    colors = tvDialogDestructiveButtonColors(),
                ) {
                    Icon(MuxGridIcons.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = muxStringResource(MuxGridRes.string.recordings_delete_all_in_group, episodes.size),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    pendingBulkRemoval?.let { (entries, seriesTitle) ->
        val summary = remember(entries) { summarizeBulkRemoval(entries) }
        if (summary.totalCount == 0) {
            pendingBulkRemoval = null
        } else {
            val spec = bulkRemovalConfirmSpec(summary, seriesTitle = seriesTitle)
            val fallbackError = spec.failureFallbackMessage
            val partialFmt = muxStringResource(MuxGridRes.string.recordings_batch_partial_failure)
            val allFailedFmt = muxStringResource(MuxGridRes.string.recordings_batch_all_failed)
            TvConfirmDialog(
                title = spec.title,
                message = spec.message,
                confirmLabel = spec.confirmLabel,
                isDestructive = spec.isDestructive,
                enabled = batchProgress == null,
                onDismiss = { pendingBulkRemoval = null },
                onConfirm = {
                    val targets = summary.entries
                    pendingBulkRemoval = null
                    selectedEntryId = null
                    scope.launch {
                        batchProgress = 0 to targets.size
                        batchFeedback = null
                        try {
                            val result = onRemoveRecordings(targets) { done, total ->
                                batchProgress = done to total
                            }
                            if (result.isCompleteSuccess) {
                                selectedIds = emptySet()
                                if (isSelectionMode) {
                                    onSetSelectionMode(false)
                                } else {
                                    localFocusRestoreNonce++
                                }
                            } else {
                                val errDetail = result.firstErrorMessage ?: fallbackError
                                batchFeedback = if (result.succeededCount == 0) {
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

    batchProgress?.let { (done, total) ->
        TvModalDialog(
            onDismissRequest = {},
            minWidth = 360.dp,
            maxWidth = 460.dp,
        ) {
            Text(
                text = muxStringResource(MuxGridRes.string.recordings_batch_progress, done, total),
                style = MuxGridType.Title,
                fontSize = 16.sp,
                color = MuxGridColors.TextPrimary,
            )
            LinearProgressIndicator(
                progress = { if (total > 0) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f },
                color = MuxGridColors.Accent,
                trackColor = MuxGridColors.CardBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
            )
        }
    }

    pendingConfirm?.let { (kind, entry) ->
        val spec = dvrConfirmSpec(kind, entry.title)
        TvConfirmDialog(
            title = spec.title,
            message = spec.message,
            confirmLabel = spec.confirmLabel,
            isDestructive = spec.isDestructive,
            enabled = !actionBusy,
            onDismiss = { pendingConfirm = null },
            onConfirm = {
                pendingConfirm = null
                scope.launch {
                    actionBusy = true
                    actionError = null
                    try {
                        val result = when (kind) {
                            DvrConfirmKind.STOP_AND_SAVE -> onStopRecording(entry.id)
                            DvrConfirmKind.ABORT_RECORDING, DvrConfirmKind.CANCEL_TIMER -> onCancelRecording(entry.id)
                            DvrConfirmKind.DELETE_RECORDING -> onDeleteRecording(entry.id)
                            DvrConfirmKind.DELETE_AUTOREC -> Result.success(Unit)
                        }
                        result
                            .onSuccess { selectedEntryId = null }
                            .onFailure { err ->
                                actionError = err.message ?: spec.failureFallbackMessage
                            }
                    } finally {
                        actionBusy = false
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvSelectionToolbar(
    summary: BulkRemovalSummary,
    scopeEntries: List<DvrEntry>,
    selectedIds: Set<Long>,
    nowEpochSec: Long,
    busy: Boolean,
    primaryFocusRequester: FocusRequester,
    onUpdateSelection: (Set<Long>) -> Unit,
    onRequestDelete: () -> Unit,
    onExit: () -> Unit,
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
        "${muxStringResource(MuxGridRes.string.recordings_selected_count, summary.totalCount)} · $selectedSizeText"
    } else {
        muxStringResource(MuxGridRes.string.recordings_selected_count, summary.totalCount)
    }
    val deleteWord = if (summary.timerCount > 0) {
        muxStringResource(MuxGridRes.string.recordings_remove_action)
    } else {
        muxStringResource(MuxGridRes.string.recordings_delete_action)
    }

    fun togglePreset(matching: Set<Long>) {
        if (matching.isEmpty() || busy) return
        onUpdateSelection(
            if (selectedIds.containsAll(matching)) selectedIds - matching else selectedIds + matching,
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = statusText,
            style = MuxGridType.TabularSmall,
            color = if (summary.totalCount > 0) MuxGridColors.AccentSoft else MuxGridColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .focusGroup()
                .focusRestorer(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (summary.totalCount > 0) {
                item(key = "tv_sel_delete") {
                    TvFilterChip(
                        label = deleteWord,
                        selected = true,
                        leadingIcon = MuxGridIcons.Delete,
                        selectedContainerColor = MuxGridColors.CoralLive,
                        selectedContentColor = MuxGridColors.TextPrimary,
                        onClick = { if (!busy) onRequestDelete() },
                    )
                }
            }
            item(key = "tv_sel_all") {
                TvFilterChip(
                    label = "${muxStringResource(MuxGridRes.string.recordings_tab_all)} (${allIds.size})",
                    selected = allSelected,
                    unselectedContainerColor = MuxGridColors.CardSurface,
                    unselectedContentColor = MuxGridColors.TextPrimary,
                    modifier = Modifier.focusRequester(primaryFocusRequester),
                    onClick = {
                        if (!busy && allIds.isNotEmpty()) {
                            onUpdateSelection(if (allSelected) emptySet() else allIds)
                        }
                    },
                )
            }
            if (watchedIds.isNotEmpty()) {
                item(key = "tv_sel_watched") {
                    TvFilterChip(
                        label = "${muxStringResource(MuxGridRes.string.recordings_preset_watched)} (${watchedIds.size})",
                        selected = selectedIds.containsAll(watchedIds),
                        unselectedContainerColor = MuxGridColors.CardSurface,
                        unselectedContentColor = MuxGridColors.TextSecondary,
                        onClick = { togglePreset(watchedIds) },
                    )
                }
            }
            if (older7dIds.isNotEmpty()) {
                item(key = "tv_sel_7d") {
                    TvFilterChip(
                        label = "${muxStringResource(MuxGridRes.string.recordings_preset_older_7d)} (${older7dIds.size})",
                        selected = selectedIds.containsAll(older7dIds),
                        unselectedContainerColor = MuxGridColors.CardSurface,
                        unselectedContentColor = MuxGridColors.TextSecondary,
                        onClick = { togglePreset(older7dIds) },
                    )
                }
            }
            if (older30dIds.isNotEmpty()) {
                item(key = "tv_sel_30d") {
                    TvFilterChip(
                        label = "${muxStringResource(MuxGridRes.string.recordings_preset_older_30d)} (${older30dIds.size})",
                        selected = selectedIds.containsAll(older30dIds),
                        unselectedContainerColor = MuxGridColors.CardSurface,
                        unselectedContentColor = MuxGridColors.TextSecondary,
                        onClick = { togglePreset(older30dIds) },
                    )
                }
            }
            if (older90dIds.isNotEmpty()) {
                item(key = "tv_sel_90d") {
                    TvFilterChip(
                        label = "${muxStringResource(MuxGridRes.string.recordings_preset_older_90d)} (${older90dIds.size})",
                        selected = selectedIds.containsAll(older90dIds),
                        unselectedContainerColor = MuxGridColors.CardSurface,
                        unselectedContentColor = MuxGridColors.TextSecondary,
                        onClick = { togglePreset(older90dIds) },
                    )
                }
            }
            if (failedIds.isNotEmpty()) {
                item(key = "tv_sel_failed") {
                    TvFilterChip(
                        label = "${muxStringResource(MuxGridRes.string.recordings_preset_failed)} (${failedIds.size})",
                        selected = selectedIds.containsAll(failedIds),
                        unselectedContainerColor = MuxGridColors.CardSurface,
                        unselectedContentColor = MuxGridColors.TextSecondary,
                        onClick = { togglePreset(failedIds) },
                    )
                }
            }
            item(key = "tv_sel_cancel") {
                TvFilterChip(
                    label = muxStringResource(MuxGridRes.string.common_cancel),
                    selected = false,
                    leadingIcon = MuxGridIcons.Close,
                    unselectedContainerColor = MuxGridColors.CardSurface,
                    unselectedContentColor = MuxGridColors.TextSecondary,
                    onClick = { if (!busy) onExit() },
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TvRecordingShelf(
    shelfKey: String,
    title: String,
    entries: List<DvrEntry>,
    rowState: LazyListState,
    channelById: Map<Long, Channel>,
    nowEpochSec: Long,
    imageLoader: ImageLoader,
    cardFocusRequesters: MutableMap<String, FocusRequester>,
    isSelectionMode: Boolean = false,
    selectedIds: Set<Long> = emptySet(),
    onFocusEntry: (DvrEntry) -> Unit,
    onClickEntry: (DvrEntry) -> Unit,
) {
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
                items = entries,
                key = { it.id },
                contentType = { "recording_card" },
            ) { entry ->
                val ch = channelById[entry.channelId]
                val focusKey = "${shelfKey}_${entry.id}"
                val cardFocusRequester = remember(focusKey) { FocusRequester() }
                val piconModel = remember(ch?.id, ch?.icon) {
                    ch?.icon?.let { PiconModel(ch.id, it) }
                }
                val isFocusedState = remember(focusKey) { mutableStateOf(false) }
                val isSelected = isSelectionMode && entry.id in selectedIds
                val subtitleLabel = remember(entry.id, entry.startEpochSec, ch?.name, nowEpochSec / 3600L) {
                    listOfNotNull(
                        ch?.name,
                        formatEpochDayHm(entry.startEpochSec, nowEpochSec),
                    ).joinToString(" · ")
                }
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
                            containerColor = if (isSelected) MuxGridColors.CardSurfaceElevated else MuxGridColors.CardSurface,
                            focusedContainerColor = MuxGridColors.CardSurfaceElevated,
                            focusBorderColor = MuxGridColors.FocusBorder,
                            focusBorderWidth = MuxGridBorders.FocusedCard,
                            unfocusedBorderColor = if (isSelected) MuxGridColors.Accent else MuxGridColors.CardBorder,
                            unfocusedBorderWidth = if (isSelected) MuxGridBorders.FocusedCard else MuxGridBorders.Hairline,
                            topHighlightColor = MuxGridColors.CardTopHighlight,
                            focusedScale = 1.015f,
                        )
                        .focusRequester(cardFocusRequester)
                        .onFocusChanged { state ->
                            val focused = state.isFocused
                            if (isFocusedState.value != focused) isFocusedState.value = focused
                            if (focused) onFocusEntry(entry)
                        }
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = { onClickEntry(entry) },
                        )
                        .clearAndSetSemantics {
                            role = Role.Button
                            contentDescription = entry.title
                        }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (isSelectionMode) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .background(
                                        if (isSelected) MuxGridColors.Accent else Color.Transparent,
                                        MuxGridShapes.Badge,
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        color = if (isSelected) MuxGridColors.Accent else MuxGridColors.TextMuted.copy(alpha = 0.65f),
                                        shape = MuxGridShapes.Badge,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = MuxGridIcons.Check,
                                        contentDescription = null,
                                        tint = MuxGridColors.OnAccent,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                        if (ch != null) {
                            ChannelPiconBadge(
                                channelNumber = ch.formattedNumber,
                                channelName = ch.name,
                                piconModel = piconModel,
                                imageLoader = imageLoader,
                                size = 40.dp,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                style = MuxGridType.CardTitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = subtitleLabel,
                                style = MuxGridType.TabularSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        DvrStateBadge(
                            state = if (entry.isFileMissing) DvrState.INVALID else entry.state,
                            isWatched = entry.isWatched,
                        )
                    }

                    if (entry.state == DvrState.RECORDING) {
                        LiveProgressBar(
                            progress = entry.recordingProgressFraction(nowEpochSec),
                            fillColor = MuxGridColors.CoralLive,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else if (entry.hasResumePosition) {
                        LiveProgressBar(
                            progress = entry.resumeProgressFraction(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = muxStringResource(MuxGridRes.string.recordings_resume_at, formatDurationMs(entry.playPositionSec * 1000L)),
                            style = MuxGridType.TabularSmall,
                            color = MuxGridColors.AccentSoft,
                        )
                    } else {
                        Text(
                            text = listOfNotNull(
                                formatDurationMinutes(entry.startEpochSec, entry.stopEpochSec),
                                formatFileSize(entry.dataSize).takeIf { it.isNotEmpty() },
                                entry.error?.takeIf { it.isNotBlank() },
                            ).joinToString(" · "),
                            style = MuxGridType.TabularSmall,
                            color = if (entry.isFileMissing) MuxGridColors.CoralLive else MuxGridColors.TextMuted,
                        )
                    }
                }
            }
        }
    }
}
