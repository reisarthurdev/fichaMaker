package com.reisarthurdev.fichamaker.data.room

import com.reisarthurdev.fichamaker.data.model.Character
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Como a sala funciona (parecido com o LocalSend):
 *  - O mestre abre um servidor TCP numa porta livre e anuncia a sala na rede local via mDNS/DNS-SD
 *    (NsdManager), com o tipo de serviço [SERVICE_TYPE].
 *  - Os outros aparelhos descobrem o anúncio, mostram "Sala de X" na tela inicial e se conectam.
 *  - Mensagens trafegam como JSON, uma por linha. O jogador manda a ficha ao entrar e a cada mudança;
 *    o mestre repassa para todo mundo, então todos veem todas as fichas em tempo real.
 * Nada sai da rede local: não há servidor na internet.
 */

const val SERVICE_TYPE = "_fichamaker._tcp"

@Serializable
sealed class RoomMessage {
    // ---------- Jogador → mestre ----------

    /** Entrada na sala, com a ficha e a foto (Base64). */
    @Serializable
    @SerialName("join")
    data class Join(val playerId: String, val character: Character, val photo: String? = null) : RoomMessage()

    /** Ficha mudou (sem a foto, que vai em [Photo] só quando muda). */
    @Serializable
    @SerialName("update")
    data class Update(val character: Character) : RoomMessage()

    @Serializable
    @SerialName("photo")
    data class Photo(val photo: String?) : RoomMessage()

    /** "Ainda estou aqui": sem isso o mestre não percebe um celular que perdeu o Wi-Fi. */
    @Serializable
    @SerialName("ping")
    data object Ping : RoomMessage()

    @Serializable
    @SerialName("leave")
    data object Leave : RoomMessage()

    // ---------- Mestre → jogadores ----------

    /** Estado completo da sala, enviado a quem acabou de entrar (inclui fotos). */
    @Serializable
    @SerialName("snapshot")
    data class Snapshot(val roomName: String, val members: List<MemberData>) : RoomMessage()

    /** Ficha ou status de um membro mudou. A foto de [member] é ignorada aqui; ela vem em [MemberPhoto]. */
    @Serializable
    @SerialName("member")
    data class MemberChanged(val member: MemberData) : RoomMessage()

    @Serializable
    @SerialName("member_photo")
    data class MemberPhoto(val playerId: String, val photo: String?) : RoomMessage()

    @Serializable
    @SerialName("removed")
    data class Removed(val playerId: String) : RoomMessage()

    /** O mestre fechou a sala. */
    @Serializable
    @SerialName("closed")
    data object Closed : RoomMessage()
}

@Serializable
data class MemberData(
    val playerId: String,
    val character: Character,
    val online: Boolean,
    val photo: String? = null,
)

/** Sala encontrada na rede. */
data class DiscoveredRoom(
    val id: String,
    val name: String,
    /** Nome do serviço no mDNS; usado para saber quando o anúncio some. */
    val serviceName: String,
    /** IP no Wi-Fi; vazio quando a sala só foi achada por perto (Bluetooth). */
    val host: String,
    val port: Int,
    /** Chave da sala no anúncio por perto; null se ela não foi vista por lá. */
    val nearbyKey: String? = null,
)

enum class RoomStatus { CONNECTING, CONNECTED, RECONNECTING, CLOSED }

/** Um participante como a interface vê: ficha + foto já decodificada. */
class RoomMember(
    val playerId: String,
    val character: Character,
    val photo: ByteArray?,
    val online: Boolean,
)

/** Estado da sala em que este aparelho está (como mestre ou jogador). */
data class RoomState(
    val roomId: String?,
    val roomName: String,
    val isHost: Boolean,
    val status: RoomStatus,
    val members: List<RoomMember>,
    /** Id deste aparelho na sala (null para o mestre, que não entra com ficha). */
    val ownPlayerId: String?,
    /** IPs do mestre na rede, para os jogadores entrarem digitando (só preenchido no mestre). */
    val hostAddresses: List<String> = emptyList(),
    /** Motivo da última falha de conexão (só para o jogador). */
    val problem: String? = null,
    /** Mestre: a sala também está sendo anunciada por perto (Bluetooth/Wi-Fi Direct). */
    val nearbyActive: Boolean = false,
    /** Jogador: conectado pela ligação direta em vez do Wi-Fi. */
    val viaNearby: Boolean = false,
)
