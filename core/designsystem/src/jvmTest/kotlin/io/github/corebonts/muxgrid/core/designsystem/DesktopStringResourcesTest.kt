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
}
