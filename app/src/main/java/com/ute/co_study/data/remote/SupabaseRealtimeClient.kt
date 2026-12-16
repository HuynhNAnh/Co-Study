package com.ute.co_study.data.remote

import com.google.gson.JsonParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.min

/**
 * Kết nối Supabase Realtime (Phoenix Channels v1 over WebSocket) bằng OkHttp thuần
 * để nhận thông báo postgres_changes từ cả 12 bảng public trong < 1 giây.
 */
class SupabaseRealtimeClient(
    private val config: SupabaseConfig,
    private val okHttpClient: OkHttpClient,
    private val scope: CoroutineScope,
    private val onDatabaseChanged: () -> Unit,
    private val onConnectionChanged: (Boolean) -> Unit
) {

    private val started = AtomicBoolean(false)
    private val refCounter = AtomicInteger(1)

    @Volatile
    private var webSocket: WebSocket? = null
    private var heartbeatJob: Job? = null
    private var reconnectJob: Job? = null
    private var retryAttempt: Int = 0

    fun start() {
        if (!config.isConfigured) return
        if (!started.compareAndSet(false, true)) return
        retryAttempt = 0
        connectInternal()
    }

    fun stop() {
        if (!started.compareAndSet(true, false)) return
        reconnectJob?.cancel()
        reconnectJob = null
        heartbeatJob?.cancel()
        heartbeatJob = null
        webSocket?.close(1000, "App backgrounded")
        webSocket = null
        onConnectionChanged(false)
    }

    private fun connectInternal() {
        if (!started.get()) return
        webSocket?.cancel()
        val request = Request.Builder()
            .url(config.realtimeWebSocketUrl)
            .build()

        webSocket = okHttpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                retryAttempt = 0
                val joinRef = refCounter.getAndIncrement()
                val joinPayload = """
                    {
                      "topic": "realtime:public",
                      "event": "phx_join",
                      "payload": {
                        "config": {
                          "broadcast": { "self": false },
                          "presence": { "key": "" },
                          "postgres_changes": [
                            { "event": "*", "schema": "public" }
                          ]
                        }
                      },
                      "ref": "$joinRef"
                    }
                """.trimIndent()
                webSocket.send(joinPayload)
                startHeartbeat(webSocket)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching {
                    val root = JsonParser.parseString(text).asJsonObject
                    val event = root.get("event")?.asString.orEmpty()
                    when (event) {
                        "phx_reply" -> {
                            val status = root.getAsJsonObject("payload")?.get("status")?.asString
                            val topic = root.get("topic")?.asString
                            if (topic == "realtime:public" && status == "ok") {
                                onConnectionChanged(true)
                            }
                        }
                        "postgres_changes" -> {
                            onDatabaseChanged()
                        }
                        "phx_error", "phx_close" -> {
                            onConnectionChanged(false)
                        }
                    }
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                onConnectionChanged(false)
                heartbeatJob?.cancel()
                if (started.get()) {
                    scheduleReconnect()
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                onConnectionChanged(false)
                heartbeatJob?.cancel()
                if (started.get()) {
                    scheduleReconnect()
                }
            }
        })
    }

    private fun startHeartbeat(socket: WebSocket) {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (isActive && started.get()) {
                delay(HEARTBEAT_INTERVAL_MS)
                val ref = refCounter.getAndIncrement()
                val ok = socket.send("""{"topic":"phoenix","event":"heartbeat","payload":{},"ref":"$ref"}""")
                if (!ok) {
                    scheduleReconnect()
                    break
                }
            }
        }
    }

    private fun scheduleReconnect() {
        if (!started.get()) return
        if (reconnectJob?.isActive == true) return
        val delayMs = min(MAX_RETRY_DELAY_MS, BASE_RETRY_DELAY_MS * (1L shl min(retryAttempt, 4)))
        retryAttempt++
        reconnectJob = scope.launch {
            delay(delayMs)
            if (started.get()) {
                connectInternal()
            }
        }
    }

    companion object {
        private const val HEARTBEAT_INTERVAL_MS = 25_000L
        private const val BASE_RETRY_DELAY_MS = 2_000L
        private const val MAX_RETRY_DELAY_MS = 30_000L
    }
}
