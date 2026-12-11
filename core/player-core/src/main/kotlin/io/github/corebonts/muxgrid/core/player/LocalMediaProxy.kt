package io.github.corebonts.muxgrid.core.player

import io.github.corebonts.muxgrid.core.model.GrowingDvrFile
import io.github.corebonts.muxgrid.core.model.StreamTicket
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URI
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/**
 * In-process HTTP/1.1 loopback proxy bound strictly to 127.0.0.1:<ephemeralPort>/<sessionToken>/...
 *
 * Responsibilities:
 * - Obtains and caches HTSP `getTicket` tokens, refreshing before expiry and retrying once on 401.
 * - Serves live `/live/<channelId>` (`?profile=pass`) and completed DVR `/dvr/<dvrId>` with `Range` forwarding.
 * - Serves in-progress (growing) DVR `/growing/<dvrId>` via HTSP VFS tail-follow (`fileOpen`/`fileStat`/`fileRead`/`fileClose`).
 * - Enforces single-tuner safety by tearing down any active live upstream socket before opening the next.
 * - Uses direct HTTP/1.1 sockets (never JDK HttpURLConnection auto-retry) so Tvheadend's ~2s 0-byte
 *   empty reply on tuner conflict is detected immediately on the first EOF.
 */
class LocalMediaProxy(
    private val serverBaseUrlProvider: () -> String?,
    private val ticketProvider: suspend (channelId: Long) -> StreamTicket,
    private val dvrTicketProvider: suspend (dvrId: Long) -> StreamTicket = {
        throw UnsupportedOperationException("DVR ticket provider is not configured")
    },
    private val growingFileOpener: suspend (dvrId: Long) -> GrowingDvrFile = {
        throw UnsupportedOperationException("Growing DVR file opener is not configured")
    },
    private val isDvrRecordingProvider: (dvrId: Long) -> Boolean = { false },
    private val growingIndexStore: GrowingMkvIndexStore? = null,
    private val dvrStartEpochProvider: (dvrId: Long) -> Long = { 0L },
    private val onLiveOpenFailed: (channelId: Long, reason: String, isEmptyReply: Boolean) -> Unit = { _, _, _ -> },
    private val onLiveOpened: (channelId: Long, statusCode: Int, ticketMs: Long, headersMs: Long) -> Unit = { _, _, _, _ -> },
    private val ticketTtlMs: Long = DEFAULT_TICKET_TTL_MS,
    private val growingPollIntervalMs: Long = DEFAULT_GROWING_POLL_INTERVAL_MS,
    private val nowMsProvider: () -> Long = { System.currentTimeMillis() },
    private val sslSocketFactoryProvider: () -> SSLSocketFactory = {
        SSLSocketFactory.getDefault() as SSLSocketFactory
    },
) {
    private data class TicketCacheKey(
        val isDvr: Boolean,
        val id: Long,
    )

    private data class CachedTicket(
        val ticket: StreamTicket,
        val fetchedAtMs: Long,
    )

    private class HttpHeaderException(val statusCode: Int, message: String) : IOException(message)

    private class ActiveStreamHandle(
        val upstreamSocket: AtomicReference<Socket?> = AtomicReference(null),
        val clientSocket: Socket,
        val cancelled: AtomicBoolean = AtomicBoolean(false),
    ) {
        fun close() {
            cancelled.set(true)
            runCatching { upstreamSocket.getAndSet(null)?.close() }
            runCatching { clientSocket.close() }
        }
    }

    private data class UpstreamEndpoint(
        val isHttps: Boolean,
        val host: String,
        val port: Int,
        val basePath: String,
    )

    private data class UpstreamResponse(
        val socket: Socket,
        val input: BufferedInputStream,
        val statusCode: Int,
        val statusReason: String,
        val headers: Map<String, String>,
    )

    data class ProxyStreamStats(
        val transportMode: String? = null,
        val upstreamHost: String? = null,
        val upstreamStatus: String? = null,
        val totalBytesRead: Long = 0L,
    )

    val sessionToken: String = UUID.randomUUID().toString().replace("-", "")

    private val serverSocket = ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"))
    val port: Int = serverSocket.localPort

    private val running = AtomicBoolean(true)
    private val ticketCache = ConcurrentHashMap<TicketCacheKey, CachedTicket>()
    private val activeLiveUpstream = AtomicReference<ActiveStreamHandle?>(null)
    private val activeDvrUpstreams = ConcurrentHashMap.newKeySet<ActiveStreamHandle>()
    private val activeStreamBytes = AtomicLong(0L)
    @Volatile private var activeTransportMode: String? = null
    @Volatile private var activeUpstreamHost: String? = null
    @Volatile private var activeUpstreamStatus: String? = null
    private val executor: ExecutorService = Executors.newCachedThreadPool { runnable ->
        Thread(runnable, "muxgrid-media-proxy").apply { isDaemon = true }
    }

    init {
        executor.submit { acceptLoop() }
    }

    fun resetStreamStats() {
        activeStreamBytes.set(0L)
        activeTransportMode = null
        activeUpstreamHost = null
        activeUpstreamStatus = null
    }

    fun snapshotStreamStats(): ProxyStreamStats = ProxyStreamStats(
        transportMode = activeTransportMode,
        upstreamHost = activeUpstreamHost,
        upstreamStatus = activeUpstreamStatus,
        totalBytesRead = activeStreamBytes.get(),
    )

    fun liveStreamUrl(channelId: Long): String =
        "http://127.0.0.1:$port/$sessionToken/live/$channelId"

    fun dvrStreamUrl(dvrId: Long): String =
        "http://127.0.0.1:$port/$sessionToken/dvr/$dvrId"

    fun growingDvrStreamUrl(dvrId: Long, spliceOffset: Long = 0L): String =
        if (spliceOffset > 0L) {
            "http://127.0.0.1:$port/$sessionToken/growing/$dvrId?spliceOffset=$spliceOffset"
        } else {
            "http://127.0.0.1:$port/$sessionToken/growing/$dvrId"
        }

    fun stopActiveStream() {
        activeLiveUpstream.getAndSet(null)?.close()
        closeActiveDvrUpstreams()
    }

    private fun closeActiveDvrUpstreams() {
        val iterator = activeDvrUpstreams.iterator()
        while (iterator.hasNext()) {
            val handle = iterator.next()
            iterator.remove()
            handle.close()
        }
    }

    fun close() {
        if (!running.compareAndSet(true, false)) return
        stopActiveStream()
        runCatching { serverSocket.close() }
        executor.shutdownNow()
    }

    private fun acceptLoop() {
        while (running.get() && !serverSocket.isClosed) {
            try {
                val client = serverSocket.accept()
                executor.submit { handleClient(client) }
            } catch (_: IOException) {
                if (!running.get()) break
            }
        }
    }

    private fun handleClient(clientSocket: Socket) {
        var liveHandle: ActiveStreamHandle? = null
        var dvrHandle: ActiveStreamHandle? = null
        try {
            clientSocket.soTimeout = SOCKET_READ_TIMEOUT_MS
            runCatching { clientSocket.tcpNoDelay = true }
            val clientIn = BufferedInputStream(clientSocket.getInputStream(), CLIENT_HEADER_BUFFER_BYTES)
            val requestLine = readHeaderLine(clientIn) ?: return
            var rangeHeader: String? = null
            var headerCount = 0
            while (true) {
                val line = readHeaderLine(clientIn) ?: break
                if (line.isEmpty()) break
                if (++headerCount > MAX_HEADER_COUNT) {
                    throw HttpHeaderException(431, "Too many request headers")
                }
                if (line.startsWith("Range:", ignoreCase = true)) {
                    rangeHeader = line.substringAfter(':').trim()
                }
            }

            val parts = requestLine.split(' ')
            if (parts.size < 2) {
                writeHttpError(clientSocket.getOutputStream(), 400, "Bad Request")
                return
            }
            val method = parts[0].uppercase()
            val fullTarget = parts[1]
            val rawPath = fullTarget.substringBefore('?')
            val queryString = if ('?' in fullTarget) fullTarget.substringAfter('?') else ""
            val segments = rawPath.trimStart('/').split('/')
            if (segments.size != 3 || segments[0] != sessionToken) {
                writeHttpError(clientSocket.getOutputStream(), 403, "Forbidden")
                return
            }

            val id = segments[2].toLongOrNull()
            if (id == null) {
                writeHttpError(clientSocket.getOutputStream(), 400, "Invalid stream id")
                return
            }

            when (segments[1]) {
                "live" -> {
                    // Deterministic single-tuner teardown before opening the next upstream connection
                    val handle = ActiveStreamHandle(clientSocket = clientSocket)
                    liveHandle = handle
                    activeLiveUpstream.getAndSet(handle)?.close()
                    closeActiveDvrUpstreams()
                    relayLiveStream(method, id, handle, clientSocket.getOutputStream())
                }
                "dvr" -> {
                    // Tear down any active live tuner stream before starting DVR playback
                    activeLiveUpstream.getAndSet(null)?.close()
                    val handle = ActiveStreamHandle(clientSocket = clientSocket)
                    dvrHandle = handle
                    activeDvrUpstreams.add(handle)
                    relayDvrStream(method, id, rangeHeader, handle, clientSocket.getOutputStream())
                }
                "growing" -> {
                    activeLiveUpstream.getAndSet(null)?.close()
                    val handle = ActiveStreamHandle(clientSocket = clientSocket)
                    dvrHandle = handle
                    activeDvrUpstreams.add(handle)
                    val spliceOffset = parseQueryLong(queryString, "spliceOffset")?.coerceAtLeast(0L) ?: 0L
                    relayGrowingDvrStream(
                        method = method,
                        dvrId = id,
                        spliceOffset = spliceOffset,
                        rangeHeader = rangeHeader,
                        clientSocket = clientSocket,
                        clientIn = clientIn,
                        handle = handle,
                        clientOut = clientSocket.getOutputStream(),
                    )
                }
                else -> writeHttpError(clientSocket.getOutputStream(), 404, "Not Found")
            }
        } catch (e: HttpHeaderException) {
            writeHttpError(clientSocket.getOutputStream(), e.statusCode, e.message ?: "Bad Request")
        } catch (_: IOException) {
            // Client disconnected or stream aborted
        } finally {
            if (liveHandle != null) {
                activeLiveUpstream.compareAndSet(liveHandle, null)
                liveHandle.close()
            } else if (dvrHandle != null) {
                activeDvrUpstreams.remove(dvrHandle)
                dvrHandle.close()
            } else {
                runCatching { clientSocket.close() }
            }
        }
    }

    private fun resolveEndpoint(): UpstreamEndpoint? {
        val baseUrl = serverBaseUrlProvider()?.trimEnd('/') ?: return null
        if (baseUrl.isEmpty()) return null
        val baseUri = runCatching { URI(baseUrl) }.getOrNull() ?: return null
        val scheme = baseUri.scheme?.lowercase() ?: "http"
        if (scheme != "http" && scheme != "https") return null
        val isHttps = scheme == "https"
        val host = baseUri.host ?: return null
        val port = when {
            baseUri.port > 0 -> baseUri.port
            isHttps -> 443
            else -> 9981
        }
        val basePath = baseUri.rawPath?.trimEnd('/') ?: ""
        return UpstreamEndpoint(isHttps = isHttps, host = host, port = port, basePath = basePath)
    }

    private fun relayLiveStream(
        method: String,
        channelId: Long,
        handle: ActiveStreamHandle,
        clientOut: OutputStream,
    ) {
        val endpoint = resolveEndpoint()
        if (endpoint == null) {
            onLiveOpenFailed(channelId, "No server configured or invalid host", false)
            writeHttpError(clientOut, 503, "No server configured")
            return
        }

        activeTransportMode = "HTTP MPEG-TS (pass)"
        activeUpstreamHost = "${endpoint.host}:${endpoint.port}"
        activeUpstreamStatus = "Connecting"

        val key = TicketCacheKey(isDvr = false, id = channelId)
        val httpMethod = if (method == "HEAD") "HEAD" else "GET"

        var forceRefresh = false
        val openStartNs = System.nanoTime()
        for (attempt in 0..1) {
            if (handle.cancelled.get()) return
            val ticket = try {
                getOrFetchTicket(key, forceRefresh) { ticketProvider(channelId) }
            } catch (e: Exception) {
                val msg = e.message ?: "Failed to obtain stream ticket"
                onLiveOpenFailed(channelId, msg, false)
                writeHttpError(clientOut, 502, msg)
                return
            }
            val ticketDoneNs = System.nanoTime()

            val reqPath = buildUpstreamPath(endpoint.basePath, ticket, appendPassProfile = true)
            val response = try {
                openUpstream(endpoint, httpMethod, reqPath, rangeHeader = null, handle = handle)
            } catch (e: IOException) {
                if (!handle.cancelled.get()) {
                    val isEmpty = e is EOFException ||
                        (e.message?.contains("reset", ignoreCase = true) == true) ||
                        (e.message?.contains("closed", ignoreCase = true) == true)
                    onLiveOpenFailed(channelId, e.message ?: "Upstream connection failed", isEmpty)
                    writeHttpError(clientOut, 503, "Upstream failed")
                }
                return
            }

            if (response == null) {
                // Tvheadend closes TCP with 0 bytes / empty reply when no tuner is free
                if (!handle.cancelled.get()) {
                    onLiveOpenFailed(channelId, "Upstream closed with 0 bytes (empty reply)", true)
                    writeHttpError(clientOut, 503, "Empty upstream reply")
                }
                return
            }

            if (response.statusCode == 401 && attempt == 0) {
                runCatching { response.socket.close() }
                ticketCache.remove(key)
                forceRefresh = true
                continue
            }

            if (response.statusCode !in 200..299) {
                runCatching { response.socket.close() }
                if (!handle.cancelled.get()) {
                    val msg = "Upstream returned HTTP ${response.statusCode}"
                    activeUpstreamStatus = "HTTP ${response.statusCode}"
                    onLiveOpenFailed(channelId, msg, false)
                    writeHttpError(clientOut, response.statusCode.coerceIn(400, 599), msg)
                }
                return
            }

            val headersNs = System.nanoTime()
            onLiveOpened(
                channelId,
                response.statusCode,
                (ticketDoneNs - openStartNs) / 1_000_000L,
                (headersNs - ticketDoneNs) / 1_000_000L,
            )

            activeUpstreamStatus = "HTTP ${response.statusCode}"
            val chunked = isChunkedResponse(response.headers)
            val contentType = sanitizeHeaderValue(response.headers["content-type"], fallback = "video/mp2t")
            val respHeader = "HTTP/1.1 200 OK\r\nContent-Type: $contentType\r\nConnection: close\r\n\r\n"
            clientOut.write(respHeader.toByteArray(StandardCharsets.US_ASCII))
            clientOut.flush()

            if (httpMethod == "HEAD") {
                runCatching { response.socket.close() }
                return
            }

            var totalCopied = 0L
            try {
                totalCopied = if (chunked) {
                    copyChunkedStream(response.input, clientOut, handle)
                } else {
                    copyStream(response.input, clientOut, handle, maxBytes = null)
                }
            } catch (_: IOException) {
                if (totalCopied == 0L && !handle.cancelled.get()) {
                    onLiveOpenFailed(channelId, "Stream closed with 0 bytes", true)
                }
            } finally {
                runCatching { response.socket.close() }
            }
            return
        }
    }

    private fun relayDvrStream(
        method: String,
        dvrId: Long,
        rangeHeader: String?,
        handle: ActiveStreamHandle,
        clientOut: OutputStream,
    ) {
        val endpoint = resolveEndpoint()
        if (endpoint == null) {
            writeHttpError(clientOut, 503, "No server configured")
            return
        }

        activeTransportMode = "HTTP DVR"
        activeUpstreamHost = "${endpoint.host}:${endpoint.port}"
        activeUpstreamStatus = "Connecting"

        val key = TicketCacheKey(isDvr = true, id = dvrId)
        val httpMethod = if (method == "HEAD") "HEAD" else "GET"

        var forceRefresh = false
        for (attempt in 0..1) {
            if (handle.cancelled.get()) return
            val ticket = try {
                getOrFetchTicket(key, forceRefresh) { dvrTicketProvider(dvrId) }
            } catch (e: Exception) {
                writeHttpError(clientOut, 502, e.message ?: "Failed to obtain DVR ticket")
                return
            }

            val reqPath = buildUpstreamPath(endpoint.basePath, ticket, appendPassProfile = false)
            val response = try {
                openUpstream(endpoint, httpMethod, reqPath, rangeHeader = rangeHeader, handle = handle)
            } catch (_: IOException) {
                if (!handle.cancelled.get()) {
                    writeHttpError(clientOut, 503, "Upstream DVR connection failed")
                }
                return
            } ?: run {
                if (!handle.cancelled.get()) {
                    writeHttpError(clientOut, 502, "Empty upstream reply")
                }
                return
            }

            if (response.statusCode == 401 && attempt == 0) {
                runCatching { response.socket.close() }
                ticketCache.remove(key)
                forceRefresh = true
                continue
            }

            if (response.statusCode !in 200..299) {
                runCatching { response.socket.close() }
                if (!handle.cancelled.get()) {
                    activeUpstreamStatus = "HTTP ${response.statusCode}"
                    writeHttpError(
                        clientOut,
                        response.statusCode.coerceIn(400, 599),
                        "Upstream returned HTTP ${response.statusCode}",
                    )
                }
                return
            }

            activeUpstreamStatus = "HTTP ${response.statusCode}"
            val chunked = isChunkedResponse(response.headers)
            val respHeaders = buildString {
                val safeReason = sanitizeHeaderValue(response.statusReason, fallback = "Response", maxLength = 128)
                append("HTTP/1.1 ${response.statusCode} $safeReason\r\n")
                response.headers["content-type"]?.let { append("Content-Type: ${sanitizeHeaderValue(it, "application/octet-stream")}\r\n") }
                if (!chunked) {
                    response.headers["content-length"]?.let { append("Content-Length: ${sanitizeHeaderValue(it, "0")}\r\n") }
                }
                response.headers["content-range"]?.let { append("Content-Range: ${sanitizeHeaderValue(it, "")}\r\n") }
                response.headers["accept-ranges"]?.let { append("Accept-Ranges: ${sanitizeHeaderValue(it, "bytes")}\r\n") }
                append("Connection: close\r\n\r\n")
            }
            clientOut.write(respHeaders.toByteArray(StandardCharsets.US_ASCII))
            clientOut.flush()

            if (httpMethod == "HEAD") {
                runCatching { response.socket.close() }
                return
            }

            val expectedLength = if (chunked) null else response.headers["content-length"]?.toLongOrNull()
            try {
                if (chunked) {
                    copyChunkedStream(response.input, clientOut, handle)
                } else {
                    copyStream(response.input, clientOut, handle, maxBytes = expectedLength)
                }
            } catch (_: IOException) {
                // Client disconnected or upstream ended
            } finally {
                runCatching { response.socket.close() }
            }
            return
        }
    }

    private sealed interface ByteRangeSpec {
        data class FromTo(val start: Long, val endInclusive: Long?) : ByteRangeSpec
        data class Suffix(val suffixLength: Long) : ByteRangeSpec
    }

    private fun parseByteRange(rangeHeader: String?): ByteRangeSpec? {
        val raw = rangeHeader?.trim() ?: return null
        if (!raw.startsWith("bytes=", ignoreCase = true)) return null
        val spec = raw.substring(6).substringBefore(',').trim()
        val dash = spec.indexOf('-')
        if (dash < 0) return null
        val startPart = spec.substring(0, dash).trim()
        val endPart = spec.substring(dash + 1).trim()
        return if (startPart.isEmpty()) {
            val suffix = endPart.toLongOrNull()?.takeIf { it > 0L } ?: return null
            ByteRangeSpec.Suffix(suffix)
        } else {
            val start = startPart.toLongOrNull()?.takeIf { it >= 0L } ?: return null
            val end = if (endPart.isEmpty()) null else endPart.toLongOrNull()?.takeIf { it >= start } ?: return null
            ByteRangeSpec.FromTo(start, end)
        }
    }

    private fun parseQueryLong(query: String, name: String): Long? {
        if (query.isEmpty()) return null
        for (pair in query.split('&')) {
            val eq = pair.indexOf('=')
            if (eq > 0 && pair.substring(0, eq) == name) {
                return pair.substring(eq + 1).toLongOrNull()
            }
        }
        return null
    }

    private fun sniffGrowingContentType(
        initialProbe: ByteArray?,
        file: GrowingDvrFile,
        currentRealSize: Long,
    ): String {
        val probe = when {
            initialProbe != null && initialProbe.size >= 4 -> initialProbe
            currentRealSize >= 4L -> runCatching { runBlocking { file.read(0L, 4) } }.getOrNull()
            else -> null
        } ?: return "application/octet-stream"
        return when {
            MkvEbml.isEbmlMagic(probe) -> "video/x-matroska"
            probe.isNotEmpty() && (probe[0].toInt() and 0xFF) == 0x47 -> "video/mp2t"
            else -> "application/octet-stream"
        }
    }

    private fun relayGrowingDvrStream(
        method: String,
        dvrId: Long,
        spliceOffset: Long,
        rangeHeader: String?,
        clientSocket: Socket,
        clientIn: InputStream,
        handle: ActiveStreamHandle,
        clientOut: OutputStream,
    ) {
        val file = try {
            runBlocking { growingFileOpener(dvrId) }
        } catch (e: Exception) {
            if (!handle.cancelled.get()) {
                writeHttpError(clientOut, 502, e.message ?: "Failed to open growing DVR file")
            }
            return
        }

        val mkvIndex = growingIndexStore?.getOrLoad(dvrId, dvrStartEpochProvider(dvrId))
        val spliceHeader = if (spliceOffset > 0L) mkvIndex?.headerBytesRef() else null
        val useSplice = spliceOffset > 0L && spliceHeader != null && spliceHeader.isNotEmpty()
        val headerLen = if (useSplice) spliceHeader.size.toLong() else 0L

        fun toVirtualSize(realSize: Long): Long = if (useSplice) {
            headerLen + (realSize - spliceOffset).coerceAtLeast(0L)
        } else {
            realSize
        }

        fun toRealOffset(virtualOffset: Long): Long = if (useSplice) {
            spliceOffset + (virtualOffset - headerLen).coerceAtLeast(0L)
        } else {
            virtualOffset
        }

        activeTransportMode = "HTSP VFS (growing)"
        activeUpstreamHost = "HTSP VFS"
        activeUpstreamStatus = "Tail-follow"

        try {
            var currentRealSize = file.initialSize.coerceAtLeast(0L)
            var currentVirtualSize = toVirtualSize(currentRealSize)
            val rangeSpec = parseByteRange(rangeHeader)
            var hasRange = false
            var startVirtualOffset = 0L
            var requestedVirtualEnd: Long? = null
            if (rangeSpec != null) {
                hasRange = true
                when (rangeSpec) {
                    is ByteRangeSpec.FromTo -> {
                        startVirtualOffset = rangeSpec.start
                        requestedVirtualEnd = rangeSpec.endInclusive
                    }
                    is ByteRangeSpec.Suffix -> {
                        startVirtualOffset = (currentVirtualSize - rangeSpec.suffixLength).coerceAtLeast(0L)
                    }
                }
            }

            // When starting at byte 0 of an un-cached stream for GET, prefetch chunk 0 once so we
            // sniff Content-Type, capture the MKV header, and stream the exact same bytes without a
            // duplicate 4-byte probe RPC.
            var prefetchedChunk0: ByteArray? = null
            val cachedHeaderRef = spliceHeader ?: mkvIndex?.headerBytesRef()
            val contentType = when {
                cachedHeaderRef != null -> "video/x-matroska"
                method != "HEAD" && !useSplice && startVirtualOffset == 0L && currentRealSize > 0L -> {
                    val firstMax = if (requestedVirtualEnd != null) {
                        minOf(GROWING_READ_CHUNK_BYTES.toLong(), requestedVirtualEnd + 1L).toInt()
                    } else {
                        GROWING_READ_CHUNK_BYTES
                    }
                    val first = if (firstMax > 0) {
                        runCatching { runBlocking { file.read(0L, firstMax) } }.getOrNull()
                    } else {
                        null
                    }
                    if (first != null && first.isNotEmpty()) {
                        prefetchedChunk0 = first
                    }
                    sniffGrowingContentType(first, file, currentRealSize)
                }
                else -> sniffGrowingContentType(null, file, currentRealSize)
            }

            if (method == "HEAD") {
                if (hasRange && startVirtualOffset >= currentVirtualSize && !isDvrRecordingProvider(dvrId)) {
                    val headers = "HTTP/1.1 416 Range Not Satisfiable\r\nContent-Range: bytes */$currentVirtualSize\r\nConnection: close\r\n\r\n"
                    clientOut.write(headers.toByteArray(StandardCharsets.US_ASCII))
                    clientOut.flush()
                    return
                }
                val headers = buildString {
                    if (hasRange && currentVirtualSize > 0L && startVirtualOffset < currentVirtualSize) {
                        val maxAvailableEnd = currentVirtualSize - 1L
                        val headerEnd = minOf(requestedVirtualEnd ?: maxAvailableEnd, maxAvailableEnd)
                        append("HTTP/1.1 206 Partial Content\r\n")
                        append("Content-Range: bytes $startVirtualOffset-$headerEnd/*\r\n")
                    } else {
                        append("HTTP/1.1 200 OK\r\n")
                    }
                    append("Content-Type: $contentType\r\n")
                    append("Accept-Ranges: bytes\r\n")
                    append("Connection: close\r\n\r\n")
                }
                clientOut.write(headers.toByteArray(StandardCharsets.US_ASCII))
                clientOut.flush()
                return
            }

            if (hasRange && startVirtualOffset >= currentVirtualSize) {
                while (!handle.cancelled.get()) {
                    val stillRecording = isDvrRecordingProvider(dvrId)
                    currentRealSize = runBlocking { file.statSize() }.coerceAtLeast(0L)
                    currentVirtualSize = toVirtualSize(currentRealSize)
                    if (currentVirtualSize > startVirtualOffset) break
                    if (!stillRecording) {
                        val headers = "HTTP/1.1 416 Range Not Satisfiable\r\nContent-Range: bytes */$currentVirtualSize\r\nConnection: close\r\n\r\n"
                        clientOut.write(headers.toByteArray(StandardCharsets.US_ASCII))
                        clientOut.flush()
                        return
                    }
                    if (!waitForPollOrDisconnect(clientSocket, clientIn, growingPollIntervalMs, handle)) {
                        return
                    }
                }
            }

            if (handle.cancelled.get()) return

            val respHeaders = buildString {
                if (hasRange) {
                    val headerEnd = if (requestedVirtualEnd != null) {
                        minOf(requestedVirtualEnd, (currentVirtualSize - 1L).coerceAtLeast(startVirtualOffset))
                    } else {
                        (currentVirtualSize - 1L).coerceAtLeast(startVirtualOffset)
                    }
                    append("HTTP/1.1 206 Partial Content\r\n")
                    append("Content-Range: bytes $startVirtualOffset-$headerEnd/*\r\n")
                } else {
                    append("HTTP/1.1 200 OK\r\n")
                }
                append("Content-Type: $contentType\r\n")
                append("Accept-Ranges: bytes\r\n")
                append("Transfer-Encoding: chunked\r\n")
                append("Connection: close\r\n\r\n")
            }
            clientOut.write(respHeaders.toByteArray(StandardCharsets.US_ASCII))
            clientOut.flush()

            var virtualOffset = startVirtualOffset
            // If splicing, emit any requested slice of the cached MKV header first.
            if (useSplice && virtualOffset < headerLen) {
                val endIdx = if (requestedVirtualEnd != null) {
                    minOf(requestedVirtualEnd + 1L, headerLen).toInt()
                } else {
                    headerLen.toInt()
                }
                val startIdx = virtualOffset.toInt()
                if (endIdx > startIdx) {
                    val headerSlice = if (startIdx == 0 && endIdx == spliceHeader.size) {
                        spliceHeader
                    } else {
                        spliceHeader.copyOfRange(startIdx, endIdx)
                    }
                    writeHttpChunk(clientOut, headerSlice)
                    activeStreamBytes.addAndGet(headerSlice.size.toLong())
                    virtualOffset += headerSlice.size
                }
            }

            var realOffset = toRealOffset(virtualOffset)
            val requestedRealEnd: Long? = requestedVirtualEnd?.let { vEnd ->
                if (useSplice) {
                    if (vEnd < headerLen) realOffset - 1L else spliceOffset + (vEnd - headerLen)
                } else {
                    vEnd
                }
            }
            var knownRealSize = currentRealSize
            var effectiveChunkSize = GROWING_READ_CHUNK_BYTES
            var clientDisconnected = false
            // Capture the opening MKV header (0..firstClusterOffset) or mark NON_MKV once, then
            // drop the capturer so ongoing streaming has zero per-chunk CPU/GC overhead.
            var headerCapturer = if (
                mkvIndex != null &&
                !mkvIndex.hasHeader &&
                mkvIndex.containerKind != GrowingMkvIndex.ContainerKind.NON_MKV &&
                realOffset == 0L
            ) {
                MkvHeaderCapturer(mkvIndex)
            } else {
                null
            }

            if (prefetchedChunk0 != null && !handle.cancelled.get()) {
                writeHttpChunk(clientOut, prefetchedChunk0)
                activeStreamBytes.addAndGet(prefetchedChunk0.size.toLong())
                if (headerCapturer != null) {
                    headerCapturer.onChunk(0L, prefetchedChunk0)
                    if (headerCapturer.isDone) headerCapturer = null
                }
                realOffset += prefetchedChunk0.size
                if (realOffset > knownRealSize) {
                    knownRealSize = realOffset
                }
                val firstRequested = if (requestedRealEnd != null) {
                    minOf(GROWING_READ_CHUNK_BYTES.toLong(), requestedRealEnd + 1L).toInt()
                } else {
                    GROWING_READ_CHUNK_BYTES
                }
                if (prefetchedChunk0.size < firstRequested &&
                    firstRequested <= currentRealSize &&
                    prefetchedChunk0.size >= GROWING_MIN_CHUNK_BYTES
                ) {
                    effectiveChunkSize = prefetchedChunk0.size
                }
            }

            data class InFlightRead(
                val startOffset: Long,
                val requested: Int,
                val deferred: Deferred<ByteArray>,
            )

            runBlocking {
                val inFlight = ArrayDeque<InFlightRead>(GROWING_PIPELINE_DEPTH)
                var nextDispatchOffset = realOffset

                fun cancelInFlight() {
                    while (inFlight.isNotEmpty()) {
                        inFlight.removeFirst().deferred.cancel()
                    }
                    nextDispatchOffset = realOffset
                }

                try {
                    while (!handle.cancelled.get()) {
                        if (requestedRealEnd != null && realOffset > requestedRealEnd) break

                        // Pipeline concurrent HTSP fileRead calls while behind the known write head
                        // so linear cluster scans saturate network bandwidth instead of stalling on RTT.
                        while (!handle.cancelled.get() && inFlight.size < GROWING_PIPELINE_DEPTH) {
                            if (requestedRealEnd != null && nextDispatchOffset > requestedRealEnd) break
                            val remaining = if (requestedRealEnd != null) {
                                (requestedRealEnd - nextDispatchOffset + 1L)
                            } else {
                                Long.MAX_VALUE
                            }
                            val availableBehindHead = knownRealSize - nextDispatchOffset
                            if (inFlight.isNotEmpty() && availableBehindHead <= 0L) break

                            val toRead = if (availableBehindHead > 0L) {
                                minOf(effectiveChunkSize.toLong(), remaining, availableBehindHead).toInt()
                            } else {
                                minOf(effectiveChunkSize.toLong(), remaining).toInt()
                            }
                            if (toRead <= 0) break

                            val readOffset = nextDispatchOffset
                            val deferred = async(Dispatchers.IO) { file.read(readOffset, toRead) }
                            inFlight.addLast(InFlightRead(readOffset, toRead, deferred))
                            nextDispatchOffset += toRead
                        }

                        if (inFlight.isEmpty()) break
                        val head = inFlight.removeFirst()
                        val chunk = head.deferred.await()
                        if (chunk.isNotEmpty()) {
                            writeHttpChunk(clientOut, chunk)
                            activeStreamBytes.addAndGet(chunk.size.toLong())
                            if (headerCapturer != null) {
                                headerCapturer.onChunk(realOffset, chunk)
                                if (headerCapturer.isDone) headerCapturer = null
                            }
                            realOffset += chunk.size
                            if (realOffset > knownRealSize) {
                                knownRealSize = realOffset
                            }
                            if (chunk.size < head.requested) {
                                cancelInFlight()
                                if (head.startOffset + head.requested <= knownRealSize &&
                                    chunk.size >= GROWING_MIN_CHUNK_BYTES
                                ) {
                                    effectiveChunkSize = chunk.size
                                }
                            }
                            continue
                        }

                        cancelInFlight()
                        val stillRecording = isDvrRecordingProvider(dvrId)
                        val latestSize = file.statSize().coerceAtLeast(0L)
                        if (latestSize > knownRealSize) {
                            knownRealSize = latestSize
                        }
                        if (latestSize > realOffset) {
                            continue
                        }
                        if (!stillRecording) {
                            break
                        }
                        if (!waitForPollOrDisconnect(clientSocket, clientIn, growingPollIntervalMs, handle)) {
                            clientDisconnected = true
                            return@runBlocking
                        }
                    }
                } finally {
                    cancelInFlight()
                }
            }

            if (!clientDisconnected && !handle.cancelled.get()) {
                clientOut.write(FINAL_CHUNK_BYTES)
                clientOut.flush()
            }
        } catch (_: IOException) {
            // Client disconnected or VFS read aborted
        } finally {
            runCatching { file.close() }
        }
    }

    private fun waitForPollOrDisconnect(
        clientSocket: Socket,
        clientIn: InputStream,
        pollMs: Long,
        handle: ActiveStreamHandle,
    ): Boolean {
        if (handle.cancelled.get() || clientSocket.isClosed) return false
        val prevTimeout = runCatching { clientSocket.soTimeout }.getOrDefault(SOCKET_READ_TIMEOUT_MS)
        return try {
            clientSocket.soTimeout = pollMs.toInt().coerceAtLeast(10)
            clientIn.read()
            false
        } catch (_: SocketTimeoutException) {
            !handle.cancelled.get() && !clientSocket.isClosed
        } catch (_: IOException) {
            false
        } finally {
            runCatching {
                if (!clientSocket.isClosed) {
                    clientSocket.soTimeout = prevTimeout
                }
            }
        }
    }

    private fun writeHttpChunk(out: OutputStream, bytes: ByteArray) {
        val header = "${bytes.size.toString(16)}\r\n".toByteArray(StandardCharsets.US_ASCII)
        out.write(header)
        out.write(bytes)
        out.write(CRLF_BYTES)
        out.flush()
    }

    private fun openUpstream(
        endpoint: UpstreamEndpoint,
        httpMethod: String,
        reqPath: String,
        rangeHeader: String?,
        handle: ActiveStreamHandle,
    ): UpstreamResponse? {
        val tcpSock = Socket()
        handle.upstreamSocket.set(tcpSock)
        if (handle.cancelled.get()) {
            handle.upstreamSocket.compareAndSet(tcpSock, null)
            runCatching { tcpSock.close() }
            return null
        }
        var activeSock: Socket = tcpSock
        return try {
            tcpSock.soTimeout = SOCKET_READ_TIMEOUT_MS
            runCatching { tcpSock.tcpNoDelay = true }
            val connectHost = endpoint.host.removePrefix("[").removeSuffix("]")
            tcpSock.connect(InetSocketAddress(connectHost, endpoint.port), UPSTREAM_CONNECT_TIMEOUT_MS)

            if (endpoint.isHttps) {
                val sslSock = sslSocketFactoryProvider().createSocket(
                    tcpSock,
                    connectHost,
                    endpoint.port,
                    true,
                ) as SSLSocket
                activeSock = sslSock
                sslSock.sslParameters = sslSock.sslParameters.apply {
                    endpointIdentificationAlgorithm = "HTTPS"
                }
                sslSock.soTimeout = SOCKET_READ_TIMEOUT_MS
                handle.upstreamSocket.set(sslSock)
                if (handle.cancelled.get()) {
                    handle.upstreamSocket.compareAndSet(sslSock, null)
                    runCatching { sslSock.close() }
                    return null
                }
                sslSock.startHandshake()
            }

            val reqBytes = buildString {
                val safePath = sanitizeHeaderValue(reqPath, fallback = "/")
                append("$httpMethod $safePath HTTP/1.1\r\n")
                append("Host: ${endpoint.host}:${endpoint.port}\r\n")
                if (!rangeHeader.isNullOrBlank()) {
                    append("Range: ${sanitizeHeaderValue(rangeHeader, fallback = "")}\r\n")
                }
                append("Connection: close\r\n")
                append("Accept: */*\r\n")
                append("\r\n")
            }.toByteArray(StandardCharsets.US_ASCII)

            activeSock.getOutputStream().apply {
                write(reqBytes)
                flush()
            }

            val upstreamIn = BufferedInputStream(activeSock.getInputStream(), STREAM_BUFFER_BYTES)
            val statusLine = readHeaderLine(upstreamIn)
            if (statusLine == null) {
                runCatching { activeSock.close() }
                return null
            }

            val statusCode = parseStatusCode(statusLine)
            val statusReason = parseStatusReason(statusLine, statusCode)
            val headers = LinkedHashMap<String, String>()
            var headerCount = 0
            while (true) {
                val headerLine = readHeaderLine(upstreamIn) ?: break
                if (headerLine.isEmpty()) break
                if (++headerCount > MAX_HEADER_COUNT) {
                    throw IOException("Upstream returned too many HTTP headers")
                }
                val colon = headerLine.indexOf(':')
                if (colon > 0) {
                    val name = headerLine.substring(0, colon).trim().lowercase()
                    val value = headerLine.substring(colon + 1).trim()
                    headers[name] = if (name == "transfer-encoding" && headers.containsKey(name)) {
                        "${headers[name]}, $value"
                    } else {
                        value
                    }
                }
            }
            UpstreamResponse(
                socket = activeSock,
                input = upstreamIn,
                statusCode = statusCode,
                statusReason = statusReason,
                headers = headers,
            )
        } catch (e: IOException) {
            runCatching { activeSock.close() }
            runCatching { tcpSock.close() }
            throw e
        }
    }

    private fun isChunkedResponse(headers: Map<String, String>): Boolean =
        headers["transfer-encoding"]
            ?.split(',')
            ?.any { it.trim().equals("chunked", ignoreCase = true) } == true

    private fun copyChunkedStream(
        input: InputStream,
        output: OutputStream,
        handle: ActiveStreamHandle,
    ): Long {
        val buffer = ByteArray(STREAM_BUFFER_BYTES)
        var totalCopied = 0L
        while (!handle.cancelled.get()) {
            val sizeLine = readHeaderLine(input) ?: break
            val sizeToken = sizeLine.substringBefore(';').trim()
            if (sizeToken.isEmpty()) continue
            val chunkSize = sizeToken.toLongOrNull(16)
                ?: throw IOException("Invalid chunked transfer size: $sizeToken")
            if (chunkSize < 0L) throw IOException("Negative chunk size: $chunkSize")
            if (chunkSize == 0L) {
                var trailerCount = 0
                while (true) {
                    val trailer = readHeaderLine(input) ?: break
                    if (trailer.isEmpty()) break
                    if (++trailerCount > MAX_HEADER_COUNT) {
                        throw IOException("Too many chunked trailers")
                    }
                }
                break
            }
            var remaining = chunkSize
            while (remaining > 0L && !handle.cancelled.get()) {
                val toRead = minOf(buffer.size.toLong(), remaining).toInt()
                val read = input.read(buffer, 0, toRead)
                if (read < 0) throw EOFException("Unexpected EOF inside HTTP chunk")
                if (read > 0) {
                    totalCopied += read
                    activeStreamBytes.addAndGet(read.toLong())
                    output.write(buffer, 0, read)
                    remaining -= read
                }
            }
            output.flush()
            if (!handle.cancelled.get()) {
                consumeChunkTerminator(input)
            }
        }
        return totalCopied
    }

    private fun consumeChunkTerminator(input: InputStream) {
        val first = input.read()
        if (first == '\r'.code) {
            val second = input.read()
            if (second != '\n'.code && second >= 0) {
                throw IOException("Malformed chunk terminator")
            }
        } else if (first != '\n'.code && first >= 0) {
            throw IOException("Malformed chunk terminator")
        }
    }

    private fun copyStream(
        input: InputStream,
        output: OutputStream,
        handle: ActiveStreamHandle,
        maxBytes: Long?,
    ): Long {
        val buffer = ByteArray(STREAM_BUFFER_BYTES)
        var totalCopied = 0L
        while (!handle.cancelled.get()) {
            val toRead = if (maxBytes != null) {
                val remaining = maxBytes - totalCopied
                if (remaining <= 0L) break
                minOf(buffer.size.toLong(), remaining).toInt()
            } else {
                buffer.size
            }
            val read = input.read(buffer, 0, toRead)
            if (read < 0) break
            if (read > 0) {
                totalCopied += read
                activeStreamBytes.addAndGet(read.toLong())
                output.write(buffer, 0, read)
                output.flush()
            }
        }
        return totalCopied
    }

    private fun readHeaderLine(input: InputStream): String? {
        val out = ByteArrayOutputStream(128)
        var b = input.read()
        if (b < 0) return null
        while (b >= 0) {
            if (b == '\n'.code) break
            if (b != '\r'.code) {
                if (out.size() >= MAX_HEADER_LINE_BYTES) {
                    throw HttpHeaderException(431, "HTTP header line exceeds limit")
                }
                out.write(b)
            }
            b = input.read()
        }
        return String(out.toByteArray(), StandardCharsets.US_ASCII)
    }

    private fun parseStatusCode(statusLine: String): Int {
        val parts = statusLine.split(' ')
        return if (parts.size >= 2) parts[1].toIntOrNull() ?: 502 else 502
    }

    private fun parseStatusReason(statusLine: String, statusCode: Int): String {
        val parts = statusLine.split(' ', limit = 3)
        return if (parts.size >= 3 && parts[2].isNotBlank()) parts[2].trim() else when (statusCode) {
            200 -> "OK"
            206 -> "Partial Content"
            401 -> "Unauthorized"
            404 -> "Not Found"
            416 -> "Range Not Satisfiable"
            else -> "Response"
        }
    }

    private fun getOrFetchTicket(
        key: TicketCacheKey,
        forceRefresh: Boolean,
        fetcher: suspend () -> StreamTicket,
    ): StreamTicket {
        val now = nowMsProvider()
        if (!forceRefresh) {
            val cached = ticketCache[key]
            if (cached != null && (now - cached.fetchedAtMs) < ticketTtlMs) {
                return cached.ticket
            }
        }
        val fresh = runBlocking { fetcher() }
        ticketCache[key] = CachedTicket(ticket = fresh, fetchedAtMs = now)
        return fresh
    }

    private fun buildUpstreamPath(
        basePath: String,
        ticket: StreamTicket,
        appendPassProfile: Boolean,
    ): String {
        val normalizedPath = if (ticket.path.startsWith('/')) ticket.path else "/${ticket.path}"
        val sep = if ('?' in normalizedPath) '&' else '?'
        return if (appendPassProfile) {
            "$basePath$normalizedPath${sep}ticket=${ticket.ticket}&profile=pass"
        } else {
            "$basePath$normalizedPath${sep}ticket=${ticket.ticket}"
        }
    }

    private fun writeHttpError(out: OutputStream, code: Int, message: String) {
        val safeReason = sanitizeHeaderValue(message, fallback = "Error", maxLength = 128)
        val body = message.toByteArray(StandardCharsets.UTF_8)
        val headers = "HTTP/1.1 $code $safeReason\r\nContent-Type: text/plain\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n"
        runCatching {
            out.write(headers.toByteArray(StandardCharsets.US_ASCII))
            out.write(body)
            out.flush()
        }
    }

    private fun sanitizeHeaderValue(
        raw: String?,
        fallback: String,
        maxLength: Int = Int.MAX_VALUE,
    ): String {
        if (raw.isNullOrEmpty()) return fallback
        val sanitized = buildString(minOf(raw.length, maxLength)) {
            for (ch in raw) {
                if (length >= maxLength) break
                val code = ch.code
                if (code in 0x20..0x7E) {
                    append(ch)
                } else if (ch == '\r' || ch == '\n' || ch == '\t') {
                    append(' ')
                }
            }
        }.trim()
        return sanitized.ifEmpty { fallback }
    }

    companion object {
        const val DEFAULT_TICKET_TTL_MS: Long = 240_000L
        const val DEFAULT_GROWING_POLL_INTERVAL_MS: Long = 500L
        internal const val MAX_HEADER_LINE_BYTES: Int = 8_192
        internal const val MAX_HEADER_COUNT: Int = 64
        private const val SOCKET_READ_TIMEOUT_MS: Int = 15_000
        private const val UPSTREAM_CONNECT_TIMEOUT_MS: Int = 5_000
        private const val CLIENT_HEADER_BUFFER_BYTES: Int = 8_192
        private const val STREAM_BUFFER_BYTES: Int = 32_768
        private const val GROWING_READ_CHUNK_BYTES: Int = 65_536
        private const val GROWING_MIN_CHUNK_BYTES: Int = 16_384
        private const val GROWING_PIPELINE_DEPTH: Int = 2
        private val CRLF_BYTES = "\r\n".toByteArray(StandardCharsets.US_ASCII)
        private val FINAL_CHUNK_BYTES = "0\r\n\r\n".toByteArray(StandardCharsets.US_ASCII)
    }
}
