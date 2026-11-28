package io.github.corebonts.muxgrid.core.player

enum class MpvFormat {
    FLAG,
    INT64,
    DOUBLE,
    STRING,
}

enum class MpvEventId {
    SHUTDOWN,
    START_FILE,
    FILE_LOADED,
    PLAYBACK_RESTART,
    AUDIO_RECONFIG,
    VIDEO_RECONFIG,
    END_FILE,
    OTHER,
}

sealed interface MpvNodeValue {
    data class StringValue(val value: String) : MpvNodeValue
    data class IntValue(val value: Long) : MpvNodeValue
    data class DoubleValue(val value: Double) : MpvNodeValue
    data class BooleanValue(val value: Boolean) : MpvNodeValue
    data class ArrayValue(val items: List<MpvNodeValue>) : MpvNodeValue
    data class MapValue(val entries: Map<String, MpvNodeValue>) : MpvNodeValue
    data object None : MpvNodeValue

    fun asString(): String? = (this as? StringValue)?.value
    fun asInt(): Long? = (this as? IntValue)?.value
    fun asDouble(): Double? = when (this) {
        is DoubleValue -> value
        is IntValue -> value.toDouble()
        else -> null
    }
    fun asBoolean(): Boolean? = (this as? BooleanValue)?.value
    fun asArray(): List<MpvNodeValue>? = (this as? ArrayValue)?.items
    fun asMap(): Map<String, MpvNodeValue>? = (this as? MapValue)?.entries
}

interface MpvEventListener {
    fun onPropertyChanged(property: String)
    fun onPropertyChanged(property: String, value: Long)
    fun onPropertyChanged(property: String, value: Boolean)
    fun onPropertyChanged(property: String, value: String)
    fun onPropertyChanged(property: String, value: Double)
    fun onEvent(eventId: MpvEventId, data: MpvNodeValue?)
}

/**
 * Platform-independent `libmpv` client interface implemented by Android (`mpv-android-lib`) and
 * Desktop (JNA `libmpv-2.dll` / `libmpv.so.2`).
 */
interface MpvNativeClient {
    val isInitialized: Boolean

    fun setOptionString(name: String, value: String): Int
    fun setPropertyString(name: String, value: String): Int
    fun setPropertyBoolean(name: String, value: Boolean): Int
    fun setPropertyInt(name: String, value: Int): Int
    fun setPropertyLong(name: String, value: Long): Int
    fun setPropertyDouble(name: String, value: Double): Int

    fun getPropertyString(name: String): String?
    fun getPropertyBoolean(name: String): Boolean?
    fun getPropertyLong(name: String): Long?
    fun getPropertyDouble(name: String): Double?
    fun getPropertyNode(name: String): MpvNodeValue?

    fun observeProperty(name: String, format: MpvFormat)
    fun command(vararg args: String): Int
    fun setEventListener(listener: MpvEventListener?)
    fun close()
}
