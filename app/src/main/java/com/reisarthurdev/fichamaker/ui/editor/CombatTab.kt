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
import com.reisarthurdev.fichamaker.ui.components.HelpText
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
        HelpText(
            "Classe de Armadura (${stats.armorDescription}): o número que o inimigo precisa tirar pra te acertar. " +
                "Vem da armadura e escudo equipados no Inventário.\n" +
                "Iniciativa: modificador de DES, somado ao d20 que define a ordem dos turnos.\n" +
                "Deslocamento: quanto você anda por turno.\n" +
                "Proficiência: bônus somado em tudo em que você é treinado; cresce com o nível.\n" +
                "Dado de vida: o dado de PV da classe, usado também para curar no descanso curto.",
        )

        FilledTonalButton(onClick = onLongRest, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Bedtime, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Descanso longo", Modifier.padding(start = 8.dp))
        }
        HelpText("8 horas de descanso: PV cheios, espaços de magia de volta e metade dos dados de vida recuperados.")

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
            HelpText("Pontos de vida: ao chegar a 0 você cai inconsciente. PV temporários são gastos primeiro e não somam com cura.")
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
            HelpText("No descanso curto (1 hora), gaste dados: role cada um, some CON e recupere esse tanto de PV.")
        }

        SectionCard("Testes contra a morte") {
            DeathSaveRow("Sucessos", character.deathSuccesses) { v -> onUpdate { it.copy(deathSuccesses = v) } }
            DeathSaveRow("Fracassos", character.deathFailures) { v -> onUpdate { it.copy(deathFailures = v) } }
            HelpText(
                "Com 0 PV, role um d20 por turno: 10 ou mais é sucesso. 3 sucessos estabiliza, 3 fracassos morre. " +
                    "Tirar 1 conta 2 fracassos; tirar 20 volta com 1 PV.",
            )
        }

        SectionCard("Ataques") {
            HelpText(
                "Número grande: bônus de ataque (d20 + isso contra a CA do alvo). Dano: dado da arma + modificador. " +
                    "Acuidade usa o maior entre FOR e DES; armas à distância usam DES.",
            )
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
                HelpText("Usos e valores das habilidades da classe no seu nível atual.")
                stats.classResources.forEach { (label, value) ->
                    LabeledRow(label) { Text(value, style = MaterialTheme.typography.titleSmall) }
                }
            }
        }

        SectionCard("Características (até o nível ${stats.level})") {
            HelpText("Habilidades que a classe já liberou. As próximas aparecem ao subir de nível.")
            stats.unlockedFeatures.forEach { feature ->
                Row {
                    Text(
                        "Nv ${feature.level}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 12.dp, top = 2.dp),
                    )
                    Column {
                        Text(feature.name, style = MaterialTheme.typography.titleSmall)
                        HelpText(feature.description)
                    }
                }
            }
            stats.subclass?.let { subclass ->
                HorizontalDivider()
                Text(subclass.name, style = MaterialTheme.typography.titleSmall)
                HelpText(subclass.description)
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
            supportingText = "Somado à CA calculada. Ex.: estilo Defesa (+1), anel de proteção (+1).",
            modifier = Modifier.fillMaxWidth(),
        )
        TextAreaField(
            value = character.featuresText,
            onValueChange = { v -> onUpdate { it.copy(featuresText = v) } },
            label = "Talentos e outras características",
        )
        HelpText("Anote talentos, dádivas, itens especiais ou qualquer habilidade que não esteja listada acima.")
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
