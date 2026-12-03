package com.reisarthurdev.fichamaker.ui.editor

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.model.NamedEntry
import com.reisarthurdev.fichamaker.data.rules.Rules
import com.reisarthurdev.fichamaker.ui.components.HelpText
import com.reisarthurdev.fichamaker.ui.components.IntField
import com.reisarthurdev.fichamaker.ui.components.LabeledRow
import com.reisarthurdev.fichamaker.ui.components.SectionCard
import com.reisarthurdev.fichamaker.ui.components.Stepper
import com.reisarthurdev.fichamaker.ui.components.TextAreaField

/** O que toda aba "Básico" precisa para foto e nome, seja qual for o tipo de ficha. */
class SheetIdentity(
    val nameError: Boolean,
    val onPickPhoto: () -> Unit,
    val onRemovePhoto: () -> Unit,
)

/** Foto, nome (obrigatório) e, se [playerLabel] não for nulo, o nome do jogador. */
@Composable
fun IdentityFields(
    character: Character,
    onUpdate: (CharacterUpdate) -> Unit,
    identity: SheetIdentity,
    nameLabel: String,
    playerLabel: String? = "Jogador",
) {
    PhotoHeader(character, identity.onPickPhoto, identity.onRemovePhoto)
    val missingName = identity.nameError && character.name.isBlank()
    OutlinedTextField(
        value = character.name,
        onValueChange = { v -> onUpdate { it.copy(name = v) } },
        label = { Text("$nameLabel *") },
        isError = missingName,
        supportingText = if (missingName) ({ Text("Obrigatório") }) else null,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    if (playerLabel != null) {
        OutlinedTextField(
            value = character.playerName,
            onValueChange = { v -> onUpdate { it.copy(playerName = v) } },
            label = { Text(playerLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Lista editável de entradas (ações, feitiços, talentos, itens). Cada uma tem nome, texto
 * e, se [amountLabel] existir, um número (custo em PE, quantidade...). Excluir pede confirmação.
 */
@Composable
fun EntryListSection(
    title: String,
    entries: List<NamedEntry>,
    onChange: (List<NamedEntry>) -> Unit,
    addLabel: String,
    modifier: Modifier = Modifier,
    help: String? = null,
    amountLabel: String? = null,
    defaultAmount: Int = 0,
    emptyText: String = "Nada aqui ainda.",
) {
    var pendingDelete by remember { mutableStateOf<NamedEntry?>(null) }
    fun replace(entry: NamedEntry) = onChange(entries.map { if (it.id == entry.id) entry else it })

    SectionCard(title, modifier.animateContentSize()) {
        if (entries.isEmpty()) {
            HelpText(emptyText, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
        entries.forEach { entry ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = entry.name,
                            onValueChange = { replace(entry.copy(name = it)) },
                            label = { Text("Nome") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        if (amountLabel != null) {
                            IntField(
                                value = entry.amount,
                                onValueChange = { replace(entry.copy(amount = it)) },
                                label = amountLabel,
                                range = 0..9_999,
                                modifier = Modifier.width(96.dp),
                            )
                        }
                        IconButton(onClick = { pendingDelete = entry }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Excluir ${entry.name}")
                        }
                    }
                    OutlinedTextField(
                        value = entry.description,
                        onValueChange = { replace(entry.copy(description = it)) },
                        label = { Text("Descrição") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        FilledTonalButton(
            onClick = { onChange(entries + NamedEntry(amount = defaultAmount)) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(addLabel, Modifier.padding(start = 8.dp))
        }
    }

    pendingDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Excluir ${entry.name.ifBlank { "entrada" }}?") },
            confirmButton = {
                Button(onClick = {
                    onChange(entries.filterNot { it.id == entry.id })
                    pendingDelete = null
                }) { Text("Excluir") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") } },
        )
    }
}

/** Contador de PV com barra: atual, máximo e temporários. */
@Composable
fun HitPointsCard(
    current: Int,
    max: Int,
    temp: Int,
    onCurrentChange: (Int) -> Unit,
    onTempChange: (Int) -> Unit,
    title: String = "Pontos de vida",
    content: @Composable () -> Unit = {},
) {
    SectionCard(title) {
        Text(
            "$current / $max" + if (temp > 0) "  (+$temp temp.)" else "",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        LinearProgressIndicator(
            progress = { current.toFloat() / max.coerceAtLeast(1) },
            modifier = Modifier.fillMaxWidth().height(8.dp),
        )
        LabeledRow("PV atuais") { Stepper(current, onCurrentChange, 0..max) }
        LabeledRow("PV temporários") { Stepper(temp, onTempChange, 0..999) }
        content()
    }
}

/** Recurso gasto e recuperado (PE, estamina, integridade da alma): mostra "restantes / total". */
@Composable
fun ResourceCard(title: String, remaining: Int, max: Int, onRemainingChange: (Int) -> Unit, help: String? = null) {
    SectionCard(title) {
        Text(
            "$remaining / $max",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        LinearProgressIndicator(
            progress = { remaining.toFloat() / max.coerceAtLeast(1) },
            modifier = Modifier.fillMaxWidth().height(8.dp),
        )
        LabeledRow("Restantes") { Stepper(remaining, onRemainingChange, 0..max) }
    }
}

/**
 * Cartão de atributo: nome, valor grande, modificador e − / + no valor base.
 * [note] aparece embaixo (bônus de origem, por exemplo).
 */
@Composable
fun AttributeCard(
    label: String,
    description: String,
    shownValue: Int,
    modifierValue: Int,
    baseLabel: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text("$shownValue", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(50)) {
                Text(
                    Rules.formatModifier(modifierValue),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDecrease, enabled = canDecrease) {
                    Icon(Icons.Filled.Remove, contentDescription = "Diminuir $label")
                }
                Text(baseLabel, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.width(52.dp))
                IconButton(onClick = onIncrease, enabled = canIncrease) {
                    Icon(Icons.Filled.Add, contentDescription = "Aumentar $label")
                }
            }
            Text(
                note ?: " ",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** Característica de classe/subclasse: "Nv X" e nome; tocar mostra a descrição. Bloqueada fica apagada. */
@Composable
fun FeatureRow(level: Int, name: String, description: String, unlocked: Boolean = true) =
    ExpandableRow(name, description, tag = "Nv $level", enabled = unlocked)

/**
 * Linha que mostra só o título e abre o texto ao tocar, para listas longas não poluírem a tela.
 * [tag] aparece à esquerda (nível, custo...); [enabled] falso deixa a linha apagada.
 */
@Composable
fun ExpandableRow(title: String, description: String, tag: String? = null, enabled: Boolean = true) {
    var expanded by rememberSaveable(title, tag) { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .clip(MaterialTheme.shapes.small)
            .clickable { expanded = !expanded }
            .animateContentSize()
            .padding(vertical = 4.dp),
    ) {
        tag?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(44.dp).padding(top = 2.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (expanded) HelpText(description)
        }
        Icon(
            if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = if (expanded) "Esconder descrição" else "Mostrar descrição",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
