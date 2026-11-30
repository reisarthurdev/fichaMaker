package com.reisarthurdev.fichamaker.data.storage

import android.util.Base64
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.model.ExportedBackup
import com.reisarthurdev.fichamaker.data.model.ExportedCharacter
import com.reisarthurdev.fichamaker.data.model.newId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/** Converte fichas de/para os arquivos .json que as pessoas trocam entre si (uma ficha ou backup). */
class CharacterTransfer(private val photos: PhotoStorage) {
    private val json = Json {
        ignoreUnknownKeys = true // arquivos de versões futuras do app continuam abrindo
        encodeDefaults = true
        prettyPrint = true // legível se alguém abrir num editor de texto
    }

    fun export(character: Character): String =
        json.encodeToString(ExportedCharacter.serializer(), toExported(character))

    /** Todas as fichas num arquivo só, cada uma com a foto embutida. */
    fun exportAll(characters: List<Character>): String =
        json.encodeToString(ExportedBackup.serializer(), ExportedBackup(characters = characters.map(::toExported)))

    /**
     * Lê uma ficha, um backup ou o JSON "cru" de uma ficha e devolve fichas NOVAS (id e datas novos),
     * para nunca sobrescrever as existentes.
     * @throws IllegalArgumentException se o conteúdo não for do fichamaker.
     */
    fun import(text: String): List<Character> {
        val root = runCatching { json.parseToJsonElement(text) }.getOrNull() as? JsonObject
            ?: throw IllegalArgumentException("O arquivo não é um JSON válido")

        if ("characters" in root) {
            val backup = runCatching { json.decodeFromJsonElement(ExportedBackup.serializer(), root) }.getOrNull()
                ?.takeIf { it.format == ExportedBackup.FORMAT }
                ?: throw IllegalArgumentException("O arquivo não é um backup do fichamaker")
            return backup.characters.map(::fromExported)
        }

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
        return listOf(fromExported(exported))
    }

    private fun toExported(character: Character): ExportedCharacter {
        val photo = character.photoFile
            ?.let(photos::fileFor)
            ?.takeIf { it.exists() }
            ?.readBytes()
            ?.let { Base64.encodeToString(it, Base64.NO_WRAP) }
        // O nome do arquivo de foto é interno deste aparelho; não vai no arquivo.
        return ExportedCharacter(character = character.copy(photoFile = null), photo = photo)
    }

    private fun fromExported(exported: ExportedCharacter): Character {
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
