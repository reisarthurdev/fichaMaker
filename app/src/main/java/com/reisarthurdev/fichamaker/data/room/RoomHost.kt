package com.reisarthurdev.fichamaker.data.room

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.util.concurrent.ConcurrentHashMap

/**
 * Lado do mestre: servidor TCP que recebe os jogadores, guarda a última versão de cada ficha
 * e repassa toda mudança para todos os conectados.
 */
internal class RoomHost(private val roomName: String, parentScope: CoroutineScope) {
    private val scope = CoroutineScope(parentScope.coroutineContext + SupervisorJob() + Dispatchers.IO)
    // Porta fixa [ROOM_PORT] para dar pra entrar digitando só o IP; se estiver ocupada, usa uma livre
    // (ela vai nos anúncios, então a descoberta automática continua funcionando).
    private val server: ServerSocket = runCatching {
        ServerSocket().apply {
            reuseAddress = true
            bind(InetSocketAddress(ROOM_PORT))
        }
    }.getOrElse { ServerSocket(0) }
    val port: Int = server.localPort

    /** Último estado conhecido de cada jogador. Quem cai continua aparecendo, marcado como offline. */
    private class Entry(val data: MemberData, val photoBytes: ByteArray?, val lastSeen: Long)

    private val entries = MutableStateFlow<Map<String, Entry>>(emptyMap())
    private val connections = ConcurrentHashMap<String, RoomLink>()

    private val _members = MutableStateFlow<List<RoomMember>>(emptyList())
    val members: StateFlow<List<RoomMember>> = _members.asStateFlow()

    fun start() {
        scope.launch {
            while (isActive) {
                val socket = runCatching { server.accept() }.getOrNull() ?: break
                socket.tcpNoDelay = true
                socket.soTimeout = 30_000 // jogador manda ping a cada 5 s; 30 s de silêncio = conexão morta
                launch { handle(Connection(socket)) }
            }
        }
        // Vigia: quem ficou 20 s sem mandar nada (nem ping) é marcado como offline.
        scope.launch {
            while (isActive) {
                delay(5_000)
                val now = System.currentTimeMillis()
                entries.value.values
                    .filter { it.data.online && now - it.lastSeen > 20_000 }
                    .forEach { setOnline(it.data.playerId, false) }
            }
        }
    }

    /** Jogador que chegou por conexão direta (Bluetooth/Wi-Fi Direct) em vez do Wi-Fi. */
    fun accept(link: RoomLink) {
        scope.launch { handle(link) }
    }

    private suspend fun handle(connection: RoomLink) {
        var playerId: String? = null
        try {
            while (true) {
                val message = connection.receive() ?: break
                when (message) {
                    is RoomMessage.Join -> {
                        val id = message.playerId
                        playerId = id
                        connections.put(id, connection)?.takeIf { it !== connection }?.close()
                        val photoBytes = decodePhoto(message.photo)
                        put(id, Entry(MemberData(id, message.character, online = true, photo = message.photo), photoBytes, now()))
                        connection.send(RoomMessage.Snapshot(roomName, entries.value.values.map { it.data }))
                        broadcast(RoomMessage.MemberChanged(entries.value.getValue(id).data.copy(photo = null)), except = id)
                        broadcast(RoomMessage.MemberPhoto(id, message.photo), except = id)
                    }
                    is RoomMessage.Update -> playerId?.let { id ->
                        modify(id) { Entry(it.data.copy(character = message.character, online = true), it.photoBytes, now()) }
                        entries.value[id]?.let { broadcast(RoomMessage.MemberChanged(it.data.copy(photo = null)), except = id) }
                    }
                    is RoomMessage.Photo -> playerId?.let { id ->
                        modify(id) { Entry(it.data.copy(photo = message.photo), decodePhoto(message.photo), now()) }
                        broadcast(RoomMessage.MemberPhoto(id, message.photo), except = id)
                    }
                    RoomMessage.Ping -> playerId?.let { id -> modify(id) { Entry(it.data, it.photoBytes, now()) } }
                    RoomMessage.Leave -> {
                        playerId?.let { id ->
                            connections.remove(id, connection)
                            entries.update { it - id }
                            publish()
                            broadcast(RoomMessage.Removed(id))
                        }
                        break
                    }
                    else -> Unit // mensagens do mestre não são esperadas vindo do jogador
                }
            }
        } catch (_: Exception) {
            // Conexão caiu ou mensagem inválida: trata como desconexão.
        } finally {
            connection.close()
            val id = playerId
            if (id != null && connections.remove(id, connection)) setOnline(id, false)
        }
    }

    private fun now() = System.currentTimeMillis()

    private fun put(id: String, entry: Entry) {
        entries.update { it + (id to entry) }
        publish()
    }

    private fun modify(id: String, transform: (Entry) -> Entry) {
        entries.update { map -> map[id]?.let { map + (id to transform(it)) } ?: map }
        publish()
    }

    private suspend fun setOnline(id: String, online: Boolean) {
        val current = entries.value[id] ?: return
        if (current.data.online == online) return
        modify(id) { Entry(it.data.copy(online = online), it.photoBytes, it.lastSeen) }
        entries.value[id]?.let { broadcast(RoomMessage.MemberChanged(it.data.copy(photo = null))) }
    }

    /** Atualiza a lista que a tela do mestre observa. */
    private fun publish() {
        _members.value = entries.value.values.map {
            RoomMember(it.data.playerId, it.data.character, it.photoBytes, it.data.online)
        }
    }

    private fun broadcast(message: RoomMessage, except: String? = null) {
        val line = encodeMessage(message) // serializa uma vez só para todos
        connections.forEach { (id, connection) ->
            if (id != except) scope.launch { runCatching { connection.sendRaw(line) } }
        }
    }

    /** Avisa os jogadores, derruba as conexões e para o servidor. */
    suspend fun close() {
        val line = encodeMessage(RoomMessage.Closed)
        withTimeoutOrNull(1_500) {
            connections.values.forEach { runCatching { it.sendRaw(line) } }
        }
        connections.values.forEach { it.close() }
        connections.clear()
        runCatching { server.close() }
        scope.cancel()
    }
}
