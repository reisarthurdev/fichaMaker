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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.rules.CharacterStats
import com.reisarthurdev.fichamaker.data.rules.Feature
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
            StatTile("Dados de vida", stats.hitDiceText, Icons.Filled.Casino, Modifier.weight(1f))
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
            // O máximo sobe e desce direto aqui: no automático vira bônus somado à média;
            // no rolado, ajusta o valor rolado.
            LabeledRow("PV máximo") {
                Stepper(
                    value = stats.maxHp,
                    onValueChange = { v -> onUpdate { it.withMaxHp(v, stats) } },
                    range = 1..9_999,
                )
            }
            LabeledRow("PV temporários") {
                Stepper(character.tempHp, { v -> onUpdate { it.copy(tempHp = v) } }, 0..999)
            }
            HorizontalDivider()
            LabeledRow("PV máximo automático (média)") {
                Switch(
                    checked = character.autoMaxHp,
                    onCheckedChange = { auto -> onUpdate { it.copy(autoMaxHp = auto, maxHp = stats.baseMaxHp) } },
                )
            }
            val bonusText = if (character.hpBonus != 0) " ${Rules.formatModifier(character.hpBonus)} de bônus" else ""
            if (character.autoMaxHp) {
                HelpText(
                    (if (stats.isMulticlass) "Dado cheio no 1º nível da classe principal + média do dado de cada classe nos outros, + CON por nível = "
                    else "d${stats.hitDie} no 1º nível + ${stats.hitDie / 2 + 1} por nível seguinte, + CON por nível = ") +
                        "${stats.averageMaxHp}$bonusText",
                )
            } else {
                IntField(
                    value = character.maxHp,
                    onValueChange = { v -> onUpdate { it.copy(maxHp = v) } },
                    label = "PV rolados",
                    range = 1..9_999,
                    supportingText = "Média seria ${stats.averageMaxHp}" + bonusText.ifEmpty { "" },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        SectionCard("Classe de Armadura") {
            Text("${stats.armorClass}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            HelpText("${stats.armorDescription}. Armadura e escudo vêm do que está equipado no Inventário.")
            // Mexer aqui ajusta o bônus extra (estilo Defesa, anel de proteção...); a base continua automática.
            LabeledRow("Ajustar CA") {
                Stepper(
                    value = stats.armorClass,
                    onValueChange = { v -> onUpdate { it.withArmorClass(v, stats) } },
                    range = 0..40,
                )
            }
            if (character.acBonus != 0) {
                TextButton(onClick = { onUpdate { it.copy(acBonus = 0) } }) {
                    Text("Voltar para a CA calculada (${stats.armorClass - character.acBonus})")
                }
            }
        }

        SectionCard("Dados de vida") {
            LabeledRow("Usados de ${stats.hitDiceText}") {
                Stepper(character.hitDiceUsed, { v -> onUpdate { it.copy(hitDiceUsed = v) } }, 0..stats.totalLevel)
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
            SectionCard(if (stats.isMulticlass) "Recursos das classes" else "Recursos de ${stats.dndClass.name}") {
                HelpText("Usos e valores das habilidades da classe no seu nível atual.")
                stats.classResources.forEach { (label, value) ->
                    LabeledRow(label) { Text(value, style = MaterialTheme.typography.titleSmall) }
                }
            }
        }

        // Uma seção por classe: com multiclasse, cada uma mostra o que liberou pelo nível nela.
        stats.classes.forEach { entry ->
            val features = if (entry.primary) stats.unlockedFeatures else stats.extraFeatures.first { it.first == entry }.second
            SectionCard("${entry.dndClass.name} (nível ${entry.level})") {
                HelpText("Habilidades que a classe já liberou. As próximas aparecem ao subir de nível.")
                features.forEach { feature -> FeatureRow(feature) }
                entry.subclass?.let { subclass ->
                    HorizontalDivider()
                    Text(subclass.name, style = MaterialTheme.typography.titleSmall)
                    HelpText(subclass.description)
                }
            }
        }
        SectionCard("Raça (${stats.race.name})") {
            Text(stats.race.traits.joinToString(", "), style = MaterialTheme.typography.bodyMedium)
        }

        TextAreaField(
            value = character.featuresText,
            onValueChange = { v -> onUpdate { it.copy(featuresText = v) } },
            label = "Talentos e outras características",
        )
    }
}

/**
 * Define o PV máximo mostrado. No automático a diferença vira bônus somado à média;
 * no rolado, ajusta o valor rolado (o bônus continua separado).
 */
internal fun Character.withMaxHp(value: Int, stats: CharacterStats): Character =
    if (autoMaxHp) copy(hpBonus = value - stats.baseMaxHp) else copy(maxHp = value - hpBonus)

/** Define a CA mostrada: a base continua automática (armadura, DES) e a diferença vai para o bônus extra. */
internal fun Character.withArmorClass(value: Int, stats: CharacterStats): Character =
    copy(acBonus = acBonus + value - stats.armorClass)

/** PV e CA com − / +, para ajustar rápido sem ir até a aba Combate. */
@Composable
internal fun VitalsCard(character: Character, stats: CharacterStats, onUpdate: (CharacterUpdate) -> Unit) {
    SectionCard("Vida e defesa") {
        LabeledRow("PV atuais") {
            Stepper(stats.currentHp, { v -> onUpdate { it.copy(currentHp = v) } }, 0..stats.maxHp)
        }
        LabeledRow("PV máximo") {
            Stepper(stats.maxHp, { v -> onUpdate { it.withMaxHp(v, stats) } }, 1..9_999)
        }
        LabeledRow("Classe de Armadura (CA)") {
            Stepper(stats.armorClass, { v -> onUpdate { it.withArmorClass(v, stats) } }, 0..40)
        }
    }
}

@Composable
private fun FeatureRow(feature: Feature) {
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
