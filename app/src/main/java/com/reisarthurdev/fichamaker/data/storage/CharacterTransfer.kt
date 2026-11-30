package com.reisarthurdev.fichamaker.data.storage

import android.util.Base64
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.model.ExportedCharacter
import com.reisarthurdev.fichamaker.data.model.newId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/** Converte fichas de/para o arquivo .json que as pessoas trocam entre si. */
class CharacterTransfer(private val photos: PhotoStorage) {
    private val json = Json {
        ignoreUnknownKeys = true // arquivos de versões futuras do app continuam abrindo
        encodeDefaults = true
        prettyPrint = true // legível se alguém abrir num editor de texto
    }

    fun export(character: Character): String {
        val photo = character.photoFile
            ?.let(photos::fileFor)
            ?.takeIf { it.exists() }
            ?.readBytes()
            ?.let { Base64.encodeToString(it, Base64.NO_WRAP) }
        // O nome do arquivo de foto é interno deste aparelho; não vai no arquivo.
        val payload = ExportedCharacter(character = character.copy(photoFile = null), photo = photo)
        return json.encodeToString(ExportedCharacter.serializer(), payload)
    }

    /**
     * Lê um arquivo exportado e devolve uma ficha NOVA (id e datas novos), para nunca
     * sobrescrever uma ficha existente. Aceita também o JSON "cru" de uma ficha.
     * @throws IllegalArgumentException se o conteúdo não for uma ficha.
     */
    fun import(text: String): Character {
        val root = runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonObject
            ?: throw IllegalArgumentException("O arquivo não é um JSON válido")

        val exported = when {
            "character" in root -> runCatching { json.decodeFromJsonElement(ExportedCharacter.serializer(), root) }
                .getOrNull()
                ?.takeIf { it.format == ExportedCharacter.FORMAT }
            // Todo campo da ficha tem valor padrão, então exige campos-chave para não aceitar qualquer JSON.
            "name" in root && "classId" in root -> runCatching { json.decodeFromJsonElement(Character.serializer(), root) }
                .getOrNull()
                ?.let { ExportedCharacter(character = it) }
            else -> null
        } ?: throw IllegalArgumentException("O arquivo não é uma ficha do fichamaker")

        val photoName = exported.photo?.let { encoded ->
            runCatching { Base64.decode(encoded, Base64.DEFAULT) }.getOrNull()?.let(photos::importBytes)
        }
        val now = System.currentTimeMillis()
        return exported.character.copy(
            id = newId(),
            name = exported.character.name.ifBlank { "Ficha importada" },
            photoFile = photoName,
            createdAt = now,
            updatedAt = now,
        )
    }
}
