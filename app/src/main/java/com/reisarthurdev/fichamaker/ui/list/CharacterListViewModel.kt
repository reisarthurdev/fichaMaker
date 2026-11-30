package com.reisarthurdev.fichamaker.ui.list

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.reisarthurdev.fichamaker.FichaApp
import com.reisarthurdev.fichamaker.data.model.Character
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class CharacterListViewModel(private val app: FichaApp) : ViewModel() {
    private val repository = app.repository
    private val transfer = app.transfer

    val characters = repository.characters

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun delete(character: Character) = viewModelScope.launch { repository.delete(character) }

    /** Lê um .json (uma ficha ou um backup) escolhido pelo usuário e salva tudo como fichas novas. */
    fun import(uri: Uri) = viewModelScope.launch {
        val result = runCatching {
            val text = withContext(Dispatchers.IO) {
                app.contentResolver.openInputStream(uri)?.use { input ->
                    val bytes = input.readBytes()
                    require(bytes.size <= MAX_IMPORT_BYTES) { "Arquivo grande demais para ser uma ficha" }
                    bytes.decodeToString()
                } ?: error("Não foi possível abrir o arquivo")
            }
            val imported = withContext(Dispatchers.IO) { transfer.import(text) }
            imported.forEach { repository.save(it) }
            imported
        }
        _messages.send(
            result.fold(
                onSuccess = { list ->
                    if (list.size == 1) "Ficha \"${list.first().name}\" importada" else "${list.size} fichas importadas"
                },
                onFailure = { it.message ?: "Não foi possível importar" },
            ),
        )
    }

    /** Gera o .json no cache (pasta liberada pelo FileProvider) para o "Compartilhar". */
    suspend fun exportToCache(character: Character): File = withContext(Dispatchers.IO) {
        val dir = File(app.cacheDir, "exports").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() } // só o último export precisa existir
        File(dir, exportFileName(character)).apply { writeText(transfer.export(character)) }
    }

    /** Grava o .json no local que o usuário escolheu (Salvar como). */
    fun exportTo(uri: Uri, character: Character) = viewModelScope.launch {
        val result = runCatching {
            withContext(Dispatchers.IO) {
                app.contentResolver.openOutputStream(uri, "wt")?.use { it.write(transfer.export(character).toByteArray()) }
                    ?: error("Não foi possível criar o arquivo")
            }
        }
        _messages.send(if (result.isSuccess) "Ficha salva" else "Não foi possível salvar a ficha")
    }

    companion object {
        private const val MAX_IMPORT_BYTES = 20 * 1024 * 1024

        /** "Thorin Escudo-de-Carvalho" -> "Thorin_Escudo-de-Carvalho.json" */
        fun exportFileName(character: Character): String {
            val safe = character.name.trim().replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").trim('_').ifBlank { "ficha" }
            return "$safe.json"
        }

        val Factory = viewModelFactory {
            initializer { CharacterListViewModel(this[APPLICATION_KEY] as FichaApp) }
        }
    }
}
