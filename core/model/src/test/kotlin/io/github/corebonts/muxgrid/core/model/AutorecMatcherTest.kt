package io.github.corebonts.muxgrid.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class AutorecMatcherTest {

    private val zone = ZoneId.of("Europe/Budapest")
    private val ch1 = Channel(id = 101L, number = 1, name = "Channel One HD")
    private val ch2 = Channel(id = 102L, number = 2, name = "Channel Two HD")
    private val channels = mapOf(ch1.id to ch1, ch2.id to ch2)

    private fun epoch(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone).toEpochSecond()

    @Test
    fun `pattern codec encodes and decodes exact contains and regex cleanly`() {
        val escapedExact = AutorecPatternCodec.encode("Dr. House (UK)", AutorecMatchMode.EXACT)
        assertEquals("^Dr\\. House \\(UK\\)$", escapedExact)
        assertEquals("Dr. House (UK)" to AutorecMatchMode.EXACT, AutorecPatternCodec.decode(escapedExact))

        val escapedContains = AutorecPatternCodec.encode("M*A*S*H", AutorecMatchMode.CONTAINS)
        assertEquals("M\\*A\\*S\\*H", escapedContains)
        assertEquals("M*A*S*H" to AutorecMatchMode.CONTAINS, AutorecPatternCodec.decode(escapedContains))

        assertEquals("News|Briefing" to AutorecMatchMode.REGEX, AutorecPatternCodec.decode("News|Briefing"))
        assertEquals("^Episode \\d+$" to AutorecMatchMode.REGEX, AutorecPatternCodec.decode("^Episode \\d+$"))
    }

    @Test
    fun `matcher enforces exact vs contains vs regex and case insensitivity`() {
        val now = epoch(2026, 6, 1, 10, 0) // Monday
        val events = mapOf(
            ch1.id to listOf(
                EpgEvent(1L, ch1.id, epoch(2026, 6, 1, 19, 0), epoch(2026, 6, 1, 20, 0), "Evening News"),
                EpgEvent(2L, ch1.id, epoch(2026, 6, 1, 22, 0), epoch(2026, 6, 1, 23, 0), "Evening News Late"),
                EpgEvent(3L, ch1.id, epoch(2026, 6, 1, 8, 0), epoch(2026, 6, 1, 9, 0), "Evening News"), // past
            ),
        )

        val exact = AutorecMatcher.preview(
            draft = AutorecDraft(titleQuery = "evening news", matchMode = AutorecMatchMode.EXACT),
            epgByChannel = events,
            channelsById = channels,
            dvrEntries = emptyMap(),
            nowEpochSec = now,
            serverZoneId = zone,
        ) as AutorecPreviewResult.Ready
        assertEquals(listOf(1L), exact.matches.map { it.event.id })

        val contains = AutorecMatcher.preview(
            draft = AutorecDraft(titleQuery = "evening news", matchMode = AutorecMatchMode.CONTAINS),
            epgByChannel = events,
            channelsById = channels,
            dvrEntries = emptyMap(),
            nowEpochSec = now,
            serverZoneId = zone,
        ) as AutorecPreviewResult.Ready
        assertEquals(listOf(1L, 2L), contains.matches.map { it.event.id })

        val regexErr = AutorecMatcher.preview(
            draft = AutorecDraft(titleQuery = "[unclosed", matchMode = AutorecMatchMode.REGEX),
            epgByChannel = events,
            channelsById = channels,
            dvrEntries = emptyMap(),
            nowEpochSec = now,
            serverZoneId = zone,
        )
        assertTrue(regexErr is AutorecPreviewResult.InvalidRegex)
    }

    @Test
    fun `matcher evaluates weekdays overnight time window duration fulltext and broadcastType`() {
        val now = epoch(2026, 6, 1, 0, 0) // Monday 2026-06-01
        val events = mapOf(
            ch1.id to listOf(
                // Mon 23:30 (60 min)
                EpgEvent(10L, ch1.id, epoch(2026, 6, 1, 23, 30), epoch(2026, 6, 2, 0, 30), "Night Show", description = "Special jazz session", isNew = true),
                // Tue 01:00 (20 min - short)
                EpgEvent(11L, ch1.id, epoch(2026, 6, 2, 1, 0), epoch(2026, 6, 2, 1, 20), "Night Show", isRepeat = true),
                // Tue 14:00 (outside overnight window)
                EpgEvent(12L, ch1.id, epoch(2026, 6, 2, 14, 0), epoch(2026, 6, 2, 15, 0), "Night Show"),
                // Sat 23:30 (weekend)
                EpgEvent(13L, ch1.id, epoch(2026, 6, 6, 23, 30), epoch(2026, 6, 7, 0, 30), "Night Show", isNew = true),
            ),
            ch2.id to listOf(
                EpgEvent(20L, ch2.id, epoch(2026, 6, 1, 23, 45), epoch(2026, 6, 2, 0, 45), "Late Talk", description = "Guest talks about jazz"),
            ),
        )

        // Overnight window 22:00..02:00 on Weekdays only, min 30 min, new only
        val overnight = AutorecMatcher.preview(
            draft = AutorecDraft(
                titleQuery = "Night Show",
                matchMode = AutorecMatchMode.EXACT,
                channelId = ch1.id,
                daysOfWeek = AutorecDays.WEEKDAYS,
                startMin = 22 * 60,
                startWindowMin = 2 * 60,
                minDurationSec = 30 * 60,
                broadcastType = AutorecBroadcastType.NEW,
            ),
            epgByChannel = events,
            channelsById = channels,
            dvrEntries = emptyMap(),
            nowEpochSec = now,
            serverZoneId = zone,
        ) as AutorecPreviewResult.Ready
        assertEquals(listOf(10L), overnight.matches.map { it.event.id })
        assertTrue(overnight.hasDuplicateOrLimitCaveat)

        // Fulltext match across channels
        val fulltext = AutorecMatcher.preview(
            draft = AutorecDraft(
                titleQuery = "jazz",
                matchMode = AutorecMatchMode.CONTAINS,
                fulltext = true,
            ),
            epgByChannel = events,
            channelsById = channels,
            dvrEntries = emptyMap(),
            nowEpochSec = now,
            serverZoneId = zone,
        ) as AutorecPreviewResult.Ready
        assertEquals(listOf(10L, 20L), fulltext.matches.map { it.event.id })
    }

    @Test
    fun `matcher guards super wildcard and links existing scheduled DVR by autorecId`() {
        val now = epoch(2026, 6, 1, 10, 0)
        val ev = EpgEvent(1L, ch1.id, epoch(2026, 6, 1, 20, 0), epoch(2026, 6, 1, 21, 0), "Documentary", serieslinkUri = "crid://doc/1")
        val dvr = DvrEntry(
            id = 500L,
            channelId = ch1.id,
            startEpochSec = ev.startEpochSec,
            stopEpochSec = ev.stopEpochSec,
            title = ev.title,
            state = DvrState.SCHEDULED,
            autorecId = "rule-uuid-1",
            eventId = ev.id,
        )

        val tooBroad = AutorecMatcher.preview(
            draft = AutorecDraft(),
            epgByChannel = mapOf(ch1.id to listOf(ev)),
            channelsById = channels,
            dvrEntries = mapOf(dvr.id to dvr),
            nowEpochSec = now,
            serverZoneId = zone,
        ) as AutorecPreviewResult.Ready
        assertTrue(tooBroad.isTooBroad)
        assertTrue(tooBroad.matches.isEmpty())

        val bySeries = AutorecMatcher.preview(
            draft = AutorecDraft(titleQuery = "Unrelated Title", serieslinkUri = "crid://doc/1"),
            epgByChannel = mapOf(ch1.id to listOf(ev)),
            channelsById = channels,
            dvrEntries = mapOf(dvr.id to dvr),
            nowEpochSec = now,
            serverZoneId = zone,
            existingRuleId = "rule-uuid-1",
        ) as AutorecPreviewResult.Ready
        assertFalse(bySeries.isTooBroad)
        assertEquals(1, bySeries.matches.size)
        assertTrue(bySeries.matches.first().scheduledByThisRule)
        assertEquals(1, bySeries.scheduledByRuleCount)
    }
}
