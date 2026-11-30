package io.github.corebonts.muxgrid.desktop.player

import com.sun.jna.Callback
import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.StringArray
import com.sun.jna.Structure
import com.sun.jna.Structure.FieldOrder
import com.sun.jna.Union
import com.sun.jna.ptr.PointerByReference
import java.io.File
import java.util.Locale

internal object MpvNativeFormat {
    const val NONE = 0
    const val STRING = 1
    const val OSD_STRING = 2
    const val FLAG = 3
    const val INT64 = 4
    const val DOUBLE = 5
    const val NODE = 6
    const val NODE_ARRAY = 7
    const val NODE_MAP = 8
}

internal object MpvNativeEventId {
    const val NONE = 0
    const val SHUTDOWN = 1
    const val START_FILE = 6
    const val END_FILE = 7
    const val FILE_LOADED = 8
    const val VIDEO_RECONFIG = 17
    const val AUDIO_RECONFIG = 18
    const val PLAYBACK_RESTART = 21
    const val PROPERTY_CHANGE = 22
}

@FieldOrder("u", "format")
internal class MpvNode : Structure {
    @JvmField var u: MpvNodeUnion = MpvNodeUnion()
    @JvmField var format: Int = 0

    constructor() : super()
    constructor(p: Pointer) : super(p) {
        read()
    }
}

internal class MpvNodeUnion : Union() {
    @JvmField var string: Pointer? = null
    @JvmField var flag: Int = 0
    @JvmField var int64: Long = 0L
    @JvmField var double_: Double = 0.0
    @JvmField var list: Pointer? = null
    @JvmField var ba: Pointer? = null
}

@FieldOrder("num", "values", "keys")
internal class MpvNodeList(p: Pointer) : Structure(p) {
    @JvmField var num: Int = 0
    @JvmField var values: Pointer? = null
    @JvmField var keys: Pointer? = null

    init {
        read()
    }
}

@FieldOrder("event_id", "error", "reply_userdata", "data")
internal class MpvEvent : Structure {
    @JvmField var event_id: Int = 0
    @JvmField var error: Int = 0
    @JvmField var reply_userdata: Long = 0L
    @JvmField var data: Pointer? = null

    constructor() : super()
    constructor(p: Pointer) : super(p) {
        read()
    }
}

@FieldOrder("name", "format", "data")
internal class MpvEventProperty(p: Pointer) : Structure(p) {
    @JvmField var name: String? = null
    @JvmField var format: Int = 0
    @JvmField var data: Pointer? = null

    init {
        read()
    }
}

@FieldOrder("reason", "error")
internal class MpvEventEndFile(p: Pointer) : Structure(p) {
    @JvmField var reason: Int = 0
    @JvmField var error: Int = 0

    init {
        read()
    }
}

@Suppress("FunctionName")
internal interface LibMpvApi : Library {
    fun mpv_create(): Pointer?
    fun mpv_initialize(ctx: Pointer): Int
    fun mpv_terminate_destroy(ctx: Pointer)
    fun mpv_wakeup(ctx: Pointer)
    fun mpv_set_option_string(ctx: Pointer, name: String, data: String): Int
    fun mpv_set_property_string(ctx: Pointer, name: String, data: String): Int
    fun mpv_set_property(ctx: Pointer, name: String, format: Int, data: Pointer): Int
    fun mpv_get_property_string(ctx: Pointer, name: String): Pointer?
    fun mpv_get_property(ctx: Pointer, name: String, format: Int, data: Pointer): Int
    fun mpv_observe_property(ctx: Pointer, replyUserdata: Long, name: String, format: Int): Int
    fun mpv_command(ctx: Pointer, args: StringArray): Int
    fun mpv_wait_event(ctx: Pointer, timeout: Double): MpvEvent?
    fun mpv_free(data: Pointer)
    fun mpv_free_node_contents(node: MpvNode)
    fun mpv_error_string(error: Int): String?
    fun mpv_render_context_create(out: PointerByReference, ctx: Pointer, params: MpvRenderParam): Int
    fun mpv_render_context_set_update_callback(ctx: Pointer, callback: MpvRenderUpdate?, data: Pointer?)
    fun mpv_render_context_render(ctx: Pointer, params: MpvRenderParam): Int
    fun mpv_render_context_free(ctx: Pointer)
}

internal fun interface MpvRenderUpdate : Callback {
    fun invoke(data: Pointer?)
}

@FieldOrder("type", "data")
internal class MpvRenderParam : Structure() {
    @JvmField var type: Int = 0
    @JvmField var data: Pointer? = null
}

internal object MpvLibraryLoader {

    @Volatile
    private var cachedApi: LibMpvApi? = null

    fun load(): LibMpvApi {
        cachedApi?.let { return it }
        synchronized(this) {
            cachedApi?.let { return it }
            val osName = System.getProperty("os.name").orEmpty().lowercase(Locale.US)
            val isWindows = "win" in osName
            val candidates = buildLibraryCandidates(isWindows)
            val errors = ArrayList<String>()
            for (candidate in candidates) {
                try {
                    val api = Native.load(candidate, LibMpvApi::class.java)
                    cachedApi = api
                    return api
                } catch (t: UnsatisfiedLinkError) {
                    errors.add("$candidate: ${t.message}")
                }
            }
            val help = if (isWindows) {
                "MuxGrid could not load libmpv-2.dll or one of its dependencies."
            } else {
                "MuxGrid could not load libmpv.so.2 or one of its dependencies."
            }
            throw IllegalStateException("$help Details: ${errors.joinToString(" | ")}")
        }
    }

    internal fun buildLibraryCandidates(isWindows: Boolean): List<String> {
        val candidates = LinkedHashSet<String>()
        val resDir = System.getProperty("compose.application.resources.dir")
            ?.takeIf { it.isNotBlank() }
            ?.let(::File)
        val bundledDir = resDir?.let { File(it, "mpv") }
        if (bundledDir?.isDirectory == true) {
            val libraryName = if (isWindows) "libmpv-2.dll" else "libmpv.so.2"
            return listOf(File(bundledDir, libraryName).absolutePath)
        }
        val appDir = System.getProperty("user.dir")
            ?.takeIf { it.isNotBlank() }
            ?.let(::File)

        if (isWindows) {
            val fileNames = listOf("libmpv-2.dll", "mpv-2.dll", "libmpv.dll")
            val dirs = buildList {
                resDir?.let { add(it) }
                appDir?.let {
                    add(it)
                    add(File(it, "resources/windows-x64"))
                    add(File(it, "desktop/resources/windows-x64"))
                    add(File(it, "app"))
                    add(File(it, "app/resources"))
                }
            }
            for (dir in dirs) {
                for (name in fileNames) {
                    val f = File(dir, name)
                    if (f.isFile) candidates.add(f.absolutePath)
                }
            }
            candidates.add("libmpv-2")
            candidates.add("mpv-2")
            candidates.add("mpv")
        } else {
            resDir?.let { dir ->
                listOf("libmpv.so.2", "libmpv.so", "libmpv.2.dylib").forEach { name ->
                    val f = File(dir, name)
                    if (f.isFile) candidates.add(f.absolutePath)
                }
            }
            candidates.add("mpv")
            candidates.add("mpv.2")
        }
        return candidates.toList()
    }
}
