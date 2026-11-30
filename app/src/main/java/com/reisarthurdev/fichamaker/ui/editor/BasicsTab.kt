package com.reisarthurdev.fichamaker.ui.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.reisarthurdev.fichamaker.data.model.Ability
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.rules.ALIGNMENTS
import com.reisarthurdev.fichamaker.data.rules.Backgrounds
import com.reisarthurdev.fichamaker.data.rules.CharacterStats
import com.reisarthurdev.fichamaker.data.rules.DndClasses
import com.reisarthurdev.fichamaker.data.rules.Races
import com.reisarthurdev.fichamaker.data.rules.Rules
import com.reisarthurdev.fichamaker.data.rules.formatMeters
import com.reisarthurdev.fichamaker.ui.components.Avatar
import com.reisarthurdev.fichamaker.ui.components.DropdownField
import com.reisarthurdev.fichamaker.ui.components.IntField
import com.reisarthurdev.fichamaker.ui.components.LabeledRow
import com.reisarthurdev.fichamaker.ui.components.SectionCard
import com.reisarthurdev.fichamaker.ui.components.Stepper
import com.reisarthurdev.fichamaker.ui.components.TabColumn

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BasicsTab(
    character: Character,
    stats: CharacterStats,
    onUpdate: (CharacterUpdate) -> Unit,
    nameError: Boolean,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TabColumn(modifier) {
        // Foto de perfil
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                Avatar(
                    character.photoFile,
                    character.name,
                    size = 132.dp,
                    modifier = Modifier.clickable(onClick = onPickPhoto),
                )
                SmallFloatingActionButton(onClick = onPickPhoto, modifier = Modifier.align(Alignment.BottomEnd)) {
                    Icon(Icons.Filled.PhotoCamera, contentDescription = "Escolher foto")
                }
            }
            if (character.photoFile != null) {
                TextButton(onClick = onRemovePhoto) { Text("Remover foto") }
            }
        }

        OutlinedTextField(
            value = character.name,
            onValueChange = { v -> onUpdate { it.copy(name = v) } },
            label = { Text("Nome do personagem *") },
            isError = nameError && character.name.isBlank(),
            supportingText = if (nameError && character.name.isBlank()) ({ Text("Obrigatório") }) else null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = character.playerName,
            onValueChange = { v -> onUpdate { it.copy(playerName = v) } },
            label = { Text("Jogador") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        SectionCard("Classe e nível") {
            DropdownField(
                label = "Classe",
                options = DndClasses.all,
                selected = stats.dndClass,
                optionLabel = { "${it.name} (d${it.hitDie})" },
                onSelect = { cls -> onUpdate { it.copy(classId = cls.id) } },
                modifier = Modifier.fillMaxWidth(),
            )
            LabeledRow("Nível") {
                Stepper(character.level, { v -> onUpdate { it.copy(level = v) } }, 1..Rules.MAX_LEVEL)
            }
            OutlinedTextField(
                value = character.subclass,
                onValueChange = { v -> onUpdate { it.copy(subclass = v) } },
                label = { Text("Subclasse / arquétipo") },
                placeholder = { Text(stats.dndClass.subclassHint) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            IntField(
                value = character.experience,
                onValueChange = { v -> onUpdate { it.copy(experience = v) } },
                label = "Experiência (XP)",
                supportingText = Rules.xpForNextLevel(stats.level)?.let { "Próximo nível com $it XP" } ?: "Nível máximo",
                modifier = Modifier.fillMaxWidth(),
            )
            if (stats.levelFromXp > stats.level) {
                AssistChip(
                    onClick = { onUpdate { it.copy(level = stats.levelFromXp) } },
                    label = { Text("XP suficiente: subir para nível ${stats.levelFromXp}") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null) },
                )
            }
            Text(
                "Proficiência ${Rules.formatModifier(stats.proficiency)} • Armaduras: ${stats.dndClass.armorText}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard("Raça") {
            DropdownField(
                label = "Raça",
                options = Races.all,
                selected = stats.race,
                optionLabel = { it.name },
                onSelect = { race -> onUpdate { it.copy(raceId = race.id, flexibleBonuses = emptySet()) } },
                modifier = Modifier.fillMaxWidth(),
            )
            val race = stats.race
            val bonusText = race.bonuses.entries.joinToString(", ") { (a, v) -> "${a.short} +$v" }
            Text(
                "$bonusText • ${race.size} • Deslocamento ${formatMeters(race.speedMeters)}",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (race.flexibleBonusCount > 0) {
                Text(
                    "Escolha ${race.flexibleBonusCount} atributos para +1 (${character.flexibleBonuses.size}/${race.flexibleBonusCount}):",
                    style = MaterialTheme.typography.bodySmall,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Ability.entries.filter { it !in race.bonuses }.forEach { ability ->
                        val selected = ability in character.flexibleBonuses
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onUpdate { c ->
                                    val set = c.flexibleBonuses
                                    when {
                                        selected -> c.copy(flexibleBonuses = set - ability)
                                        set.size < race.flexibleBonusCount -> c.copy(flexibleBonuses = set + ability)
                                        else -> c
                                    }
                                }
                            },
                            label = { Text(ability.short) },
                        )
                    }
                }
            }
            Text(
                "Traços: ${race.traits.joinToString(", ")}\nIdiomas: ${race.languages}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard("Antecedente e tendência") {
            DropdownField(
                label = "Antecedente",
                options = Backgrounds.all,
                selected = stats.background,
                optionLabel = { it.name },
                onSelect = { bg -> onUpdate { it.copy(backgroundId = bg.id) } },
                modifier = Modifier.fillMaxWidth(),
            )
            if (stats.background.skills.isNotEmpty()) {
                Text(
                    "Perícias: ${stats.background.skills.joinToString(", ") { it.label }}" +
                        stats.background.extra.takeIf { it.isNotBlank() }?.let { "\nOutros: $it" }.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DropdownField(
                label = "Tendência",
                options = ALIGNMENTS,
                selected = character.alignment,
                optionLabel = { it.ifBlank { "—" } },
                onSelect = { a -> onUpdate { it.copy(alignment = a) } },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SectionCard("Inspiração") {
            LabeledRow("O mestre concedeu inspiração") {
                Switch(checked = character.inspiration, onCheckedChange = { v -> onUpdate { it.copy(inspiration = v) } })
            }
        }
    }
}
