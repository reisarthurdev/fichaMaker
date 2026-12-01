package com.reisarthurdev.fichamaker.data.room

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.SocketTimeoutException
import kotlin.coroutines.coroutineContext

/*
 * Segundo canal de descoberta, independente do mDNS: o mestre manda um pacote UDP de broadcast
 * a cada 1,5 s ("estou aqui, sala X, porta Y") e quem está na tela inicial escuta essa porta.
 * Muitos roteadores domésticos filtram o multicast do mDNS mas deixam broadcast passar,
 * que é o mesmo truque que apps como o LocalSend usam.
 */

/** Porta fixa da sala (TCP). Fixa para dar pra entrar digitando só o IP. */
const val ROOM_PORT = 47_778

/** Porta UDP dos anúncios por broadcast. */
const val BEACON_PORT = 47_777

@Serializable
internal data class Beacon(val app: String = "fichamaker", val id: String, val name: String, val port: Int)

/** Endereços IPv4 locais deste aparelho (Wi-Fi, hotspot), para mostrar ao mestre e calcular broadcasts. */
fun localIpv4Addresses(): List<String> = runCatching {
    NetworkInterface.getNetworkInterfaces().toList()
        .filter { it.isUp && !it.isLoopback }
        .flatMap { it.inetAddresses.toList() }
        .filterIsInstance<Inet4Address>()
        .filter { it.isSiteLocalAddress }
        .map { it.hostAddress.orEmpty() }
        .filter { it.isNotBlank() }
        .distinct()
}.getOrDefault(emptyList())

/** Endereços de broadcast de cada rede em que o aparelho está, mais o broadcast geral. */
private fun broadcastAddresses(): List<InetAddress> = runCatching {
    NetworkInterface.getNetworkInterfaces().toList()
        .filter { it.isUp && !it.isLoopback }
        .flatMap { it.interfaceAddresses }
        .mapNotNull { it.broadcast }
}.getOrDefault(emptyList()) + InetAddress.getByName("255.255.255.255")

/** Lado do mestre: anuncia a sala até a corrotina ser cancelada. */
internal suspend fun sendBeacons(beacon: Beacon) = withContext(Dispatchers.IO) {
    val payload = roomJson.encodeToString(Beacon.serializer(), beacon).toByteArray()
    DatagramSocket().use { socket ->
        socket.broadcast = true
        while (coroutineContext.isActive) {
            broadcastAddresses().distinct().forEach { address ->
                runCatching { socket.send(DatagramPacket(payload, payload.size, address, BEACON_PORT)) }
            }
            delay(1_500)
        }
    }
}

/** Lado do jogador: escuta anúncios e chama [onRoom] para cada um, até a corrotina ser cancelada. */
internal suspend fun listenForBeacons(onRoom: (DiscoveredRoom) -> Unit) = withContext(Dispatchers.IO) {
    val socket = DatagramSocket(null).apply {
        reuseAddress = true
        broadcast = true
        soTimeout = 1_000 // acorda a cada 1 s para checar se ainda deve escutar
        bind(InetSocketAddress(BEACON_PORT))
    }
    socket.use {
        val buffer = ByteArray(2_048)
        while (coroutineContext.isActive) {
            val packet = DatagramPacket(buffer, buffer.size)
            try {
                socket.receive(packet)
            } catch (_: SocketTimeoutException) {
                continue
            }
            val text = String(packet.data, packet.offset, packet.length, Charsets.UTF_8)
            val beacon = runCatching { roomJson.decodeFromString(Beacon.serializer(), text) }.getOrNull() ?: continue
            if (beacon.app != "fichamaker") continue
            val host = packet.address?.hostAddress ?: continue
            onRoom(DiscoveredRoom(beacon.id, beacon.name, serviceName = "", host = host, port = beacon.port))
        }
    }
}
