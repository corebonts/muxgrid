package io.github.corebonts.muxgrid.feature.mobile

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import io.github.corebonts.muxgrid.core.designsystem.R as DesignR
import io.github.corebonts.muxgrid.core.designsystem.rememberLocalizedDateLabels
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import io.github.corebonts.muxgrid.core.data.PiconModel
import io.github.corebonts.muxgrid.core.designsystem.BroadcastUnderlineTab
import io.github.corebonts.muxgrid.core.designsystem.ChannelPiconBadge
import io.github.corebonts.muxgrid.core.designsystem.DvrConfirmKind
import io.github.corebonts.muxgrid.core.designsystem.DvrLookupIndex
import io.github.corebonts.muxgrid.core.designsystem.DvrStateBadge
import io.github.corebonts.muxgrid.core.designsystem.EpgLiveProgressSection
import io.github.corebonts.muxgrid.core.designsystem.HALF_HOUR_SEC
import io.github.corebonts.muxgrid.core.designsystem.LiveProgressBar
import io.github.corebonts.muxgrid.core.designsystem.MobileTopBarHeight
import io.github.corebonts.muxgrid.core.designsystem.MuxGridAlphas
import io.github.corebonts.muxgrid.core.designsystem.MuxGridBorders
import io.github.corebonts.muxgrid.core.designsystem.MuxGridColors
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
import io.github.corebonts.muxgrid.core.designsystem.resolveModalSubtitleAndDescription
import io.github.corebonts.muxgrid.core.designsystem.syncStatusMessage
import io.github.corebonts.muxgrid.core.designsystem.TimelineNoOpBringIntoViewSpec
import io.github.corebonts.muxgrid.core.designsystem.TimelineRowTrack
import io.github.corebonts.muxgrid.core.designsystem.TimelineRuler
import io.github.corebonts.muxgrid.core.designsystem.TimelineScrollState
import io.github.corebonts.muxgrid.core.designsystem.buildAvailableGuideDays
import io.github.corebonts.muxgrid.core.designsystem.buildContinuousTimelineCells
import io.github.corebonts.muxgrid.core.designsystem.computeDayJumpWindowStart
import io.github.corebonts.muxgrid.core.designsystem.computeGuideEventBounds
import io.github.corebonts.muxgrid.core.designsystem.dvrConfirmSpec
import io.github.corebonts.muxgrid.core.designsystem.findAdjacentEpgEvent
import io.github.corebonts.muxgrid.core.designsystem.floorToHalfHour
import io.github.corebonts.muxgrid.core.designsystem.formatDayLabel
import io.github.corebonts.muxgrid.core.designsystem.formatDurationMinutes
import io.github.corebonts.muxgrid.core.designsystem.formatEpochDayHm
import io.github.corebonts.muxgrid.core.designsystem.formatEpochHm
import io.github.corebonts.muxgrid.core.designsystem.formatProgramModalMeta
import io.github.corebonts.muxgrid.core.designsystem.rememberTimelineScrollState
import io.github.corebonts.muxgrid.core.designsystem.scrollItemIntoViewport
import io.github.corebonts.muxgrid.core.designsystem.searchEpgEvents
import io.github.corebonts.muxgrid.core.designsystem.timelineStickyTextOffset
import io.github.corebonts.muxgrid.core.model.AutorecDraft
import io.github.corebonts.muxgrid.core.model.AutorecEntry
import io.github.corebonts.muxgrid.core.model.Channel
import io.github.corebonts.muxgrid.core.model.ConnectionState
import io.github.corebonts.muxgrid.core.model.DvrEntry
import io.github.corebonts.muxgrid.core.model.DvrState
import io.github.corebonts.muxgrid.core.model.EpgEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MobileGuideScreen(
    connectionState: ConnectionState,
    channels: List<Channel>,
    epgByChannel: Map<Long, List<EpgEvent>>,
    dvrEntries: Map<Long, DvrEntry>,
    autorecEntries: List<AutorecEntry>,
    nowEpochSec: Long,
    imageLoader: ImageLoader,
    initialSelectedChannelId: Long?,
    bottomContentPadding: Dp = 84.dp,
    onWatchChannel: (Channel) -> Unit,
    onPlayRecording: (DvrEntry, Channel?, Long) -> Unit,
    onScheduleRecording: suspend (Long) -> Result<Long>,
    onStopRecording: suspend (Long) -> Result<Unit>,
    onCancelRecording: suspend (Long) -> Result<Unit>,
    onOpenAutorecEditor: (MobileAutorecEditorRequest) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val activeZone = remember { ZoneId.systemDefault() }
    val todayDate = remember(nowEpochSec / 3600L) {
        Instant.ofEpochSecond(nowEpochSec).atZone(activeZone).toLocalDate()
    }
    val todayStartHalfHour = floorToHalfHour(nowEpochSec)
    val timelineScrollState = rememberTimelineScrollState(initialEpochSec = nowEpochSec)
    val bucketedStartSec by remember(timelineScrollState) {
        derivedStateOf { floorToHalfHour(timelineScrollState.visibleStartEpochSec) }
    }
    val searchState = rememberTextFieldState()
    var isSearchExpanded by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    var selectedEventKey by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    var pendingConfirm by remember { mutableStateOf<Pair<DvrConfirmKind, DvrEntry>?>(null) }
    var actionBusy by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf<String?>(null) }

    val searchQuery = searchState.text.toString()

    BackHandler(enabled = isSearchExpanded) {
        searchState.clearText()
        isSearchExpanded = false
    }

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val channelById = remember(channels) { channels.associateBy { it.id } }
    val dvrIndex = remember(dvrEntries) { DvrLookupIndex(dvrEntries) }

    val days = remember(epgByChannel, nowEpochSec / 3600L) {
        buildAvailableGuideDays(epgByChannel, nowEpochSec, activeZone)
    }
    val activeDay = remember(bucketedStartSec) {
        Instant.ofEpochSecond(bucketedStartSec).atZone(activeZone).toLocalDate()
    }
    val selectedDayIndex = remember(days, activeDay) {
        val exact = days.indexOf(activeDay)
        if (exact >= 0) {
            exact
        } else {
            days.indexOfLast { !it.isAfter(activeDay) }.coerceAtLeast(0)
        }
    }

    val dayListState = rememberLazyListState()
    val agendaListState = rememberLazyListState()
    val timelineListState = rememberLazyListState()
    var hasScrolledDayOnce by remember { mutableStateOf(false) }

    LaunchedEffect(selectedDayIndex, days.size, dayListState.layoutInfo.viewportSize.width) {
        scrollItemIntoViewport(dayListState, selectedDayIndex, animate = hasScrolledDayOnce)
        hasScrolledDayOnce = true
    }
    LaunchedEffect(initialSelectedChannelId, channels.size) {
        if (initialSelectedChannelId != null) {
            val idx = channels.indexOfFirst { it.id == initialSelectedChannelId }
            if (idx >= 0) {
                timelineListState.scrollToItem(idx)
            }
        }
    }

    val trimmedQuery = searchQuery.trim()
    val searchResults by produceState<List<Pair<EpgEvent, Channel>>>(
        initialValue = emptyList(),
        trimmedQuery,
        epgByChannel,
        channels,
        nowEpochSec / 60L,
    ) {
        value = if (trimmedQuery.isEmpty()) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                searchEpgEvents(
                    query = trimmedQuery,
                    channels = channels,
                    epgByChannel = epgByChannel,
                    nowEpochSec = nowEpochSec,
                )
            }
        }
    }

    LaunchedEffect(trimmedQuery) {
        if (trimmedQuery.isNotEmpty()) {
            agendaListState.scrollToItem(0)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
        val isWideTimeline = maxWidth >= 760.dp
        val eventBounds = remember(epgByChannel, nowEpochSec / 3600L) {
            computeGuideEventBounds(epgByChannel, nowEpochSec, activeZone)
        }
        val timelineOriginSec = nowEpochSec
        val timelineEndSec = remember(eventBounds, todayStartHalfHour) {
            val latest = eventBounds?.second ?: (todayStartHalfHour + 24L * 3600L)
            maxOf(todayStartHalfHour + 6L * 3600L, floorToHalfHour(latest) + HALF_HOUR_SEC)
        }

        Column(modifier = Modifier.fillMaxSize()) {
            if (isSearchExpanded) {
                val searchTextStyle = TextStyle(
                    color = MuxGridColors.TextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                )
                // Full-width expanded search bar matching MobileTopBarHeight to prevent layout jumps
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(MobileTopBarHeight)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clip(MuxGridShapes.Sm)
                            .background(MuxGridColors.CardSurface)
                            .border(MuxGridBorders.Divider, MuxGridColors.HairlineBorder, MuxGridShapes.Sm)
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(MuxGridShapes.Xs)
                                .clickable {
                                    searchState.clearText()
                                    isSearchExpanded = false
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = MuxGridIcons.ArrowBack,
                                contentDescription = stringResource(DesignR.string.guide_close_search),
                                tint = MuxGridColors.TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        BasicTextField(
                            state = searchState,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            textStyle = searchTextStyle,
                            cursorBrush = SolidColor(MuxGridColors.AccentSoft),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(searchFocusRequester),
                            decorator = { innerTextField ->
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = stringResource(DesignR.string.guide_search_placeholder),
                                            style = searchTextStyle.copy(color = MuxGridColors.TextMuted),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                        )
                        if (searchQuery.isNotEmpty()) {
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(MuxGridShapes.Xs)
                                    .clickable { searchState.clearText() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = MuxGridIcons.Close,
                                    contentDescription = stringResource(DesignR.string.guide_clear_search),
                                    tint = MuxGridColors.AccentSoft,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
                MuxGridDivider()
            } else {
                // Day underline tabs + optional timeline step controls + icon-only search trigger
                val dateLabels = rememberLocalizedDateLabels()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(MobileTopBarHeight),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LazyRow(
                        state = dayListState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentPadding = PaddingValues(start = 16.dp, end = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        itemsIndexed(
                            items = days,
                            key = { _, day -> day.toEpochDay() },
                        ) { idx, day ->
                            BroadcastUnderlineTab(
                                label = formatDayLabel(day, nowEpochSec, activeZone, dateLabels),
                                selected = idx == selectedDayIndex,
                                onClick = {
                                    val target = computeDayJumpWindowStart(
                                        dayDate = day,
                                        todayDate = todayDate,
                                        todayStartHalfHour = nowEpochSec,
                                        epgByChannel = epgByChannel,
                                        windowDurationSec = timelineScrollState.visibleDurationSec,
                                        zoneId = activeZone,
                                    )
                                    scope.launch { timelineScrollState.animateScrollToEpoch(target) }
                                },
                                modifier = Modifier.fillMaxHeight(),
                            )
                        }
                    }
                    val isAtNow by remember(timelineScrollState) {
                        derivedStateOf {
                            timelineScrollState.visibleStartEpochSec - timelineScrollState.originEpochSec < HALF_HOUR_SEC
                        }
                    }
                    Box(modifier = Modifier.padding(end = 6.dp)) {
                        TimelineNowChip(
                            highlighted = !isAtNow,
                            onClick = {
                                scope.launch { timelineScrollState.animateScrollToEpoch(nowEpochSec) }
                            },
                        )
                    }
                    Box(
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .size(36.dp)
                            .clip(MuxGridShapes.Sm)
                            .clickable { isSearchExpanded = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MuxGridIcons.Search,
                            contentDescription = stringResource(DesignR.string.guide_search_programs),
                            tint = MuxGridColors.TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                MuxGridDivider()
            }

            if (trimmedQuery.isEmpty()) {
                MobileTimelineGrid(
                    connectionState = connectionState,
                    channels = channels,
                    epgByChannel = epgByChannel,
                    dvrIndex = dvrIndex,
                    nowEpochSec = nowEpochSec,
                    timelineOriginSec = timelineOriginSec,
                    timelineEndSec = timelineEndSec,
                    bucketedStartSec = bucketedStartSec,
                    scrollState = timelineScrollState,
                    zoneId = activeZone,
                    channelColWidth = if (isWideTimeline) 156.dp else 124.dp,
                    isPortrait = isPortrait,
                    bottomContentPadding = bottomContentPadding,
                    listState = timelineListState,
                    imageLoader = imageLoader,
                    onWatchChannel = onWatchChannel,
                    onSelectEvent = { ev ->
                        actionError = null
                        selectedEventKey = ev.channelId to ev.id
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            } else {
                if (searchResults.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(DesignR.string.guide_no_programs_match, trimmedQuery),
                            style = MuxGridType.CardSubtitle,
                        )
                    }
                } else {
                    val searchDateLabels = rememberLocalizedDateLabels()
                    val onNowLabel = stringResource(DesignR.string.live_on_now)
                    LazyColumn(
                        state = agendaListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 2.dp, bottom = bottomContentPadding),
                    ) {
                        items(searchResults, key = { it.first.id }) { (event, channel) ->
                            val linkedDvr = dvrIndex.findMatch(event)
                            val isLiveNow = nowEpochSec in event.startEpochSec until event.stopEpochSec
                            val isPast = event.stopEpochSec <= nowEpochSec
                            val isRecording = linkedDvr?.state == DvrState.RECORDING

                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                        .background(if (isLiveNow) MuxGridColors.CardSurface else Color.Transparent)
                                        .clickable {
                                            actionError = null
                                            selectedEventKey = event.channelId to event.id
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (isLiveNow || isRecording) {
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .fillMaxHeight()
                                                .background(if (isRecording) MuxGridColors.CoralLive else MuxGridColors.Accent),
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(
                                                start = if (isLiveNow || isRecording) 13.dp else 16.dp,
                                                end = 16.dp,
                                                top = 11.dp,
                                                bottom = 11.dp,
                                            ),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.width(56.dp)) {
                                            Text(
                                                text = formatEpochHm(event.startEpochSec),
                                                style = MuxGridType.TabularNumber,
                                                color = MuxGridColors.TextPrimary,
                                            )
                                            Text(
                                                text = formatEpochHm(event.stopEpochSec),
                                                style = MuxGridType.TabularSmall,
                                            )
                                            Text(
                                                text = formatDurationMinutes(event.startEpochSec, event.stopEpochSec),
                                                style = MuxGridType.TabularSmall,
                                                color = MuxGridColors.TextMuted,
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = event.title,
                                                    style = MuxGridType.CardTitle,
                                                    color = if (isPast) MuxGridColors.TextSecondary else MuxGridColors.TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (linkedDvr != null) {
                                                    Spacer(Modifier.width(8.dp))
                                                    DvrStateBadge(state = linkedDvr.state, isWatched = linkedDvr.isWatched)
                                                } else if (isLiveNow) {
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = onNowLabel,
                                                        color = MuxGridColors.CoralLive,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${channel.name} · ${formatEpochDayHm(event.startEpochSec, nowEpochSec, activeZone, searchDateLabels)}",
                                                style = MuxGridType.TabularSmall,
                                                color = if (isPast) MuxGridColors.TextMuted else MuxGridColors.AccentSoft,
                                            )
                                            if (isLiveNow) {
                                                Spacer(Modifier.height(6.dp))
                                                LiveProgressBar(
                                                    progress = event.progressFraction(nowEpochSec),
                                                    fillColor = if (isRecording) MuxGridColors.CoralLive else MuxGridColors.ProgressFill,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                        }
                                    }
                                }
                                MuxGridDivider()
                            }
                        }
                    }
                }
            }
        }
    }

    val detailEvent = selectedEventKey?.let { (chId, evId) ->
        epgByChannel[chId]?.firstOrNull { it.id == evId }
    }
    if (detailEvent != null) {
        val detailChannel = channelById[detailEvent.channelId]
        val linkedDvr = dvrIndex.findMatch(detailEvent)
        val isLiveNow = nowEpochSec in detailEvent.startEpochSec until detailEvent.stopEpochSec
        val isPast = detailEvent.stopEpochSec <= nowEpochSec
        val (subtitleText, bodyText) = resolveModalSubtitleAndDescription(
            subtitle = detailEvent.subtitle ?: linkedDvr?.subtitle,
            description = detailEvent.description ?: linkedDvr?.description,
            summary = detailEvent.summary,
        )

        MuxGridModalSheet(
            onDismissRequest = { if (!actionBusy) selectedEventKey = null },
        ) {
            MuxGridDetailModalLayout(
                detailsContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (detailChannel != null) {
                            ChannelPiconBadge(
                                channelNumber = detailChannel.formattedNumber,
                                channelName = detailChannel.name,
                                piconModel = detailChannel.icon?.let { PiconModel(detailChannel.id, it) },
                                imageLoader = imageLoader,
                                size = 44.dp,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = detailEvent.title,
                                style = MuxGridType.Title,
                                fontSize = 18.sp,
                            )
                            val meta = formatProgramModalMeta(
                                channelName = detailChannel?.name,
                                startEpochSec = detailEvent.startEpochSec,
                                stopEpochSec = detailEvent.stopEpochSec,
                                nowEpochSec = nowEpochSec,
                                dataSizeBytes = linkedDvr?.dataSize ?: 0L,
                            )
                            Text(text = meta, style = MuxGridType.TabularSmall)
                        }
                        if (linkedDvr != null) {
                            DvrStateBadge(state = linkedDvr.state, isWatched = linkedDvr.isWatched)
                        }
                    }

                    if (isLiveNow) {
                        EpgLiveProgressSection(
                            event = detailEvent,
                            nowEpochSec = nowEpochSec,
                            isRecording = linkedDvr?.state == DvrState.RECORDING,
                        )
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

                    actionError?.let { err ->
                        Text(
                            text = err,
                            color = MuxGridColors.CoralLive,
                            fontSize = 13.sp,
                        )
                    }
                },
                actionsContent = {
                    if (detailChannel != null) {
                        MuxGridPrimaryActionButton(
                            text = stringResource(if (isLiveNow) DesignR.string.live_watch_live else DesignR.string.live_watch_channel),
                            leadingIcon = MuxGridIcons.Play,
                            enabled = !actionBusy,
                            onClick = {
                                selectedEventKey = null
                                onWatchChannel(detailChannel)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    when (linkedDvr?.state) {
                        DvrState.RECORDING -> {
                            MuxGridSecondaryButton(
                                text = stringResource(
                                    if (linkedDvr.hasResumePosition) DesignR.string.recordings_resume_chase_play else DesignR.string.recordings_watch_from_start,
                                ),
                                leadingIcon = if (linkedDvr.hasResumePosition) MuxGridIcons.Play else MuxGridIcons.Replay,
                                contentColor = MuxGridColors.AccentSoft,
                                enabled = !actionBusy,
                                onClick = {
                                    selectedEventKey = null
                                    onPlayRecording(linkedDvr, detailChannel, linkedDvr.effectiveStartSec)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (linkedDvr.hasResumePosition) {
                                MuxGridSecondaryButton(
                                    text = stringResource(DesignR.string.recordings_start_over),
                                    leadingIcon = MuxGridIcons.Replay,
                                    enabled = !actionBusy,
                                    onClick = {
                                        selectedEventKey = null
                                        onPlayRecording(linkedDvr, detailChannel, 0L)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            MuxGridSecondaryButton(
                                text = stringResource(DesignR.string.recordings_stop_and_save),
                                leadingIcon = MuxGridIcons.Stop,
                                enabled = !actionBusy,
                                onClick = {
                                    pendingConfirm = DvrConfirmKind.STOP_AND_SAVE to linkedDvr
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            MuxGridSecondaryButton(
                                text = stringResource(DesignR.string.recordings_abort_recording),
                                leadingIcon = MuxGridIcons.Cancel,
                                contentColor = MuxGridColors.CoralLive,
                                enabled = !actionBusy,
                                onClick = {
                                    pendingConfirm = DvrConfirmKind.ABORT_RECORDING to linkedDvr
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        DvrState.COMPLETED -> if (!linkedDvr.isFileMissing) {
                            MuxGridSecondaryButton(
                                text = stringResource(
                                    if (linkedDvr.hasResumePosition) DesignR.string.recordings_resume_recording else DesignR.string.recordings_play_recording,
                                ),
                                leadingIcon = MuxGridIcons.Play,
                                contentColor = MuxGridColors.AccentSoft,
                                enabled = !actionBusy,
                                onClick = {
                                    selectedEventKey = null
                                    onPlayRecording(linkedDvr, detailChannel, linkedDvr.effectiveStartSec)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (linkedDvr.hasResumePosition) {
                                MuxGridSecondaryButton(
                                    text = stringResource(DesignR.string.recordings_start_over),
                                    leadingIcon = MuxGridIcons.Replay,
                                    enabled = !actionBusy,
                                    onClick = {
                                        selectedEventKey = null
                                        onPlayRecording(linkedDvr, detailChannel, 0L)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        DvrState.SCHEDULED -> {
                            MuxGridSecondaryButton(
                                text = stringResource(DesignR.string.recordings_cancel_timer),
                                leadingIcon = MuxGridIcons.Cancel,
                                contentColor = MuxGridColors.CoralLive,
                                enabled = !actionBusy,
                                onClick = {
                                    pendingConfirm = DvrConfirmKind.CANCEL_TIMER to linkedDvr
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        else -> if (!isPast) {
                            val scheduleFailedMsg = stringResource(DesignR.string.recordings_error_schedule_failed)
                            MuxGridSecondaryButton(
                                text = stringResource(
                                    if (isLiveNow) DesignR.string.recordings_record_now else DesignR.string.recordings_record,
                                ),
                                leadingIcon = MuxGridIcons.Record,
                                contentColor = MuxGridColors.CoralLive,
                                enabled = !actionBusy,
                                onClick = {
                                    scope.launch {
                                        actionBusy = true
                                        actionError = null
                                        try {
                                            onScheduleRecording(detailEvent.id)
                                                .onSuccess { selectedEventKey = null }
                                                .onFailure { actionError = it.message ?: scheduleFailedMsg }
                                        } finally {
                                            actionBusy = false
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    val owningRule = linkedDvr?.autorecId?.let { ruleId ->
                        autorecEntries.firstOrNull { it.id == ruleId }
                    }
                    if (owningRule != null) {
                        MuxGridSecondaryButton(
                            text = stringResource(DesignR.string.autorec_action_manage_rule),
                            leadingIcon = MuxGridIcons.Repeat,
                            contentColor = MuxGridColors.AccentSoft,
                            enabled = !actionBusy,
                            onClick = {
                                selectedEventKey = null
                                onOpenAutorecEditor(
                                    MobileAutorecEditorRequest(
                                        existingId = owningRule.id,
                                        initialDraft = owningRule.toDraft(),
                                        sourceEventStartEpochSec = detailEvent.startEpochSec,
                                        availableSerieslinkUri = owningRule.serieslinkUri ?: detailEvent.serieslinkUri,
                                    ),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else if (detailEvent.title.isNotBlank()) {
                        MuxGridSecondaryButton(
                            text = stringResource(DesignR.string.autorec_action_auto_record),
                            leadingIcon = MuxGridIcons.Repeat,
                            enabled = !actionBusy,
                            onClick = {
                                selectedEventKey = null
                                onOpenAutorecEditor(
                                    MobileAutorecEditorRequest(
                                        existingId = null,
                                        initialDraft = AutorecDraft.fromEpgEvent(detailEvent),
                                        sourceEventStartEpochSec = detailEvent.startEpochSec,
                                        availableSerieslinkUri = detailEvent.serieslinkUri,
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

    pendingConfirm?.let { (kind, entry) ->
        val spec = dvrConfirmSpec(kind, entry.title)
        MuxGridConfirmDialog(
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
                            else -> Result.success(Unit)
                        }
                        result
                            .onSuccess { selectedEventKey = null }
                            .onFailure {
                                actionError = it.message ?: spec.failureFallbackMessage
                            }
                    } finally {
                        actionBusy = false
                    }
                }
            },
        )
    }
}

@Composable
private fun TimelineNowChip(
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (highlighted) MuxGridColors.Accent else MuxGridColors.CardSurface
    val fg = if (highlighted) MuxGridColors.OnAccent else MuxGridColors.TextSecondary
    Box(
        modifier = Modifier
            .height(30.dp)
            .clip(MuxGridShapes.Control)
            .background(bg)
            .border(
                width = MuxGridBorders.Hairline,
                color = if (highlighted) MuxGridColors.Accent else MuxGridColors.CardBorder,
                shape = MuxGridShapes.Control,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(DesignR.string.guide_now),
            color = fg,
            fontSize = 11.5.sp,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun MobileTimelineGrid(
    connectionState: ConnectionState,
    channels: List<Channel>,
    epgByChannel: Map<Long, List<EpgEvent>>,
    dvrIndex: DvrLookupIndex,
    nowEpochSec: Long,
    timelineOriginSec: Long,
    timelineEndSec: Long,
    bucketedStartSec: Long,
    scrollState: TimelineScrollState,
    zoneId: ZoneId,
    channelColWidth: Dp,
    isPortrait: Boolean,
    bottomContentPadding: Dp,
    listState: LazyListState,
    imageLoader: ImageLoader,
    onWatchChannel: (Channel) -> Unit,
    onSelectEvent: (EpgEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (channels.isEmpty()) {
        val (emptyText, showSpinner) = syncStatusMessage(
            connectionState = connectionState,
            emptyLabel = stringResource(DesignR.string.live_no_channels_available),
        )
        MuxGridSyncingState(
            message = emptyText,
            showSpinner = showSpinner,
            isTv = false,
            modifier = modifier,
        )
        return
    }

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val pxPerSec = remember(density) { with(density) { 210.dp.toPx() / 3600f } }
    val cellFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }
    var pendingFocusTarget by remember { mutableStateOf<Pair<Long, Long>?>(null) }

    LaunchedEffect(pendingFocusTarget, bucketedStartSec) {
        val (chId, evId) = pendingFocusTarget ?: return@LaunchedEffect
        val key = "ev_${chId}_$evId"
        repeat(3) {
            withFrameNanos { }
            val requester = cellFocusRequesters[key]
            if (requester != null && runCatching { requester.requestFocus() }.isSuccess) {
                pendingFocusTarget = null
                return@LaunchedEffect
            }
        }
    }

    val defaultBringIntoViewSpec = LocalBringIntoViewSpec.current
    CompositionLocalProvider(LocalBringIntoViewSpec provides TimelineNoOpBringIntoViewSpec) {
        BoxWithConstraints(
            modifier = modifier
                .padding(horizontal = 8.dp)
                .scrollable(
                    state = scrollState.scrollableState,
                    orientation = Orientation.Horizontal,
                    reverseDirection = true,
                ),
        ) {
            CompositionLocalProvider(LocalBringIntoViewSpec provides defaultBringIntoViewSpec) {
        val expandedColPx = with(density) { channelColWidth.toPx() }
        // Icon (28dp) + horizontal padding (7dp * 2) + trailing gap (4dp)
        val collapsedColPx = with(density) { 46.dp.toPx() }
        val maxCollapsePx = if (isPortrait) (expandedColPx - collapsedColPx).coerceAtLeast(0f) else 0f
        val collapsePx by remember(isPortrait, maxCollapsePx, scrollState) {
            derivedStateOf {
                if (isPortrait && maxCollapsePx > 0f) {
                    scrollState.scrollOffsetPx.coerceIn(0f, maxCollapsePx)
                } else {
                    0f
                }
            }
        }
        val currentChannelColWidth = if (isPortrait && maxCollapsePx > 0f) {
            with(density) { (expandedColPx - collapsePx).toDp() }
        } else {
            channelColWidth
        }
        val collapseFraction = if (maxCollapsePx > 0f) (collapsePx / maxCollapsePx).coerceIn(0f, 1f) else 0f
        val textAlpha = (1f - collapseFraction * 1.6f).coerceIn(0f, 1f)
        val trackWidth = (maxWidth - currentChannelColWidth).coerceAtLeast(220.dp)
        val trackWidthPx = with(density) { trackWidth.toPx() }
        SideEffect {
            scrollState.updateBounds(
                newOriginSec = timelineOriginSec,
                newEndSec = timelineEndSec,
                newViewportWidthPx = trackWidthPx,
                newPxPerSec = pxPerSec,
            )
        }

        val visibleDurationSec = scrollState.visibleDurationSec
        val bufferStartSec = (bucketedStartSec - 3600L).coerceAtLeast(timelineOriginSec)
        val bufferEndSec = (bucketedStartSec + visibleDurationSec + 3600L).coerceAtMost(timelineEndSec)

        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky synchronized time ruler header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.width(currentChannelColWidth).padding(start = 6.dp),
                ) {
                    if (!isPortrait) {
                        Text(
                            text = stringResource(DesignR.string.guide_channels_header),
                            style = MuxGridType.Eyebrow,
                        )
                    }
                }
                TimelineRuler(
                    scrollState = scrollState,
                    bucketStartEpochSec = bufferStartSec,
                    bucketEndEpochSec = bufferEndSec,
                    nowEpochSec = nowEpochSec,
                    zoneId = zoneId,
                    modifier = Modifier.width(trackWidth),
                )
            }

            val noProgramDataLabel = stringResource(DesignR.string.guide_no_program_data)
            // Channel rows
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 2.dp, bottom = bottomContentPadding),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                itemsIndexed(
                    items = channels,
                    key = { _, ch -> ch.id },
                    contentType = { _, _ -> "mobile_guide_timeline_row" },
                ) { rowIndex, channel ->
                    val channelEvents = epgByChannel[channel.id].orEmpty()
                    val rowCells = remember(
                        channel.id,
                        channelEvents,
                        bufferStartSec,
                        bufferEndSec,
                        timelineOriginSec,
                    ) {
                        buildContinuousTimelineCells(
                            channelId = channel.id,
                            events = channelEvents,
                            rangeStart = bufferStartSec,
                            rangeEnd = bufferEndSec,
                            minStartEpochSec = timelineOriginSec,
                        )
                    }
                    val isEvenRow = rowIndex % 2 == 0
                    val baseCellBg = if (isEvenRow) MuxGridColors.CardSurface else MuxGridColors.CardSurfaceAlt
                    val piconModel = remember(channel.id, channel.icon) {
                        channel.icon?.let { PiconModel(channel.id, it) }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Sticky channel column — tap tunes directly
                        var chFocused by remember(channel.id) { mutableStateOf(false) }
                        Row(
                            modifier = Modifier
                                .width(currentChannelColWidth)
                                .fillMaxHeight()
                                .padding(end = 4.dp)
                                .clip(MuxGridShapes.EpgCell)
                                .background(if (chFocused) MuxGridColors.CardSurfaceElevated else baseCellBg)
                                .border(
                                    width = if (chFocused) MuxGridBorders.Focused else MuxGridBorders.Hairline,
                                    color = if (chFocused) MuxGridColors.FocusBorder else MuxGridColors.CardBorder,
                                    shape = MuxGridShapes.EpgCell,
                                )
                                .onFocusChanged { if (chFocused != it.isFocused) chFocused = it.isFocused }
                                .clickable { onWatchChannel(channel) }
                                .padding(horizontal = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ChannelPiconBadge(
                                channelNumber = channel.formattedNumber,
                                channelName = channel.name,
                                piconModel = piconModel,
                                imageLoader = imageLoader,
                                size = 28.dp,
                            )
                            if (textAlpha > 0.01f) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 7.dp)
                                        .clipToBounds()
                                        .graphicsLayer { alpha = textAlpha },
                                ) {
                                    if (channel.number > 0) {
                                        Text(
                                            text = channel.formattedNumber,
                                            style = MuxGridType.TabularSmall,
                                            color = MuxGridColors.TextMuted,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                    Text(
                                        text = channel.name,
                                        color = MuxGridColors.TextPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        // Continuous horizontal timeline track for this channel
                        TimelineRowTrack(
                            cells = rowCells,
                            scrollState = scrollState,
                            modifier = Modifier
                                .width(trackWidth)
                                .fillMaxHeight(),
                        ) { cell ->
                            val ev = cell.event
                            if (ev == null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(MuxGridShapes.EpgCell)
                                        .background(baseCellBg.copy(alpha = 0.55f))
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Text(
                                        text = noProgramDataLabel,
                                        fontSize = 11.sp,
                                        color = MuxGridColors.TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            } else {
                                val isLiveNow = nowEpochSec in ev.startEpochSec until ev.stopEpochSec
                                val isPast = ev.stopEpochSec <= nowEpochSec
                                val linkedDvr = dvrIndex.findMatch(ev)
                                val isRecording = linkedDvr?.state == DvrState.RECORDING
                                val evFocusKey = "ev_${channel.id}_${ev.id}"
                                val evFocusRequester = remember(evFocusKey) { FocusRequester() }
                                DisposableEffect(evFocusKey) {
                                    cellFocusRequesters[evFocusKey] = evFocusRequester
                                    onDispose {
                                        if (cellFocusRequesters[evFocusKey] === evFocusRequester) {
                                            cellFocusRequesters.remove(evFocusKey)
                                        }
                                    }
                                }
                                var evFocused by remember(evFocusKey) { mutableStateOf(false) }
                                val timeRangeLabel = remember(ev.id, ev.startEpochSec, ev.stopEpochSec) {
                                    "${formatEpochHm(ev.startEpochSec)}–${formatEpochHm(ev.stopEpochSec)}"
                                }
                                val cellBg = when {
                                    evFocused -> MuxGridColors.Accent.copy(alpha = 0.22f)
                                    isLiveNow -> MuxGridColors.EpgLiveSurface
                                    else -> baseCellBg
                                }
                                val liveStripColor = when {
                                    isRecording -> MuxGridColors.CoralLive
                                    isLiveNow -> MuxGridColors.Accent
                                    else -> null
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(MuxGridShapes.EpgCell)
                                        .background(cellBg)
                                        .border(
                                            width = if (evFocused) MuxGridBorders.Focused else MuxGridBorders.Hairline,
                                            color = when {
                                                evFocused -> MuxGridColors.FocusBorder
                                                isRecording -> MuxGridColors.CoralLive.copy(alpha = 0.65f)
                                                isLiveNow -> MuxGridColors.EpgLiveBorder
                                                else -> MuxGridColors.CardBorder
                                            },
                                            shape = MuxGridShapes.EpgCell,
                                        )
                                        .drawWithContent {
                                            drawContent()
                                            if (liveStripColor != null) {
                                                drawRect(
                                                    color = liveStripColor,
                                                    topLeft = Offset.Zero,
                                                    size = Size(3.dp.toPx(), size.height),
                                                )
                                            }
                                        }
                                        .focusRequester(evFocusRequester)
                                        .onPreviewKeyEvent { keyEvent ->
                                            if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                            val dir = when (keyEvent.key) {
                                                Key.DirectionRight -> 1
                                                Key.DirectionLeft -> -1
                                                else -> 0
                                            }
                                            if (dir == 0) return@onPreviewKeyEvent false
                                            val target = findAdjacentEpgEvent(
                                                events = channelEvents,
                                                currentEventId = ev.id,
                                                direction = dir,
                                                minEpochSec = timelineOriginSec,
                                                maxEpochSec = timelineEndSec,
                                            ) ?: return@onPreviewKeyEvent false
                                            pendingFocusTarget = channel.id to target.id
                                            scope.launch {
                                                scrollState.ensureIntervalVisible(
                                                    startSec = target.startEpochSec,
                                                    stopSec = target.stopEpochSec,
                                                )
                                            }
                                            true
                                        }
                                        .onFocusChanged { state ->
                                            val focused = state.isFocused
                                            if (evFocused != focused) evFocused = focused
                                        }
                                        .clickable { onSelectEvent(ev) },
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(
                                                horizontal = 8.dp,
                                                vertical = 6.dp,
                                            ),
                                        verticalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .timelineStickyTextOffset(cell.startEpochSec, cell.stopEpochSec, scrollState),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = ev.title,
                                                color = if (isPast && !evFocused) MuxGridColors.TextSecondary else MuxGridColors.TextPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (linkedDvr != null) {
                                                Spacer(Modifier.width(4.dp))
                                                DvrStateBadge(state = linkedDvr.state, isWatched = linkedDvr.isWatched)
                                            }
                                        }
                                        Text(
                                            text = timeRangeLabel,
                                            style = MuxGridType.TabularSmall,
                                            color = MuxGridColors.TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.timelineStickyTextOffset(cell.startEpochSec, cell.stopEpochSec, scrollState),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
    }
}
