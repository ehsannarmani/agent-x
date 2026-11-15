package io.github.ehsannarmani.agentx.core.linux.browser

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

object LinuxBrowserBridge {

    private const val DEFAULT_PORT = 45454
    private const val QUEUE_FILENAME = ".agentx_open_url"
    private const val PORT_FILENAME = ".agentx_browser_port"

    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private var fileWatcherJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO)
    private var appContext: Context? = null
    private var activePort: Int = DEFAULT_PORT
    private var lastOpenedUrl: String? = null
    private var lastOpenedTimestamp: Long = 0L

    @Synchronized
    fun start(context: Context, tempDir: File? = null): Int {
        appContext = context.applicationContext
        val ctx = appContext!!

        if (serverSocket == null || serverSocket!!.isClosed) {
            // 1. Start TCP loopback server
            try {
                val socket = try {
                    ServerSocket(DEFAULT_PORT, 10, InetAddress.getByName("127.0.0.1"))
                } catch (_: Throwable) {
                    ServerSocket(0, 10, InetAddress.getByName("127.0.0.1"))
                }
                serverSocket = socket
                activePort = socket.localPort

                serverJob = scope.launch {
                    while (isActive && !socket.isClosed) {
                        try {
                            val client = socket.accept()
                            launch {
                                handleTcpClient(ctx, client)
                            }
                        } catch (e: Exception) {
                            if (!socket.isClosed) {
                                Timber.w(e, "Browser bridge accept error")
                            }
                        }
                    }
                }
                Timber.i("LinuxBrowserBridge TCP server running on 127.0.0.1:$activePort")
            } catch (e: Exception) {
                Timber.e(e, "Failed to start LinuxBrowserBridge TCP server")
            }
        }

        if (tempDir != null) {
            setTempDir(tempDir)
        }

        return activePort
    }

    @Synchronized
    fun setTempDir(tempDir: File) {
        val ctx = appContext ?: return
        val shmDir = File(tempDir, "shm").apply { mkdirs() }
        try {
            File(shmDir, PORT_FILENAME).writeText(activePort.toString())
        } catch (e: Exception) {
            Timber.w(e, "Failed to write port file in shm")
        }

        fileWatcherJob?.cancel()
        fileWatcherJob = scope.launch {
            val queueFile = File(shmDir, QUEUE_FILENAME)
            while (isActive) {
                try {
                    if (queueFile.exists() && queueFile.length() > 0) {
                        val content = queueFile.readText().trim()
                        queueFile.delete()
                        content.lines().forEach { line ->
                            val clean = line.trim()
                            if (clean.isNotEmpty()) {
                                openUrl(ctx, clean)
                            }
                        }
                    }
                } catch (e: Exception) {
                    Timber.w(e, "Error reading browser bridge queue file")
                }
                delay(250)
            }
        }
    }

    private fun handleTcpClient(context: Context, client: Socket) {
        try {
            client.soTimeout = 3000
            val reader = BufferedReader(InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8))
            val writer = BufferedWriter(OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8))

            val line = reader.readLine()
            if (line != null) {
                val url = parseUrlFromInput(line)
                if (url != null) {
                    openUrl(context, url)
                    writer.write("HTTP/1.1 200 OK\r\nContent-Type: text/plain\r\nConnection: close\r\n\r\nOK\n")
                } else {
                    writer.write("HTTP/1.1 400 Bad Request\r\nContent-Type: text/plain\r\nConnection: close\r\n\r\nInvalid URL\n")
                }
                writer.flush()
            }
        } catch (e: Exception) {
            Timber.w(e, "Error handling browser bridge TCP connection")
        } finally {
            try {
                client.close()
            } catch (_: Throwable) {}
        }
    }

    private fun parseUrlFromInput(input: String): String? {
        val trimmed = input.trim()
        val raw = if (trimmed.startsWith("GET /") || trimmed.startsWith("POST /")) {
            val path = trimmed.split(" ").getOrNull(1) ?: return null
            val qIndex = path.indexOf('?')
            if (qIndex != -1) {
                val query = path.substring(qIndex + 1)
                val params = query.split("&")
                params.firstOrNull { it.startsWith("url=") }?.substring(4)?.let {
                    runCatching { URLDecoder.decode(it, StandardCharsets.UTF_8.name()) }.getOrNull()
                }
            } else null
        } else if (trimmed.startsWith("OPEN ")) {
            trimmed.substring(5).trim()
        } else if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else null

        val finalUrl = raw?.trim()?.trim('\'', '"')
        return if (finalUrl != null && (finalUrl.startsWith("http://") || finalUrl.startsWith("https://"))) {
            finalUrl
        } else null
    }

    @Synchronized
    fun openUrl(context: Context, rawUrl: String) {
        val cleanUrl = rawUrl.trim().trim('\'', '"')
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            Timber.w("Ignored non-http URL: $cleanUrl")
            return
        }

        // Deduplicate requests for the same URL received within 2 seconds
        val now = System.currentTimeMillis()
        if (cleanUrl == lastOpenedUrl && (now - lastOpenedTimestamp) < 2000) {
            Timber.d("Deduplicated browser open for: $cleanUrl")
            return
        }
        lastOpenedUrl = cleanUrl
        lastOpenedTimestamp = now

        Handler(Looper.getMainLooper()).post {
            try {
                val uri = Uri.parse(cleanUrl)
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                Timber.i("External browser opened for URL: $cleanUrl")
            } catch (e: Exception) {
                Timber.e(e, "Failed to start activity for URL: $cleanUrl")
            }
        }
    }

    @Synchronized
    fun stop() {
        serverJob?.cancel()
        fileWatcherJob?.cancel()
        try {
            serverSocket?.close()
        } catch (_: Throwable) {}
        serverSocket = null
    }
}
