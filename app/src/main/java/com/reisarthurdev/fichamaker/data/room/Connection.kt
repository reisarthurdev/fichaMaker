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

/** Leitura e escrita de [RoomMessage] num socket TCP, uma mensagem por linha. */
internal class Connection(private val socket: Socket) {
    private val reader = socket.getInputStream().bufferedReader(Charsets.UTF_8)
    private val writer = socket.getOutputStream().bufferedWriter(Charsets.UTF_8)
    private val writeLock = Mutex() // várias corrotinas podem enviar ao mesmo tempo

    /** Bloqueia até chegar uma mensagem; null quando o outro lado fecha. Chamar em Dispatchers.IO. */
    fun read(): RoomMessage? = reader.readLine()?.let { roomJson.decodeFromString(RoomMessage.serializer(), it) }

    suspend fun send(message: RoomMessage) = sendRaw(encode(message))

    /** Envia uma mensagem já serializada (útil para repassar a mesma linha a vários jogadores). */
    suspend fun sendRaw(line: String) = writeLock.withLock {
        withContext(Dispatchers.IO) {
            writer.write(line)
            writer.newLine()
            writer.flush()
        }
    }

    fun close() {
        runCatching { socket.close() }
    }

    companion object {
        fun encode(message: RoomMessage): String = roomJson.encodeToString(RoomMessage.serializer(), message)
    }
}

internal fun decodePhoto(base64: String?): ByteArray? =
    base64?.let { runCatching { Base64.decode(it, Base64.DEFAULT) }.getOrNull() }
