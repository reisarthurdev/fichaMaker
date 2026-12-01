package com.reisarthurdev.fichamaker.data.room

import android.util.Base64
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.storage.PhotoStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.InetSocketAddress
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.Socket
import java.net.SocketTimeoutException
import java.io.IOException

/**
 * Lado do jogador: conecta na sala, manda a ficha escolhida e cada alteração dela,
 * e recebe as fichas de todos. Se a conexão cair (Wi-Fi oscilou, app foi pro fundo),
 * tenta de novo a cada 2 s até a pessoa sair ou o mestre fechar a sala.
 */
@OptIn(FlowPreview::class)
internal class RoomGuest(
    private val room: DiscoveredRoom,
    private val playerId: String,
    /** A ficha com que o jogador entrou, sempre na versão mais recente salva. */
    private val character: Flow<Character?>,
    private val photos: PhotoStorage,
    private val network: LocalNetwork,
    private val nearby: NearbyRooms,
    parentScope: CoroutineScope,
) {
    private val scope = CoroutineScope(parentScope.coroutineContext + SupervisorJob() + Dispatchers.IO)

    data class State(
        val status: RoomStatus,
        val roomName: String,
        val members: Map<String, RoomMember>,
        /** Por que a última tentativa de conexão falhou (mostrado na tela da sala). */
        val problem: String? = null,
        val viaNearby: Boolean = false,
    )

    private val _state = MutableStateFlow(State(RoomStatus.CONNECTING, room.name, emptyMap()))
    val state: StateFlow<State> = _state.asStateFlow()

    @Volatile private var connection: RoomLink? = null
    @Volatile private var closed = false

    fun start() {
        scope.launch {
            while (isActive && !closed) {
                try {
                    connectOnce()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Falhou ou caiu: registra o motivo e tenta de novo abaixo.
                    _state.update { it.copy(problem = describe(e)) }
                }
                if (closed) break
                _state.update { it.copy(status = RoomStatus.RECONNECTING) }
                delay(2_000)
            }
        }
    }

    private suspend fun connectOnce() = coroutineScope {
        val conn = openLink()
        connection = conn
        try {
            val first = character.filterNotNull().first()
            var sentPhoto = first.photoFile
            conn.send(RoomMessage.Join(playerId, first.forRoom(), encodePhoto(first.photoFile)))

            // Envia cada versão salva da ficha (o editor salva sozinho ~0,4 s após a edição).
            val sender = launch {
                character.filterNotNull().debounce(250).collect { c ->
                    if (c.photoFile != sentPhoto) {
                        sentPhoto = c.photoFile
                        conn.send(RoomMessage.Photo(encodePhoto(c.photoFile)))
                    }
                    conn.send(RoomMessage.Update(c.forRoom()))
                }
            }
            val pinger = launch {
                while (isActive) {
                    delay(5_000)
                    conn.send(RoomMessage.Ping)
                }
            }
            try {
                while (true) {
                    val message = conn.receive() ?: break
                    if (!handle(message)) break
                }
            } finally {
                sender.cancel()
                pinger.cancel()
            }
        } finally {
            conn.close()
            connection = null
        }
    }

    /**
     * Abre a ligação com o mestre: primeiro pelo Wi-Fi (mais rápido); se a rede barrar e a sala
     * estiver anunciada por perto, conecta direto no celular dele (Bluetooth/Wi-Fi Direct).
     */
    private suspend fun openLink(): RoomLink {
        var wifiError: Exception? = null
        if (room.host.isNotBlank()) {
            try {
                return openTcp().also { viaNearby(false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                wifiError = e
                _state.update { it.copy(problem = describe(e) + if (room.nearbyKey != null) ". Tentando por perto…" else "") }
            }
        }
        val key = room.nearbyKey ?: throw wifiError ?: IOException("Sala sem endereço")
        if (!nearby.hasPermissions) throw IOException("Permita \"Dispositivos próximos\" para conectar direto no celular do mestre")
        nearby.acquireDiscovery(DISCOVERY_USER)
        try {
            val found = nearby.awaitRoom(key, NEARBY_SEARCH_MS)
                ?: throw IOException("Sala não encontrada por perto: chegue mais perto do celular do mestre")
            return nearby.connect(found.endpointId).also { viaNearby(true) }
        } finally {
            // Buscar enquanto conectado deixa a ligação instável: para assim que termina a tentativa.
            nearby.releaseDiscovery(DISCOVERY_USER)
        }
    }

    private fun viaNearby(value: Boolean) = _state.update { it.copy(viaNearby = value) }

    private suspend fun openTcp(): RoomLink = withContext(Dispatchers.IO) {
        val socket = Socket()
        try {
            network.bind(socket) // vai pelo Wi-Fi mesmo se o Android preferir os dados móveis
            // Com plano B disponível, desiste do Wi-Fi mais cedo.
            socket.connect(InetSocketAddress(room.host, room.port), if (room.nearbyKey != null) 3_000 else 5_000)
            socket.tcpNoDelay = true
            socket.soTimeout = 30_000
            Connection(socket)
        } catch (e: Exception) {
            runCatching { socket.close() }
            throw e
        }
    }

    /** Aplica uma mensagem do mestre. Devolve false quando a sala acabou. */
    private fun handle(message: RoomMessage): Boolean {
        when (message) {
            is RoomMessage.Snapshot -> _state.value = State(
                viaNearby = _state.value.viaNearby,
                problem = null,
                status = RoomStatus.CONNECTED,
                roomName = message.roomName,
                members = message.members.associate { m ->
                    m.playerId to RoomMember(m.playerId, m.character, decodePhoto(m.photo), m.online)
                },
            )
            is RoomMessage.MemberChanged -> _state.update { s ->
                val m = message.member
                val keepPhoto = s.members[m.playerId]?.photo
                s.copy(members = s.members + (m.playerId to RoomMember(m.playerId, m.character, keepPhoto, m.online)))
            }
            is RoomMessage.MemberPhoto -> _state.update { s ->
                val existing = s.members[message.playerId] ?: return@update s
                val updated = RoomMember(existing.playerId, existing.character, decodePhoto(message.photo), existing.online)
                s.copy(members = s.members + (message.playerId to updated))
            }
            is RoomMessage.Removed -> _state.update { it.copy(members = it.members - message.playerId) }
            RoomMessage.Closed -> {
                closed = true
                _state.update { it.copy(status = RoomStatus.CLOSED) }
                return false
            }
            else -> Unit
        }
        return true
    }

    /** Traduz o erro de rede num motivo que ajuda a pessoa a resolver. */
    private fun describe(e: Exception): String = when (e) {
        is SocketTimeoutException -> "Sem resposta de ${room.host}: a rede pode estar isolando os aparelhos"
        is ConnectException -> if (e.message.orEmpty().contains("refused", ignoreCase = true)) {
            "${room.host} recusou: o app do mestre está aberto com a sala criada?"
        } else {
            "Não foi possível alcançar ${room.host}"
        }
        is NoRouteToHostException -> "Sem caminho até ${room.host}: estão no mesmo Wi-Fi?"
        is IOException -> e.message ?: "Conexão com a sala caiu"
        else -> "Conexão com a sala caiu"
    }

    private companion object {
        const val DISCOVERY_USER = "guest"
        const val NEARBY_SEARCH_MS = 15_000L
    }

    /** O nome do arquivo de foto só existe neste aparelho; a foto vai separada, em Base64. */
    private fun Character.forRoom() = copy(photoFile = null)

    private fun encodePhoto(fileName: String?): String? =
        fileName?.let(photos::fileFor)?.takeIf { it.exists() }?.readBytes()?.let { Base64.encodeToString(it, Base64.NO_WRAP) }

    /** Sai da sala avisando o mestre (se ainda houver conexão). */
    suspend fun leave() {
        closed = true
        withTimeoutOrNull(1_000) { runCatching { connection?.send(RoomMessage.Leave) } }
        connection?.close()
        scope.cancel()
    }
}
