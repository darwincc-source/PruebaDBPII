package com.tuapp.chatapp.network

import android.util.Log
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import okhttp3.*
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class MensajeWebSocket(
    val id: String,
    val texto: String,
    val remitente: String,
    val timestamp: Long
)

class WebSocketManager {
    private val TAG = "WebSocketManager"
    private var webSocket: WebSocket? = null

    private val client = OkHttpClient.Builder()
        .pingInterval(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    private val _mensajes = MutableSharedFlow<MensajeWebSocket>(replay = 0)
    val mensajes: SharedFlow<MensajeWebSocket> = _mensajes.asSharedFlow()

    private val _estadoConexion = MutableSharedFlow<Boolean>(replay = 1)
    val estadoConexion: SharedFlow<Boolean> = _estadoConexion.asSharedFlow()

    fun conectar(usuarioId: String) {
        if (webSocket != null) {
            Log.d(TAG, "⚠️ WebSocket ya conectado")
            return
        }

        // ⚠️ CAMBIA ESTA URL POR LA DE TU SERVIDOR REAL
        val url = "wss://echo.websocket.org"

        val request = Request.Builder()
            .url(url)
            .build()

        val listener = object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                super.onOpen(webSocket, response)
                Log.d(TAG, "✅ WebSocket conectado")
                _estadoConexion.tryEmit(true)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                super.onMessage(webSocket, text)
                Log.d(TAG, "📩 Mensaje recibido: $text")
                try {
                    val json = JSONObject(text)
                    val mensaje = MensajeWebSocket(
                        id = System.currentTimeMillis().toString(),
                        texto = json.optString("texto", json.optString("mensaje", text)),
                        remitente = json.optString("remitente", "Servidor"),
                        timestamp = System.currentTimeMillis()
                    )
                    _mensajes.tryEmit(mensaje)
                } catch (e: Exception) {
                    Log.e(TAG, "Error al parsear mensaje", e)
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                super.onFailure(webSocket, t, response)
                Log.e(TAG, "❌ Error en WebSocket", t)
                _estadoConexion.tryEmit(false)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                super.onClosed(webSocket, code, reason)
                Log.d(TAG, "🔒 WebSocket cerrado: $reason")
                _estadoConexion.tryEmit(false)
                this@WebSocketManager.webSocket = null
            }
        }

        webSocket = client.newWebSocket(request, listener)
    }

    fun enviarMensaje(texto: String) {
        if (webSocket == null) {
            Log.e(TAG, "❌ WebSocket no conectado")
            return
        }

        val json = JSONObject().apply {
            put("tipo", "mensaje")
            put("texto", texto)
            put("timestamp", System.currentTimeMillis())
        }

        webSocket?.send(json.toString())
        Log.d(TAG, "📤 Mensaje enviado: $texto")
    }

    fun desconectar() {
        webSocket?.close(1000, "Cerrando conexión")
        webSocket = null
        Log.d(TAG, "🔌 WebSocket desconectado")
    }
}