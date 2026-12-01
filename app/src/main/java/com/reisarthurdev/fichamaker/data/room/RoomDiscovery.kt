package com.reisarthurdev.fichamaker.data.room

import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.net.Inet4Address
import kotlin.coroutines.resume

/**
 * Procura salas na rede local por dois caminhos ao mesmo tempo e junta os resultados:
 *  1. mDNS/DNS-SD (NsdManager), o padrão do Android;
 *  2. broadcast UDP ([listenForBeacons]), que passa em roteadores que filtram o mDNS.
 * Funciona por contagem de uso: a tela inicial liga ao aparecer e desliga ao sair.
 */
internal class RoomDiscovery(
    private val nsd: NsdManager,
    wifi: WifiManager?,
    private val network: LocalNetwork,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val nsdRooms = MutableStateFlow<List<DiscoveredRoom>>(emptyList())

    /** Salas vistas por broadcast, com o horário do último anúncio (somem após [BEACON_TTL_MS] sem anúncio). */
    private val beaconRooms = MutableStateFlow<Map<String, Pair<DiscoveredRoom, Long>>>(emptyMap())

    val rooms: StateFlow<List<DiscoveredRoom>> = combine(nsdRooms, beaconRooms) { nsdList, beacons ->
        // Mesma sala achada pelos dois caminhos aparece uma vez só (o mDNS tem prioridade).
        val ids = nsdList.map { it.id }.toSet()
        nsdList + beacons.values.map { it.first }.filter { it.id !in ids }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    // O NsdManager só resolve um serviço por vez (antes do Android 14), então resolve em fila.
    private val resolveQueue = Channel<NsdServiceInfo>(Channel.UNLIMITED)
    private var listener: NsdManager.DiscoveryListener? = null
    private var beaconJob: Job? = null
    private var users = 0

    // Sem isso, vários aparelhos descartam pacotes multicast/broadcast com o Wi-Fi em economia de energia.
    private val multicastLock = wifi?.createMulticastLock("fichamaker-discovery")?.apply { setReferenceCounted(false) }

    init {
        scope.launch {
            for (info in resolveQueue) resolveWithRetry(info)
        }
    }

    @Synchronized
    fun start() {
        if (users++ > 0) return
        runCatching { multicastLock?.acquire() }

        val newListener = object : NsdManager.DiscoveryListener {
            override fun onServiceFound(info: NsdServiceInfo) {
                resolveQueue.trySend(info)
            }

            override fun onServiceLost(info: NsdServiceInfo) {
                nsdRooms.update { list -> list.filterNot { it.serviceName == info.serviceName } }
            }

            override fun onDiscoveryStarted(serviceType: String) = Unit
            override fun onDiscoveryStopped(serviceType: String) = Unit
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        }
        listener = newListener
        runCatching { nsd.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, newListener) }

        beaconJob = scope.launch {
            launch {
                runCatching {
                    listenForBeacons(network) { room ->
                        beaconRooms.update { it + (room.id to (room to System.currentTimeMillis())) }
                    }
                }
            }
            // Tira da lista as salas que pararam de anunciar (mestre fechou ou saiu da rede).
            while (isActive) {
                delay(2_000)
                val now = System.currentTimeMillis()
                beaconRooms.update { map -> map.filterValues { (_, seen) -> now - seen < BEACON_TTL_MS } }
            }
        }
    }

    @Synchronized
    fun stop() {
        if (users == 0 || --users > 0) return
        listener?.let { runCatching { nsd.stopServiceDiscovery(it) } }
        listener = null
        beaconJob?.cancel()
        beaconJob = null
        runCatching { multicastLock?.release() }
        nsdRooms.value = emptyList()
        beaconRooms.value = emptyMap()
    }

    /** Resolver pode falhar de forma passageira (ex.: outro resolve ainda ativo); tenta até 3 vezes. */
    private suspend fun resolveWithRetry(info: NsdServiceInfo) {
        repeat(3) { attempt ->
            val resolved = resolve(info)
            if (resolved != null) {
                addResolved(resolved)
                return
            }
            delay(500L * (attempt + 1))
        }
    }

    private suspend fun resolve(info: NsdServiceInfo): NsdServiceInfo? = withTimeoutOrNull(5_000) {
        suspendCancellableCoroutine { cont ->
            @Suppress("DEPRECATION") // a API nova só existe no Android 14+; esta funciona em todos
            nsd.resolveService(info, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    if (cont.isActive) cont.resume(null)
                }

                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                    if (cont.isActive) cont.resume(serviceInfo)
                }
            })
        }
    }

    private fun addResolved(resolved: NsdServiceInfo) {
        // Alguns aparelhos não entregam os atributos (TXT) do anúncio. Antes isso fazia a sala ser
        // descartada; agora o nome do serviço (que já é "Sala de X") serve de id e de nome.
        val attributes = runCatching { resolved.attributes }.getOrNull().orEmpty()
        val id = attributes["id"]?.decodeToString()?.takeIf { it.isNotBlank() } ?: resolved.serviceName
        val name = attributes["name"]?.decodeToString()?.takeIf { it.isNotBlank() } ?: resolved.serviceName
        val host = preferredHost(resolved) ?: return
        val room = DiscoveredRoom(id, name, resolved.serviceName, host, resolved.port)
        nsdRooms.update { list -> list.filterNot { it.id == id || it.serviceName == room.serviceName } + room }
    }

    /** Prefere IPv4: endereços IPv6 de enlace local às vezes não conectam. */
    @Suppress("DEPRECATION")
    private fun preferredHost(info: NsdServiceInfo): String? {
        val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            info.hostAddresses
        } else {
            listOfNotNull(info.host)
        }
        return (addresses.firstOrNull { it is Inet4Address } ?: addresses.firstOrNull())?.hostAddress
    }

    private companion object {
        const val BEACON_TTL_MS = 6_000L
    }
}
