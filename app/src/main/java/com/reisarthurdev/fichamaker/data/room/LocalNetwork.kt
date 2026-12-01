package com.reisarthurdev.fichamaker.data.room

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.Socket

/**
 * Tudo da sala tem que passar pelo Wi-Fi (ou hotspot), nunca pelos dados móveis.
 *
 * Dois problemas que isto resolve:
 *  - IP errado: operadoras dão endereços 10.x aos dados móveis; pegar "o primeiro IP privado"
 *    podia mostrar ao mestre o IP do 4G em vez do Wi-Fi.
 *  - Rota errada: se o Wi-Fi não tem internet (hotspot sem dados, roteador sem internet), o Android
 *    manda o tráfego dos apps pelos dados móveis. Prender o socket à rede Wi-Fi força o caminho local.
 */
class LocalNetwork(context: Context) {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)

    /** A rede Wi-Fi a que o aparelho está conectado como cliente, se houver. */
    @Suppress("DEPRECATION") // allNetworks continua funcionando; a alternativa exige callbacks registrados
    fun wifiNetwork(): Network? = runCatching {
        connectivity?.allNetworks?.firstOrNull { network ->
            connectivity.getNetworkCapabilities(network)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }
    }.getOrNull()

    /**
     * IPs pelos quais os jogadores alcançam este aparelho: o do Wi-Fi e, se o hotspot estiver ligado,
     * o da interface do hotspot. Endereços de dados móveis ficam de fora.
     */
    fun hostAddresses(): List<String> {
        val wifi = runCatching {
            wifiNetwork()?.let { connectivity?.getLinkProperties(it) }
                ?.linkAddresses
                ?.map { it.address }
                ?.filterIsInstance<Inet4Address>()
                ?.mapNotNull { it.hostAddress }
        }.getOrNull().orEmpty()

        // Hotspot não aparece como "rede" para o app; acha pela interface (wlan/ap/swlan/softap).
        val hotspot = runCatching {
            NetworkInterface.getNetworkInterfaces().toList()
                .filter { it.isUp && !it.isLoopback && wifiInterfacePrefixes.any { p -> it.name.startsWith(p) } }
                .flatMap { it.inetAddresses.toList() }
                .filterIsInstance<Inet4Address>()
                .mapNotNull { it.hostAddress }
        }.getOrNull().orEmpty()

        return (wifi + hotspot).distinct()
    }

    /** Prende um socket TCP à rede Wi-Fi (se houver), para não sair pelos dados móveis. */
    fun bind(socket: Socket) {
        runCatching { wifiNetwork()?.bindSocket(socket) }
    }

    fun bind(socket: DatagramSocket) {
        runCatching { wifiNetwork()?.bindSocket(socket) }
    }

    private companion object {
        val wifiInterfacePrefixes = listOf("wlan", "ap", "swlan", "softap")
    }
}
