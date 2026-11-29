package io.github.corebonts.muxgrid.desktop.player

import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.NativeLibrary
import com.sun.jna.Platform
import com.sun.jna.Pointer
import com.sun.jna.StringArray
import com.sun.jna.ptr.DoubleByReference
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.LongByReference
import io.github.corebonts.muxgrid.core.player.MpvEventId
import io.github.corebonts.muxgrid.core.player.MpvEventListener
import io.github.corebonts.muxgrid.core.player.MpvFormat
import io.github.corebonts.muxgrid.core.player.MpvNativeClient
import io.github.corebonts.muxgrid.core.player.MpvNodeValue
import java.util.concurrent.atomic.AtomicBoolean

internal class DesktopMpvClient(
    private val api: LibMpvApi = MpvLibraryLoader.load(),
    configurePreInitOptions: (setOption: (String, String) -> Unit) -> Unit = {},
) : MpvNativeClient {

    private val handle: Pointer = createPlayer(api)

    private val closed = AtomicBoolean(false)

    @Volatile
    private var eventListener: MpvEventListener? = null

    private val eventThread: Thread
    private val renderer: DesktopMpvSoftwareRenderer?

    override val isInitialized: Boolean
        get() = !closed.get()

    init {
        api.mpv_set_option_string(handle, "config", "no")
        api.mpv_set_option_string(handle, "osc", "no")
        api.mpv_set_option_string(handle, "osd-level", "0")
        api.mpv_set_option_string(handle, "input-default-bindings", "no")
        api.mpv_set_option_string(handle, "input-vo-keyboard", "no")
        configurePreInitOptions { key, value ->
            api.mpv_set_option_string(handle, key, value)
        }
        val rc = api.mpv_initialize(handle)
        if (rc < 0) {
            api.mpv_terminate_destroy(handle)
            throw IllegalStateException("mpv_initialize() failed ($rc): ${api.mpv_error_string(rc) ?: "unknown"}")
        }
        renderer = try {
            if (Platform.isLinux()) DesktopMpvSoftwareRenderer(api, handle) else null
        } catch (error: Throwable) {
            api.mpv_terminate_destroy(handle)
            throw error
        }
        eventThread = Thread(::runEventLoop, "muxgrid-mpv-events").apply {
            isDaemon = true
            start()
        }
    }

    override fun setOptionString(name: String, value: String): Int {
        if (closed.get()) return -1
        val rc = api.mpv_set_option_string(handle, name, value)
        return if (rc < 0) api.mpv_set_property_string(handle, name, value) else rc
    }

    override fun setPropertyString(name: String, value: String): Int {
        if (closed.get()) return -1
        return api.mpv_set_property_string(handle, name, value)
    }

    fun renderFrame(width: Int, height: Int) = renderer?.render(width, height)

    override fun setPropertyBoolean(name: String, value: Boolean): Int {
        if (closed.get()) return -1
        val mem = Memory(4)
        mem.setInt(0, if (value) 1 else 0)
        return api.mpv_set_property(handle, name, MpvNativeFormat.FLAG, mem)
    }

    override fun setPropertyInt(name: String, value: Int): Int =
        setPropertyLong(name, value.toLong())

    override fun setPropertyLong(name: String, value: Long): Int {
        if (closed.get()) return -1
        val mem = Memory(8)
        mem.setLong(0, value)
        return api.mpv_set_property(handle, name, MpvNativeFormat.INT64, mem)
    }

    override fun setPropertyDouble(name: String, value: Double): Int {
        if (closed.get()) return -1
        val mem = Memory(8)
        mem.setDouble(0, value)
        return api.mpv_set_property(handle, name, MpvNativeFormat.DOUBLE, mem)
    }

    override fun getPropertyString(name: String): String? {
        if (closed.get()) return null
        val ptr = api.mpv_get_property_string(handle, name) ?: return null
        return try {
            ptr.getString(0, "UTF-8")
        } finally {
            api.mpv_free(ptr)
        }
    }

    override fun getPropertyBoolean(name: String): Boolean? {
        if (closed.get()) return null
        val ref = IntByReference()
        val rc = api.mpv_get_property(handle, name, MpvNativeFormat.FLAG, ref.pointer)
        return if (rc >= 0) ref.value != 0 else null
    }

    override fun getPropertyLong(name: String): Long? {
        if (closed.get()) return null
        val ref = LongByReference()
        val rc = api.mpv_get_property(handle, name, MpvNativeFormat.INT64, ref.pointer)
        return if (rc >= 0) ref.value else null
    }

    override fun getPropertyDouble(name: String): Double? {
        if (closed.get()) return null
        val ref = DoubleByReference()
        val rc = api.mpv_get_property(handle, name, MpvNativeFormat.DOUBLE, ref.pointer)
        return if (rc >= 0) ref.value else null
    }

    override fun getPropertyNode(name: String): MpvNodeValue? {
        if (closed.get()) return null
        val node = MpvNode()
        val rc = api.mpv_get_property(handle, name, MpvNativeFormat.NODE, node.pointer)
        if (rc < 0) return null
        return try {
            node.read()
            readNodeValue(node)
        } finally {
            api.mpv_free_node_contents(node)
        }
    }

    override fun observeProperty(name: String, format: MpvFormat) {
        if (closed.get()) return
        val nativeFmt = when (format) {
            MpvFormat.FLAG -> MpvNativeFormat.FLAG
            MpvFormat.INT64 -> MpvNativeFormat.INT64
            MpvFormat.DOUBLE -> MpvNativeFormat.DOUBLE
            MpvFormat.STRING -> MpvNativeFormat.STRING
        }
        api.mpv_observe_property(handle, 0L, name, nativeFmt)
    }

    override fun command(vararg args: String): Int {
        if (closed.get()) return -1
        return api.mpv_command(handle, StringArray(args))
    }

    override fun setEventListener(listener: MpvEventListener?) {
        eventListener = listener
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        eventListener = null
        runCatching { api.mpv_wakeup(handle) }
        if (Thread.currentThread() !== eventThread) {
            runCatching { eventThread.join(1_500L) }
        }
        try {
            renderer?.close()
        } finally {
            runCatching { api.mpv_terminate_destroy(handle) }
        }
    }

    private fun runEventLoop() {
        while (!closed.get()) {
            val event = try {
                api.mpv_wait_event(handle, 0.25)
            } catch (_: Throwable) {
                break
            } ?: continue

            when (event.event_id) {
                MpvNativeEventId.NONE -> continue
                MpvNativeEventId.SHUTDOWN -> {
                    eventListener?.onEvent(MpvEventId.SHUTDOWN, null)
                    break
                }
                MpvNativeEventId.PROPERTY_CHANGE -> {
                    val dataPtr = event.data ?: continue
                    val prop = MpvEventProperty(dataPtr)
                    val propName = prop.name ?: continue
                    val listener = eventListener ?: continue
                    dispatchPropertyChange(listener, propName, prop.format, prop.data)
                }
                else -> {
                    val listener = eventListener ?: continue
                    val mapped = mapEventId(event.event_id)
                    val payload = if (event.event_id == MpvNativeEventId.END_FILE && event.data != null) {
                        val end = MpvEventEndFile(event.data!!)
                        MpvNodeValue.MapValue(
                            mapOf(
                                "reason" to MpvNodeValue.IntValue(end.reason.toLong()),
                                "error" to MpvNodeValue.IntValue(end.error.toLong()),
                            ),
                        )
                    } else {
                        null
                    }
                    listener.onEvent(mapped, payload)
                }
            }
        }
    }

    private fun dispatchPropertyChange(
        listener: MpvEventListener,
        name: String,
        format: Int,
        data: Pointer?,
    ) {
        when (format) {
            MpvNativeFormat.NONE -> listener.onPropertyChanged(name)
            MpvNativeFormat.FLAG -> {
                if (data != null) listener.onPropertyChanged(name, data.getInt(0) != 0)
            }
            MpvNativeFormat.INT64 -> {
                if (data != null) listener.onPropertyChanged(name, data.getLong(0))
            }
            MpvNativeFormat.DOUBLE -> {
                if (data != null) listener.onPropertyChanged(name, data.getDouble(0))
            }
            MpvNativeFormat.STRING -> {
                val strPtr = data?.getPointer(0)
                if (strPtr != null) {
                    listener.onPropertyChanged(name, strPtr.getString(0, "UTF-8"))
                }
            }
        }
    }

    private fun readNodeValue(node: MpvNode): MpvNodeValue = when (node.format) {
        MpvNativeFormat.NONE -> MpvNodeValue.None
        MpvNativeFormat.STRING, MpvNativeFormat.OSD_STRING -> {
            node.u.readField("string")
            val s = node.u.string?.getString(0, "UTF-8")
            if (s != null) MpvNodeValue.StringValue(s) else MpvNodeValue.None
        }
        MpvNativeFormat.FLAG -> {
            node.u.readField("flag")
            MpvNodeValue.BooleanValue(node.u.flag != 0)
        }
        MpvNativeFormat.INT64 -> {
            node.u.readField("int64")
            MpvNodeValue.IntValue(node.u.int64)
        }
        MpvNativeFormat.DOUBLE -> {
            node.u.readField("double_")
            MpvNodeValue.DoubleValue(node.u.double_)
        }
        MpvNativeFormat.NODE_ARRAY -> {
            node.u.readField("list")
            val listPtr = node.u.list ?: return MpvNodeValue.ArrayValue(emptyList())
            val list = MpvNodeList(listPtr)
            val valuesPtr = list.values ?: return MpvNodeValue.ArrayValue(emptyList())
            val count = list.num.coerceAtLeast(0)
            val nodeSize = node.size().toLong()
            val items = ArrayList<MpvNodeValue>(count)
            for (i in 0 until count) {
                items.add(readNodeValue(MpvNode(valuesPtr.share(i * nodeSize))))
            }
            MpvNodeValue.ArrayValue(items)
        }
        MpvNativeFormat.NODE_MAP -> {
            node.u.readField("list")
            val listPtr = node.u.list ?: return MpvNodeValue.MapValue(emptyMap())
            val list = MpvNodeList(listPtr)
            val valuesPtr = list.values
            val keysPtr = list.keys
            if (valuesPtr == null || keysPtr == null || list.num <= 0) {
                return MpvNodeValue.MapValue(emptyMap())
            }
            val count = list.num
            val nodeSize = node.size().toLong()
            val ptrSize = Native.POINTER_SIZE.toLong()
            val map = LinkedHashMap<String, MpvNodeValue>(count)
            for (i in 0 until count) {
                val keyPtr = keysPtr.getPointer(i * ptrSize) ?: continue
                val key = keyPtr.getString(0, "UTF-8")
                map[key] = readNodeValue(MpvNode(valuesPtr.share(i * nodeSize)))
            }
            MpvNodeValue.MapValue(map)
        }
        else -> MpvNodeValue.None
    }

    companion object {
        internal fun mapEventId(nativeId: Int): MpvEventId = when (nativeId) {
            MpvNativeEventId.SHUTDOWN -> MpvEventId.SHUTDOWN
            MpvNativeEventId.START_FILE -> MpvEventId.START_FILE
            MpvNativeEventId.END_FILE -> MpvEventId.END_FILE
            MpvNativeEventId.FILE_LOADED -> MpvEventId.FILE_LOADED
            MpvNativeEventId.VIDEO_RECONFIG -> MpvEventId.VIDEO_RECONFIG
            MpvNativeEventId.AUDIO_RECONFIG -> MpvEventId.AUDIO_RECONFIG
            MpvNativeEventId.PLAYBACK_RESTART -> MpvEventId.PLAYBACK_RESTART
            else -> MpvEventId.OTHER
        }
    }
}

private const val LINUX_LC_NUMERIC = 1

private fun createPlayer(api: LibMpvApi): Pointer {
    if (Platform.isLinux()) {
        // libmpv requires the native C numeric locale for the lifetime of the player.
        // Set it after GUI toolkit startup, which can adopt the user's environment locale.
        val setLocale = NativeLibrary.getInstance(Platform.C_LIBRARY_NAME).getFunction("setlocale")
        val numericLocale = setLocale.invokeString(arrayOf(LINUX_LC_NUMERIC, null), false)
        if (numericLocale != "C") {
            check(setLocale.invokePointer(arrayOf<Any>(LINUX_LC_NUMERIC, "C")) != null) {
                "MuxGrid could not set the numeric locale required by MPV."
            }
        }
    }
    return api.mpv_create() ?: error(
        "MuxGrid loaded libmpv, but MPV could not create a player. " +
            "Restart MuxGrid from a terminal and check its output for more details (mpv_create failed).",
    )
}
