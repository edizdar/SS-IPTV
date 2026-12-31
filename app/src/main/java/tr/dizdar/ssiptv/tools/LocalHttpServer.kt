package tr.dizdar.ssiptv.tools

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket

/**
 * Lightweight local HTTP server on port 8977 (matching original CommunicationService)
 * and serving `/local.m3u` for user-loaded local IPTV playlists.
 */
class LocalHttpServer(
    private val port: Int = 8977,
    private val localM3uProvider: (() -> String?)? = null,
    private val onMessage: (String) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var acceptJob: Job? = null
    private var serverSocket: ServerSocket? = null

    fun start() {
        if (acceptJob?.isActive == true) return
        acceptJob = scope.launch {
            runCatching {
                val socket = ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 16)
                }
                serverSocket = socket
                while (isActive && !socket.isClosed) {
                    val client = runCatching { socket.accept() }.getOrNull() ?: break
                    launch { handleClient(client) }
                }
            }
        }
    }

    private fun readLineAscii(input: InputStream): String? {
        val out = ByteArrayOutputStream(128)
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (out.size() == 0) null else out.toString("US-ASCII")
            }
            if (b == '\n'.code) break
            if (b != '\r'.code) {
                if (out.size() >= 8192) break
                out.write(b)
            }
        }
        return out.toString("US-ASCII")
    }

    private fun handleClient(client: Socket) {
        runCatching {
            client.use { sock ->
                sock.soTimeout = 3000
                val input = sock.getInputStream()
                val requestLine = readLineAscii(input) ?: return
                var contentLength = 0
                while (true) {
                    val header = readLineAscii(input) ?: break
                    if (header.isEmpty()) break
                    if (header.startsWith("Content-Length:", ignoreCase = true)) {
                        contentLength = header.substringAfter(":").trim().toIntOrNull() ?: 0
                    }
                }

                val parts = requestLine.split(" ")
                val method = parts.getOrNull(0).orEmpty()
                val path = parts.getOrNull(1).orEmpty().substringBefore("?")

                if (method.equals("GET", ignoreCase = true) && path == "/local.m3u") {
                    val m3uText = localM3uProvider?.invoke()
                    if (m3uText.isNullOrBlank()) {
                        writeResponse(sock, "404 Not Found", "text/plain; charset=utf-8", "No local playlist loaded".toByteArray(Charsets.UTF_8))
                    } else {
                        writeResponse(sock, "200 OK", "audio/x-mpegurl; charset=utf-8", m3uText.toByteArray(Charsets.UTF_8))
                    }
                    return
                }

                val body = if (contentLength in 1..65536) {
                    val buf = ByteArray(contentLength)
                    var read = 0
                    while (read < contentLength) {
                        val n = input.read(buf, read, contentLength - read)
                        if (n <= 0) break
                        read += n
                    }
                    String(buf, 0, read, Charsets.UTF_8)
                } else {
                    ""
                }

                val payload = body.ifBlank { requestLine }
                if (payload.isNotBlank()) {
                    onMessage(payload)
                }

                val jsonBytes = """{"success":true,"result":"ok"}""".toByteArray(Charsets.UTF_8)
                writeResponse(sock, "200 OK", "application/json", jsonBytes)
            }
        }
    }

    private fun writeResponse(sock: Socket, status: String, contentType: String, bodyBytes: ByteArray) {
        val headers = buildString {
            append("HTTP/1.1 $status\r\n")
            append("Content-Type: $contentType\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Content-Length: ${bodyBytes.size}\r\n")
            append("Connection: close\r\n\r\n")
        }
        val out = sock.getOutputStream()
        out.write(headers.toByteArray(Charsets.US_ASCII))
        out.write(bodyBytes)
        out.flush()
    }

    fun stop() {
        runCatching { serverSocket?.close() }
        serverSocket = null
        acceptJob?.cancel()
        acceptJob = null
        scope.cancel()
    }
}
