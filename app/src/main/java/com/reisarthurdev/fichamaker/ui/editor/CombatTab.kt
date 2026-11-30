package com.reisarthurdev.fichamaker.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.rules.CharacterStats
import com.reisarthurdev.fichamaker.data.rules.Rules
import com.reisarthurdev.fichamaker.data.rules.formatMeters
import com.reisarthurdev.fichamaker.ui.components.IntField
import com.reisarthurdev.fichamaker.ui.components.LabeledRow
import com.reisarthurdev.fichamaker.ui.components.SectionCard
import com.reisarthurdev.fichamaker.ui.components.StatTile
import com.reisarthurdev.fichamaker.ui.components.Stepper
import com.reisarthurdev.fichamaker.ui.components.TabColumn
import com.reisarthurdev.fichamaker.ui.components.TextAreaField

@Composable
fun CombatTab(
    character: Character,
    stats: CharacterStats,
    onUpdate: (CharacterUpdate) -> Unit,
    onLongRest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TabColumn(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Classe de Armadura", "${stats.armorClass}", Icons.Filled.Shield, Modifier.weight(1f))
            StatTile("Iniciativa", Rules.formatModifier(stats.initiative), Icons.Filled.Bolt, Modifier.weight(1f))
            StatTile("Deslocamento", formatMeters(stats.speedMeters), Icons.AutoMirrored.Filled.DirectionsRun, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Proficiência", Rules.formatModifier(stats.proficiency), Icons.Filled.MilitaryTech, Modifier.weight(1f))
            StatTile("Percepção passiva", "${stats.passivePerception}", Icons.Filled.Visibility, Modifier.weight(1f))
            StatTile("Dado de vida", "d${stats.hitDie}", Icons.Filled.Casino, Modifier.weight(1f))
        }
        Text(
            "CA: ${stats.armorDescription}. Equipe armadura e escudo no Inventário.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FilledTonalButton(onClick = onLongRest, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Bedtime, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Descanso longo", Modifier.padding(start = 8.dp))
        }

        SectionCard("Pontos de vida") {
            Text(
                "${stats.currentHp} / ${stats.maxHp}" + if (character.tempHp > 0) "  (+${character.tempHp} temp.)" else "",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            LinearProgressIndicator(
                progress = { stats.currentHp.toFloat() / stats.maxHp },
                modifier = Modifier.fillMaxWidth().height(8.dp),
            )
            LabeledRow("PV atuais") {
                Stepper(stats.currentHp, { v -> onUpdate { it.copy(currentHp = v) } }, 0..stats.maxHp)
            }
            LabeledRow("PV temporários") {
                Stepper(character.tempHp, { v -> onUpdate { it.copy(tempHp = v) } }, 0..999)
            }
            HorizontalDivider()
            LabeledRow("PV máximo automático (média)") {
                Switch(
                    checked = character.autoMaxHp,
                    onCheckedChange = { auto -> onUpdate { it.copy(autoMaxHp = auto, maxHp = stats.maxHp) } },
                )
            }
            if (character.autoMaxHp) {
                Text(
                    "d${stats.hitDie} no 1º nível + ${stats.hitDie / 2 + 1} por nível seguinte, + CON por nível = ${stats.averageMaxHp}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                IntField(
                    value = character.maxHp,
                    onValueChange = { v -> onUpdate { it.copy(maxHp = v) } },
                    label = "PV máximo (rolado)",
                    range = 1..9_999,
                    supportingText = "Média seria ${stats.averageMaxHp}",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        SectionCard("Dados de vida") {
            LabeledRow("Usados de ${stats.level}d${stats.hitDie}") {
                Stepper(character.hitDiceUsed, { v -> onUpdate { it.copy(hitDiceUsed = v) } }, 0..stats.level)
            }
        }

        SectionCard("Testes contra a morte") {
            DeathSaveRow("Sucessos", character.deathSuccesses) { v -> onUpdate { it.copy(deathSuccesses = v) } }
            DeathSaveRow("Fracassos", character.deathFailures) { v -> onUpdate { it.copy(deathFailures = v) } }
        }

        SectionCard("Ataques") {
            if (stats.attacks.isEmpty()) {
                Text(
                    "Nenhuma arma equipada. Adicione e equipe armas no Inventário.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            stats.attacks.forEach { attack ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(attack.name, style = MaterialTheme.typography.titleSmall)
                        Text(attack.damage, style = MaterialTheme.typography.bodyMedium)
                        if (attack.details.isNotBlank()) {
                            Text(
                                attack.details,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        Rules.formatModifier(attack.bonus),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        if (stats.classResources.isNotEmpty()) {
            SectionCard("Recursos de ${stats.dndClass.name}") {
                stats.classResources.forEach { (label, value) ->
                    LabeledRow(label) { Text(value, style = MaterialTheme.typography.titleSmall) }
                }
            }
        }

        SectionCard("Características (até o nível ${stats.level})") {
            stats.unlockedFeatures.forEach { (lvl, name) ->
                Row {
                    Text(
                        "Nv $lvl",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                    Text(name, style = MaterialTheme.typography.bodyMedium)
                }
            }
            HorizontalDivider()
            Text(
                "Raça (${stats.race.name}): ${stats.race.traits.joinToString(", ")}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        IntField(
            value = character.acBonus,
            onValueChange = { v -> onUpdate { it.copy(acBonus = v) } },
            label = "Bônus extra de CA (itens mágicos, estilo de luta...)",
            range = -10..20,
            modifier = Modifier.fillMaxWidth(),
        )
        TextAreaField(
            value = character.featuresText,
            onValueChange = { v -> onUpdate { it.copy(featuresText = v) } },
            label = "Talentos e outras características",
        )
    }
}

@Composable
private fun DeathSaveRow(label: String, value: Int, onChange: (Int) -> Unit) {
    LabeledRow(label) {
        Row {
            repeat(3) { i ->
                Checkbox(
                    checked = i < value,
                    // Marcar a 3ª caixa marca as anteriores; desmarcar uma limpa as seguintes.
                    onCheckedChange = { checked -> onChange(if (checked) i + 1 else i) },
                )
            }
        }
    }
}
