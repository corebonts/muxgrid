package io.github.corebonts.muxgrid.core.data

import io.github.corebonts.muxgrid.core.htsp.ChannelUpdateDelta
import io.github.corebonts.muxgrid.core.htsp.DvrEntryUpdateDelta
import io.github.corebonts.muxgrid.core.htsp.EventUpdateDelta
import io.github.corebonts.muxgrid.core.htsp.HtspPushEvent
import io.github.corebonts.muxgrid.core.model.Channel
import io.github.corebonts.muxgrid.core.model.DvrEntry
import io.github.corebonts.muxgrid.core.model.DvrState
import io.github.corebonts.muxgrid.core.model.EpgEvent
import io.github.corebonts.muxgrid.core.model.LocalDvrProgress
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TvheadendStoreTest {

    @Test
    fun `shadow sync keeps live data intact until initialSyncCompleted and drops deleted items`() {
        var nowSec = 1_000L
        val store = TvheadendStore(epochSecondsProvider = { nowSec })

        // Initial sync: Ch1 + Ch2
        store.applyEvent(HtspPushEvent.SyncStarting)
        store.applyEvent(HtspPushEvent.ChannelAdd(Channel(id = 1L, number = 1, name = "M1 HD", eventId = 100L)))
        store.applyEvent(HtspPushEvent.ChannelAdd(Channel(id = 2L, number = 2, name = "M2 HD")))
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 100L, channelId = 1L, startEpochSec = 900L, stopEpochSec = 1200L, title = "Híradó"),
            ),
        )
        // Before InitialSyncCompleted, live channels remain empty
        assertEquals(0, store.channels.value.size)

        store.applyEvent(HtspPushEvent.InitialSyncCompleted)
        assertEquals(listOf("M1 HD", "M2 HD"), store.channels.value.map { it.name })
        assertEquals("Híradó", store.nowNextByChannel.value[1L]?.now?.title)

        // Reconnect shadow sync: Ch2 was removed on server while disconnected; Ch3 added
        store.applyEvent(HtspPushEvent.SyncStarting)
        store.applyEvent(HtspPushEvent.ChannelAdd(Channel(id = 1L, number = 1, name = "M1 HD", eventId = 101L)))
        store.applyEvent(HtspPushEvent.ChannelAdd(Channel(id = 3L, number = 3, name = "Duna HD")))
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 101L, channelId = 1L, startEpochSec = 950L, stopEpochSec = 1300L, title = "Sport"),
            ),
        )

        // UI does not blank during shadow sync!
        assertEquals(listOf("M1 HD", "M2 HD"), store.channels.value.map { it.name })

        // Atomic swap on InitialSyncCompleted
        store.applyEvent(HtspPushEvent.InitialSyncCompleted)
        assertEquals(listOf("M1 HD", "Duna HD"), store.channels.value.map { it.name })
        assertEquals("Sport", store.nowNextByChannel.value[1L]?.now?.title)
    }

    @Test
    fun `channelUpdate merges partial fields without wiping name or number`() {
        val store = TvheadendStore(epochSecondsProvider = { 1_000L })
        store.applyEvent(HtspPushEvent.SyncStarting)
        store.applyEvent(HtspPushEvent.ChannelAdd(Channel(id = 10L, number = 4, name = "M4 Sport HD")))
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 200L, channelId = 10L, startEpochSec = 900L, stopEpochSec = 1500L, title = "F1"),
            ),
        )
        store.applyEvent(HtspPushEvent.InitialSyncCompleted)

        store.applyEvent(
            HtspPushEvent.ChannelUpdate(
                ChannelUpdateDelta(
                    id = 10L,
                    eventId = 200L,
                    hasEventIdField = true,
                ),
            ),
        )

        val updated = store.channels.value.single()
        assertEquals("M4 Sport HD", updated.name)
        assertEquals(4, updated.number)
        assertEquals(200L, updated.eventId)
        assertEquals("F1", store.nowNextByChannel.value[10L]?.now?.title)
    }

    @Test
    fun `findConflictingRecording detects active recording on another channel`() {
        val store = TvheadendStore()
        store.applyEvent(
            HtspPushEvent.DvrEntryAdd(
                DvrEntry(
                    id = 55L,
                    channelId = 7L,
                    startEpochSec = 100L,
                    stopEpochSec = 200L,
                    title = "Híradó",
                    state = DvrState.RECORDING,
                ),
            ),
        )

        assertNull(store.findConflictingRecording(targetChannelId = 7L))
        assertEquals("Híradó", store.findConflictingRecording(targetChannelId = 1L)?.title)
    }

    @Test
    fun `epgByChannel sorts events and clears dvrId on eventUpdate`() {
        val store = TvheadendStore(epochSecondsProvider = { 1_000L })
        store.applyEvent(HtspPushEvent.SyncStarting)
        store.applyEvent(HtspPushEvent.ChannelAdd(Channel(id = 1L, number = 1, name = "M1 HD")))
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 2L, channelId = 1L, startEpochSec = 2_000L, stopEpochSec = 3_000L, title = "Later", dvrId = 50L),
            ),
        )
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 1L, channelId = 1L, startEpochSec = 900L, stopEpochSec = 1_500L, title = "Now"),
            ),
        )
        store.applyEvent(HtspPushEvent.InitialSyncCompleted)

        val ch1Events = store.epgByChannel.value[1L].orEmpty()
        assertEquals(listOf(1L, 2L), ch1Events.map { it.id })
        assertEquals(50L, ch1Events[1].dvrId)

        store.applyEvent(
            HtspPushEvent.EventUpdate(
                EventUpdateDelta(id = 2L, dvrId = null, hasDvrIdField = true),
            ),
        )
        assertNull(store.epgByChannel.value[1L]?.get(1)?.dvrId)
    }

    @Test
    fun `dvrEntryUpdate applies playPositionSec playCount and state transitions`() {
        val store = TvheadendStore()
        store.applyEvent(
            HtspPushEvent.DvrEntryAdd(
                DvrEntry(
                    id = 88L,
                    channelId = 1L,
                    startEpochSec = 100L,
                    stopEpochSec = 3_700L,
                    title = "Documentary",
                    state = DvrState.RECORDING,
                ),
            ),
        )
        store.applyEvent(
            HtspPushEvent.DvrEntryUpdate(
                DvrEntryUpdateDelta(
                    id = 88L,
                    state = DvrState.COMPLETED,
                    playPositionSec = 1_200L,
                    playCount = 1,
                ),
            ),
        )
        val entry = store.dvrEntries.value[88L]!!
        assertEquals(DvrState.COMPLETED, entry.state)
        assertEquals(1_200L, entry.playPositionSec)
        assertEquals(1, entry.playCount)
    }

    @Test
    fun `applyEvents batches post-sync EPG updates and refreshNowNext advances from cached EPG`() {
        var nowSec = 1_000L
        val store = TvheadendStore(epochSecondsProvider = { nowSec })
        store.applyEvent(HtspPushEvent.SyncStarting)
        store.applyEvent(HtspPushEvent.ChannelAdd(Channel(id = 1L, number = 1, name = "M1 HD")))
        store.applyEvent(HtspPushEvent.InitialSyncCompleted)

        store.applyEvents(
            listOf(
                HtspPushEvent.EventAdd(
                    EpgEvent(id = 2L, channelId = 1L, startEpochSec = 1_500L, stopEpochSec = 2_000L, title = "Second"),
                ),
                HtspPushEvent.EventAdd(
                    EpgEvent(id = 1L, channelId = 1L, startEpochSec = 900L, stopEpochSec = 1_500L, title = "First"),
                ),
            ),
        )

        assertEquals(listOf(1L, 2L), store.epgByChannel.value[1L]?.map { it.id })
        assertEquals("First", store.nowNextByChannel.value[1L]?.now?.title)
        assertEquals("Second", store.nowNextByChannel.value[1L]?.next?.title)

        nowSec = 1_600L
        store.refreshNowNext()
        assertEquals("Second", store.nowNextByChannel.value[1L]?.now?.title)
        assertNull(store.nowNextByChannel.value[1L]?.next)
    }

    @Test
    fun `eventDelete removes both past and future events`() {
        val nowSec = 1_000_000L
        val store = TvheadendStore(epochSecondsProvider = { nowSec })
        store.applyEvent(HtspPushEvent.SyncStarting)
        store.applyEvent(HtspPushEvent.ChannelAdd(Channel(id = 1L, number = 1, name = "M1 HD")))
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 10L, channelId = 1L, startEpochSec = nowSec - 7_200L, stopEpochSec = nowSec - 3_600L, title = "Past Show"),
            ),
        )
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 11L, channelId = 1L, startEpochSec = nowSec + 3_600L, stopEpochSec = nowSec + 7_200L, title = "Future Show"),
            ),
        )
        store.applyEvent(HtspPushEvent.InitialSyncCompleted)

        store.applyEvents(
            listOf(
                HtspPushEvent.EventDelete(10L),
                HtspPushEvent.EventDelete(11L),
            ),
        )

        assertEquals(emptyList<Long>(), store.epgByChannel.value[1L].orEmpty().map { it.id })
    }

    @Test
    fun `shadow resync replaces EPG with fresh server snapshot without retaining omitted past events`() {
        val nowSec = 2_000_000L
        val store = TvheadendStore(epochSecondsProvider = { nowSec })
        store.applyEvent(HtspPushEvent.SyncStarting)
        store.applyEvent(HtspPushEvent.ChannelAdd(Channel(id = 1L, number = 1, name = "M1 HD")))
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(
                    id = 2L,
                    channelId = 1L,
                    startEpochSec = nowSec - 2L * 86_400L,
                    stopEpochSec = nowSec - 2L * 86_400L + 3_600L,
                    title = "Two Days Ago",
                ),
            ),
        )
        store.applyEvent(HtspPushEvent.InitialSyncCompleted)
        assertEquals(listOf(2L), store.epgByChannel.value[1L].orEmpty().map { it.id })

        // Resync omits past event 2 and provides current/future events
        store.applyEvent(HtspPushEvent.SyncStarting)
        store.applyEvent(HtspPushEvent.ChannelAdd(Channel(id = 1L, number = 1, name = "M1 HD")))
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 30L, channelId = 1L, startEpochSec = nowSec - 1_800L, stopEpochSec = nowSec + 1_800L, title = "Current"),
            ),
        )
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 4L, channelId = 1L, startEpochSec = nowSec + 1_800L, stopEpochSec = nowSec + 5_400L, title = "Upcoming"),
            ),
        )
        store.applyEvent(HtspPushEvent.InitialSyncCompleted)

        assertEquals(listOf(30L, 4L), store.epgByChannel.value[1L].orEmpty().map { it.id })
    }

    @Test
    fun `clear empties channels, EPG, nowNext, and DVR entries`() {
        val nowSec = 1_000_000L
        val store = TvheadendStore(epochSecondsProvider = { nowSec })
        store.applyEvent(HtspPushEvent.SyncStarting)
        store.applyEvent(HtspPushEvent.ChannelAdd(Channel(id = 1L, number = 1, name = "M1 HD")))
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 10L, channelId = 1L, startEpochSec = nowSec - 600L, stopEpochSec = nowSec + 600L, title = "Live"),
            ),
        )
        store.applyEvent(
            HtspPushEvent.DvrEntryAdd(
                DvrEntry(id = 5L, channelId = 1L, startEpochSec = nowSec, stopEpochSec = nowSec + 600L, title = "Rec", state = DvrState.RECORDING),
            ),
        )
        store.applyEvent(HtspPushEvent.InitialSyncCompleted)

        assertEquals(1, store.channels.value.size)
        assertEquals(1, store.epgByChannel.value.size)
        assertEquals(1, store.nowNextByChannel.value.size)
        assertEquals(1, store.dvrEntries.value.size)

        store.clear()

        assertTrue(store.channels.value.isEmpty())
        assertTrue(store.tags.value.isEmpty())
        assertTrue(store.epgByChannel.value.isEmpty())
        assertTrue(store.nowNextByChannel.value.isEmpty())
        assertTrue(store.dvrEntries.value.isEmpty())
    }

    @Test
    fun `no-op updates and deletes for missing IDs keep state untouched`() {
        val store = TvheadendStore(epochSecondsProvider = { 1_000L })
        store.applyEvent(HtspPushEvent.SyncStarting)
        store.applyEvent(HtspPushEvent.ChannelAdd(Channel(id = 1L, number = 1, name = "M1 HD")))
        store.applyEvent(HtspPushEvent.InitialSyncCompleted)

        val channelsBefore = store.channels.value
        val epgBefore = store.epgByChannel.value
        val dvrBefore = store.dvrEntries.value

        store.applyEvents(
            listOf(
                HtspPushEvent.ChannelUpdate(ChannelUpdateDelta(id = 999L, name = "Missing")),
                HtspPushEvent.ChannelDelete(999L),
                HtspPushEvent.EventUpdate(EventUpdateDelta(id = 999L, title = "Missing")),
                HtspPushEvent.DvrEntryUpdate(DvrEntryUpdateDelta(id = 999L, title = "Missing")),
                HtspPushEvent.DvrEntryDelete(999L),
            ),
        )

        assertEquals(channelsBefore, store.channels.value)
        assertEquals(epgBefore, store.epgByChannel.value)
        assertEquals(dvrBefore, store.dvrEntries.value)
    }

    @Test
    fun `mergeDvrEntriesWithLocalProgress applies local unwatched and watched overrides over server state`() {
        val serverWatched = DvrEntry(
            id = 1L,
            channelId = 10L,
            startEpochSec = 100L,
            stopEpochSec = 200L,
            title = "Watched on Server",
            state = DvrState.COMPLETED,
            playPositionSec = 0L,
            playCount = 1,
        )
        val serverResumable = DvrEntry(
            id = 2L,
            channelId = 10L,
            startEpochSec = 300L,
            stopEpochSec = 400L,
            title = "Resumable on Server",
            state = DvrState.COMPLETED,
            playPositionSec = 45L,
            playCount = 0,
        )
        val merged = mergeDvrEntriesWithLocalProgress(
            serverMap = mapOf(1L to serverWatched, 2L to serverResumable),
            localFallback = mapOf(
                1L to LocalDvrProgress(playPositionSec = 0L, playCount = 0),
                2L to LocalDvrProgress(playPositionSec = 0L, playCount = 1),
            ),
        )
        assertFalse(merged[1L]!!.isWatched)
        assertEquals(0, merged[1L]!!.playCount)
        assertEquals(1, merged[2L]!!.playCount)
        assertEquals(0L, merged[2L]!!.playPositionSec)
    }

    @Test
    fun `publishNowNext ignores stale channel nextEventId pointing to past event`() {
        var nowSec = 10_000L
        val store = TvheadendStore(epochSecondsProvider = { nowSec })
        store.applyEvent(HtspPushEvent.SyncStarting)
        store.applyEvent(
            HtspPushEvent.ChannelAdd(
                Channel(
                    id = 4L,
                    number = 4,
                    name = "M4 Sport HD",
                    eventId = 100L,
                    nextEventId = 101L,
                ),
            ),
        )
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 100L, channelId = 4L, startEpochSec = 9_000L, stopEpochSec = 11_000L, title = "Earlier 1", nextEventId = 101L),
            ),
        )
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 101L, channelId = 4L, startEpochSec = 11_000L, stopEpochSec = 12_000L, title = "Past Next", nextEventId = 102L),
            ),
        )
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 102L, channelId = 4L, startEpochSec = 12_000L, stopEpochSec = 14_000L, title = "Current Show", nextEventId = 103L),
            ),
        )
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 103L, channelId = 4L, startEpochSec = 14_000L, stopEpochSec = 16_000L, title = "Upcoming Show"),
            ),
        )
        store.applyEvent(HtspPushEvent.InitialSyncCompleted)

        assertEquals(100L, store.nowNextByChannel.value[4L]?.now?.id)
        assertEquals(101L, store.nowNextByChannel.value[4L]?.next?.id)

        // Advance time without a channelUpdate (and before Tvheadend deletes 100/101):
        // ch.eventId (100) and ch.nextEventId (101) are now both stale in the past.
        nowSec = 13_000L
        store.refreshNowNext()

        val nowNext = store.nowNextByChannel.value[4L]
        assertEquals("Current Show", nowNext?.now?.title)
        assertEquals("Upcoming Show", nowNext?.next?.title)
    }

    @Test
    fun `publishNowNext ignores stale channel nextEventId even when channel eventId is fresh or in EPG gap`() {
        var nowSec = 13_000L
        val store = TvheadendStore(epochSecondsProvider = { nowSec })
        store.applyEvent(HtspPushEvent.SyncStarting)
        store.applyEvent(
            HtspPushEvent.ChannelAdd(
                Channel(
                    id = 8L,
                    number = 8,
                    name = "Spektrum Home +",
                    eventId = 202L,
                    nextEventId = 201L, // Stale past event (e.g. omitted in channelUpdate)
                ),
            ),
        )
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 201L, channelId = 8L, startEpochSec = 9_000L, stopEpochSec = 10_000L, title = "Old 18:30 Show"),
            ),
        )
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 202L, channelId = 8L, startEpochSec = 12_000L, stopEpochSec = 14_000L, title = "Live Show"),
            ),
        )
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 203L, channelId = 8L, startEpochSec = 14_000L, stopEpochSec = 15_000L, title = "Real Next Show"),
            ),
        )
        store.applyEvent(HtspPushEvent.InitialSyncCompleted)

        assertEquals("Live Show", store.nowNextByChannel.value[8L]?.now?.title)
        assertEquals("Real Next Show", store.nowNextByChannel.value[8L]?.next?.title)

        // In an EPG gap after 15_000L with no later event, stale nextEventId must not be surfaced.
        nowSec = 15_500L
        store.refreshNowNext()
        assertNull(store.nowNextByChannel.value[8L])
    }

    @Test
    fun `publishNowNext ignores future-dated channel eventId until its start time`() {
        val nowSec = 10_000L
        val store = TvheadendStore(epochSecondsProvider = { nowSec })
        store.applyEvent(HtspPushEvent.SyncStarting)
        store.applyEvent(
            HtspPushEvent.ChannelAdd(
                Channel(
                    id = 10L,
                    number = 10,
                    name = "Szeged TV",
                    eventId = 302L,
                    nextEventId = 303L,
                ),
            ),
        )
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 301L, channelId = 10L, startEpochSec = 9_000L, stopEpochSec = 11_000L, title = "Actual Live"),
            ),
        )
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 302L, channelId = 10L, startEpochSec = 11_000L, stopEpochSec = 12_000L, title = "Actual Next"),
            ),
        )
        store.applyEvent(
            HtspPushEvent.EventAdd(
                EpgEvent(id = 303L, channelId = 10L, startEpochSec = 12_000L, stopEpochSec = 13_000L, title = "After Next"),
            ),
        )
        store.applyEvent(HtspPushEvent.InitialSyncCompleted)

        val nowNext = store.nowNextByChannel.value[10L]
        assertEquals("Actual Live", nowNext?.now?.title)
        assertEquals("Actual Next", nowNext?.next?.title)
    }

    @Test
    fun `autorec entries sync atomically sort enabled first and delete cleanly`() {
        val store = TvheadendStore()
        store.applyEvent(HtspPushEvent.SyncStarting)
        store.applyEvent(
            HtspPushEvent.AutorecEntryAdd(
                io.github.corebonts.muxgrid.core.model.AutorecEntry(
                    id = "r2",
                    enabled = false,
                    name = "Alpha Paused",
                    title = "Alpha",
                ),
            ),
        )
        store.applyEvent(
            HtspPushEvent.AutorecEntryAdd(
                io.github.corebonts.muxgrid.core.model.AutorecEntry(
                    id = "r1",
                    enabled = true,
                    name = "Zeta Active",
                    title = "Zeta",
                ),
            ),
        )
        store.applyEvent(HtspPushEvent.InitialSyncCompleted)

        assertEquals(listOf("r1", "r2"), store.autorecEntries.value.map { it.id })

        store.applyEvent(
            HtspPushEvent.AutorecEntryUpdate(
                io.github.corebonts.muxgrid.core.model.AutorecEntry(
                    id = "r2",
                    enabled = true,
                    name = "Alpha Active",
                    title = "Alpha",
                ),
            ),
        )
        assertEquals(listOf("r2", "r1"), store.autorecEntries.value.map { it.id })

        store.applyEvent(HtspPushEvent.AutorecEntryDelete("r1"))
        assertEquals(listOf("r2"), store.autorecEntries.value.map { it.id })

        // Shadow resync replaces rules cleanly
        store.applyEvent(HtspPushEvent.SyncStarting)
        store.applyEvent(
            HtspPushEvent.AutorecEntryAdd(
                io.github.corebonts.muxgrid.core.model.AutorecEntry(id = "r3", enabled = true, name = "Fresh", title = "Fresh"),
            ),
        )
        store.applyEvent(HtspPushEvent.InitialSyncCompleted)
        assertEquals(listOf("r3"), store.autorecEntries.value.map { it.id })

        store.clear()
        assertEquals(emptyList<String>(), store.autorecEntries.value.map { it.id })
    }
}
