package com.reisarthurdev.fichamaker.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.reisarthurdev.fichamaker.data.model.Ability
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.model.Skill
import com.reisarthurdev.fichamaker.data.rules.CharacterStats
import com.reisarthurdev.fichamaker.data.rules.Rules
import com.reisarthurdev.fichamaker.ui.components.HelpText
import com.reisarthurdev.fichamaker.ui.components.SectionCard
import com.reisarthurdev.fichamaker.ui.components.TabColumn
import kotlinx.coroutines.delay
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AbilitiesTab(
    character: Character,
    stats: CharacterStats,
    onUpdate: (CharacterUpdate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cls = stats.dndClass
    // Muda a cada rolagem: é o sinal para os cartões "girarem" os números.
    var rollKey by remember { mutableIntStateOf(0) }
    TabColumn(modifier) {
        SectionCard("Gerar atributos") {
            HelpText(
                "O número grande é o valor total; " +
                    "o modificador (ex.: +2) é o que você soma nas rolagens. Aqui você ajusta o valor base, " +
                    "sem a raça, que é somada sozinha.",
            )
            HelpText(
                "Array padrão: usa 15, 14, 13, 12, 10, 8. Rolar: 4d6 descartando o menor, seis vezes. " +
                    "Compra de pontos: começa tudo em 8 e você tem 27 pontos (máx. 15 antes da raça). " +
                    "Os dois primeiros distribuem na prioridade de ${cls.name}: " +
                    "${cls.abilityPriority.joinToString(" > ") { it.short }}.",
            )
            // Linha 1: array padrão e compra de pontos dividindo a largura; linha 2: rolagem ocupando tudo.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = {
                        onUpdate { it.copy(baseScores = Rules.distributeByPriority(Rules.standardArray, cls.abilityPriority)) }
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Array padrão", Modifier.padding(start = 8.dp), maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onUpdate { it.copy(baseScores = Ability.entries.associateWith { 8 }) } },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Compra de pontos", maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = {
                    val rolls = List(6) { Rules.roll4d6DropLowest() }
                    onUpdate { it.copy(baseScores = Rules.distributeByPriority(rolls, cls.abilityPriority)) }
                    rollKey++
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Rolar 4d6", Modifier.padding(start = 8.dp))
            }
            val pointBuy = Rules.pointBuyTotal(Ability.entries.map { character.baseScores[it] ?: 10 })
            if (pointBuy != null) {
                Text(
                    "Compra de pontos: $pointBuy/${Rules.POINT_BUY_BUDGET}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (pointBuy > Rules.POINT_BUY_BUDGET) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }
        }

        Ability.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { ability ->
                    AbilityCard(
                        ability = ability,
                        base = character.baseScores[ability] ?: 10,
                        racialBonus = stats.racialBonus(ability),
                        total = stats.scores.getValue(ability),
                        rollKey = rollKey,
                        modifier = Modifier.weight(1f),
                        onBaseChange = { v ->
                            onUpdate { it.copy(baseScores = it.baseScores + (ability to v)) }
                        },
                    )
                }
            }
        }

        SectionCard("Testes de resistência") {
            HelpText(
                "Rolagem para resistir a perigos (veneno, magia, armadilha): d20 + modificador, " +
                    "+ proficiência nos marcados. ${cls.name} é proficiente em " +
                    "${cls.savingThrows.joinToString(" e ") { it.label }}.",
            )
            Ability.entries.forEach { ability ->
                val proficient = ability in cls.savingThrows
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (proficient) Icons.Filled.Circle else Icons.Outlined.Circle,
                        contentDescription = if (proficient) "Proficiente" else null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(ability.label, Modifier.weight(1f).padding(start = 12.dp))
                    Text(Rules.formatModifier(stats.savingThrow(ability)), style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        SectionCard("Perícias") {
            val options = cls.skillOptions
            HelpText(
                "Teste de perícia = d20 + modificador do atributo + proficiência (se marcada). " +
                    "O mestre pede quando o resultado é incerto.",
            )
            Text(
                buildString {
                    append(
                        if (options.isEmpty()) "${cls.name} escolhe ${cls.skillChoices} perícias quaisquer"
                        else "${cls.name} escolhe ${cls.skillChoices} entre as marcadas com \"classe\"",
                    )
                    if (stats.race.extraSkillChoices > 0) {
                        append(" + ${stats.race.extraSkillChoices} quaisquer por ser ${stats.race.name}")
                    }
                    append(". Escolhidas: ${stats.skillPicksUsed}/${stats.skillPicksAllowed}.")
                    if (stats.skillPicksUsed > stats.skillPicksAllowed) append(" Desmarque o excesso.")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HelpText(
                if (stats.expertiseAllowed > 0) {
                    "☆ = especialização: dobra a proficiência numa perícia que você já tem. " +
                        "Usadas: ${stats.expertiseUsed}/${stats.expertiseAllowed}."
                } else {
                    "☆ = especialização (dobra a proficiência). ${cls.name} não tem especialização neste nível: " +
                        "ladino ganha no 1º, bardo no 3º."
                },
            )
            Skill.entries.forEach { skill ->
                SkillRow(
                    skill = skill,
                    stats = stats,
                    isClassOption = options.isEmpty() || skill in options,
                    onToggleProficiency = { checked ->
                        onUpdate { c ->
                            c.copy(
                                skillProficiencies = if (checked) c.skillProficiencies + skill else c.skillProficiencies - skill,
                                skillExpertise = if (checked) c.skillExpertise else c.skillExpertise - skill,
                            )
                        }
                    },
                    onToggleExpertise = { checked ->
                        onUpdate { c ->
                            c.copy(skillExpertise = if (checked) c.skillExpertise + skill else c.skillExpertise - skill)
                        }
                    },
                )
            }
            Text(
                "Percepção passiva: ${stats.passivePerception}",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 4.dp),
            )
            HelpText("10 + Percepção. O mestre usa para saber se você nota algo sem rolar.")
        }
    }
}

@Composable
private fun AbilityCard(
    ability: Ability,
    base: Int,
    racialBonus: Int,
    total: Int,
    rollKey: Int,
    onBaseChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shown = rememberRollingValue(total, rollKey)
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(ability.label, style = MaterialTheme.typography.labelLarge)
            HelpText(
                ability.description,
                modifier = Modifier.padding(horizontal = 8.dp),
                textAlign = TextAlign.Center,
            )
            Text("$shown", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(50)) {
                Text(
                    Rules.formatModifier(Rules.modifier(shown)),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onBaseChange((base - 1).coerceAtLeast(1)) }) {
                    Icon(Icons.Filled.Remove, contentDescription = "Diminuir ${ability.label}")
                }
                Text(
                    "base $base",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(52.dp),
                )
                IconButton(onClick = { onBaseChange((base + 1).coerceAtMost(20)) }) {
                    Icon(Icons.Filled.Add, contentDescription = "Aumentar ${ability.label}")
                }
            }
            Text(
                if (racialBonus != 0) "${Rules.formatModifier(racialBonus)} racial" else " ",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SkillRow(
    skill: Skill,
    stats: CharacterStats,
    isClassOption: Boolean,
    onToggleProficiency: (Boolean) -> Unit,
    onToggleExpertise: (Boolean) -> Unit,
) {
    val granted = stats.grantedSkills[skill]
    val proficient = stats.isProficient(skill)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = proficient,
            onCheckedChange = onToggleProficiency,
            // Desmarcar sempre pode; marcar só enquanto houver escolhas sobrando.
            enabled = granted == null && (proficient || stats.canPickSkill(skill)),
        )
        Column(Modifier.weight(1f)) {
            Text(skill.label, style = MaterialTheme.typography.bodyLarge)
            HelpText(skill.description)
            val tags = listOfNotNull(skill.ability.short, granted, "classe".takeIf { isClassOption && granted == null })
            Text(
                tags.joinToString(" • "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconToggleButton(
            // Mostra o que está marcado (mesmo acima do limite), para dar pra desmarcar.
            checked = skill in stats.character.skillExpertise,
            onCheckedChange = onToggleExpertise,
            enabled = stats.canToggleExpertise(skill),
        ) {
            Icon(
                if (skill in stats.character.skillExpertise) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = "Especialização",
            )
        }
        Text(
            Rules.formatModifier(stats.skillBonus(skill)),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.width(40.dp),
        )
    }
}

/**
 * Valor exibido de um atributo. Quando [rollKey] muda (alguém rolou os dados), mostra números
 * aleatórios trocando cada vez mais devagar por ~0,7 s e para no [target]. Mudanças normais
 * (botões + e −) aparecem na hora.
 */
@Composable
private fun rememberRollingValue(target: Int, rollKey: Int): Int {
    var shown by remember { mutableIntStateOf(target) }
    var lastRollKey by remember { mutableIntStateOf(rollKey) }
    LaunchedEffect(target, rollKey) {
        if (rollKey != lastRollKey) {
            lastRollKey = rollKey
            var frameMs = 30L
            while (frameMs < 160L) {
                shown = Random.nextInt(3, 19)
                delay(frameMs)
                frameMs = frameMs * 115 / 100 + 4 // desacelera, como um dado parando
            }
        }
        shown = target
    }
    return shown
}
