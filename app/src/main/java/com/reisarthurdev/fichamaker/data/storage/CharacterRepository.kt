package com.reisarthurdev.fichamaker.data.storage

import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.model.newId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Persistência offline: um arquivo JSON por ficha em `files/characters/`.
 * Mantém a lista em memória num StateFlow, então a tela principal atualiza sozinha.
 */
class CharacterRepository(
    private val dir: File,
    private val photos: PhotoStorage,
    scope: CoroutineScope,
) {
    private val json = Json {
        ignoreUnknownKeys = true // fichas antigas continuam abrindo se o modelo ganhar/perder campos
        encodeDefaults = true
    }
    private val writeLock = Mutex()

    /** null enquanto carrega do disco. */
    private val _characters = MutableStateFlow<List<Character>?>(null)
    val characters: StateFlow<List<Character>?> = _characters.asStateFlow()

    init {
        scope.launch(Dispatchers.IO) { _characters.value = loadAll() }
    }

    fun get(id: String): Character? = _characters.value?.firstOrNull { it.id == id }

    suspend fun save(character: Character) = withContext(Dispatchers.IO) {
        writeLock.withLock {
            dir.mkdirs()
            // Escreve num temporário e renomeia: se o app morrer no meio, o arquivo antigo fica intacto.
            val tmp = File(dir, "${character.id}.json.tmp")
            tmp.writeText(json.encodeToString(Character.serializer(), character))
            val target = fileFor(character.id)
            if (!tmp.renameTo(target)) {
                target.delete()
                tmp.renameTo(target)
            }
            _characters.update { list -> sorted(list.orEmpty().filterNot { it.id == character.id } + character) }
        }
    }

    suspend fun delete(character: Character) = withContext(Dispatchers.IO) {
        writeLock.withLock {
            fileFor(character.id).delete()
            photos.delete(character.photoFile)
            _characters.update { list -> list.orEmpty().filterNot { it.id == character.id } }
        }
    }

    suspend fun duplicate(character: Character) {
        val now = System.currentTimeMillis()
        save(
            character.copy(
                id = newId(),
                name = "${character.name} (cópia)",
                photoFile = withContext(Dispatchers.IO) { photos.copy(character.photoFile) },
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    private fun loadAll(): List<Character> {
        val files = dir.listFiles { f -> f.extension == "json" }.orEmpty()
        return sorted(
            files.mapNotNull { file ->
                runCatching { json.decodeFromString(Character.serializer(), file.readText()) }.getOrNull()
            },
        )
    }

    private fun fileFor(id: String) = File(dir, "$id.json")

    private fun sorted(list: List<Character>) = list.sortedByDescending { it.updatedAt }
}
