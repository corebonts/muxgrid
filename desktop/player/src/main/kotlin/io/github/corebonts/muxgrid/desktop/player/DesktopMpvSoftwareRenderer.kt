package io.github.corebonts.muxgrid.desktop.player

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.ptr.PointerByReference
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import java.util.concurrent.atomic.AtomicBoolean

internal class DesktopMpvSoftwareRenderer(private val api: LibMpvApi, player: Pointer) {
    private val framePending = AtomicBoolean(true)
    private val updateCallback = MpvRenderUpdate { framePending.set(true) }
    private var surface: SoftwareSurface? = null
    private var context: Pointer? = Memory(3).use { apiType ->
        apiType.setString(0, "sw")
        val out = PointerByReference()
        val result = api.mpv_render_context_create(out, player, renderParams(API_TYPE to apiType))
        check(result >= 0) { "MPV could not initialize the video renderer: ${api.mpv_error_string(result)}" }
        checkNotNull(out.value)
    }

    init {
        api.mpv_render_context_set_update_callback(checkNotNull(context), updateCallback, null)
    }

    @Synchronized
    fun render(width: Int, height: Int): ImageBitmap? {
        val ctx = context ?: return null
        val current = surface
        val needsFrame = framePending.getAndSet(false)
        val target = if (current != null && current.width == width && current.height == height) {
            if (!needsFrame) return null
            current
        } else {
            current?.close()
            SoftwareSurface(width, height).also { surface = it }
        }
        if (api.mpv_render_context_render(ctx, target.params) < 0) return null
        target.pixels.read(0, target.bytes, 0, target.bytes.size)
        // bgr0 leaves the fourth byte undefined. Set alpha before handing it to Skia.
        for (index in 3 until target.bytes.size step 4) target.bytes[index] = -1
        return Image.makeRaster(target.info, target.bytes, target.stride).use { it.toComposeImageBitmap() }
    }

    @Synchronized
    fun close() {
        val ctx = context ?: return
        context = null
        api.mpv_render_context_set_update_callback(ctx, null, null)
        api.mpv_render_context_free(ctx)
        surface?.close()
        surface = null
    }

    private class SoftwareSurface(val width: Int, val height: Int) {
        val stride = (width * 4 + 63) and -64
        val bytes = ByteArray(stride * height)
        val info = ImageInfo(width, height, ColorType.BGRA_8888, ColorAlphaType.OPAQUE)
        private val buffer = Memory(bytes.size.toLong() + 63)
        val pixels = buffer.align(64)
        private val size = Memory(8).apply {
            setInt(0, width)
            setInt(4, height)
        }
        private val format = Memory(5).apply { setString(0, "bgr0") }
        private val stridePointer = Memory(Native.SIZE_T_SIZE.toLong()).apply {
            if (Native.SIZE_T_SIZE == 8) setLong(0, stride.toLong()) else setInt(0, stride)
        }
        val params = renderParams(
            SW_SIZE to size,
            SW_FORMAT to format,
            SW_STRIDE to stridePointer,
            SW_POINTER to pixels,
        )

        fun close() {
            buffer.close()
            size.close()
            format.close()
            stridePointer.close()
        }
    }

    private companion object {
        const val API_TYPE = 1
        const val SW_SIZE = 17
        const val SW_FORMAT = 18
        const val SW_STRIDE = 19
        const val SW_POINTER = 20

        fun renderParams(vararg values: Pair<Int, Pointer>): MpvRenderParam {
            val first = MpvRenderParam()
            val params = first.toArray(values.size + 1)
            values.forEachIndexed { index, (key, value) ->
                val param = params[index] as MpvRenderParam
                param.type = key
                param.data = value
                param.write()
            }
            params.last().clear()
            return first
        }
    }
}
