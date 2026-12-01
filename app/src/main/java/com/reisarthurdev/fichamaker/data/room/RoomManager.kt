package com.reisarthurdev.fichamaker.data.room

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.reisarthurdev.fichamaker.data.model.newId
import com.reisarthurdev.fichamaker.data.storage.CharacterRepository
import com.reisarthurdev.fichamaker.data.storage.PhotoStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Ponto único da funcionalidade de salas: descobrir salas, criar a sua (mestre) ou entrar
 * numa (jogador). Vive no Application, então a sala continua ativa ao navegar entre telas.
 * Um aparelho participa de no máximo uma sala por vez.
 */
class RoomManager(
    context: Context,
    private val repository: CharacterRepository,
    private val photos: PhotoStorage,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val nsd = context.getSystemService(NsdManager::class.java)
    private val prefs = context.getSharedPreferences("rooms", Context.MODE_PRIVATE)
    private val network = LocalNetwork(context.applicationContext)
    private val discovery = RoomDiscovery(nsd, context.applicationContext.getSystemService(WifiManager::class.java), network)
    private val nearby = NearbyRooms(context.applicationContext)
    private val lock = Mutex()

    /** Id fixo deste aparelho: se a conexão cair e voltar, o mestre reconhece o mesmo jogador. */
    private val deviceId: String = prefs.getString(KEY_DEVICE_ID, null)
        ?: newId().also { prefs.edit().putString(KEY_DEVICE_ID, it).apply() }

    /** Último nome usado como mestre, para já vir preenchido. */
    var lastMasterName: String
        get() = prefs.getString(KEY_MASTER_NAME, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_MASTER_NAME, value).apply()

    /**
     * Salas achadas pelo Wi-Fi e por perto, juntas. A mesma sala vista dos dois jeitos vira um item só,
     * que tenta o Wi-Fi primeiro e a ligação direta se a rede barrar.
     */
    val discoveredRooms: StateFlow<List<DiscoveredRoom>> =
        combine(discovery.rooms, nearby.rooms) { wifi, near -> mergeRooms(wifi, near.values) }
            .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private fun mergeRooms(wifi: List<DiscoveredRoom>, near: Collection<NearbyRoom>): List<DiscoveredRoom> {
        val merged = wifi.map { room ->
            val key = roomKey(room.id)
            if (near.any { it.key == key }) room.copy(nearbyKey = key) else room
        }
        val onlyNear = near
            .filter { n -> wifi.none { roomKey(it.id) == n.key } }
            .distinctBy { it.key }
            .map { DiscoveredRoom(id = "nearby-${it.key}", name = it.name, serviceName = "", host = "", port = 0, nearbyKey = it.key) }
        return merged + onlyNear
    }

    /** O mestre anuncia por perto; quem ainda não deu a permissão fica só no Wi-Fi. */
    val nearbyAllowed: Boolean get() = nearby.hasPermissions

    /** Já pedimos a permissão de "Dispositivos próximos" nesta execução? Evita pedir a cada volta à tela. */
    var nearbyPermissionAsked = false

    private val _session = MutableStateFlow<RoomState?>(null)
    val session: StateFlow<RoomState?> = _session.asStateFlow()

    private var host: RoomHost? = null
    private var registration: NsdManager.RegistrationListener? = null
    private var guest: RoomGuest? = null
    private var sessionJob: Job? = null
    private var beaconJob: Job? = null

    fun startDiscovery() {
        discovery.start()
        nearby.acquireDiscovery(DISCOVERY_USER)
    }

    /** Depois de o usuário dar a permissão: liga a busca por perto que antes não pôde começar. */
    fun retryNearbyDiscovery() {
        nearby.releaseDiscovery(DISCOVERY_USER)
        nearby.acquireDiscovery(DISCOVERY_USER)
    }

    fun stopDiscovery() {
        discovery.stop()
        nearby.releaseDiscovery(DISCOVERY_USER)
    }

    /** Cria a sala "Sala de [nome]" e anuncia na rede. */
    suspend fun host(masterName: String): Result<Unit> = lock.withLock {
        leaveLocked()
        runCatching {
            val roomId = newId()
            val roomName = "Sala de ${masterName.trim()}"
            val newHost = withContext(Dispatchers.IO) { RoomHost(roomName, scope) }
            newHost.start()
            host = newHost
            lastMasterName = masterName.trim()

            val info = NsdServiceInfo().apply {
                serviceName = roomName.take(60) // limite do nome no mDNS
                serviceType = SERVICE_TYPE
                port = newHost.port
                setAttribute("id", roomId)
                setAttribute("name", roomName.take(200))
            }
            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(info: NsdServiceInfo) = Unit
                override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) = Unit
                override fun onServiceUnregistered(info: NsdServiceInfo) = Unit
                override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) = Unit
            }
            nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
            registration = listener
            // Segundo canal: broadcast UDP, para redes que filtram o mDNS.
            beaconJob = scope.launch {
                runCatching { sendBeacons(Beacon(id = roomId, name = roomName, port = newHost.port), network) }
            }
            // Plano B: anuncia também por perto, para redes que não deixam os celulares se verem.
            val nearbyActive = nearby.startAdvertising(roomId, roomName) { link -> newHost.accept(link) }
            // Só IPs do Wi-Fi/hotspot; com a porta junto se não for a padrão.
            val addresses = network.hostAddresses().map { if (newHost.port == ROOM_PORT) it else "$it:${newHost.port}" }

            // Publica já o estado inicial: a tela da sala abre logo em seguida e não pode encontrar "sem sala".
            _session.value = RoomState(
                roomId = roomId,
                roomName = roomName,
                isHost = true,
                status = RoomStatus.CONNECTED,
                members = emptyList(),
                ownPlayerId = null,
                hostAddresses = addresses,
                nearbyActive = nearbyActive,
            )
            sessionJob = scope.launch {
                newHost.members.collect { members ->
                    _session.value = RoomState(
                        roomId = roomId,
                        roomName = roomName,
                        isHost = true,
                        status = RoomStatus.CONNECTED,
                        members = members,
                        ownPlayerId = null,
                        hostAddresses = addresses,
                        nearbyActive = nearbyActive,
                    )
                }
            }
        }
    }

    /** Entra numa sala com uma das fichas deste aparelho. */
    suspend fun join(room: DiscoveredRoom, characterId: String) = lock.withLock {
        leaveLocked()
        val characterFlow = repository.characters
            .map { list -> list?.firstOrNull { it.id == characterId } }
            .distinctUntilChanged()
        val newGuest = RoomGuest(room, deviceId, characterFlow, photos, network, nearby, scope)
        guest = newGuest
        // Estado inicial síncrono (mesmo motivo do host): a tela da sala abre logo depois.
        _session.value = RoomState(
            roomId = room.id,
            roomName = room.name,
            isHost = false,
            status = RoomStatus.CONNECTING,
            members = emptyList(),
            ownPlayerId = deviceId,
        )
        newGuest.start()
        sessionJob = scope.launch {
            newGuest.state.collect { s ->
                _session.value = RoomState(
                    roomId = room.id,
                    roomName = s.roomName,
                    isHost = false,
                    status = s.status,
                    members = s.members.values.toList(),
                    ownPlayerId = deviceId,
                    problem = s.problem,
                    viaNearby = s.viaNearby,
                )
            }
        }
    }

    /**
     * Entrada manual, para redes onde a sala não aparece sozinha: o jogador digita o IP que
     * aparece na tela da sala do mestre. O nome real chega na primeira resposta do mestre.
     */
    suspend fun joinByAddress(address: String, characterId: String) {
        val (host, port) = parseAddress(address)
        join(DiscoveredRoom(id = "manual-$host", name = "Sala em $host", serviceName = "", host = host, port = port), characterId)
    }

    /** "192.168.0.12" ou "192.168.0.12:47778" → host e porta. */
    private fun parseAddress(address: String): Pair<String, Int> {
        val trimmed = address.trim()
        val host = trimmed.substringBefore(":")
        val port = trimmed.substringAfter(":", "").toIntOrNull() ?: ROOM_PORT
        return host to port
    }

    /** Sai da sala (jogador) ou fecha a sala (mestre). */
    suspend fun leave() = lock.withLock { leaveLocked() }

    private suspend fun leaveLocked() {
        sessionJob?.cancel()
        sessionJob = null
        beaconJob?.cancel()
        beaconJob = null
        registration?.let { runCatching { nsd.unregisterService(it) } }
        registration = null
        if (host != null) nearby.stopAdvertising()
        host?.close()
        host = null
        guest?.leave()
        guest = null
        _session.value = null
    }

    private companion object {
        const val KEY_DEVICE_ID = "device_id"
        const val KEY_MASTER_NAME = "master_name"
        const val DISCOVERY_USER = "home"
    }
}
