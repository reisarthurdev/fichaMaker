package com.reisarthurdev.fichamaker.ui.editor.brutal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reisarthurdev.fichamaker.data.model.BrutalAttribute
import com.reisarthurdev.fichamaker.data.model.BrutalSheet
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.model.brutalSheet
import com.reisarthurdev.fichamaker.data.rules.BrutalAdvantage
import com.reisarthurdev.fichamaker.data.rules.BrutalRules
import com.reisarthurdev.fichamaker.data.rules.BrutalStats
import com.reisarthurdev.fichamaker.ui.components.DropdownField
import com.reisarthurdev.fichamaker.ui.components.HelpText
import com.reisarthurdev.fichamaker.ui.components.LabeledRow
import com.reisarthurdev.fichamaker.ui.components.SectionCard
import com.reisarthurdev.fichamaker.ui.components.Stepper
import com.reisarthurdev.fichamaker.ui.components.TabColumn
import com.reisarthurdev.fichamaker.ui.components.TextAreaField
import com.reisarthurdev.fichamaker.ui.editor.CharacterUpdate
import com.reisarthurdev.fichamaker.ui.editor.EntryListSection
import com.reisarthurdev.fichamaker.ui.editor.ExpandableRow
import com.reisarthurdev.fichamaker.ui.editor.IdentityFields
import com.reisarthurdev.fichamaker.ui.editor.SheetIdentity

/** Altera só o bloco de Brutal da ficha. */
private typealias BrutalUpdate = ((BrutalSheet) -> BrutalSheet) -> Unit

/** Abas da ficha de Brutal: Básico, Sobrevivência, Habilidades e Apegos. */
@Composable
fun BrutalPage(
    page: Int,
    character: Character,
    onUpdate: (CharacterUpdate) -> Unit,
    identity: SheetIdentity,
    modifier: Modifier = Modifier,
) {
    val sheet = character.brutalSheet
    val stats = remember(sheet) { BrutalStats(sheet) }
    val update: BrutalUpdate = { transform -> onUpdate { it.copy(brutal = transform(it.brutalSheet)) } }
    when (page) {
        0 -> BasicsPage(character, stats, onUpdate, update, identity, modifier)
        1 -> SurvivalPage(stats, update, modifier)
        2 -> AbilitiesPage(stats, update, modifier)
        else -> AttachmentsPage(character, stats, onUpdate, update, modifier)
    }
}

// ---------------------------------------------------------------- Básico

@Composable
private fun BasicsPage(
    character: Character,
    stats: BrutalStats,
    onUpdate: (CharacterUpdate) -> Unit,
    update: BrutalUpdate,
    identity: SheetIdentity,
    modifier: Modifier,
) {
    val sheet = stats.sheet
    TabColumn(modifier) {
        IdentityFields(character, onUpdate, identity, nameLabel = "Nome da sobrevivente", playerLabel = "Intérprete")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = sheet.pronouns,
                onValueChange = { v -> update { it.copy(pronouns = v) } },
                label = { Text("Pronomes") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = character.age,
                onValueChange = { v -> onUpdate { it.copy(age = v) } },
                label = { Text("Idade") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }

        SectionCard("Arquétipo") {
            DropdownField(
                label = "Arquétipo",
                options = BrutalRules.archetypes,
                selected = stats.archetype,
                optionLabel = { it.name },
                optionDescription = { it.tagline },
                // As habilidades são do arquétipo: trocar zera as escolhidas.
                onSelect = { a -> update { it.copy(archetypeId = a.id, abilities = emptySet(), incapacitated = emptySet()) } },
                modifier = Modifier.fillMaxWidth(),
            )
            HelpText(stats.archetype.tagline)
            Text(
                "Especialidades: ${stats.archetype.specialties.joinToString(" e ") { it.label }} • Iniciativa ${stats.archetype.initiative}º",
                style = MaterialTheme.typography.titleSmall,
            )
        }

        SectionCard("Testes") {
            HelpText("Arrisque dados da pilha: cada um que tirar a dificuldade ou mais é sucesso.")
            BrutalAttribute.entries.forEach { attribute ->
                val specialty = stats.hasSpecialty(attribute)
                LabeledRow(attribute.label + if (specialty) " ★" else "") {
                    Text(
                        "${stats.difficulty(attribute)}+",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (specialty) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Sobrevivência

@Composable
private fun SurvivalPage(stats: BrutalStats, update: BrutalUpdate, modifier: Modifier) {
    val sheet = stats.sheet
    TabColumn(modifier) {
        SectionCard("Pilha de dados") {
            // Um ícone por dado: forte = na mão, apagado = perdido.
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(BrutalRules.MAX_DICE) { i ->
                    Icon(
                        Icons.Filled.Casino,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = if (i < sheet.dice) 1f else 0.2f),
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
            LabeledRow("Dados") {
                Stepper(sheet.dice, { v -> update { it.copy(dice = v) } }, 0..BrutalRules.MAX_DICE)
            }
            LabeledRow("Dados de fuga") {
                Stepper(sheet.escapeDice, { v -> update { it.copy(escapeDice = v) } }, 0..20)
            }
            if (sheet.dice == 0) {
                Text(
                    "Sem dados: não faz testes e morre se encontrar o assassino.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        SectionCard("Pontos de tensão") {
            Text(
                "${sheet.tension} / ${BrutalRules.MAX_TENSION}",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            LabeledRow("PT") {
                Stepper(sheet.tension, { v -> update { it.copy(tension = v) } }, 0..BrutalRules.MAX_TENSION)
            }
        }

        SectionCard("Ferida e sequela") {
            LabeledRow("Ferida") {
                // A ferida nunca fica abaixo da sequela.
                Stepper(sheet.wound, { v -> update { it.copy(wound = v) } }, sheet.sequela..BrutalRules.DEADLY_WOUND)
            }
            LabeledRow("Sequela") {
                Stepper(
                    sheet.sequela,
                    { v -> update { it.copy(sequela = v, wound = maxOf(it.wound, v)) } },
                    0..BrutalRules.MAX_SEQUELA,
                )
            }
            if (stats.dead) {
                Text("Ferida 6: morta.", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
            }
        }

        SectionCard("Especialidades") {
            stats.archetype.specialties.forEach { attribute ->
                val down = attribute in sheet.incapacitated
                LabeledRow(attribute.label + if (down) " (incapacitada)" else "") {
                    Switch(
                        checked = !down,
                        onCheckedChange = { on ->
                            update { it.copy(incapacitated = if (on) it.incapacitated - attribute else it.incapacitated + attribute) }
                        },
                    )
                }
            }
        }

        SectionCard("Vantagens") {
            BrutalRules.advantages.forEach { advantage -> AdvantageRow(advantage, stats, update) }
        }

        EntryListSection(
            title = "Recursos",
            entries = sheet.resources,
            onChange = { v -> update { it.copy(resources = v) } },
            addLabel = "Adicionar recurso",
            amountLabel = "Usos",
            defaultAmount = 1,
            emptyText = "Nenhum recurso.",
        )

        SectionCard("Ações no encontro") {
            BrutalRules.encounterActions.forEach { ExpandableRow(it.name, it.summary) }
        }
    }
}

/**
 * Vantagem com botão de usar: desconta os PT e aplica o efeito quando ele é numérico
 * (dado extra, ferida curada, especialidade de volta). As outras são narrativas.
 */
@Composable
private fun AdvantageRow(advantage: BrutalAdvantage, stats: BrutalStats, update: BrutalUpdate) {
    val sheet = stats.sheet
    val cost = stats.cost(advantage)
    // Custo livre (Cuidar de Feridas, Ombro Amigo): cada toque gasta 1 PT.
    val spend = cost ?: 1
    val effectPossible = when (advantage.name) {
        "Choque de Realidade" -> sheet.dice < BrutalRules.MAX_DICE
        "Cuidar de Feridas" -> sheet.wound > sheet.sequela
        "Tomar Jeito" -> sheet.incapacitated.isNotEmpty()
        else -> true
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            ExpandableRow(
                title = advantage.name + (advantage.specialty?.let { " (${it.label})" } ?: ""),
                description = advantage.summary,
                tag = cost?.let { "$it PT" } ?: "X PT",
                enabled = advantage.specialty == null || stats.hasSpecialty(advantage.specialty),
            )
        }
        FilledTonalButton(
            onClick = {
                update {
                    val paid = it.copy(tension = it.tension - spend)
                    when (advantage.name) {
                        "Choque de Realidade" -> paid.copy(dice = paid.dice + 1)
                        "Cuidar de Feridas" -> paid.copy(wound = paid.wound - 1)
                        "Tomar Jeito" -> paid.copy(incapacitated = paid.incapacitated - paid.incapacitated.first())
                        else -> paid
                    }
                }
            },
            enabled = stats.canBuy(advantage) && effectPossible,
            modifier = Modifier.width(88.dp),
        ) { Text("Usar") }
    }
}

// ---------------------------------------------------------------- Habilidades

@Composable
private fun AbilitiesPage(stats: BrutalStats, update: BrutalUpdate, modifier: Modifier) {
    val sheet = stats.sheet
    TabColumn(modifier) {
        SectionCard("Habilidades de ${stats.archetype.name}") {
            HelpText("Escolha 1 na criação. Cicatrizes (★) e outras habilidades vêm depois de sobreviver.")
            stats.archetype.abilities.forEach { ability ->
                val chosen = ability.name in sheet.abilities
                Row(verticalAlignment = Alignment.Top) {
                    Checkbox(
                        checked = chosen,
                        onCheckedChange = { on ->
                            update { it.copy(abilities = if (on) it.abilities + ability.name else it.abilities - ability.name) }
                        },
                    )
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (ability.scar) {
                                Icon(Icons.Filled.Star, contentDescription = "Cicatriz", modifier = Modifier.size(16.dp))
                            }
                            Text(ability.name, style = MaterialTheme.typography.titleSmall)
                        }
                        HelpText(ability.summary)
                    }
                }
            }
        }
        EntryListSection(
            title = "De outros arquétipos",
            entries = sheet.borrowedAbilities,
            onChange = { v -> update { it.copy(borrowedAbilities = v) } },
            addLabel = "Adicionar habilidade",
            emptyText = "Nenhuma.",
        )
    }
}

// ---------------------------------------------------------------- Apegos e história

@Composable
private fun AttachmentsPage(
    character: Character,
    stats: BrutalStats,
    onUpdate: (CharacterUpdate) -> Unit,
    update: BrutalUpdate,
    modifier: Modifier,
) {
    val sheet = stats.sheet
    TabColumn(modifier) {
        SectionCard("Apegos") {
            TextAreaField(sheet.iconicItem, { v -> update { it.copy(iconicItem = v) } }, "Item icônico (+1 PT)", minLines = 2)
            TextAreaField(sheet.affectiveRelation, { v -> update { it.copy(affectiveRelation = v) } }, "Relação afetiva (+2 PT)", minLines = 2)
            TextAreaField(sheet.darkDesire, { v -> update { it.copy(darkDesire = v) } }, "Desejo obscuro (+3 PT)", minLines = 2)
        }
        SectionCard("Quem é") {
            TextAreaField(character.personalityTraits, { v -> onUpdate { it.copy(personalityTraits = v) } }, "Personalidade", minLines = 2)
            TextAreaField(sheet.appearance, { v -> update { it.copy(appearance = v) } }, "Aparência", minLines = 2)
            TextAreaField(character.backstory, { v -> onUpdate { it.copy(backstory = v) } }, "História", minLines = 4)
            TextAreaField(character.notes, { v -> onUpdate { it.copy(notes = v) } }, "Anotações", minLines = 3)
        }
    }
}
