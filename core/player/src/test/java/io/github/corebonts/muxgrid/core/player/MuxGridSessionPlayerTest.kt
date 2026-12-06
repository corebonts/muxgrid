package io.github.corebonts.muxgrid.core.player

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MuxGridSessionPlayerTest {

    @Test
    fun `position jump triggers invalidation once and throttles rapid stall repeats`() {
        // First jump >= 3s while playing -> invalidate
        assertTrue(
            shouldInvalidateSessionForPositionJump(
                currentPosMs = 10_000L,
                lastNotifiedPosMs = 10_000L,
                lastNotifiedElapsedMs = 1_000L,
                lastPosJumpNotifyElapsedMs = 0L,
                nowElapsedMs = 4_500L,
                wasPlaying = true,
            ),
        )

        // Repeated stall jump 2s later -> throttled (< 5s min interval)
        assertFalse(
            shouldInvalidateSessionForPositionJump(
                currentPosMs = 10_000L,
                lastNotifiedPosMs = 10_000L,
                lastNotifiedElapsedMs = 4_500L,
                lastPosJumpNotifyElapsedMs = 4_500L,
                nowElapsedMs = 8_000L,
                wasPlaying = true,
            ),
        )

        // Jump >= 5s after last pos-jump invalidation -> allowed
        assertTrue(
            shouldInvalidateSessionForPositionJump(
                currentPosMs = 10_000L,
                lastNotifiedPosMs = 10_000L,
                lastNotifiedElapsedMs = 4_500L,
                lastPosJumpNotifyElapsedMs = 4_500L,
                nowElapsedMs = 9_600L,
                wasPlaying = true,
            ),
        )
    }

    @Test
    fun `small drift under 3s does not invalidate session`() {
        assertFalse(
            shouldInvalidateSessionForPositionJump(
                currentPosMs = 12_500L,
                lastNotifiedPosMs = 10_000L,
                lastNotifiedElapsedMs = 1_000L,
                lastPosJumpNotifyElapsedMs = 0L,
                nowElapsedMs = 3_500L,
                wasPlaying = true,
            ),
        )
    }
}
