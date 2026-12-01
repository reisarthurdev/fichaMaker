package com.reisarthurdev.fichamaker.data.room

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.net.Socket

/** JSON da sala: compacto (uma linha por mensagem) e tolerante a campos de versões futuras. */
internal val roomJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    classDiscriminator = "type"
}

/**
 * Canal de mensagens entre mestre e jogador, seja qual for o meio:
 * TCP pelo Wi-Fi ([Connection]) ou conexão direta entre celulares ([NearbyLink]).
 */
internal interface RoomLink {
    /** Envia uma mensagem já serializada (útil para repassar a mesma linha a vários jogadores). */
    suspend fun sendRaw(line: String)

    suspend fun send(message: RoomMessage) = sendRaw(encodeMessage(message))

    /** Espera a próxima mensagem; null quando o outro lado fecha. */
    suspend fun receive(): RoomMessage?

    fun close()
}

internal fun encodeMessage(message: RoomMessage): String = roomJson.encodeToString(RoomMessage.serializer(), message)

internal fun decodeMessage(line: String): RoomMessage = roomJson.decodeFromString(RoomMessage.serializer(), line)

/** Leitura e escrita de [RoomMessage] num socket TCP, uma mensagem por linha. */
internal class Connection(private val socket: Socket) : RoomLink {
    private val reader = socket.getInputStream().bufferedReader(Charsets.UTF_8)
    private val writer = socket.getOutputStream().bufferedWriter(Charsets.UTF_8)
    private val writeLock = Mutex() // várias corrotinas podem enviar ao mesmo tempo

    override suspend fun receive(): RoomMessage? = withContext(Dispatchers.IO) { reader.readLine()?.let(::decodeMessage) }

    override suspend fun sendRaw(line: String) = writeLock.withLock {
        withContext(Dispatchers.IO) {
            writer.write(line)
            writer.newLine()
            writer.flush()
        }
    }

    override fun close() {
        runCatching { socket.close() }
    }
}

internal fun decodePhoto(base64: String?): ByteArray? =
    base64?.let { runCatching { Base64.decode(it, Base64.DEFAULT) }.getOrNull() }
