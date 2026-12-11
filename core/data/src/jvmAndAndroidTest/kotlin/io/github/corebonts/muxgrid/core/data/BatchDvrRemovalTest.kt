package io.github.corebonts.muxgrid.core.data

import io.github.corebonts.muxgrid.core.model.DvrEntry
import io.github.corebonts.muxgrid.core.model.DvrState
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BatchDvrRemovalTest {

    private fun entry(id: Long, state: DvrState) = DvrEntry(
        id = id,
        channelId = 1L,
        startEpochSec = 1_000L,
        stopEpochSec = 2_000L,
        title = "Show $id",
        state = state,
    )

    @Test
    fun `routes delete vs cancel and skips actively recording entries`() = runTest {
        val deleted = mutableListOf<Long>()
        val cancelled = mutableListOf<Long>()
        val clearedProgress = mutableListOf<Long>()
        val progress = mutableListOf<Pair<Int, Int>>()

        val result = executeBatchDvrRemoval(
            entries = listOf(
                entry(1L, DvrState.COMPLETED),
                entry(2L, DvrState.SCHEDULED),
                entry(3L, DvrState.RECORDING),
                entry(4L, DvrState.MISSED),
                entry(5L, DvrState.INVALID),
                entry(1L, DvrState.COMPLETED), // duplicate
            ),
            deleteEntry = { deleted += it },
            cancelEntry = { cancelled += it },
            removeLocalProgress = { clearedProgress += it },
            onProgress = { done, total -> progress += done to total },
        )

        assertTrue(result.isCompleteSuccess)
        assertEquals(4, result.requestedCount)
        assertEquals(4, result.succeededCount)
        assertEquals(0, result.failedCount)
        assertNull(result.firstErrorMessage)
        assertEquals(listOf(1L, 4L, 5L), deleted)
        assertEquals(listOf(2L), cancelled)
        assertEquals(listOf(1L, 2L, 4L, 5L), clearedProgress)
        assertEquals(listOf(1 to 4, 2 to 4, 3 to 4, 4 to 4), progress)
    }

    @Test
    fun `continues past individual failures and preserves failed ids`() = runTest {
        val clearedProgress = mutableListOf<Long>()

        val result = executeBatchDvrRemoval(
            entries = listOf(
                entry(10L, DvrState.COMPLETED),
                entry(20L, DvrState.COMPLETED),
                entry(30L, DvrState.SCHEDULED),
            ),
            deleteEntry = { id ->
                if (id == 20L) throw IllegalStateException("Permission denied")
            },
            cancelEntry = {},
            removeLocalProgress = { clearedProgress += it },
        )

        assertFalse(result.isCompleteSuccess)
        assertEquals(3, result.requestedCount)
        assertEquals(2, result.succeededCount)
        assertEquals(listOf(20L), result.failedIds)
        assertEquals("Permission denied", result.firstErrorMessage)
        assertEquals(listOf(10L, 30L), clearedProgress)
    }

    @Test
    fun `empty or only-recording batch returns zero counts cleanly`() = runTest {
        var progressCalled = false
        val result = executeBatchDvrRemoval(
            entries = listOf(entry(99L, DvrState.RECORDING)),
            deleteEntry = { error("Should not delete") },
            cancelEntry = { error("Should not cancel") },
            removeLocalProgress = { error("Should not clear progress") },
            onProgress = { _, _ -> progressCalled = true },
        )

        assertTrue(result.isCompleteSuccess)
        assertEquals(0, result.requestedCount)
        assertEquals(0, result.succeededCount)
        assertFalse(progressCalled)
    }
}
