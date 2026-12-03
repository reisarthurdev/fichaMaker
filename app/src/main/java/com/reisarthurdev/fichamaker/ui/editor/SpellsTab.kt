package com.reisarthurdev.fichamaker.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.reisarthurdev.fichamaker.data.model.SpellInfo
import com.reisarthurdev.fichamaker.data.rules.SpellCatalog
import com.reisarthurdev.fichamaker.data.rules.matches
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.model.SpellEntry
import com.reisarthurdev.fichamaker.data.rules.CharacterStats
import com.reisarthurdev.fichamaker.data.rules.Rules
import com.reisarthurdev.fichamaker.ui.components.DropdownField
import com.reisarthurdev.fichamaker.ui.components.HelpText
import com.reisarthurdev.fichamaker.ui.components.SectionCard
import com.reisarthurdev.fichamaker.ui.components.StatTile
import com.reisarthurdev.fichamaker.ui.components.TabColumn

private fun levelLabel(level: Int) = if (level == 0) "Truques" else "${level}º círculo"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpellsTab(
    character: Character,
    stats: CharacterStats,
    onUpdate: (CharacterUpdate) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCatalog by remember { mutableStateOf(false) }
    var showCustomDialog by remember { mutableStateOf(false) }
    val casting = stats.spellcasting

    TabColumn(modifier) {
        if (casting == null || !stats.canCastSpells) {
            SectionCard("Conjuração") {
                Text(blockedCastingMessage(stats), style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            // Com multiclasse, cada classe conjura com o próprio atributo: uma linha de números por classe.
            stats.castings.forEach { (source, info) ->
                if (stats.castings.size > 1) Text(source.label, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Atributo", info.ability.short, Icons.Filled.Psychology, Modifier.weight(1f))
                    StatTile("CD de resistência", "${info.saveDc}", Icons.Filled.AutoAwesome, Modifier.weight(1f))
                    StatTile("Ataque mágico", Rules.formatModifier(info.attackBonus), Icons.Filled.GpsFixed, Modifier.weight(1f))
                }
            }
            HelpText(
                "Atributo: o que move sua magia. " +
                    "CD: número que o alvo precisa igualar na resistência pra evitar o efeito (8 + proficiência + modificador). " +
                    "Ataque mágico: somado ao d20 em magias que pedem jogada de ataque.",
            )
            if (!stats.isMulticlass) {
                val note = stats.dndClass.castingNote.ifBlank {
                    "Sua subclasse conhece algumas magias de mago, escolhidas principalmente de escolas específicas."
                }
                HelpText(note)
            } else if (stats.castings.size > 1) {
                HelpText("Multiclasse: os espaços de magia somam os níveis de conjurador das classes; cada magia usa o atributo da classe que a ensinou.")
            }
            val prepared = character.spells.count { it.level > 0 && it.prepared }
            stats.castings.forEach { (source, info) ->
                info.preparedLimit?.let { limit ->
                    Text(
                        "Magias preparadas" + (if (stats.castings.size > 1) " (${source.label})" else "") + ": até $limit",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            val totalLimit = stats.castings.mapNotNull { it.second.preparedLimit }.takeIf { it.isNotEmpty() }?.sum()
            if (totalLimit != null) {
                Text(
                    "Preparadas agora: $prepared",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (prepared > totalLimit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HelpText("Marque as magias preparadas hoje na lista abaixo. Truques não contam.")
            }
        }

        if (stats.spellSlots.any { it > 0 }) {
            val pact = stats.isPactCaster
            SectionCard(
                title = if (pact) "Espaços de Magia de Pacto" else "Espaços de magia",
                action = {
                    TextButton(onClick = { onUpdate { it.copy(slotsUsed = List(9) { 0 }) } }) { Text("Restaurar") }
                },
            ) {
                HelpText(
                    "Cada magia de 1º círculo ou mais gasta um espaço do mesmo círculo ou maior (em maior, costuma ficar mais forte). " +
                        (if (pact) "Os de pacto voltam em descanso curto. " else "Voltam no descanso longo. ") +
                        "Toque num círculo cheio para marcar como gasto.",
                )
                stats.spellSlots.forEachIndexed { index, total ->
                    if (total > 0) {
                        val used = character.slotsUsed.getOrElse(index) { 0 }.coerceAtMost(total)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(levelLabel(index + 1), Modifier.width(96.dp))
                            FlowRow {
                                repeat(total) { slot ->
                                    val spent = slot < used
                                    IconToggleButton(
                                        checked = spent,
                                        onCheckedChange = {
                                            val newUsed = if (spent) slot else slot + 1
                                            onUpdate { c ->
                                                val list = c.slotsUsed.toMutableList().apply { while (size < 9) add(0) }
                                                list[index] = newUsed
                                                c.copy(slotsUsed = list)
                                            }
                                        },
                                    ) {
                                        Icon(
                                            if (spent) Icons.Outlined.Circle else Icons.Filled.Circle,
                                            contentDescription = if (spent) "Espaço gasto" else "Espaço disponível",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (stats.separatePactSlots.any { it > 0 }) {
            val slotLevel = stats.separatePactSlots.indexOfLast { it > 0 } + 1
            val total = stats.separatePactSlots[slotLevel - 1]
            SectionCard(
                title = "Espaços de Magia de Pacto",
                action = { TextButton(onClick = { onUpdate { it.copy(pactSlotsUsed = 0) } }) { Text("Restaurar") } },
            ) {
                HelpText("Do bruxo, separados dos outros: todos de ${slotLevel}º círculo e voltam no descanso curto.")
                val used = character.pactSlotsUsed.coerceAtMost(total)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(levelLabel(slotLevel), Modifier.width(96.dp))
                    repeat(total) { slot ->
                        val spent = slot < used
                        IconToggleButton(
                            checked = spent,
                            onCheckedChange = { onUpdate { it.copy(pactSlotsUsed = if (spent) slot else slot + 1) } },
                        ) {
                            Icon(
                                if (spent) Icons.Outlined.Circle else Icons.Filled.Circle,
                                contentDescription = if (spent) "Espaço gasto" else "Espaço disponível",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        if (stats.canCastSpells) {
            HelpText(
                (if (stats.hasCantrips) "Truques podem ser conjurados à vontade, sem gastar espaço. " else "") +
                    "Registre as magias que o personagem conhece ou tem no grimório. " +
                    "Agora dá pra adicionar até o ${stats.maxSpellLevel}º círculo.",
            )
        }
        Button(
            onClick = { showCatalog = true },
            enabled = stats.canCastSpells,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Adicionar magia", Modifier.padding(start = 8.dp))
        }

        if (character.spells.isEmpty()) {
            Text(
                "Nenhuma magia registrada.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        character.spells.groupBy { it.level }.toSortedMap().forEach { (level, spells) ->
            SectionCard(levelLabel(level)) {
                spells.sortedBy { it.name }.forEach { spell ->
                    SpellRow(
                        spell = spell,
                        showPrepared = level > 0 && stats.dndClass.preparesSpells,
                        onTogglePrepared = { checked ->
                            onUpdate { c -> c.copy(spells = c.spells.map { if (it.id == spell.id) it.copy(prepared = checked) else it }) }
                        },
                        onDelete = { onUpdate { c -> c.copy(spells = c.spells.filterNot { it.id == spell.id }) } },
                    )
                }
            }
        }
    }

    if (showCatalog) {
        SpellCatalogDialog(
            levels = stats.learnableSpellLevels,
            classIds = stats.spellListClassIds,
            className = stats.casterSources
                .map { if (it.spellListClassId == "wizard") "Mago" else it.entry.dndClass.name }
                .distinct()
                .joinToString("/"),
            known = character.spells.map { it.name }.toSet(),
            onAdd = { info -> onUpdate { c -> c.copy(spells = c.spells + info.toEntry()) } },
            onCustom = {
                showCatalog = false
                showCustomDialog = true
            },
            onDismiss = { showCatalog = false },
        )
    }

    if (showCustomDialog) {
        AddSpellDialog(
            levels = stats.learnableSpellLevels,
            onConfirm = { spell ->
                onUpdate { it.copy(spells = it.spells + spell) }
                showCustomDialog = false
            },
            onDismiss = { showCustomDialog = false },
        )
    }
}

@Composable
private fun SpellRow(
    spell: SpellEntry,
    showPrepared: Boolean,
    onTogglePrepared: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (showPrepared) {
            Checkbox(checked = spell.prepared, onCheckedChange = onTogglePrepared)
        }
        Column(Modifier.weight(1f)) {
            Text(spell.name, style = MaterialTheme.typography.bodyLarge)
            if (spell.notes.isNotBlank()) {
                Text(spell.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Remover magia") }
    }
}

/**
 * Catálogo de magias em tela cheia: busca, filtro por círculo e, por padrão, só a lista da classe.
 * Só aparecem os círculos que o personagem já alcança. Magia já na ficha fica marcada e não duplica.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpellCatalogDialog(
    levels: List<Int>,
    classIds: List<String>,
    className: String,
    known: Set<String>,
    onAdd: (SpellInfo) -> Unit,
    onCustom: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val catalog by produceState<List<SpellInfo>?>(null) { value = SpellCatalog.load(context) }
    var query by remember { mutableStateOf("") }
    var level by remember { mutableStateOf<Int?>(null) }
    var onlyMyClass by remember { mutableStateOf(true) }
    val results = remember(catalog, query, level, onlyMyClass) {
        catalog.orEmpty().filter { spell ->
            spell.level in levels &&
                (level == null || spell.level == level) &&
                (!onlyMyClass || spell.classes.any { it in classIds }) &&
                spell.matches(query)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        // Borda a borda, como o catálogo de itens: o último item não fica atrás da barra de navegação.
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = { Text("Magias") },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Fechar") }
                    },
                    actions = {
                        FilledTonalButton(onClick = onCustom, modifier = Modifier.padding(end = 8.dp)) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Personalizada", Modifier.padding(start = 8.dp))
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                Modifier
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .imePadding(),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
                Row(
                    Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = onlyMyClass,
                        onClick = { onlyMyClass = !onlyMyClass },
                        label = { Text("Só $className") },
                    )
                    FilterChip(selected = level == null, onClick = { level = null }, label = { Text("Todos") })
                    levels.forEach { l ->
                        FilterChip(selected = level == l, onClick = { level = l }, label = { Text(levelLabel(l)) })
                    }
                }
                HorizontalDivider()
                if (catalog == null) {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
                LazyColumn(Modifier.weight(1f)) {
                    items(results, key = { it.englishName }) { spell ->
                        val added = spell.name in known
                        ListItem(
                            overlineContent = {
                                Text(levelLabel(spell.level) + if (spell.concentration) " • Concentração" else "")
                            },
                            headlineContent = { Text(spell.name) },
                            supportingContent = {
                                Column {
                                    Text(spell.summary)
                                    Text(
                                        spell.details,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                            trailingContent = {
                                if (added) {
                                    Icon(Icons.Filled.Check, contentDescription = "Já na ficha", tint = MaterialTheme.colorScheme.primary)
                                }
                            },
                            modifier = Modifier.clickable(enabled = !added) { onAdd(spell) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddSpellDialog(levels: List<Int>, onConfirm: (SpellEntry) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    // Só os círculos que o personagem já acessa (e truques, se a classe tiver).
    var level by remember { mutableIntStateOf(levels.first()) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nova magia") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nome") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                DropdownField(
                    label = "Nível",
                    options = levels,
                    selected = level,
                    optionLabel = ::levelLabel,
                    onSelect = { level = it },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    notes, { notes = it },
                    label = { Text("Notas (alcance, dano, componentes...)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onConfirm(SpellEntry(name = name.trim(), level = level, notes = notes.trim())) },
            ) { Text("Adicionar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Explica por que a aba de magias está bloqueada para esta classe/nível. */
private fun blockedCastingMessage(stats: CharacterStats): String {
    val cls = stats.dndClass
    val start = stats.castingStartsAt
    return if (start != null) {
        "${cls.name} começa a conjurar magias no nível $start."
    } else {
        val casterSubclasses = cls.subclasses.filter { it.thirdCasterAbility != null }
        if (casterSubclasses.isEmpty()) {
            "${cls.name} não conjura magias."
        } else {
            "${cls.name} não conjura magias, exceto com a subclasse " +
                "${casterSubclasses.joinToString(" ou ") { it.name }} (nível ${cls.subclassLevel})."
        }
    }
}
