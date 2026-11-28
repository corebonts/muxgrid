package io.github.corebonts.muxgrid.core.designsystem

import androidx.compose.runtime.Composable
import io.github.corebonts.muxgrid.core.model.BackgroundPlaybackMode
import io.github.corebonts.muxgrid.core.model.ConnectionState
import io.github.corebonts.muxgrid.core.model.DiagnosticCheckId
import io.github.corebonts.muxgrid.core.model.DiagnosticItem
import io.github.corebonts.muxgrid.core.model.DiagnosticMessageCode
import io.github.corebonts.muxgrid.core.model.DiagnosticSeverity
import io.github.corebonts.muxgrid.core.model.LiveFilter
import io.github.corebonts.muxgrid.core.model.MainTab
import io.github.corebonts.muxgrid.core.model.MediaTrack
import io.github.corebonts.muxgrid.core.model.PlaybackError
import io.github.corebonts.muxgrid.core.model.ServerDiagnosticsReport
import io.github.corebonts.muxgrid.core.model.ServerProfile
import io.github.corebonts.muxgrid.core.model.StartScreen
import io.github.corebonts.muxgrid.core.model.ThemeMode
import io.github.corebonts.muxgrid.core.model.TimeshiftNotice
import io.github.corebonts.muxgrid.core.model.TimeshiftWindow
import io.github.corebonts.muxgrid.core.model.VideoAspectMode

@Composable
fun MainTab.localizedLabel(): String = muxStringResource(
    when (this) {
        MainTab.LIVE -> MuxGridRes.string.nav_live
        MainTab.GUIDE -> MuxGridRes.string.nav_guide
        MainTab.RECORDINGS -> MuxGridRes.string.nav_recordings
        MainTab.SETTINGS -> MuxGridRes.string.nav_settings
    },
)

@Composable
fun LiveFilter.localizedLabel(): String = when (this) {
    LiveFilter.All -> muxStringResource(MuxGridRes.string.live_filter_all)
    LiveFilter.Tv -> muxStringResource(MuxGridRes.string.live_filter_tv)
    LiveFilter.Radio -> muxStringResource(MuxGridRes.string.live_filter_radio)
    LiveFilter.Favorites -> muxStringResource(MuxGridRes.string.live_filter_favorites)
    is LiveFilter.Tag -> name
}

@Composable
fun StartScreen.localizedLabel(): String = muxStringResource(
    when (this) {
        StartScreen.LIVE -> MuxGridRes.string.nav_live
        StartScreen.FAVORITES -> MuxGridRes.string.live_filter_favorites
        StartScreen.GUIDE -> MuxGridRes.string.nav_guide
        StartScreen.RECORDINGS -> MuxGridRes.string.nav_recordings
    },
)

@Composable
fun StartScreen.localizedDescription(): String = muxStringResource(
    when (this) {
        StartScreen.LIVE -> MuxGridRes.string.settings_start_screen_live_desc
        StartScreen.FAVORITES -> MuxGridRes.string.settings_start_screen_favorites_desc
        StartScreen.GUIDE -> MuxGridRes.string.settings_start_screen_guide_desc
        StartScreen.RECORDINGS -> MuxGridRes.string.settings_start_screen_recordings_desc
    },
)

@Composable
fun ThemeMode.localizedLabel(): String = muxStringResource(
    when (this) {
        ThemeMode.CARBON -> MuxGridRes.string.settings_theme_carbon
        ThemeMode.AMBER -> MuxGridRes.string.settings_theme_amber
        ThemeMode.AURORA -> MuxGridRes.string.settings_theme_aurora
        ThemeMode.INDIGO -> MuxGridRes.string.settings_theme_indigo
    },
)

@Composable
fun BackgroundPlaybackMode.localizedLabel(): String = muxStringResource(
    when (this) {
        BackgroundPlaybackMode.OFF -> MuxGridRes.string.common_off
        BackgroundPlaybackMode.AUDIO -> MuxGridRes.string.settings_bg_audio
        BackgroundPlaybackMode.PIP -> MuxGridRes.string.settings_bg_pip
    },
)

@Composable
fun BackgroundPlaybackMode.localizedDescription(): String = muxStringResource(
    when (this) {
        BackgroundPlaybackMode.OFF -> MuxGridRes.string.settings_bg_off_desc
        BackgroundPlaybackMode.AUDIO -> MuxGridRes.string.settings_bg_audio_desc
        BackgroundPlaybackMode.PIP -> MuxGridRes.string.settings_bg_pip_desc
    },
)

@Composable
fun TimeshiftWindow.localizedShortLabel(): String = when (this) {
    TimeshiftWindow.OFF -> muxStringResource(MuxGridRes.string.common_off)
    TimeshiftWindow.MB_512,
    TimeshiftWindow.GB_1,
    TimeshiftWindow.GB_2,
    TimeshiftWindow.GB_4,
    -> shortLabel
}

@Composable
fun TimeshiftWindow.localizedDescription(): String = muxStringResource(
    when (this) {
        TimeshiftWindow.OFF -> MuxGridRes.string.settings_timeshift_off_desc
        TimeshiftWindow.MB_512 -> MuxGridRes.string.settings_timeshift_512mb_desc
        TimeshiftWindow.GB_1 -> MuxGridRes.string.settings_timeshift_1gb_desc
        TimeshiftWindow.GB_2 -> MuxGridRes.string.settings_timeshift_2gb_desc
        TimeshiftWindow.GB_4 -> MuxGridRes.string.settings_timeshift_4gb_desc
    },
)

@Composable
fun VideoAspectMode.localizedLabel(): String = when (this) {
    VideoAspectMode.FIT -> muxStringResource(MuxGridRes.string.player_aspect_fit)
    VideoAspectMode.FILL -> muxStringResource(MuxGridRes.string.player_aspect_fill)
    VideoAspectMode.RATIO_16_9 -> label
    VideoAspectMode.RATIO_4_3 -> label
    VideoAspectMode.STRETCH -> muxStringResource(MuxGridRes.string.player_aspect_stretch)
}

@Composable
fun MediaTrack.localizedDisplayLabel(): String {
    val parts = buildList {
        if (!language.isNullOrBlank()) add(language!!.uppercase())
        if (!title.isNullOrBlank() && !title.equals(language, ignoreCase = true)) add(title!!)
        if (!codec.isNullOrBlank()) add(codec!!.uppercase())
    }
    return if (parts.isNotEmpty()) {
        parts.joinToString(" · ")
    } else {
        muxStringResource(MuxGridRes.string.player_track_fallback, id)
    }
}

@Composable
fun TimeshiftNotice.localizedMessage(): String = muxStringResource(
    when (this) {
        TimeshiftNotice.AT_LIVE_EDGE -> MuxGridRes.string.player_notice_at_live_edge
        TimeshiftNotice.LOW_STORAGE_MEMORY_BUFFER -> MuxGridRes.string.player_notice_low_storage_memory
        TimeshiftNotice.BUFFER_NEARLY_FULL -> MuxGridRes.string.player_notice_buffer_nearly_full
        TimeshiftNotice.BUFFER_FULL_RESUMED -> MuxGridRes.string.player_notice_buffer_full_resumed
        TimeshiftNotice.LIVE_STREAM_RECONNECTED -> MuxGridRes.string.player_notice_live_reconnected
    },
)

@Composable
fun PlaybackError.localizedTitle(): String = when (this) {
    is PlaybackError.TunerBusy -> muxStringResource(MuxGridRes.string.player_error_tuner_busy_title)
    is PlaybackError.StreamEndedUnexpectedly,
    is PlaybackError.StreamOpenFailed,
    is PlaybackError.PlaybackFailed,
    -> muxStringResource(MuxGridRes.string.player_error_title)
}

@Composable
fun PlaybackError.localizedDetail(): String? = when (this) {
    is PlaybackError.TunerBusy -> muxStringResource(MuxGridRes.string.player_error_tuner_busy_detail)
    is PlaybackError.StreamEndedUnexpectedly,
    is PlaybackError.StreamOpenFailed,
    is PlaybackError.PlaybackFailed,
    -> null
}

@Composable
fun PlaybackError.localizedMessage(): String = when (this) {
    is PlaybackError.TunerBusy -> when {
        !recordingTitle.isNullOrBlank() && !channelName.isNullOrBlank() ->
            muxStringResource(MuxGridRes.string.player_error_tuner_busy_recording_channel, recordingTitle!!, channelName!!)
        !recordingTitle.isNullOrBlank() ->
            muxStringResource(MuxGridRes.string.player_error_tuner_busy_recording, recordingTitle!!)
        else -> muxStringResource(MuxGridRes.string.player_error_tuner_busy_generic)
    }
    is PlaybackError.StreamEndedUnexpectedly -> muxStringResource(MuxGridRes.string.player_error_stream_ended)
    is PlaybackError.StreamOpenFailed -> message
    is PlaybackError.PlaybackFailed -> message
}

@Composable
fun localizedConnectionStatusText(
    profile: ServerProfile,
    connectionState: ConnectionState,
): String = when (connectionState) {
    is ConnectionState.Connected -> muxStringResource(
        MuxGridRes.string.connection_status_connected,
        connectionState.serverVersion,
        connectionState.htspVersion,
    )
    ConnectionState.Connecting -> muxStringResource(MuxGridRes.string.common_connecting)
    is ConnectionState.Syncing -> muxStringResource(MuxGridRes.string.common_syncing)
    is ConnectionState.Error -> connectionState.message
    ConnectionState.Disconnected -> muxStringResource(MuxGridRes.string.connection_status_disconnected, profile.httpPort)
}

fun DiagnosticCheckId.titleStringId(): MuxStringId = when (this) {
    DiagnosticCheckId.HTSP_CONNECTION -> MuxGridRes.string.diagnostics_check_htsp_connection
    DiagnosticCheckId.AUTHENTICATION -> MuxGridRes.string.diagnostics_check_authentication
    DiagnosticCheckId.HTSP_PROTOCOL_VERSION -> MuxGridRes.string.diagnostics_check_htsp_version
    DiagnosticCheckId.HTSP_STREAMING -> MuxGridRes.string.diagnostics_check_htsp_streaming
    DiagnosticCheckId.HTTP_MEDIA -> MuxGridRes.string.diagnostics_check_http_media
    DiagnosticCheckId.HTSP_DVR -> MuxGridRes.string.diagnostics_check_htsp_dvr
    DiagnosticCheckId.STREAM_PROFILE_PASS -> MuxGridRes.string.diagnostics_check_stream_profile
    DiagnosticCheckId.SERVER_CLOCK -> MuxGridRes.string.diagnostics_check_server_clock
    DiagnosticCheckId.DVR_DISK_SPACE -> MuxGridRes.string.diagnostics_check_dvr_disk
}

fun DiagnosticSeverity.badgeLabelStringId(): MuxStringId = when (this) {
    DiagnosticSeverity.OK -> MuxGridRes.string.diagnostics_severity_ok
    DiagnosticSeverity.ADVISORY -> MuxGridRes.string.diagnostics_severity_advisory
    DiagnosticSeverity.DEGRADED -> MuxGridRes.string.diagnostics_severity_degraded
    DiagnosticSeverity.BLOCKER -> MuxGridRes.string.diagnostics_severity_blocker
}

@Composable
fun DiagnosticSeverity.localizedBadgeLabel(): String = muxStringResource(badgeLabelStringId())

@Composable
fun DiagnosticItem.localizedTitle(): String = muxStringResource(id.titleStringId())

@Composable
fun DiagnosticItem.localizedSummary(): String {
    val code = messageCode ?: return summary
    val a0 = messageArgs.getOrNull(0).orEmpty()
    val a1 = messageArgs.getOrNull(1).orEmpty()
    return when (code) {
        DiagnosticMessageCode.HTSP_UNREACHABLE -> muxStringResource(MuxGridRes.string.diagnostics_htsp_unreachable_summary, a0)
        DiagnosticMessageCode.HTSP_CONNECTED -> a0.ifBlank {
            muxStringResource(MuxGridRes.string.diagnostics_htsp_connected_fallback, a1)
        }
        DiagnosticMessageCode.AUTH_FAILED -> muxStringResource(MuxGridRes.string.diagnostics_auth_failed_summary)
        DiagnosticMessageCode.AUTH_ANONYMOUS_NO_DVR -> muxStringResource(MuxGridRes.string.diagnostics_auth_anon_no_dvr_summary)
        DiagnosticMessageCode.AUTH_ANONYMOUS_OK -> muxStringResource(MuxGridRes.string.diagnostics_auth_anon_ok_summary)
        DiagnosticMessageCode.AUTH_SIGNED_IN -> muxStringResource(MuxGridRes.string.diagnostics_auth_signed_in_summary, a0)
        DiagnosticMessageCode.HTSP_VERSION_TOO_OLD -> muxStringResource(MuxGridRes.string.diagnostics_htsp_ver_old_summary, a0)
        DiagnosticMessageCode.HTSP_VERSION_LEGACY_NO_STOP,
        DiagnosticMessageCode.HTSP_VERSION_LEGACY_NO_RESUME,
        -> muxStringResource(MuxGridRes.string.diagnostics_htsp_ver_legacy_summary, a0)
        DiagnosticMessageCode.HTSP_VERSION_OK -> "HTSP v$a0"
        DiagnosticMessageCode.HTSP_STREAMING_OK -> muxStringResource(MuxGridRes.string.diagnostics_htsp_streaming_ok_summary)
        DiagnosticMessageCode.HTSP_STREAMING_NO_ACCESS -> muxStringResource(MuxGridRes.string.diagnostics_htsp_streaming_no_access_summary)
        DiagnosticMessageCode.HTSP_STREAMING_FAILED -> muxStringResource(MuxGridRes.string.diagnostics_htsp_streaming_failed_summary)
        DiagnosticMessageCode.HTSP_DVR_OK -> muxStringResource(MuxGridRes.string.diagnostics_htsp_dvr_ok_summary)
        DiagnosticMessageCode.HTSP_DVR_NO_ACCESS -> muxStringResource(MuxGridRes.string.diagnostics_htsp_dvr_no_access_summary)
        DiagnosticMessageCode.HTSP_DVR_UNVERIFIED -> muxStringResource(MuxGridRes.string.diagnostics_htsp_dvr_unverified_summary)
        DiagnosticMessageCode.STREAM_PROFILE_PASS_OK -> muxStringResource(MuxGridRes.string.diagnostics_profile_pass_ok_summary)
        DiagnosticMessageCode.STREAM_PROFILE_PASS_MISSING -> muxStringResource(MuxGridRes.string.diagnostics_profile_pass_missing_summary)
        DiagnosticMessageCode.SERVER_CLOCK_OFFSET -> muxStringResource(MuxGridRes.string.diagnostics_clock_offset_summary, a0)
        DiagnosticMessageCode.SERVER_CLOCK_OK -> muxStringResource(MuxGridRes.string.diagnostics_clock_ok_summary)
        DiagnosticMessageCode.DVR_DISK_LOW -> muxStringResource(MuxGridRes.string.diagnostics_disk_low_summary, a0, a1)
        DiagnosticMessageCode.DVR_DISK_OK -> muxStringResource(MuxGridRes.string.diagnostics_disk_summary, a0, a1)
        DiagnosticMessageCode.DVR_DISK_UNAVAILABLE -> muxStringResource(MuxGridRes.string.diagnostics_disk_unavailable_summary)
        DiagnosticMessageCode.HTTP_UNREACHABLE -> muxStringResource(MuxGridRes.string.diagnostics_http_unreachable_summary, a0)
        DiagnosticMessageCode.HTTP_OK,
        DiagnosticMessageCode.HTTP_AUTH_OK_WITH_DVR,
        -> muxStringResource(MuxGridRes.string.diagnostics_http_ok_summary, a0)
        DiagnosticMessageCode.HTTP_AUTH_UNAUTHENTICATED -> muxStringResource(MuxGridRes.string.diagnostics_http_auth_unauth_summary, a0)
        DiagnosticMessageCode.HTTP_AUTH_LIMITED,
        DiagnosticMessageCode.HTTP_UNEXPECTED_STATUS,
        -> muxStringResource(MuxGridRes.string.diagnostics_http_returned_summary, a0, a1)
    }
}

@Composable
fun DiagnosticItem.localizedDetail(): String? {
    val code = messageCode ?: return detail
    val a0 = messageArgs.getOrNull(0).orEmpty()
    val a1 = messageArgs.getOrNull(1).orEmpty()
    val a2 = messageArgs.getOrNull(2).orEmpty()
    return when (code) {
        DiagnosticMessageCode.HTSP_UNREACHABLE,
        DiagnosticMessageCode.AUTH_FAILED,
        DiagnosticMessageCode.DVR_DISK_UNAVAILABLE,
        -> detail
        DiagnosticMessageCode.HTSP_CONNECTED -> if (a2.isNotBlank()) {
            muxStringResource(MuxGridRes.string.diagnostics_htsp_port_reachable_ver, a1, a2)
        } else {
            muxStringResource(MuxGridRes.string.diagnostics_htsp_port_reachable, a1)
        }
        DiagnosticMessageCode.AUTH_ANONYMOUS_NO_DVR -> muxStringResource(MuxGridRes.string.diagnostics_auth_anon_no_dvr_detail)
        DiagnosticMessageCode.HTSP_VERSION_TOO_OLD -> muxStringResource(MuxGridRes.string.diagnostics_htsp_ver_old_detail)
        DiagnosticMessageCode.HTSP_VERSION_LEGACY_NO_STOP -> muxStringResource(MuxGridRes.string.diagnostics_htsp_ver_legacy_no_stop_detail)
        DiagnosticMessageCode.HTSP_VERSION_LEGACY_NO_RESUME -> muxStringResource(MuxGridRes.string.diagnostics_htsp_ver_legacy_no_resume_detail)
        DiagnosticMessageCode.HTSP_STREAMING_NO_ACCESS -> muxStringResource(MuxGridRes.string.diagnostics_htsp_streaming_no_access_detail)
        DiagnosticMessageCode.HTSP_STREAMING_FAILED -> muxStringResource(MuxGridRes.string.diagnostics_htsp_streaming_failed_detail)
        DiagnosticMessageCode.HTSP_DVR_NO_ACCESS -> muxStringResource(MuxGridRes.string.diagnostics_htsp_dvr_no_access_detail)
        DiagnosticMessageCode.HTSP_DVR_UNVERIFIED -> muxStringResource(MuxGridRes.string.diagnostics_htsp_dvr_unverified_detail)
        DiagnosticMessageCode.STREAM_PROFILE_PASS_MISSING -> muxStringResource(MuxGridRes.string.diagnostics_profile_pass_missing_detail, a0)
        DiagnosticMessageCode.SERVER_CLOCK_OFFSET -> muxStringResource(MuxGridRes.string.diagnostics_clock_offset_detail)
        DiagnosticMessageCode.DVR_DISK_LOW -> muxStringResource(MuxGridRes.string.diagnostics_disk_low_detail)
        DiagnosticMessageCode.HTTP_UNREACHABLE -> {
            val err = a1.ifBlank { muxStringResource(MuxGridRes.string.diagnostics_http_connection_failed) }
            muxStringResource(MuxGridRes.string.diagnostics_http_unreachable_detail, err)
        }
        DiagnosticMessageCode.HTTP_AUTH_UNAUTHENTICATED -> muxStringResource(MuxGridRes.string.diagnostics_http_auth_unauth_detail, a1)
        DiagnosticMessageCode.HTTP_AUTH_OK_WITH_DVR -> muxStringResource(MuxGridRes.string.diagnostics_http_auth_ok_dvr_detail)
        DiagnosticMessageCode.HTTP_AUTH_LIMITED -> muxStringResource(MuxGridRes.string.diagnostics_http_auth_limited_detail)
        DiagnosticMessageCode.HTTP_UNEXPECTED_STATUS -> muxStringResource(MuxGridRes.string.diagnostics_http_unexpected_detail, a1)
        else -> null
    }
}

@Composable
fun DiagnosticItem.localizedSuggestion(): String? {
    val code = messageCode ?: return suggestion
    val a0 = messageArgs.getOrNull(0).orEmpty()
    return when (code) {
        DiagnosticMessageCode.HTSP_UNREACHABLE -> muxStringResource(MuxGridRes.string.diagnostics_htsp_unreachable_suggestion, a0)
        DiagnosticMessageCode.AUTH_FAILED -> muxStringResource(MuxGridRes.string.diagnostics_auth_failed_suggestion)
        DiagnosticMessageCode.AUTH_ANONYMOUS_NO_DVR -> muxStringResource(MuxGridRes.string.diagnostics_auth_anon_no_dvr_suggestion)
        DiagnosticMessageCode.HTSP_VERSION_TOO_OLD -> muxStringResource(MuxGridRes.string.diagnostics_htsp_ver_old_suggestion)
        DiagnosticMessageCode.HTSP_VERSION_LEGACY_NO_STOP,
        DiagnosticMessageCode.HTSP_VERSION_LEGACY_NO_RESUME,
        -> muxStringResource(MuxGridRes.string.diagnostics_htsp_ver_legacy_suggestion)
        DiagnosticMessageCode.HTSP_STREAMING_NO_ACCESS -> muxStringResource(MuxGridRes.string.diagnostics_htsp_streaming_no_access_suggestion)
        DiagnosticMessageCode.HTSP_STREAMING_FAILED -> muxStringResource(MuxGridRes.string.diagnostics_htsp_streaming_failed_suggestion)
        DiagnosticMessageCode.HTSP_DVR_NO_ACCESS -> muxStringResource(MuxGridRes.string.diagnostics_htsp_dvr_no_access_suggestion)
        DiagnosticMessageCode.STREAM_PROFILE_PASS_MISSING -> muxStringResource(MuxGridRes.string.diagnostics_profile_pass_missing_suggestion)
        DiagnosticMessageCode.SERVER_CLOCK_OFFSET -> muxStringResource(MuxGridRes.string.diagnostics_clock_offset_suggestion)
        DiagnosticMessageCode.DVR_DISK_LOW -> muxStringResource(MuxGridRes.string.diagnostics_disk_low_suggestion)
        DiagnosticMessageCode.DVR_DISK_UNAVAILABLE -> muxStringResource(MuxGridRes.string.diagnostics_disk_unavailable_suggestion)
        DiagnosticMessageCode.HTTP_UNREACHABLE -> muxStringResource(MuxGridRes.string.diagnostics_http_unreachable_suggestion, a0)
        DiagnosticMessageCode.HTTP_AUTH_LIMITED -> muxStringResource(MuxGridRes.string.diagnostics_http_auth_limited_suggestion)
        else -> null
    }
}

@Composable
fun ServerDiagnosticsReport.localizedCapabilitySummary(): String {
    if (hasBlockers) {
        val blockerTitle = blockerItems.firstOrNull()?.localizedTitle()
        return if (blockerTitle != null) {
            muxStringResource(MuxGridRes.string.diagnostics_summary_issue, blockerTitle)
        } else {
            muxStringResource(MuxGridRes.string.diagnostics_summary_connection_issue)
        }
    }
    val parts = buildList {
        if (hasStreamingAccess) add(muxStringResource(MuxGridRes.string.diagnostics_chip_streaming))
        if (hasHttpMediaAccess) {
            add(muxStringResource(MuxGridRes.string.diagnostics_summary_http))
        } else {
            add(muxStringResource(MuxGridRes.string.diagnostics_summary_no_http))
        }
        if (hasDvrAccess) {
            add(muxStringResource(MuxGridRes.string.diagnostics_summary_dvr))
        } else {
            add(muxStringResource(MuxGridRes.string.diagnostics_summary_read_only))
        }
    }
    return parts.joinToString(" · ")
}

@Composable
fun AppLanguageOption.localizedLabel(): String =
    nativeName ?: muxStringResource(MuxGridRes.string.settings_language_system_default)
