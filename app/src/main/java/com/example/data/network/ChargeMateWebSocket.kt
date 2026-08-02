package com.example.data.network

import com.example.data.model.chargemate.WsMeterUpdate
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.Request
import okhttp3.WebSocket
import okhttp3.WebSocketListener

class ChargeMateWebSocket {
    fun connect(bookingId: String, token: String): Flow<WsMeterUpdate> = callbackFlow {
        val url = NetworkClient.getWebSocketUrl(bookingId, token)
        val request = Request.Builder().url(url).build()
        val moshi = NetworkClient.moshi
        val adapter = moshi.adapter(WsMeterUpdate::class.java)

        val listener = object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val update = adapter.fromJson(text)
                    if (update != null) {
                        trySend(update)
                    }
                } catch (e: Exception) {
                    android.util.Log.e("ChargeMateWebSocket", "Error parsing WS message", e)
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: okhttp3.Response?) {
                android.util.Log.e("ChargeMateWebSocket", "WebSocket failure", t)
                close(t)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                android.util.Log.d("ChargeMateWebSocket", "WebSocket closed: $code $reason")
                close()
            }
        }

        val webSocket = NetworkClient.okHttpClient.newWebSocket(request, listener)

        awaitClose {
            webSocket.cancel()
        }
    }
}
