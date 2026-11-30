package com.reisarthurdev.fichamaker.ui.editor

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.ui.text.input.ImeAction
import com.reisarthurdev.fichamaker.data.rules.matches
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AssistChip
import androidx.compose.material3.InputChip
import androidx.compose.ui.text.style.TextAlign
import com.reisarthurdev.fichamaker.data.rules.Languages
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.model.Coins
import com.reisarthurdev.fichamaker.data.model.InventoryEntry
import com.reisarthurdev.fichamaker.data.rules.CharacterStats
import com.reisarthurdev.fichamaker.data.rules.Item
import com.reisarthurdev.fichamaker.data.rules.ItemCatalog
import com.reisarthurdev.fichamaker.data.rules.ItemCategory
import com.reisarthurdev.fichamaker.data.rules.ResolvedEntry
import com.reisarthurdev.fichamaker.data.rules.formatKg
import com.reisarthurdev.fichamaker.ui.components.HelpText
import com.reisarthurdev.fichamaker.ui.components.IntField
import com.reisarthurdev.fichamaker.ui.components.animatePlacement
import com.reisarthurdev.fichamaker.ui.components.SectionCard
import com.reisarthurdev.fichamaker.ui.components.Stepper
import com.reisarthurdev.fichamaker.ui.components.TabColumn
import com.reisarthurdev.fichamaker.ui.components.TextAreaField

@Composable
fun InventoryTab(
    character: Character,
    stats: CharacterStats,
    onUpdate: (CharacterUpdate) -> Unit,
    onAddItem: (String) -> Unit,
    onAddStartingEquipment: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCatalog by remember { mutableStateOf(false) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var editingCustom by remember { mutableStateOf<InventoryEntry?>(null) }
    var pendingRemoval by remember { mutableStateOf<ResolvedEntry?>(null) }

    fun updateEntry(id: String, transform: (InventoryEntry) -> InventoryEntry) = onUpdate { c ->
        c.copy(inventory = c.inventory.map { if (it.id == id) transform(it) else it })
    }

    TabColumn(modifier) {
        SectionCard("Moedas") {
            CoinsRow(character.coins) { coins -> onUpdate { it.copy(coins = coins) } }
            HelpText("Cobre, prata, electro, ouro e platina. 1 PO = 10 PP = 100 PC; 1 PE = 5 PP; 1 PL = 10 PO.")
        }

        SectionCard("Carga") {
            val ratio = (stats.carriedKg / stats.capacityKg).toFloat()
            Text(
                "${formatKg(stats.carriedKg)} de ${formatKg(stats.capacityKg)}",
                style = MaterialTheme.typography.titleMedium,
                color = if (ratio > 1f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            LinearProgressIndicator(progress = { ratio.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(8.dp))
            HelpText("Peso de tudo no inventário. O limite é FOR × 7,5 kg; acima disso você não consegue carregar.")
        }

        // Seção de itens num tom mais claro que as outras, para destacar o que mais se mexe.
        SectionCard("Itens", containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showCatalog = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Adicionar item", Modifier.padding(start = 8.dp))
                }
                // Liberado só enquanto faltar algum item do kit da classe.
                OutlinedButton(
                    onClick = onAddStartingEquipment,
                    enabled = stats.missingStartingEquipment.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Equip. inicial", Modifier.padding(start = 8.dp))
                }
            }

            if (stats.inventory.isEmpty()) {
                Text(
                    "Inventário vazio.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Equipados primeiro, depois por categoria e nome. Cada linha tem chave própria e anima a
            // mudança de posição: ao equipar, o item desliza para cima; ao desequipar, desce.
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                stats.inventory
                    .sortedWith(compareBy({ !it.entry.equipped }, { it.item?.category?.ordinal ?: Int.MAX_VALUE }, { it.name }))
                    .forEach { resolved ->
                        key(resolved.entry.id) {
                            InventoryRow(
                                modifier = Modifier.animatePlacement(),
                                resolved = resolved,
                                canEquip = resolved.item?.let(stats::canEquip) == true,
                                onQuantityChange = { q -> updateEntry(resolved.entry.id) { it.copy(quantity = q) } },
                                onToggleEquip = { updateEntry(resolved.entry.id) { it.copy(equipped = !it.equipped) } },
                                onEdit = if (resolved.item == null) ({ editingCustom = resolved.entry }) else null,
                                onDelete = { pendingRemoval = resolved },
                            )
                        }
                    }
            }
        }

        SectionCard("Proficiências e idiomas") {
            ClassProficiencies(stats)
            HelpText("Proficiência significa que você soma o bônus de proficiência ao usar aquilo. Sem ela, armaduras dão desvantagem e armas não somam o bônus.")
            LanguagesSection(stats, onUpdate)
            TextAreaField(
                value = character.proficienciesText,
                onValueChange = { v -> onUpdate { it.copy(proficienciesText = v) } },
                label = "Outras proficiências (homebrew, talentos...)",
            )
        }
    }

    pendingRemoval?.let { resolved ->
        AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text("Remover item?") },
            text = {
                Text(
                    "\"${resolved.name}\"" +
                        (if (resolved.entry.quantity > 1) " (×${resolved.entry.quantity})" else "") +
                        " será removido do inventário.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdate { c -> c.copy(inventory = c.inventory.filterNot { it.id == resolved.entry.id }) }
                    pendingRemoval = null
                }) { Text("Remover") }
            },
            dismissButton = { TextButton(onClick = { pendingRemoval = null }) { Text("Cancelar") } },
        )
    }

    if (showCatalog) {
        ItemCatalogDialog(
            onAdd = { item -> onAddItem(item.id) },
            onCustom = { showCustomDialog = true },
            onDismiss = { showCatalog = false },
        )
    }
    if (showCustomDialog || editingCustom != null) {
        CustomItemDialog(
            initial = editingCustom,
            onConfirm = { entry ->
                onUpdate { c ->
                    val exists = c.inventory.any { it.id == entry.id }
                    c.copy(inventory = if (exists) c.inventory.map { if (it.id == entry.id) entry else it } else c.inventory + entry)
                }
                showCustomDialog = false
                editingCustom = null
            },
            onDismiss = {
                showCustomDialog = false
                editingCustom = null
            },
        )
    }
}

@Composable
private fun CoinsRow(coins: Coins, onChange: (Coins) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        IntField(coins.cp, { onChange(coins.copy(cp = it)) }, "PC", Modifier.weight(1f))
        IntField(coins.sp, { onChange(coins.copy(sp = it)) }, "PP", Modifier.weight(1f))
        IntField(coins.ep, { onChange(coins.copy(ep = it)) }, "PE", Modifier.weight(1f))
        IntField(coins.gp, { onChange(coins.copy(gp = it)) }, "PO", Modifier.weight(1f))
        IntField(coins.pp, { onChange(coins.copy(pp = it)) }, "PL", Modifier.weight(1f))
    }
}

@Composable
private fun InventoryRow(
    resolved: ResolvedEntry,
    modifier: Modifier = Modifier,
    /** false para armadura/escudo que a classe não sabe usar. */
    canEquip: Boolean,
    onQuantityChange: (Int) -> Unit,
    onToggleEquip: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: () -> Unit,
) {
    val entry = resolved.entry
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (entry.equipped) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(resolved.name, style = MaterialTheme.typography.titleSmall)
                    if (resolved.item?.armor != null && !canEquip) {
                        Text(
                            "Sua classe não tem treino com este tipo de armadura" +
                                if (entry.equipped) ": não conta na CA." else ".",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (resolved.details.isNotBlank()) {
                        Text(
                            resolved.details,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (onEdit != null) {
                    IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Editar item") }
                }
                IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Remover item") }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (resolved.item?.equippable == true) {
                    FilterChip(
                        selected = entry.equipped,
                        onClick = onToggleEquip,
                        // Sem treino não equipa; se já estava equipado (ex.: trocou de classe), ainda dá pra tirar.
                        enabled = canEquip || entry.equipped,
                        label = { Text(if (entry.equipped) "Equipado" else "Equipar") },
                        leadingIcon = if (entry.equipped) ({ Icon(Icons.Filled.Check, null, Modifier.size(18.dp)) }) else null,
                    )
                }
                Spacer(Modifier.weight(1f))
                Stepper(entry.quantity, onQuantityChange, 1..9_999)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ItemCatalogDialog(onAdd: (Item) -> Unit, onCustom: () -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<ItemCategory?>(null) }
    // Quantas unidades de cada item foram adicionadas nesta abertura do catálogo.
    // Mostrado no próprio item: não depende de notificação, que ficava cortada no rodapé do diálogo.
    val added = remember { mutableStateMapOf<String, Int>() }
    val results = remember(query, category) {
        ItemCatalog.all.filter { item -> (category == null || item.category == category) && item.matches(query) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        // Borda a borda: os insets das barras do sistema chegam ao Scaffold, então o último item
        // não fica escondido atrás da barra de navegação.
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text("Catálogo de itens")
                            val total = added.values.sum()
                            if (total > 0) {
                                Text(
                                    "$total adicionado${if (total > 1) "s" else ""} ao inventário",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Fechar") }
                    },
                    actions = {
                        FilledTonalButton(
                            onClick = {
                                onDismiss()
                                onCustom()
                            },
                            modifier = Modifier.padding(end = 8.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Personalizado", Modifier.padding(start = 8.dp))
                        }
                    },
                )
            },
        ) { padding ->
            Column(
                Modifier
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .imePadding(), // teclado aberto não cobre o fim da lista
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    // Sem autocorreção: ela trocava palavras ("de" → "dê") e a busca não achava nada.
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
                    FilterChip(selected = category == null, onClick = { category = null }, label = { Text("Todos") })
                    ItemCategory.entries.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                    }
                }
                HorizontalDivider()
                LazyColumn(Modifier.weight(1f)) {
                    items(results, key = { it.id }) { item ->
                        ListItem(
                            headlineContent = { Text(item.name) },
                            supportingContent = { Text(item.summary()) },
                            trailingContent = {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(item.cost, style = MaterialTheme.typography.labelLarge)
                                    added[item.id]?.let { count ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = "Adicionado",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                "×$count",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            },
                            overlineContent = { Text(item.category.label) },
                            modifier = Modifier.clickable {
                                onAdd(item)
                                added[item.id] = (added[item.id] ?: 0) + 1
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomItemDialog(initial: InventoryEntry?, onConfirm: (InventoryEntry) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial?.customName.orEmpty()) }
    var weight by remember { mutableStateOf(initial?.customWeightKg?.takeIf { it > 0 }?.toString()?.replace('.', ',').orEmpty()) }
    var description by remember { mutableStateOf(initial?.customDescription.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Item personalizado" else "Editar item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Nome") }, singleLine = true)
                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = it.filter { ch -> ch.isDigit() || ch == ',' || ch == '.' } },
                    label = { Text("Peso (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                OutlinedTextField(description, { description = it }, label = { Text("Descrição / efeito") }, minLines = 2)
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    val base = initial ?: InventoryEntry()
                    onConfirm(
                        base.copy(
                            customName = name.trim(),
                            customWeightKg = weight.replace(',', '.').toDoubleOrNull() ?: 0.0,
                            customDescription = description.trim(),
                        ),
                    )
                },
            ) { Text(if (initial == null) "Adicionar" else "Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** O que a classe já sabe usar, linha a linha; tipos que a classe não tem ("Nenhuma") ficam de fora. */
@Composable
private fun ClassProficiencies(stats: CharacterStats) {
    val cls = stats.dndClass
    val rows = listOf(
        "Armaduras" to cls.armorText,
        "Armas" to cls.weaponText,
        "Ferramentas" to cls.toolText,
        "Testes de resistência" to cls.savingThrows.joinToString(", ") { it.label },
    ).filter { (_, value) -> value.isNotBlank() && value != "Nenhuma" }

    Text("Proficiências de ${cls.name}", style = MaterialTheme.typography.titleSmall)
    rows.forEach { (label, value) ->
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/**
 * Idiomas como chips: os fixos (raça/classe) aparecem travados; os escolhidos têm × para remover.
 * O limite de escolhas é a soma dos extras da raça e do antecedente.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LanguagesSection(stats: CharacterStats, onUpdate: (CharacterUpdate) -> Unit) {
    var picking by remember { mutableStateOf(false) }

    Text("Idiomas", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        stats.fixedLanguages.forEach { LockedChip(it) }
        stats.chosenLanguages.forEach { language ->
            RemovableChip(language) { onUpdate { it.copy(languages = it.languages - language) } }
        }
    }
    OutlinedButton(
        onClick = { picking = true },
        enabled = stats.canAddLanguage,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(
            "Adicionar idioma (${stats.chosenLanguages.size}/${stats.languagePicksAllowed})",
            Modifier.padding(start = 8.dp),
        )
    }
    if (stats.languagePicksAllowed == 0) {
        HelpText("Sua raça e antecedente não dão idiomas extras.")
    }

    if (picking) {
        PickerDialog(
            title = "Adicionar idioma",
            groups = listOf("Comuns" to Languages.standard, "Exóticos" to Languages.exotic),
            exclude = (stats.fixedLanguages + stats.chosenLanguages).toSet(),
            onPick = { language -> onUpdate { it.copy(languages = it.languages + language) } },
            onDismiss = { picking = false },
        )
    }
}

/** Proficiência fixa (da raça ou da classe): mostrada, mas não removível. */
@Composable
private fun LockedChip(label: String) {
    AssistChip(
        onClick = {},
        enabled = false,
        label = { Text(label) },
        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = "Fixo", modifier = Modifier.size(16.dp)) },
    )
}

@Composable
private fun RemovableChip(label: String, onRemove: () -> Unit) {
    InputChip(
        selected = true,
        onClick = onRemove,
        label = { Text(label) },
        trailingIcon = { Icon(Icons.Filled.Close, contentDescription = "Remover $label", modifier = Modifier.size(16.dp)) },
    )
}

/** Lista agrupada; tocar numa opção adiciona e fecha. Já conhecidas não aparecem. */
@Composable
private fun PickerDialog(
    title: String,
    groups: List<Pair<String, List<String>>>,
    exclude: Set<String>,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                groups.forEach { (group, options) ->
                    val available = options.filterNot { it in exclude }
                    if (available.isNotEmpty()) {
                        Text(
                            group,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                        )
                        available.forEach { option ->
                            Text(
                                option,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onPick(option)
                                        onDismiss()
                                    }
                                    .padding(vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
