package io.github.corebonts.muxgrid.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.corebonts.muxgrid.core.model.AppBuildInfo
import io.github.corebonts.muxgrid.core.model.ConnectionState
import io.github.corebonts.muxgrid.core.model.HwDecPreset
import io.github.corebonts.muxgrid.core.model.ServerDiagnosticsReport
import io.github.corebonts.muxgrid.core.model.ThemeMode
import io.github.corebonts.muxgrid.core.model.TimeshiftWindow
import org.w3c.dom.Element
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.lang.management.ManagementFactory
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.xml.parsers.DocumentBuilderFactory

val LocalDesktopLocaleTag = compositionLocalOf { "" }
val LocalDesktopSetLocaleTag = staticCompositionLocalOf<(String) -> Unit> { {} }
val LocalDesktopWindowActive = compositionLocalOf { true }
val LocalDesktopToastSink = staticCompositionLocalOf<(String) -> Unit> { {} }
val LocalDesktopCacheDir = staticCompositionLocalOf { File(System.getProperty("java.io.tmpdir"), "muxgrid-cache") }

class DesktopBackStack {
    private val entries = ArrayList<Pair<Any, () -> Unit>>()

    fun register(token: Any, onBack: () -> Unit) {
        entries.removeAll { it.first === token }
        entries.add(token to onBack)
    }

    fun unregister(token: Any) {
        entries.removeAll { it.first === token }
    }

    fun dispatchBack(): Boolean {
        val top = entries.lastOrNull() ?: return false
        top.second()
        return true
    }
}

val LocalDesktopBackStack = staticCompositionLocalOf { DesktopBackStack() }

@Composable
actual fun rememberMuxStringResolver(): MuxStringResolver {
    val tag = LocalDesktopLocaleTag.current
    return remember(tag) {
        MuxStringResolver { id -> DesktopStringResources.resolve(tag, id) }
    }
}

@Composable
actual fun PlatformBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    val stack = LocalDesktopBackStack.current
    val token = remember { Any() }
    val currentOnBack = androidx.compose.runtime.rememberUpdatedState(onBack)
    DisposableEffect(stack, enabled) {
        if (enabled) {
            stack.register(token) { currentOnBack.value() }
        } else {
            stack.unregister(token)
        }
        onDispose {
            stack.unregister(token)
        }
    }
}

@Composable
actual fun rememberClipboardCopier(): (label: String, text: String, toastMessage: String?) -> Unit {
    val toastSink = LocalDesktopToastSink.current
    return remember(toastSink) {
        { _, text, toastMessage ->
            runCatching {
                val selection = StringSelection(text)
                Toolkit.getDefaultToolkit().systemClipboard.setContents(selection, null)
                if (!toastMessage.isNullOrEmpty()) {
                    toastSink(toastMessage)
                }
            }
        }
    }
}

@Composable
actual fun defaultDetailModalSplitLayout(): Boolean = true

@Composable
actual fun LaunchedEffectWhileActive(
    key1: Any?,
    key2: Any?,
    block: suspend () -> Unit,
) {
    val active = LocalDesktopWindowActive.current
    LaunchedEffect(active, key1, key2) {
        if (active) {
            block()
        }
    }
}

internal object DesktopStringResources {
    private data class Bundle(
        val strings: Array<String?>,
        val pluralsOne: Array<String?>,
        val pluralsFew: Array<String?>,
        val pluralsMany: Array<String?>,
        val pluralsOther: Array<String?>,
    )

    private val bundles = ConcurrentHashMap<String, Bundle>()

    private val defaultBundle: Bundle by lazy {
        loadBundle("muxgrid_strings/values/strings.xml")
    }

    fun resolve(localeTag: String, id: MuxStringId): String {
        val tag = resolveTag(localeTag)
        val bundle = bundleForTag(tag)
        val idx = id.index
        return bundle.strings.getOrNull(idx)
            ?: defaultBundle.strings.getOrNull(idx)
            ?: ""
    }

    fun resolve(localeTag: String, id: MuxStringId, vararg formatArgs: Any): String {
        val template = resolve(localeTag, id)
        if (formatArgs.isEmpty()) return template
        val locale = effectiveLocale(localeTag)
        return runCatching { String.format(locale, template, *formatArgs) }.getOrDefault(template)
    }

    fun resolvePlural(localeTag: String, id: MuxPluralId, count: Int, vararg formatArgs: Any): String {
        val tag = resolveTag(localeTag)
        val bundle = bundleForTag(tag)
        val idx = id.index
        val quantity = kotlin.math.abs(count.toLong())
        val localized = when {
            quantity == 1L || (tag == "fr" && quantity == 0L) -> bundle.pluralsOne
            tag == "pl" && quantity % 10 in 2L..4L && quantity % 100 !in 12L..14L -> bundle.pluralsFew
            tag == "pl" -> bundle.pluralsMany
            else -> bundle.pluralsOther
        }
        val fallback = if (quantity == 1L) defaultBundle.pluralsOne else defaultBundle.pluralsOther
        val template = localized.getOrNull(idx) ?: bundle.pluralsOther.getOrNull(idx) ?: fallback.getOrNull(idx) ?: ""
        if (formatArgs.isEmpty()) return template
        val locale = effectiveLocale(localeTag)
        return runCatching { String.format(locale, template, *formatArgs) }.getOrDefault(template)
    }

    private fun effectiveLocale(localeTag: String): Locale {
        val tag = resolveTag(localeTag)
        return if (tag.isNotEmpty()) Locale.forLanguageTag(tag) else Locale.getDefault()
    }

    private fun resolveTag(localeTag: String): String {
        val explicit = AppLanguageSupport.normalizeToSupportedTag(localeTag)
        if (explicit.isNotEmpty()) return explicit
        return AppLanguageSupport.normalizeToSupportedTag(Locale.getDefault().toLanguageTag())
    }

    private fun bundleForTag(tag: String): Bundle {
        if (tag.isEmpty() || tag == "en") return defaultBundle
        return bundles.computeIfAbsent(tag) { t ->
            loadBundle("muxgrid_strings/values-$t/strings.xml")
        }
    }

    private fun loadBundle(resourcePath: String): Bundle {
        val strSize = MuxGridStringIndex.stringKeys.size
        val plSize = MuxGridStringIndex.pluralKeys.size
        val strings = arrayOfNulls<String>(strSize)
        val pluralsOne = arrayOfNulls<String>(plSize)
        val pluralsFew = arrayOfNulls<String>(plSize)
        val pluralsMany = arrayOfNulls<String>(plSize)
        val pluralsOther = arrayOfNulls<String>(plSize)

        val stream = DesktopStringResources::class.java.classLoader?.getResourceAsStream(resourcePath)
            ?: return Bundle(strings, pluralsOne, pluralsFew, pluralsMany, pluralsOther)

        val stringIndexByName = HashMap<String, Int>(strSize * 2)
        MuxGridStringIndex.stringKeys.forEachIndexed { idx, name -> stringIndexByName[name] = idx }
        val pluralIndexByName = HashMap<String, Int>(plSize * 2)
        MuxGridStringIndex.pluralKeys.forEachIndexed { idx, name -> pluralIndexByName[name] = idx }

        stream.use { input ->
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(input)
            doc.documentElement.normalize()
            val children = doc.documentElement.childNodes
            for (i in 0 until children.length) {
                val el = children.item(i) as? Element ?: continue
                val name = el.getAttribute("name")
                when (el.tagName) {
                    "string" -> {
                        val idx = stringIndexByName[name] ?: continue
                        strings[idx] = unescapeAndroidXml(el.textContent)
                    }
                    "plurals" -> {
                        val idx = pluralIndexByName[name] ?: continue
                        val items = el.getElementsByTagName("item")
                        for (j in 0 until items.length) {
                            val item = items.item(j) as Element
                            when (item.getAttribute("quantity")) {
                                "one" -> pluralsOne[idx] = unescapeAndroidXml(item.textContent)
                                "few" -> pluralsFew[idx] = unescapeAndroidXml(item.textContent)
                                "many" -> pluralsMany[idx] = unescapeAndroidXml(item.textContent)
                                "other" -> pluralsOther[idx] = unescapeAndroidXml(item.textContent)
                            }
                        }
                    }
                }
            }
        }
        return Bundle(strings, pluralsOne, pluralsFew, pluralsMany, pluralsOther)
    }

    internal fun unescapeAndroidXml(raw: String): String {
        val trimmed = raw.trim()
        val unquoted = if (trimmed.length >= 2 && trimmed.startsWith('"') && trimmed.endsWith('"')) {
            trimmed.substring(1, trimmed.length - 1)
        } else {
            trimmed
        }
        val out = StringBuilder(unquoted.length)
        var i = 0
        while (i < unquoted.length) {
            val ch = unquoted[i]
            if (ch == '\\' && i + 1 < unquoted.length) {
                val next = unquoted[i + 1]
                when (next) {
                    'n' -> { out.append('\n'); i += 2; continue }
                    't' -> { out.append('\t'); i += 2; continue }
                    '\'' -> { out.append('\''); i += 2; continue }
                    '"' -> { out.append('"'); i += 2; continue }
                    '\\' -> { out.append('\\'); i += 2; continue }
                }
            }
            out.append(ch)
            i++
        }
        return out.toString()
    }
}

fun collectDesktopDebugEnvironmentSnapshot(
    appInfo: AppBuildInfo,
    cacheDir: File,
    connectionState: ConnectionState,
    hwDecPreset: HwDecPreset,
    timeshiftWindow: TimeshiftWindow,
    themeMode: ThemeMode,
    serverDiagnostics: ServerDiagnosticsReport? = null,
    displayWidthPx: Int = 0,
    displayHeightPx: Int = 0,
): DebugEnvironmentSnapshot {
    val osName = System.getProperty("os.name").orEmpty().ifBlank { "Desktop" }
    val osVersion = System.getProperty("os.version").orEmpty()
    val arch = System.getProperty("os.arch").orEmpty()
    val totalRamMb = runCatching {
        val bean = ManagementFactory.getOperatingSystemMXBean()
        val method = bean.javaClass.getMethod("getTotalMemorySize")
        ((method.invoke(bean) as Long) / (1024L * 1024L)).takeIf { it > 0L }
    }.getOrNull()

    cacheDir.mkdirs()
    val cacheSizes = measureCacheDirectorySizes(cacheDir)
    val freeBytes = runCatching { cacheDir.usableSpace }.getOrNull()
    val totalBytes = runCatching { cacheDir.totalSpace }.getOrNull()

    val serverSummary = when (connectionState) {
        is ConnectionState.Connected ->
            "Tvheadend ${connectionState.serverVersion} (HTSP v${connectionState.htspVersion})"
        is ConnectionState.Syncing ->
            "Syncing (${connectionState.serverVersion}, HTSP v${connectionState.htspVersion})"
        ConnectionState.Connecting -> "Connecting"
        ConnectionState.Disconnected -> "Disconnected"
        is ConnectionState.Error -> "Error"
    }

    return DebugEnvironmentSnapshot(
        appVersion = appInfo.versionDisplay,
        buildSha = appInfo.shortSha,
        buildType = appInfo.buildType.trim().ifEmpty { "desktop-experimental" },
        formFactor = "Desktop (Experimental)",
        manufacturer = System.getProperty("java.vendor").orEmpty(),
        model = "$osName $osVersion",
        hardware = "JVM ${System.getProperty("java.version").orEmpty()}",
        board = arch,
        socModel = "${Runtime.getRuntime().availableProcessors()} logical cores",
        androidRelease = "$osName $osVersion",
        sdkInt = 0,
        abis = listOf(arch).filter { it.isNotBlank() },
        totalRamMb = totalRamMb,
        displayWidthPx = displayWidthPx,
        displayHeightPx = displayHeightPx,
        densityDpi = 96,
        cacheUsedBytes = cacheSizes.totalCacheBytes,
        piconCacheBytes = cacheSizes.piconCacheBytes,
        timeshiftCacheBytes = cacheSizes.timeshiftCacheBytes,
        freeStorageBytes = freeBytes,
        totalStorageBytes = totalBytes,
        decoderPreset = hwDecPreset,
        timeshiftWindow = timeshiftWindow,
        themeMode = themeMode,
        backgroundPlaybackMode = null,
        pipStatus = "N/A (Desktop)",
        serverSoftwareSummary = serverSummary,
        serverDiagnosticsSummary = serverDiagnostics?.let { report ->
            val caps = report.capabilitySummary
            val verdict = when (report.overallSeverity) {
                io.github.corebonts.muxgrid.core.model.DiagnosticSeverity.OK -> "OK"
                io.github.corebonts.muxgrid.core.model.DiagnosticSeverity.ADVISORY -> "OK (advisory)"
                io.github.corebonts.muxgrid.core.model.DiagnosticSeverity.DEGRADED -> "Degraded"
                io.github.corebonts.muxgrid.core.model.DiagnosticSeverity.BLOCKER -> "Blocker"
            }
            if (caps.isNotEmpty()) "$verdict ($caps)" else verdict
        },
    )
}
