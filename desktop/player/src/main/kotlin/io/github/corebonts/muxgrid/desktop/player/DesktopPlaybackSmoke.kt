package io.github.corebonts.muxgrid.desktop.player

import com.sun.jna.Platform
import java.io.File
import java.util.concurrent.TimeUnit

/** Exercises the packaged player through the same JNA client used by MuxGrid. */
object DesktopPlaybackSmoke {
    fun verify(mediaUrl: String): String {
        val resources = checkNotNull(System.getProperty("compose.application.resources.dir"))
        check(File(resources, "mpv").isDirectory) { "The launcher did not find the bundled playback directory." }
        val linux = Platform.isLinux()
        val player = DesktopMpvClient { setOption ->
            setOption("vo", if (linux) "libmpv" else "null")
            setOption("ao", "null")
            setOption("keep-open", "yes")
        }
        try {
            val mpv = player.getPropertyString("mpv-version")
            val ffmpeg = player.getPropertyString("ffmpeg-version")
            check(mpv == "mpv v0.42.0" && ffmpeg == "8.1.3") { "Unexpected playback runtime: $mpv, FFmpeg $ffmpeg" }
            check(player.command("loadfile", mediaUrl) >= 0) { "libmpv rejected the test stream." }
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20)
            var rendered = !linux
            while (System.nanoTime() < deadline) {
                val videoReady = player.getPropertyString("video-codec")?.contains("H.264") == true
                if (linux && videoReady && player.renderFrame(160, 90) != null) {
                    rendered = true
                }
                if (rendered && videoReady &&
                    player.getPropertyString("audio-codec")?.contains("AAC") == true &&
                    (player.getPropertyDouble("time-pos") ?: 0.0) > 0.25
                ) {
                    return "Decoded H.264 and AAC over HTTP with $mpv and FFmpeg $ffmpeg."
                }
                Thread.sleep(50)
            }
            error("Timed out decoding the test stream (video=${player.getPropertyString("video-codec")}, " +
                "audio=${player.getPropertyString("audio-codec")}).")
        } finally {
            player.close()
        }
    }
}
