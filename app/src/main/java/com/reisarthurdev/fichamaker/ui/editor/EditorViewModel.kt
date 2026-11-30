package com.reisarthurdev.fichamaker.ui.editor

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.reisarthurdev.fichamaker.FichaApp
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.model.InventoryEntry
import com.reisarthurdev.fichamaker.data.rules.CharacterStats
import com.reisarthurdev.fichamaker.data.rules.DndClasses
import com.reisarthurdev.fichamaker.data.rules.ItemCatalog
import com.reisarthurdev.fichamaker.data.storage.CharacterRepository
import com.reisarthurdev.fichamaker.data.storage.PhotoStorage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val NEW_CHARACTER_ID = "new"

typealias CharacterUpdate = (Character) -> Character

/**
 * Mantém um rascunho da ficha. Nada vai pro disco até [save]; se o usuário descartar,
 * as fotos importadas durante a edição são apagadas para não deixar lixo.
 */
class EditorViewModel(
    private val repository: CharacterRepository,
    private val photos: PhotoStorage,
    id: String?,
) : ViewModel() {
    private val original: Character? = id?.takeIf { it != NEW_CHARACTER_ID }?.let(repository::get)
    private val initial: Character = original ?: Character()
    val isNew: Boolean = original == null

    private val _draft = MutableStateFlow(initial)
    val draft: StateFlow<Character> = _draft.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    /** Fotos copiadas nesta edição e ainda não confirmadas por um save. */
    private val pendingPhotos = mutableSetOf<String>()

    fun hasChanges(): Boolean = _draft.value != initial

    fun update(transform: CharacterUpdate) = _draft.update(transform)

    fun setPhoto(context: Context, uri: Uri) {
        viewModelScope.launch {
            val name = photos.import(context, uri)
            if (name == null) {
                _messages.send("Não foi possível abrir essa imagem")
                return@launch
            }
            pendingPhotos += name
            update { it.copy(photoFile = name) }
        }
    }

    fun removePhoto() = update { it.copy(photoFile = null) }

    fun addItem(itemId: String, quantity: Int = 1) = update { c ->
        val item = ItemCatalog.get(itemId)
        c.copy(inventory = c.inventory + InventoryEntry(itemId = itemId, quantity = quantity, equipped = item?.equippable == true))
    }

    fun addStartingEquipment() {
        val cls = DndClasses.get(_draft.value.classId)
        cls.startingEquipment.forEach { (itemId, qty) -> addItem(itemId, qty) }
        viewModelScope.launch { _messages.send("Equipamento inicial de ${cls.name} adicionado") }
    }

    /** Descanso longo: PV cheios, espaços de magia de volta, metade dos dados de vida recuperados. */
    fun longRest() {
        update { c ->
            val recovered = maxOf(1, c.level / 2)
            c.copy(
                currentHp = null,
                tempHp = 0,
                hitDiceUsed = maxOf(0, c.hitDiceUsed - recovered),
                slotsUsed = List(9) { 0 },
                deathSuccesses = 0,
                deathFailures = 0,
            )
        }
        viewModelScope.launch { _messages.send("Descanso longo concluído") }
    }

    /** Retorna false se faltar o nome (único campo obrigatório). */
    suspend fun save(): Boolean {
        val current = _draft.value
        if (current.name.isBlank()) return false
        val stats = CharacterStats(current)
        val toSave = current.copy(
            name = current.name.trim(),
            // Guarda o PV calculado para a ficha continuar coerente se o modo automático for desligado depois.
            maxHp = stats.maxHp,
            updatedAt = System.currentTimeMillis(),
        )
        repository.save(toSave)
        // Limpa fotos que foram trocadas: as importadas e não usadas, e a antiga se mudou.
        (pendingPhotos - setOfNotNull(toSave.photoFile)).forEach(photos::delete)
        if (original?.photoFile != null && original.photoFile != toSave.photoFile) photos.delete(original.photoFile)
        pendingPhotos.clear()
        return true
    }

    override fun onCleared() {
        // Saiu sem salvar: descarta fotos importadas que ninguém referencia.
        pendingPhotos.forEach(photos::delete)
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as FichaApp
                EditorViewModel(app.repository, app.photos, createSavedStateHandle().get<String>("id"))
            }
        }
    }
}
