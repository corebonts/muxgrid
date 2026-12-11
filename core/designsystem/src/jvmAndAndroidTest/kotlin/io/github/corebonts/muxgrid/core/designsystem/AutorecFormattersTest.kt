package io.github.corebonts.muxgrid.core.designsystem

import io.github.corebonts.muxgrid.core.model.AutorecDays
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class AutorecFormattersTest {

    private val labels = LocalizedAutorecDayLabels(
        everyDay = "Every day",
        weekdays = "Weekdays",
        weekends = "Weekends",
        none = "No days",
        shortDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
    )

    @Test
    fun `formats autorec days presets and custom combinations`() {
        assertEquals("Every day", formatAutorecDays(AutorecDays.EVERY_DAY, labels))
        assertEquals("Weekdays", formatAutorecDays(AutorecDays.WEEKDAYS, labels))
        assertEquals("Weekends", formatAutorecDays(AutorecDays.WEEKENDS, labels))
        assertEquals("No days", formatAutorecDays(0, labels))
        assertEquals("Mon, Wed, Fri", formatAutorecDays(AutorecDays.MONDAY or AutorecDays.WEDNESDAY or AutorecDays.FRIDAY, labels))
    }

    @Test
    fun `formats time windows and duration bounds`() {
        assertEquals("Any time", formatAutorecTimeWindow(null, null, "Any time"))
        assertEquals("19:30–21:15", formatAutorecTimeWindow(19 * 60 + 30, 21 * 60 + 15, "Any time"))
        assertEquals("22:00–02:00", formatAutorecTimeWindow(22 * 60, 2 * 60, "Any time"))
        assertNull(formatAutorecDurationRange(0, 0))
        assertEquals("≥ 30 min", formatAutorecDurationRange(30 * 60, 0))
        assertEquals("≤ 90 min", formatAutorecDurationRange(0, 90 * 60))
        assertEquals("30–90 min", formatAutorecDurationRange(30 * 60, 90 * 60))
    }

    @Test
    fun `resolves unnamed default DVR profile instead of exposing hex UUID`() {
        val defaultUuid = "7a5edfbe1234567890abcdef12345678"
        val namedUuid = "9b12cd341234567890abcdef12345678"
        val configs = listOf(
            io.github.corebonts.muxgrid.core.model.DvrConfigInfo(uuid = defaultUuid, name = "", comment = ""),
            io.github.corebonts.muxgrid.core.model.DvrConfigInfo(uuid = namedUuid, name = "NAS Archive", comment = ""),
        )
        assertEquals("Default profile", resolveDvrConfigDisplayLabel(defaultUuid, configs, "Default profile"))
        assertEquals("NAS Archive", resolveDvrConfigDisplayLabel(namedUuid, configs, "Default profile"))
        assertEquals("Default profile", resolveDvrConfigDisplayLabel(defaultUuid, emptyList(), "Default profile"))
    }
}
