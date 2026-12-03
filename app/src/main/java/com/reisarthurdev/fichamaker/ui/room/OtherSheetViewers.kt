package com.reisarthurdev.fichamaker.ui.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.reisarthurdev.fichamaker.data.model.Ability
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.model.FmAttribute
import com.reisarthurdev.fichamaker.data.model.FmSave
import com.reisarthurdev.fichamaker.data.model.FmSkill
import com.reisarthurdev.fichamaker.data.model.NamedEntry
import com.reisarthurdev.fichamaker.data.model.brutalSheet
import com.reisarthurdev.fichamaker.data.model.fmSheet
import com.reisarthurdev.fichamaker.data.rules.BrutalRules
import com.reisarthurdev.fichamaker.data.rules.BrutalStats
import com.reisarthurdev.fichamaker.data.model.monsterSheet
import com.reisarthurdev.fichamaker.data.rules.FmStats
import com.reisarthurdev.fichamaker.data.rules.MonsterStats
import com.reisarthurdev.fichamaker.data.rules.Rules
import com.reisarthurdev.fichamaker.data.rules.formatMeters
import com.reisarthurdev.fichamaker.data.rules.summary
import com.reisarthurdev.fichamaker.ui.components.AvatarImage
import com.reisarthurdev.fichamaker.ui.components.HelpText
import com.reisarthurdev.fichamaker.ui.components.LabeledRow
import com.reisarthurdev.fichamaker.ui.components.SectionCard
import com.reisarthurdev.fichamaker.ui.components.StatTile
import com.reisarthurdev.fichamaker.ui.components.TabColumn

/** Bloco de estatísticas do monstro, só leitura (visto na sala). */
@Composable
internal fun MonsterSheetViewer(character: Character, photo: ByteArray?, modifier: Modifier) {
    val sheet = character.monsterSheet
    val stats = remember(sheet) { MonsterStats(sheet) }
    TabColumn(modifier) {
        ViewerHeader(character, photo)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("CA", "${sheet.armorClass}", Icons.Filled.Shield, Modifier.weight(1f))
            StatTile(
                "PV",
                "${stats.currentHp}/${stats.maxHp}" + if (sheet.tempHp > 0) " +${sheet.tempHp}" else "",
                Icons.Filled.Favorite,
                Modifier.weight(1f),
            )
            StatTile("Iniciativa", Rules.formatModifier(stats.initiative), Icons.Filled.Bolt, Modifier.weight(1f))
        }
        SectionCard("Atributos") {
            ScoreGrid(Ability.entries.map { Triple(it.short, stats.score(it), stats.mod(it)) })
        }
        SectionCard("Detalhes") {
            listOf(
                "Deslocamento" to sheet.speed,
                "Salvaguardas" to stats.savesLine,
                "Perícias" to stats.trainedSkillsLine,
                "Vulnerabilidades" to sheet.vulnerabilities,
                "Resistências" to sheet.resistances,
                "Imunidades" to sheet.immunities,
                "Imune a condições" to sheet.conditionImmunities,
                "Sentidos" to listOf(sheet.senses, "Percepção passiva ${stats.passivePerception}").filter { it.isNotBlank() }.joinToString(", "),
                "Idiomas" to sheet.languages,
                "Dados de vida" to sheet.hitDice,
            ).filter { it.second.isNotBlank() }.forEach { (label, value) -> InfoLine(label, value) }
        }
        EntriesCard("Traços", sheet.traits)
        EntriesCard("Ações", sheet.actions)
        EntriesCard("Ações bônus", sheet.bonusActions)
        EntriesCard("Reações", sheet.reactions)
        EntriesCard(
            "Ações lendárias" + if (sheet.legendaryPerRound > 0) " (${sheet.legendaryPerRound - sheet.legendaryUsed}/${sheet.legendaryPerRound})" else "",
            sheet.legendaryActions,
        )
        if (character.notes.isNotBlank()) SectionCard("Anotações") { HelpText(character.notes) }
    }
}

/** Ficha de Feiticeiros & Maldições, só leitura (vista na sala). */
@Composable
internal fun FmSheetViewer(character: Character, photo: ByteArray?, modifier: Modifier) {
    val sheet = character.fmSheet
    val stats = remember(sheet) { FmStats(sheet) }
    TabColumn(modifier) {
        ViewerHeader(character, photo)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Defesa", "${stats.defense}", Icons.Filled.Shield, Modifier.weight(1f))
            StatTile(
                "PV",
                "${stats.currentHp}/${stats.maxHp}" + if (sheet.tempHp > 0) " +${sheet.tempHp}" else "",
                Icons.Filled.Favorite,
                Modifier.weight(1f),
            )
            StatTile(stats.energyLabel, "${stats.currentEnergy}/${stats.maxEnergy}", Icons.Filled.Whatshot, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Atenção", "${stats.attention}", Icons.Filled.Visibility, Modifier.weight(1f))
            StatTile("Iniciativa", Rules.formatModifier(stats.initiative), Icons.Filled.Bolt, Modifier.weight(1f))
            StatTile("Deslocamento", formatMeters(stats.speedMeters), Icons.AutoMirrored.Filled.DirectionsRun, Modifier.weight(1f))
        }
        SectionCard("Atributos") {
            ScoreGrid(FmAttribute.entries.map { Triple(it.short, stats.score(it), stats.mod(it)) })
        }
        SectionCard("Testes de resistência") {
            FmSave.entries.forEach { save ->
                val mark = if (save in sheet.masterSaves) " ★" else if (stats.isTrained(save)) " •" else ""
                LabeledRow(save.label + mark) { Text(Rules.formatModifier(stats.saveBonus(save))) }
            }
            InfoLine("Integridade da alma", "${stats.currentSoul}/${stats.soulIntegrity}")
        }
        SectionCard("Perícias") {
            FmSkill.entries.forEach { skill ->
                val mark = if (stats.isMaster(skill)) " ★" else if (stats.isTrained(skill)) " •" else ""
                LabeledRow(skill.label + mark) { Text(Rules.formatModifier(stats.skillBonus(skill))) }
            }
        }
        if (sheet.techniqueName.isNotBlank() || sheet.techniqueDescription.isNotBlank()) {
            SectionCard("Técnica: ${sheet.techniqueName.ifBlank { "sem nome" }}") {
                if (sheet.techniqueDescription.isNotBlank()) HelpText(sheet.techniqueDescription)
                InfoLine("CD / ataque", "${stats.techniqueDc} / ${Rules.formatModifier(stats.cursedAttack)}")
            }
        }
        EntriesCard(if (stats.usesStamina) "Técnicas marciais" else "Feitiços", sheet.spells, amountSuffix = " ${stats.energyLabel}")
        EntriesCard("Aptidões amaldiçoadas", sheet.aptitudes)
        EntriesCard("Habilidades", sheet.specializationFeatures)
        EntriesCard("Talentos", sheet.talents)
        EntriesCard("Votos de restrição", sheet.vows)
        EntriesCard("Inventário", sheet.inventory, amountPrefix = "×")
    }
}

/** Ficha de Brutal, só leitura (vista na sala): o que a Diretora precisa ver de relance. */
@Composable
internal fun BrutalSheetViewer(character: Character, photo: ByteArray?, modifier: Modifier) {
    val sheet = character.brutalSheet
    val stats = remember(sheet) { BrutalStats(sheet) }
    TabColumn(modifier) {
        ViewerHeader(character, photo)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Dados", "${sheet.dice}/${BrutalRules.MAX_DICE}", Icons.Filled.Casino, Modifier.weight(1f))
            StatTile("Fuga", "${sheet.escapeDice}", Icons.AutoMirrored.Filled.DirectionsRun, Modifier.weight(1f))
            StatTile("Tensão", "${sheet.tension}", Icons.Filled.Bolt, Modifier.weight(1f))
        }
        SectionCard("Estado") {
            InfoLine("Ferida", "${sheet.wound}" + if (stats.dead) " (morta)" else "")
            InfoLine("Sequela", "${sheet.sequela}")
            InfoLine("Especialidades", stats.archetype.specialties.joinToString { it.label + if (it in sheet.incapacitated) " (incapacitada)" else "" })
        }
        val abilities = stats.archetype.abilities.filter { it.name in sheet.abilities }
        if (abilities.isNotEmpty()) {
            SectionCard("Habilidades") { abilities.forEach { InfoLine(it.name, it.summary) } }
        }
        EntriesCard("De outros arquétipos", sheet.borrowedAbilities)
        EntriesCard("Recursos", sheet.resources, amountPrefix = "usos ")
    }
}

/** Foto, nome e o resumo do tipo de ficha (o mesmo dos cartões da lista). */
@Composable
private fun ViewerHeader(character: Character, photo: ByteArray?) {
    val summary = remember(character) { character.summary() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        AvatarImage(photo, character.name, 88.dp)
        Spacer(Modifier.width(16.dp))
        Column {
            Text(character.name, style = MaterialTheme.typography.headlineSmall)
            Text(summary.subtitle, style = MaterialTheme.typography.bodyMedium)
            summary.detail?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            character.playerName.takeIf { it.isNotBlank() }?.let { HelpText("Jogador: $it") }
        }
    }
}

/** Seis atributos em duas linhas de três: sigla, valor e modificador. */
@Composable
private fun ScoreGrid(scores: List<Triple<String, Int, Int>>) {
    scores.chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { (short, score, mod) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(short, style = MaterialTheme.typography.labelMedium)
                    Text("$score", style = MaterialTheme.typography.titleLarge)
                    Text(Rules.formatModifier(mod), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Text("$label: $value", style = MaterialTheme.typography.bodyMedium)
}

/** Lista de entradas com nome em destaque; some quando está vazia. */
@Composable
private fun EntriesCard(title: String, entries: List<NamedEntry>, amountPrefix: String? = null, amountSuffix: String? = null) {
    if (entries.isEmpty()) return
    SectionCard(title) {
        entries.forEach { entry ->
            val amount = when {
                amountPrefix != null -> " $amountPrefix${entry.amount}"
                amountSuffix != null && entry.amount > 0 -> " (${entry.amount}$amountSuffix)"
                else -> ""
            }
            Text(entry.name.ifBlank { "Sem nome" } + amount, style = MaterialTheme.typography.titleSmall)
            if (entry.description.isNotBlank()) HelpText(entry.description)
        }
    }
}
