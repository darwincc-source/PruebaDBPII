package com.tuapp.chatapp

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tuapp.chatapp.network.WebSocketManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class MensajeUI(
    val id: String,
    val texto: String,
    val remitente: String,
    val timestamp: Long,
    val esMio: Boolean
)

class ChatViewModel(application: Application) : AndroidViewModel(application) {
    private val webSocketManager = WebSocketManager()

    private val _mensajes = MutableStateFlow<List<MensajeUI>>(emptyList())
    val mensajes: StateFlow<List<MensajeUI>> = _mensajes.asStateFlow()

    private val _textoMensaje = MutableStateFlow("")
    val textoMensaje: StateFlow<String> = _textoMensaje.asStateFlow()

    private val _estaConectado = MutableStateFlow(false)
    val estaConectado: StateFlow<Boolean> = _estaConectado.asStateFlow()

    init {
        // Conectar WebSocket
        webSocketManager.conectar("usuario_123")

        // Escuchar mensajes del WebSocket
        viewModelScope.launch {
            webSocketManager.mensajes.collect { mensajeWebSocket ->
                val mensajeUI = MensajeUI(
                    id = mensajeWebSocket.id,
                    texto = mensajeWebSocket.texto,
                    remitente = mensajeWebSocket.remitente,
                    timestamp = mensajeWebSocket.timestamp,
                    esMio = false
                )
                val listaActual = _mensajes.value.toMutableList()
                listaActual.add(mensajeUI)
                _mensajes.value = listaActual
            }
        }

        // Escuchar estado de conexión
        viewModelScope.launch {
            webSocketManager.estadoConexion.collect { conectado ->
                _estaConectado.value = conectado
            }
        }
    }

    fun actualizarTextoMensaje(texto: String) {
        _textoMensaje.value = texto
    }

    fun enviarMensaje() {
        val texto = _textoMensaje.value.trim()
        if (texto.isEmpty()) return

        // Mensaje local (se muestra inmediato)
        val mensajeLocal = MensajeUI(
            id = System.currentTimeMillis().toString(),
            texto = texto,
            remitente = "yo",
            timestamp = System.currentTimeMillis(),
            esMio = true
        )

        val listaActual = _mensajes.value.toMutableList()
        listaActual.add(mensajeLocal)
        _mensajes.value = listaActual

        // Enviar por WebSocket
        webSocketManager.enviarMensaje(texto)

        // Limpiar campo
        _textoMensaje.value = ""
    }

    override fun onCleared() {
        super.onCleared()
        webSocketManager.desconectar()
    }
}