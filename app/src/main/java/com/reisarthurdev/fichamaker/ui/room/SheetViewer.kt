package com.reisarthurdev.fichamaker.ui.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.reisarthurdev.fichamaker.data.model.Ability
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.model.SheetType
import com.reisarthurdev.fichamaker.data.model.Skill
import com.reisarthurdev.fichamaker.data.rules.CharacterStats
import com.reisarthurdev.fichamaker.data.rules.Rules
import com.reisarthurdev.fichamaker.data.rules.formatMeters
import com.reisarthurdev.fichamaker.ui.components.AvatarImage
import com.reisarthurdev.fichamaker.ui.components.HelpText
import com.reisarthurdev.fichamaker.ui.components.LabeledRow
import com.reisarthurdev.fichamaker.ui.components.SectionCard
import com.reisarthurdev.fichamaker.ui.components.StatTile
import com.reisarthurdev.fichamaker.ui.components.TabColumn

/**
 * Ficha inteira numa coluna, sem campos editáveis: é o que o mestre (e os outros jogadores)
 * veem de cada participante. Usa o mesmo [CharacterStats] do editor, então os números batem.
 */
@Composable
fun SheetViewer(character: Character, photo: ByteArray?, modifier: Modifier = Modifier) {
    when (character.sheetType) {
        SheetType.DND -> DndSheetViewer(character, photo, modifier)
        SheetType.MONSTER -> MonsterSheetViewer(character, photo, modifier)
        SheetType.FM -> FmSheetViewer(character, photo, modifier)
        SheetType.BRUTAL -> BrutalSheetViewer(character, photo, modifier)
    }
}

@Composable
private fun DndSheetViewer(character: Character, photo: ByteArray?, modifier: Modifier) {
    val stats = remember(character) { CharacterStats(character) }
    val c = character

    TabColumn(modifier) {
        // Cabeçalho
        Row(verticalAlignment = Alignment.CenterVertically) {
            AvatarImage(photo, c.name, 88.dp)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(c.name, style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${stats.race.name} • ${stats.classSummary}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                stats.subclass?.let { Text(it.name, style = MaterialTheme.typography.bodySmall) }
                val extra = listOf(c.playerName.takeIf { it.isNotBlank() }?.let { "Jogador: $it" }, c.alignment.ifBlank { null })
                    .filterNotNull()
                if (extra.isNotEmpty()) HelpText(extra.joinToString(" • "))
                if (c.inspiration) Text("★ Inspiração", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("CA", "${stats.armorClass}", Icons.Filled.Shield, Modifier.weight(1f))
            StatTile(
                "PV",
                "${stats.currentHp}/${stats.maxHp}" + if (c.tempHp > 0) " +${c.tempHp}" else "",
                Icons.Filled.Favorite,
                Modifier.weight(1f),
            )
            StatTile("Iniciativa", Rules.formatModifier(stats.initiative), Icons.Filled.Bolt, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Deslocamento", formatMeters(stats.speedMeters), Icons.AutoMirrored.Filled.DirectionsRun, Modifier.weight(1f))
            StatTile("Proficiência", Rules.formatModifier(stats.proficiency), Icons.Filled.MilitaryTech, Modifier.weight(1f))
            StatTile("Percepção passiva", "${stats.passivePerception}", Icons.Filled.Visibility, Modifier.weight(1f))
        }

        SectionCard("Atributos") {
            Ability.entries.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { ability ->
                        val proficientSave = ability in stats.dndClass.savingThrows
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        ) {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(ability.short, style = MaterialTheme.typography.labelMedium)
                                Text("${stats.scores.getValue(ability)}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(Rules.formatModifier(stats.mod(ability)), style = MaterialTheme.typography.labelLarge)
                                Text(
                                    "Res. ${Rules.formatModifier(stats.savingThrow(ability))}" + if (proficientSave) " •" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (proficientSave) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        SectionCard("Perícias") {
            Skill.entries.forEach { skill ->
                val proficient = stats.isProficient(skill)
                LabeledRow(skill.label + if (stats.hasExpertise(skill)) " ★" else if (proficient) " •" else "") {
                    Text(
                        Rules.formatModifier(stats.skillBonus(skill)),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (proficient) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            HelpText("• proficiente  ★ especialização")
        }

        SectionCard("Combate") {
            if (stats.attacks.isEmpty()) HelpText("Nenhuma arma equipada.")
            stats.attacks.forEach { attack ->
                LabeledRow("${attack.name}: ${attack.damage}") {
                    Text(Rules.formatModifier(attack.bonus), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            LabeledRow("Dados de vida usados") { Text("${c.hitDiceUsed} de ${stats.hitDiceText}") }
            LabeledRow("Testes contra a morte") { Text("✓ ${c.deathSuccesses}  ✗ ${c.deathFailures}") }
            stats.classResources.forEach { (label, value) -> LabeledRow(label) { Text(value) } }
        }

        stats.spellcasting?.takeIf { stats.canCastSpells }?.let { casting ->
            SectionCard("Magias") {
                Text(
                    "CD ${casting.saveDc} • Ataque ${Rules.formatModifier(casting.attackBonus)} • ${casting.ability.label}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                stats.spellSlots.forEachIndexed { index, total ->
                    if (total > 0) {
                        val used = c.slotsUsed.getOrElse(index) { 0 }.coerceAtMost(total)
                        LabeledRow("${index + 1}º círculo") { Text("${"●".repeat(total - used)}${"○".repeat(used)}") }
                    }
                }
                c.spells.groupBy { it.level }.toSortedMap().forEach { (level, spells) ->
                    Text(
                        if (level == 0) "Truques" else "${level}º círculo",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    HelpText(spells.sortedBy { it.name }.joinToString(", ") { it.name + if (it.prepared) " (preparada)" else "" })
                }
            }
        }

        SectionCard("Inventário") {
            val coins = c.coins
            Text(
                "PC ${coins.cp} • PP ${coins.sp} • PE ${coins.ep} • PO ${coins.gp} • PL ${coins.pp}",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (stats.inventory.isEmpty()) HelpText("Vazio.")
            stats.inventory.sortedWith(compareBy({ !it.entry.equipped }, { it.name })).forEach { item ->
                LabeledRow(item.name + if (item.entry.equipped) " (equipado)" else "") {
                    Text("×${item.entry.quantity}", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        SectionCard("Características") {
            stats.unlockedFeatures.forEach { feature ->
                Text("Nv ${feature.level} • ${feature.name}", style = MaterialTheme.typography.bodyMedium)
            }
            if (c.featuresText.isNotBlank()) HelpText(c.featuresText)
        }

        val story = listOf(
            "Traços" to c.personalityTraits, "Ideais" to c.ideals, "Vínculos" to c.bonds,
            "Defeitos" to c.flaws, "História" to c.backstory,
        ).filter { it.second.isNotBlank() }
        if (story.isNotEmpty()) {
            SectionCard("História") {
                story.forEach { (label, text) ->
                    Text(label, style = MaterialTheme.typography.titleSmall)
                    HelpText(text)
                }
            }
        }
    }
}
