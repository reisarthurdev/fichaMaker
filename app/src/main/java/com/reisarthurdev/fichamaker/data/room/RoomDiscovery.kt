package com.reisarthurdev.fichamaker.data.room

import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Procura salas anunciadas na rede local. Funciona por contagem de uso: a tela inicial liga
 * ao aparecer e desliga ao sair, para não gastar bateria procurando em segundo plano.
 */
internal class RoomDiscovery(
    private val nsd: NsdManager,
    private val wifi: WifiManager?,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _rooms = MutableStateFlow<List<DiscoveredRoom>>(emptyList())
    val rooms: StateFlow<List<DiscoveredRoom>> = _rooms.asStateFlow()

    // O NsdManager só resolve um serviço por vez (antes do Android 14), então resolve em fila.
    private val resolveQueue = Channel<NsdServiceInfo>(Channel.UNLIMITED)
    private var listener: NsdManager.DiscoveryListener? = null
    private var users = 0

    // Alguns aparelhos descartam pacotes multicast (mDNS) com a tela ligada sem isso.
    private val multicastLock = wifi?.createMulticastLock("fichamaker-discovery")?.apply { setReferenceCounted(false) }

    init {
        scope.launch {
            for (info in resolveQueue) resolve(info)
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
                _rooms.update { list -> list.filterNot { it.serviceName == info.serviceName } }
            }

            override fun onDiscoveryStarted(serviceType: String) = Unit
            override fun onDiscoveryStopped(serviceType: String) = Unit
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        }
        listener = newListener
        runCatching { nsd.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, newListener) }
    }

    @Synchronized
    fun stop() {
        if (users == 0 || --users > 0) return
        listener?.let { runCatching { nsd.stopServiceDiscovery(it) } }
        listener = null
        runCatching { multicastLock?.release() }
        _rooms.value = emptyList()
    }

    @Suppress("DEPRECATION") // resolveService/host continuam funcionando; a API nova só existe no Android 14+
    private suspend fun resolve(info: NsdServiceInfo) {
        val resolved = withTimeoutOrNull(5_000) {
            suspendCancellableCoroutine<NsdServiceInfo?> { cont ->
                nsd.resolveService(info, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                        if (cont.isActive) cont.resume(null)
                    }

                    override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                        if (cont.isActive) cont.resume(serviceInfo)
                    }
                })
            }
        } ?: return

        val id = resolved.attributes["id"]?.decodeToString() ?: return // não é sala do fichamaker
        val name = resolved.attributes["name"]?.decodeToString() ?: resolved.serviceName
        val host = resolved.host?.hostAddress ?: return
        val room = DiscoveredRoom(id, name, resolved.serviceName, host, resolved.port)
        _rooms.update { list -> list.filterNot { it.id == id || it.serviceName == room.serviceName } + room }
    }
}
