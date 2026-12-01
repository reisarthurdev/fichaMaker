package com.reisarthurdev.fichamaker.ui.editor.monster

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.reisarthurdev.fichamaker.data.model.Ability
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.model.MonsterSheet
import com.reisarthurdev.fichamaker.data.model.Skill
import com.reisarthurdev.fichamaker.data.model.monsterSheet
import com.reisarthurdev.fichamaker.data.rules.ALIGNMENTS
import com.reisarthurdev.fichamaker.data.rules.MonsterStats
import com.reisarthurdev.fichamaker.data.rules.Monsters
import com.reisarthurdev.fichamaker.data.rules.Rules
import com.reisarthurdev.fichamaker.ui.components.DropdownField
import com.reisarthurdev.fichamaker.ui.components.HelpText
import com.reisarthurdev.fichamaker.ui.components.IntField
import com.reisarthurdev.fichamaker.ui.components.LabeledRow
import com.reisarthurdev.fichamaker.ui.components.SectionCard
import com.reisarthurdev.fichamaker.ui.components.StatTile
import com.reisarthurdev.fichamaker.ui.components.Stepper
import com.reisarthurdev.fichamaker.ui.components.TabColumn
import com.reisarthurdev.fichamaker.ui.components.TextAreaField
import com.reisarthurdev.fichamaker.ui.editor.AttributeCard
import com.reisarthurdev.fichamaker.ui.editor.CharacterUpdate
import com.reisarthurdev.fichamaker.ui.editor.EntryListSection
import com.reisarthurdev.fichamaker.ui.editor.HitPointsCard
import com.reisarthurdev.fichamaker.ui.editor.IdentityFields
import com.reisarthurdev.fichamaker.ui.editor.SheetIdentity

/** Altera só o bloco de monstro da ficha. */
private typealias MonsterUpdate = ((MonsterSheet) -> MonsterSheet) -> Unit

/** Abas da ficha de monstro: Básico, Atributos, Combate, Ações e Notas. */
@Composable
fun MonsterPage(
    page: Int,
    character: Character,
    onUpdate: (CharacterUpdate) -> Unit,
    identity: SheetIdentity,
    modifier: Modifier = Modifier,
) {
    val sheet = character.monsterSheet
    val stats = remember(sheet) { MonsterStats(sheet) }
    val update: MonsterUpdate = { transform -> onUpdate { it.copy(monster = transform(it.monsterSheet)) } }
    when (page) {
        0 -> BasicsPage(character, sheet, stats, onUpdate, update, identity, modifier)
        1 -> AbilitiesPage(sheet, stats, update, modifier)
        2 -> CombatPage(sheet, stats, update, modifier)
        3 -> ActionsPage(sheet, update, modifier)
        else -> NotesPage(character, onUpdate, modifier)
    }
}

@Composable
private fun BasicsPage(
    character: Character,
    sheet: MonsterSheet,
    stats: MonsterStats,
    onUpdate: (CharacterUpdate) -> Unit,
    update: MonsterUpdate,
    identity: SheetIdentity,
    modifier: Modifier,
) {
    TabColumn(modifier) {
        IdentityFields(character, onUpdate, identity, nameLabel = "Nome da criatura", playerLabel = null)

        SectionCard("Criatura") {
            DropdownField(
                label = "Tamanho",
                options = Monsters.sizes,
                selected = sheet.size,
                optionLabel = { it },
                onSelect = { v -> update { it.copy(size = v) } },
                modifier = Modifier.fillMaxWidth(),
            )
            DropdownField(
                label = "Tipo",
                options = listOf("") + Monsters.types,
                selected = sheet.creatureType,
                optionLabel = { it.ifBlank { "—" } },
                onSelect = { v -> update { it.copy(creatureType = v) } },
                modifier = Modifier.fillMaxWidth(),
            )
            DropdownField(
                label = "Tendência",
                options = ALIGNMENTS + listOf("Sem tendência", "Qualquer"),
                selected = sheet.alignment,
                optionLabel = { it.ifBlank { "—" } },
                onSelect = { v -> update { it.copy(alignment = v) } },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SectionCard("Nível de desafio") {
            DropdownField(
                label = "ND",
                options = Monsters.challengeRatings,
                selected = stats.challenge,
                optionLabel = { it.label },
                optionDescription = { "${it.xp} XP • proficiência +${it.proficiency}" },
                onSelect = { cr -> update { it.copy(challenge = cr.label) } },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "${stats.challenge.xp} XP • Proficiência ${Rules.formatModifier(stats.proficiency)}",
                style = MaterialTheme.typography.titleSmall,
            )
            HelpText("O ND define o XP que o grupo ganha e o bônus de proficiência usado nos testes treinados.")
        }
    }
}

@Composable
private fun AbilitiesPage(sheet: MonsterSheet, stats: MonsterStats, update: MonsterUpdate, modifier: Modifier) {
    TabColumn(modifier) {
        Ability.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { ability ->
                    val score = stats.score(ability)
                    AttributeCard(
                        label = ability.label,
                        description = ability.description,
                        shownValue = score,
                        modifierValue = stats.mod(ability),
                        baseLabel = "",
                        canDecrease = score > 1,
                        canIncrease = score < 30,
                        onDecrease = { update { it.copy(scores = it.scores + (ability to score - 1)) } },
                        onIncrease = { update { it.copy(scores = it.scores + (ability to score + 1)) } },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        SectionCard("Testes de resistência") {
            HelpText("Marque os que a criatura tem treinados: somam a proficiência do ND.")
            Ability.entries.forEach { ability ->
                CheckRow(
                    label = ability.label,
                    checked = ability in sheet.saveProficiencies,
                    bonus = stats.savingThrow(ability),
                    onCheckedChange = { on ->
                        update { it.copy(saveProficiencies = if (on) it.saveProficiencies + ability else it.saveProficiencies - ability) }
                    },
                )
            }
        }

        SectionCard("Perícias") {
            HelpText("Caixa: treinada (+ proficiência). Estrela: especialista (2× proficiência).")
            Skill.entries.forEach { skill ->
                val trained = skill in sheet.skillProficiencies
                val expert = skill in sheet.skillExpertise
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = trained || expert,
                        onCheckedChange = { on ->
                            update {
                                if (on) {
                                    it.copy(skillProficiencies = it.skillProficiencies + skill)
                                } else {
                                    it.copy(skillProficiencies = it.skillProficiencies - skill, skillExpertise = it.skillExpertise - skill)
                                }
                            }
                        },
                    )
                    Column(Modifier.weight(1f)) {
                        Text(skill.label, style = MaterialTheme.typography.bodyLarge)
                        HelpText(skill.ability.short)
                    }
                    IconToggleButton(
                        checked = expert,
                        onCheckedChange = { on ->
                            update {
                                if (on) {
                                    it.copy(skillExpertise = it.skillExpertise + skill, skillProficiencies = it.skillProficiencies + skill)
                                } else {
                                    it.copy(skillExpertise = it.skillExpertise - skill)
                                }
                            }
                        },
                    ) {
                        Icon(if (expert) Icons.Filled.Star else Icons.Outlined.StarOutline, contentDescription = "Especialista")
                    }
                    BonusText(stats.skillBonus(skill))
                }
            }
        }
    }
}

@Composable
private fun CombatPage(sheet: MonsterSheet, stats: MonsterStats, update: MonsterUpdate, modifier: Modifier) {
    TabColumn(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Classe de Armadura", "${sheet.armorClass}", Icons.Filled.Shield, Modifier.weight(1f))
            StatTile("Iniciativa", Rules.formatModifier(stats.initiative), Icons.Filled.Bolt, Modifier.weight(1f))
            StatTile("Percepção passiva", "${stats.passivePerception}", Icons.Filled.Visibility, Modifier.weight(1f))
        }

        SectionCard("Defesa e movimento") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IntField(
                    value = sheet.armorClass,
                    onValueChange = { v -> update { it.copy(armorClass = v) } },
                    label = "CA",
                    range = 0..40,
                    modifier = Modifier.width(96.dp),
                )
                TextField("Origem da CA (ex.: armadura natural)", sheet.armorNote, Modifier.weight(1f)) { v ->
                    update { it.copy(armorNote = v) }
                }
            }
            TextField("Deslocamento (ex.: 9 m, voo 18 m)", sheet.speed) { v -> update { it.copy(speed = v) } }
        }

        HitPointsCard(
            current = stats.currentHp,
            max = stats.maxHp,
            temp = sheet.tempHp,
            onCurrentChange = { v -> update { it.copy(currentHp = v) } },
            onTempChange = { v -> update { it.copy(tempHp = v) } },
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IntField(
                    value = sheet.maxHp,
                    onValueChange = { v -> update { it.copy(maxHp = v) } },
                    label = "PV máximo",
                    range = 1..99_999,
                    modifier = Modifier.weight(1f),
                )
                TextField("Dados (ex.: 4d8+4)", sheet.hitDice, Modifier.weight(1f)) { v -> update { it.copy(hitDice = v) } }
            }
        }

        SectionCard("Resistências e sentidos") {
            TextField("Vulnerabilidades a dano", sheet.vulnerabilities) { v -> update { it.copy(vulnerabilities = v) } }
            TextField("Resistências a dano", sheet.resistances) { v -> update { it.copy(resistances = v) } }
            TextField("Imunidades a dano", sheet.immunities) { v -> update { it.copy(immunities = v) } }
            TextField("Imunidades a condições", sheet.conditionImmunities) { v -> update { it.copy(conditionImmunities = v) } }
            TextField("Sentidos (ex.: visão no escuro 18 m)", sheet.senses) { v -> update { it.copy(senses = v) } }
            TextField("Idiomas", sheet.languages) { v -> update { it.copy(languages = v) } }
        }
    }
}

@Composable
private fun ActionsPage(sheet: MonsterSheet, update: MonsterUpdate, modifier: Modifier) {
    TabColumn(modifier) {
        EntryListSection(
            title = "Traços",
            entries = sheet.traits,
            onChange = { v -> update { it.copy(traits = v) } },
            addLabel = "Adicionar traço",
            help = "Habilidades passivas, como Resistência Lendária ou Faro Aguçado.",
        )
        EntryListSection(
            title = "Ações",
            entries = sheet.actions,
            onChange = { v -> update { it.copy(actions = v) } },
            addLabel = "Adicionar ação",
            help = "Ataques e habilidades do turno. Ex.: \"Mordida: +5 para acertar, 1d10+3 perfurante\".",
        )
        EntryListSection(
            title = "Ações bônus",
            entries = sheet.bonusActions,
            onChange = { v -> update { it.copy(bonusActions = v) } },
            addLabel = "Adicionar ação bônus",
        )
        EntryListSection(
            title = "Reações",
            entries = sheet.reactions,
            onChange = { v -> update { it.copy(reactions = v) } },
            addLabel = "Adicionar reação",
        )
        EntryListSection(
            title = "Ações lendárias",
            entries = sheet.legendaryActions,
            onChange = { v -> update { it.copy(legendaryActions = v) } },
            addLabel = "Adicionar ação lendária",
            amountLabel = "Custo",
            defaultAmount = 1,
            help = "Usadas no fim do turno de outra criatura. Os usos voltam no início do turno do monstro.",
        )
        SectionCard("Usos lendários") {
            LabeledRow("Por rodada") {
                Stepper(sheet.legendaryPerRound, { v -> update { it.copy(legendaryPerRound = v, legendaryUsed = it.legendaryUsed.coerceAtMost(v)) } }, 0..10)
            }
            LabeledRow("Gastos nesta rodada") {
                Stepper(sheet.legendaryUsed, { v -> update { it.copy(legendaryUsed = v) } }, 0..sheet.legendaryPerRound)
            }
        }
    }
}

@Composable
private fun NotesPage(character: Character, onUpdate: (CharacterUpdate) -> Unit, modifier: Modifier) {
    TabColumn(modifier) {
        TextAreaField(character.backstory, { v -> onUpdate { it.copy(backstory = v) } }, "Descrição e comportamento", minLines = 5)
        TextAreaField(character.notes, { v -> onUpdate { it.copy(notes = v) } }, "Táticas e anotações", minLines = 4)
    }
}

/** Campo de texto de uma linha. */
@Composable
private fun TextField(label: String, value: String, modifier: Modifier = Modifier.fillMaxWidth(), onChange: (String) -> Unit) {
    OutlinedTextField(value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true, modifier = modifier)
}

/** Linha com caixa, rótulo e o bônus resultante à direita. */
@Composable
private fun CheckRow(label: String, checked: Boolean, bonus: Int, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        BonusText(bonus)
    }
}

@Composable
private fun BonusText(bonus: Int) {
    Text(
        Rules.formatModifier(bonus),
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.End,
        modifier = Modifier.width(40.dp),
    )
}
