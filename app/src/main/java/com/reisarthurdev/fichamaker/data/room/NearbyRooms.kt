package com.reisarthurdev.fichamaker.data.room

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/*
 * Plano B das salas: conexão direta entre celulares com o Nearby Connections do Google Play Services.
 * Ele acha o outro aparelho por Bluetooth e, se der, sobe a conexão para Wi-Fi Direct/hotspot próprio.
 * Nada passa pelo roteador, então funciona em redes que isolam os aparelhos (empresa, faculdade, visitante).
 * Os aparelhos precisam estar perto (alcance de Bluetooth, uns 10 m).
 */

/** Uma sala anunciada por perto: [key] são os 8 primeiros caracteres do id da sala. */
data class NearbyRoom(val endpointId: String, val key: String, val name: String)

/** Permissões que o Nearby exige em tempo de execução, conforme a versão do Android. */
fun nearbyPermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.BLUETOOTH_ADVERTISE,
        Manifest.permission.BLUETOOTH_CONNECT,
        Manifest.permission.NEARBY_WIFI_DEVICES,
    )
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> arrayOf(
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.BLUETOOTH_ADVERTISE,
        Manifest.permission.BLUETOOTH_CONNECT,
        Manifest.permission.ACCESS_FINE_LOCATION,
    )
    else -> arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
}

/** Chave curta da sala para caber no anúncio por Bluetooth. */
internal fun roomKey(roomId: String) = roomId.take(8)

internal class NearbyRooms(private val context: Context) {
    private val client: ConnectionsClient = Nearby.getConnectionsClient(context)

    /** Ligações abertas, por endpoint. Criadas ao aceitar a conexão para não perder a 1ª mensagem. */
    private val links = ConcurrentHashMap<String, NearbyLink>()
    private val pendingConnects = ConcurrentHashMap<String, CompletableDeferred<NearbyLink>>()

    /** Chamado no mestre para cada jogador que conecta por perto. */
    @Volatile private var onIncoming: ((NearbyLink) -> Unit)? = null

    private val _rooms = MutableStateFlow<Map<String, NearbyRoom>>(emptyMap())
    val rooms: StateFlow<Map<String, NearbyRoom>> = _rooms.asStateFlow()

    /** Quem está pedindo a busca (tela inicial, jogador reconectando); ela roda enquanto houver alguém. */
    private val discoveryUsers = mutableSetOf<String>()
    private var discovering = false

    val hasPermissions: Boolean
        get() = nearbyPermissions().all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }

    private val payloads = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            payload.asBytes()?.let { links[endpointId]?.onFrame(it) }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) = Unit
    }

    private val lifecycle = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            // Aceita sem pedir código: é o mesmo nível de confiança da sala pelo Wi-Fi.
            links[endpointId] = NearbyLink(client, endpointId)
            client.acceptConnection(endpointId, payloads)
        }

        override fun onConnectionResult(endpointId: String, resolution: ConnectionResolution) {
            val pending = pendingConnects.remove(endpointId)
            val link = links[endpointId]
            if (resolution.status.isSuccess && link != null) {
                if (pending != null) pending.complete(link) else onIncoming?.invoke(link)
            } else {
                links.remove(endpointId)?.onDisconnected()
                pending?.completeExceptionally(IOException("Conexão direta recusada (${resolution.status.statusCode})"))
            }
        }

        override fun onDisconnected(endpointId: String) {
            links.remove(endpointId)?.onDisconnected()
        }
    }

    private val discoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            if (info.serviceId != SERVICE_ID) return
            val text = String(info.endpointInfo, Charsets.UTF_8)
            val key = text.substringBefore('\n')
            val name = text.substringAfter('\n', "Sala")
            _rooms.update { it + (endpointId to NearbyRoom(endpointId, key, name)) }
        }

        override fun onEndpointLost(endpointId: String) {
            _rooms.update { it - endpointId }
        }
    }

    // ---------------------------------------------------------------- busca (jogador)

    @Synchronized
    fun acquireDiscovery(user: String) {
        discoveryUsers += user
        if (discovering || !hasPermissions) return
        discovering = true
        val options = DiscoveryOptions.Builder().setStrategy(STRATEGY).build()
        client.startDiscovery(SERVICE_ID, discoveryCallback, options)
            .addOnFailureListener { synchronized(this) { discovering = false } }
    }

    @Synchronized
    fun releaseDiscovery(user: String) {
        discoveryUsers -= user
        if (discoveryUsers.isNotEmpty() || !discovering) return
        discovering = false
        client.stopDiscovery()
        _rooms.value = emptyMap()
    }

    /** Espera a sala de chave [key] aparecer por perto e devolve o endpoint atual dela. */
    suspend fun awaitRoom(key: String, timeoutMs: Long): NearbyRoom? = withTimeoutOrNull(timeoutMs) {
        rooms.first { map -> map.values.any { it.key == key } }.values.first { it.key == key }
    }

    /** Conecta no mestre e devolve a ligação pronta. */
    suspend fun connect(endpointId: String): NearbyLink {
        val deferred = CompletableDeferred<NearbyLink>()
        pendingConnects[endpointId] = deferred
        try {
            client.requestConnection("fichamaker".toByteArray(), endpointId, lifecycle).await()
            return withTimeout(CONNECT_TIMEOUT_MS) { deferred.await() }
        } catch (e: Exception) {
            pendingConnects.remove(endpointId)
            client.disconnectFromEndpoint(endpointId)
            throw e
        }
    }

    // ---------------------------------------------------------------- anúncio (mestre)

    /** Anuncia a sala por perto. Devolve false se faltar permissão ou o aparelho recusar. */
    suspend fun startAdvertising(roomId: String, roomName: String, onPlayer: (RoomLink) -> Unit): Boolean {
        if (!hasPermissions) return false
        onIncoming = onPlayer
        // O anúncio por Bluetooth é pequeno: vai só a chave curta e o nome.
        val info = "${roomKey(roomId)}\n${roomName.take(60)}".toByteArray(Charsets.UTF_8)
        val options = AdvertisingOptions.Builder().setStrategy(STRATEGY).build()
        return withTimeoutOrNull(5_000) {
            runCatching { client.startAdvertising(info, SERVICE_ID, lifecycle, options).await() }.isSuccess
        } ?: false
    }

    fun stopAdvertising() {
        onIncoming = null
        client.stopAdvertising()
    }

    private companion object {
        const val SERVICE_ID = "com.reisarthurdev.fichamaker.room"
        /** Estrela: um mestre no centro, vários jogadores ligados a ele. */
        val STRATEGY: Strategy = Strategy.P2P_STAR
        const val CONNECT_TIMEOUT_MS = 20_000L
    }
}

/**
 * Ligação com um aparelho pelo Nearby. Cada pacote do Nearby leva até 32 KB, e uma ficha com foto
 * passa disso, então a mensagem vai em pedaços: o 1º byte diz se ainda vem mais (0) ou se acabou (1).
 */
internal class NearbyLink(private val client: ConnectionsClient, private val endpointId: String) : RoomLink {
    private val incoming = Channel<String>(Channel.UNLIMITED)
    private val partial = ByteArrayOutputStream()
    private val writeLock = Mutex()

    /** Chamado pelo Nearby (thread principal) a cada pedaço recebido. */
    fun onFrame(frame: ByteArray) {
        if (frame.isEmpty()) return
        partial.write(frame, 1, frame.size - 1)
        if (frame[0] == LAST) {
            incoming.trySend(String(partial.toByteArray(), Charsets.UTF_8))
            partial.reset()
        }
    }

    fun onDisconnected() {
        incoming.close()
    }

    override suspend fun sendRaw(line: String) = writeLock.withLock {
        val data = line.toByteArray(Charsets.UTF_8)
        var offset = 0
        do {
            val size = minOf(CHUNK, data.size - offset)
            val frame = ByteArray(size + 1)
            frame[0] = if (offset + size >= data.size) LAST else MORE
            System.arraycopy(data, offset, frame, 1, size)
            client.sendPayload(endpointId, Payload.fromBytes(frame)).await()
            offset += size
        } while (offset < data.size)
    }

    override suspend fun receive(): RoomMessage? =
        incoming.receiveCatching().getOrNull()?.let { runCatching { decodeMessage(it) }.getOrNull() ?: RoomMessage.Ping }

    override fun close() {
        client.disconnectFromEndpoint(endpointId)
        incoming.close()
    }

    private companion object {
        const val CHUNK = 30_000
        const val MORE: Byte = 0
        const val LAST: Byte = 1
    }
}

/** Espera uma Task do Play Services sem bloquear (evita mais uma dependência só para isso). */
private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
    addOnCanceledListener { cont.cancel() }
}
