package io.github.corebonts.muxgrid.core.designsystem

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.StatFs
import io.github.corebonts.muxgrid.core.model.AppBuildInfo
import io.github.corebonts.muxgrid.core.model.BackgroundPlaybackMode
import io.github.corebonts.muxgrid.core.model.ConnectionState
import io.github.corebonts.muxgrid.core.model.HwDecPreset
import io.github.corebonts.muxgrid.core.model.ServerDiagnosticsReport
import io.github.corebonts.muxgrid.core.model.ThemeMode
import io.github.corebonts.muxgrid.core.model.TimeshiftWindow

fun collectDebugEnvironmentSnapshot(
    context: Context,
    appInfo: AppBuildInfo,
    isTv: Boolean,
    connectionState: ConnectionState,
    hwDecPreset: HwDecPreset,
    timeshiftWindow: TimeshiftWindow,
    themeMode: ThemeMode,
    backgroundPlaybackMode: BackgroundPlaybackMode? = null,
    serverDiagnostics: ServerDiagnosticsReport? = null,
): DebugEnvironmentSnapshot {
    val isDebuggable = context.isDebuggableBuild()
    val resolvedBuildType = appInfo.buildType.trim().ifEmpty {
        if (isDebuggable) "debug" else "release"
    }
    val totalRamMb = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        if (am != null) {
            am.getMemoryInfo(info)
            (info.totalMem / (1024L * 1024L)).takeIf { it > 0L }
        } else {
            null
        }
    }.getOrNull()

    val cacheDir = context.cacheDir
    val cacheSizes = measureCacheDirectorySizes(cacheDir)
    val piconCacheBytes = cacheSizes.piconCacheBytes
    val timeshiftCacheBytes = cacheSizes.timeshiftCacheBytes
    val cacheUsedBytes = cacheSizes.totalCacheBytes
    val storageStats = runCatching {
        val target = cacheDir.apply { mkdirs() }
        val stat = StatFs(target.absolutePath)
        stat.availableBytes to stat.totalBytes
    }.getOrNull()

    val dm = context.resources.displayMetrics
    val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Build.SOC_MODEL.takeIf { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
    } else {
        null
    }

    val pipStatus = if (isTv) {
        "N/A (TV)"
    } else if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) {
        "Supported"
    } else {
        "Unsupported"
    }

    return DebugEnvironmentSnapshot(
        appVersion = appInfo.versionDisplay,
        buildSha = appInfo.shortSha,
        buildType = resolvedBuildType,
        formFactor = if (isTv) "Android TV" else "Phone / Tablet",
        manufacturer = Build.MANUFACTURER.orEmpty(),
        model = Build.MODEL.orEmpty(),
        hardware = Build.HARDWARE.orEmpty(),
        board = Build.BOARD.orEmpty(),
        socModel = socModel,
        androidRelease = Build.VERSION.RELEASE.orEmpty(),
        sdkInt = Build.VERSION.SDK_INT,
        abis = Build.SUPPORTED_ABIS?.toList().orEmpty(),
        totalRamMb = totalRamMb,
        displayWidthPx = dm.widthPixels,
        displayHeightPx = dm.heightPixels,
        densityDpi = dm.densityDpi,
        cacheUsedBytes = cacheUsedBytes,
        piconCacheBytes = piconCacheBytes,
        timeshiftCacheBytes = timeshiftCacheBytes,
        freeStorageBytes = storageStats?.first,
        totalStorageBytes = storageStats?.second,
        decoderPreset = hwDecPreset,
        timeshiftWindow = timeshiftWindow,
        themeMode = themeMode,
        backgroundPlaybackMode = backgroundPlaybackMode,
        pipStatus = pipStatus,
        serverSoftwareSummary = connectionState.debugSoftwareSummary(),
        serverDiagnosticsSummary = serverDiagnostics?.debugSummaryLine,
    )
}
