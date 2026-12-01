package io.github.corebonts.muxgrid.core.designsystem

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DesktopStringResourcesTest {

    @Test
    fun `resolves english and hungarian strings and plurals accurately`() {
        assertEquals("Live", DesktopStringResources.resolve("en", MuxGridRes.string.nav_live))
        assertEquals("Élő", DesktopStringResources.resolve("hu", MuxGridRes.string.nav_live))

        val huFormat = DesktopStringResources.resolve("hu", MuxGridRes.string.diagnostics_tip, "Teszt")
        assertTrue("Teszt" in huFormat)

        val enOne = DesktopStringResources.resolvePlural("en", MuxGridRes.plurals.diagnostics_optional_notes, 1, 1)
        val enTwo = DesktopStringResources.resolvePlural("en", MuxGridRes.plurals.diagnostics_optional_notes, 2, 2)
        assertTrue("1" in enOne)
        assertTrue("2" in enTwo)
        assertEquals(enOne != enTwo, true)
    }

    @Test
    fun `loads each added locale and uses French and Polish integer plural forms`() {
        assertEquals("Aufnahmen", DesktopStringResources.resolve("de-DE", MuxGridRes.string.nav_recordings))
        assertEquals("Enregistrements", DesktopStringResources.resolve("fr-FR", MuxGridRes.string.nav_recordings))
        assertEquals("Grabaciones", DesktopStringResources.resolve("es-ES", MuxGridRes.string.nav_recordings))
        assertEquals("Nagrania", DesktopStringResources.resolve("pl-PL", MuxGridRes.string.nav_recordings))

        val count = MuxGridRes.plurals.recordings_group_count
        assertEquals("0 enregistrement", DesktopStringResources.resolvePlural("fr", count, 0, 0))
        assertEquals("2 enregistrements", DesktopStringResources.resolvePlural("fr", count, 2, 2))
        for ((n, expected) in mapOf(0 to "nagrań", 1 to "nagranie", 2 to "nagrania", 5 to "nagrań",
            12 to "nagrań", 21 to "nagrań", 22 to "nagrania")) {
            assertEquals("$n $expected", DesktopStringResources.resolvePlural("pl", count, n, n))
        }
    }
}
