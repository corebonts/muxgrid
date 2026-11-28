package io.github.corebonts.muxgrid.core.designsystem

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.widget.Toast
import androidx.annotation.StringRes
import io.github.corebonts.muxgrid.core.model.BackgroundPlaybackMode
import io.github.corebonts.muxgrid.core.model.MainTab
import io.github.corebonts.muxgrid.core.model.StartScreen
import io.github.corebonts.muxgrid.core.model.ThemeMode
import io.github.corebonts.muxgrid.core.model.TimeshiftNotice
import io.github.corebonts.muxgrid.core.model.TimeshiftWindow

fun copyTextToClipboard(
    context: Context,
    label: String,
    text: String,
    toastMessage: String? = null,
) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
    if (!toastMessage.isNullOrEmpty()) {
        Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
    }
}

fun Context.isDebuggableBuild(): Boolean =
    (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

@StringRes
fun MainTab.labelRes(): Int = when (this) {
    MainTab.LIVE -> R.string.nav_live
    MainTab.GUIDE -> R.string.nav_guide
    MainTab.RECORDINGS -> R.string.nav_recordings
    MainTab.SETTINGS -> R.string.nav_settings
}

@StringRes
fun StartScreen.labelRes(): Int = when (this) {
    StartScreen.LIVE -> R.string.nav_live
    StartScreen.FAVORITES -> R.string.live_filter_favorites
    StartScreen.GUIDE -> R.string.nav_guide
    StartScreen.RECORDINGS -> R.string.nav_recordings
}

@StringRes
fun StartScreen.descriptionRes(): Int = when (this) {
    StartScreen.LIVE -> R.string.settings_start_screen_live_desc
    StartScreen.FAVORITES -> R.string.settings_start_screen_favorites_desc
    StartScreen.GUIDE -> R.string.settings_start_screen_guide_desc
    StartScreen.RECORDINGS -> R.string.settings_start_screen_recordings_desc
}

@StringRes
fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.CARBON -> R.string.settings_theme_carbon
    ThemeMode.AMBER -> R.string.settings_theme_amber
    ThemeMode.AURORA -> R.string.settings_theme_aurora
    ThemeMode.INDIGO -> R.string.settings_theme_indigo
}

@StringRes
fun BackgroundPlaybackMode.labelRes(): Int = when (this) {
    BackgroundPlaybackMode.OFF -> R.string.common_off
    BackgroundPlaybackMode.AUDIO -> R.string.settings_bg_audio
    BackgroundPlaybackMode.PIP -> R.string.settings_bg_pip
}

@StringRes
fun BackgroundPlaybackMode.descriptionRes(): Int = when (this) {
    BackgroundPlaybackMode.OFF -> R.string.settings_bg_off_desc
    BackgroundPlaybackMode.AUDIO -> R.string.settings_bg_audio_desc
    BackgroundPlaybackMode.PIP -> R.string.settings_bg_pip_desc
}

@StringRes
fun TimeshiftWindow.descriptionRes(): Int = when (this) {
    TimeshiftWindow.OFF -> R.string.settings_timeshift_off_desc
    TimeshiftWindow.MB_512 -> R.string.settings_timeshift_512mb_desc
    TimeshiftWindow.GB_1 -> R.string.settings_timeshift_1gb_desc
    TimeshiftWindow.GB_2 -> R.string.settings_timeshift_2gb_desc
    TimeshiftWindow.GB_4 -> R.string.settings_timeshift_4gb_desc
}

@StringRes
fun TimeshiftNotice.labelRes(): Int = when (this) {
    TimeshiftNotice.AT_LIVE_EDGE -> R.string.player_notice_at_live_edge
    TimeshiftNotice.LOW_STORAGE_MEMORY_BUFFER -> R.string.player_notice_low_storage_memory
    TimeshiftNotice.BUFFER_NEARLY_FULL -> R.string.player_notice_buffer_nearly_full
    TimeshiftNotice.BUFFER_FULL_RESUMED -> R.string.player_notice_buffer_full_resumed
    TimeshiftNotice.LIVE_STREAM_RECONNECTED -> R.string.player_notice_live_reconnected
}

fun AppLanguageOption.localizedLabel(context: Context): String =
    nativeName ?: context.getString(R.string.settings_language_system_default)
