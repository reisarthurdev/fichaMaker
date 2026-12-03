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
import com.reisarthurdev.fichamaker.data.model.SheetType
import com.reisarthurdev.fichamaker.data.model.fmSheet
import com.reisarthurdev.fichamaker.data.model.newSheet
import com.reisarthurdev.fichamaker.data.rules.FmStats
import com.reisarthurdev.fichamaker.data.rules.CharacterStats
import com.reisarthurdev.fichamaker.data.rules.ItemCatalog
import com.reisarthurdev.fichamaker.data.storage.CharacterRepository
import com.reisarthurdev.fichamaker.data.storage.PhotoStorage
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

const val NEW_CHARACTER_ID = "new"

typealias CharacterUpdate = (Character) -> Character

/** Espera depois da última edição antes de gravar: evita escrever no disco a cada letra digitada. */
private const val AUTOSAVE_DELAY_MS = 400L

/**
 * Edita uma ficha com salvamento automático. Toda mudança vai para o disco ~0,4 s depois,
 * desde que a ficha tenha nome (único campo obrigatório). Isso também alimenta a sala em
 * tempo real: o que é salvo aqui é o que o mestre vê.
 */
@OptIn(FlowPreview::class)
class EditorViewModel(
    private val repository: CharacterRepository,
    private val photos: PhotoStorage,
    id: String?,
    newType: SheetType,
) : ViewModel() {
    private val original: Character? = id?.takeIf { it != NEW_CHARACTER_ID }?.let(repository::get)
    private val initial: Character = original ?: newSheet(newType)
    val isNew: Boolean = original == null

    private val _draft = MutableStateFlow(initial)
    val draft: StateFlow<Character> = _draft.asStateFlow()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private val saveLock = Mutex()

    /** Último rascunho gravado (para não regravar o que não mudou). */
    private var lastSavedDraft: Character? = original

    /** Foto que está gravada no disco como parte da ficha salva. */
    private var committedPhoto: String? = original?.photoFile

    /** Fotos importadas nesta edição que ainda não viraram parte de uma ficha salva. */
    private val pendingPhotos = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            _draft.drop(1).debounce(AUTOSAVE_DELAY_MS).collect { saveNow() }
        }
    }

    fun update(transform: CharacterUpdate) = _draft.update(transform)

    /** Ficha com nome pode ser salva; sem nome, não. */
    val canSave: Boolean get() = _draft.value.name.isNotBlank()

    /** Algo foi editado e ainda não está no disco? */
    fun hasUnsavedChanges(): Boolean = _draft.value != (lastSavedDraft ?: initial)

    /** Grava agora (usado ao sair da tela). Devolve false se não deu para salvar por falta de nome. */
    suspend fun flush(): Boolean {
        if (!canSave) return false
        saveNow()
        return true
    }

    private suspend fun saveNow() = saveLock.withLock {
        val current = _draft.value
        if (current.name.isBlank() || current == lastSavedDraft) return@withLock
        val toSave = prepareForSave(current)
        repository.save(toSave)
        lastSavedDraft = current
        cleanUpPhotos(keep = toSave.photoFile)
    }

    /** Guarda o PV calculado para a ficha continuar coerente se o modo automático for desligado depois. */
    private fun prepareForSave(current: Character): Character {
        val named = current.copy(name = current.name.trim(), updatedAt = System.currentTimeMillis())
        return when (current.sheetType) {
            SheetType.DND -> named.copy(maxHp = CharacterStats(current).baseMaxHp)
            SheetType.FM -> named.copy(fm = current.fmSheet.copy(maxHp = FmStats(current.fmSheet).maxHp))
            SheetType.MONSTER, SheetType.BRUTAL -> named
        }
    }

    /** Depois de salvar: apaga a foto antiga se mudou e as importadas que acabaram não usadas. */
    private fun cleanUpPhotos(keep: String?) {
        if (committedPhoto != null && committedPhoto != keep) photos.delete(committedPhoto)
        pendingPhotos.filter { it != keep }.forEach(photos::delete)
        pendingPhotos.clear()
        committedPhoto = keep
    }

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
        // Já entra equipado se for arma/armadura que a classe sabe usar.
        val equip = item != null && CharacterStats(c).canEquip(item)
        c.copy(inventory = c.inventory + InventoryEntry(itemId = itemId, quantity = quantity, equipped = equip))
    }

    /**
     * Kit inicial: na primeira vez adiciona tudo; depois, só o que estiver faltando
     * (somando na quantidade de um item que já existe, em vez de duplicar a linha).
     */
    fun addStartingEquipment() {
        val missing = CharacterStats(_draft.value).missingStartingEquipment
        if (missing.isEmpty()) return
        update { c ->
            val stats = CharacterStats(c)
            val inventory = c.inventory.toMutableList()
            missing.forEach { (item, quantity) ->
                val index = inventory.indexOfFirst { it.itemId == item.id }
                if (index >= 0) {
                    inventory[index] = inventory[index].copy(quantity = inventory[index].quantity + quantity)
                } else {
                    inventory += InventoryEntry(itemId = item.id, quantity = quantity, equipped = stats.canEquip(item))
                }
            }
            c.copy(inventory = inventory)
        }
        viewModelScope.launch {
            _messages.send("Adicionado: " + missing.joinToString(", ") { (item, qty) -> if (qty > 1) "$qty× ${item.name}" else item.name })
        }
    }

    /** Descanso longo: PV cheios, espaços de magia de volta, metade dos dados de vida recuperados. */
    fun longRest() {
        update { c ->
            val recovered = maxOf(1, CharacterStats(c).totalLevel / 2)
            c.copy(
                currentHp = null,
                tempHp = 0,
                hitDiceUsed = maxOf(0, c.hitDiceUsed - recovered),
                slotsUsed = List(9) { 0 },
                pactSlotsUsed = 0,
                deathSuccesses = 0,
                deathFailures = 0,
            )
        }
        viewModelScope.launch { _messages.send("Descanso longo concluído") }
    }

    override fun onCleared() {
        val current = _draft.value
        if (current.name.isNotBlank() && current != lastSavedDraft) {
            // A tela fechou antes do salvamento automático: grava pelo escopo do repositório.
            val toSave = prepareForSave(current)
            repository.saveInBackground(toSave)
            cleanUpPhotos(keep = toSave.photoFile)
        } else {
            // Nada a salvar (ou ficha sem nome descartada): apaga fotos importadas que ficaram órfãs.
            pendingPhotos.filter { it != committedPhoto }.forEach(photos::delete)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as FichaApp
                val args = createSavedStateHandle()
                val type = args.get<String>("type")?.let { name -> SheetType.entries.firstOrNull { it.name == name } }
                EditorViewModel(app.repository, app.photos, args.get<String>("id"), type ?: SheetType.DND)
            }
        }
    }
}
