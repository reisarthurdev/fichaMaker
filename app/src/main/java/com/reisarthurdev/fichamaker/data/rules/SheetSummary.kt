package com.reisarthurdev.fichamaker.data.rules

import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.model.SheetType
import com.reisarthurdev.fichamaker.data.model.brutalSheet
import com.reisarthurdev.fichamaker.data.model.fmSheet
import com.reisarthurdev.fichamaker.data.model.monsterSheet

/**
 * O resumo de uma ficha mostrado em cartões (lista, sala, escolha de ficha),
 * igual para os três tipos: assim as telas não precisam saber de que sistema é a ficha.
 */
data class SheetSummary(
    val subtitle: String,
    val detail: String?,
    val currentHp: Int,
    val maxHp: Int,
    /** "CA 15" ou "DEF 14". */
    val defenseLabel: String,
    val defenseValue: Int,
) {
    val hpFraction: Float get() = currentHp.toFloat() / maxHp.coerceAtLeast(1)
}

fun Character.summary(): SheetSummary = when (sheetType) {
    SheetType.DND -> {
        val stats = CharacterStats(this)
        SheetSummary(
            subtitle = "${stats.race.name} • ${stats.classSummary}",
            detail = stats.classes.mapNotNull { it.subclassName.ifBlank { null } }.joinToString(" • ").ifBlank { null },
            currentHp = stats.currentHp,
            maxHp = stats.maxHp,
            defenseLabel = "CA",
            defenseValue = stats.armorClass,
        )
    }
    SheetType.MONSTER -> {
        val sheet = monsterSheet
        val stats = MonsterStats(sheet)
        SheetSummary(
            subtitle = listOf("Monstro", sheet.size, sheet.creatureType).filter { it.isNotBlank() }.joinToString(" • "),
            detail = "ND ${stats.challenge.label} (${stats.challenge.xp} XP)",
            currentHp = stats.currentHp,
            maxHp = stats.maxHp,
            defenseLabel = "CA",
            defenseValue = sheet.armorClass,
        )
    }
    SheetType.BRUTAL -> {
        val stats = BrutalStats(brutalSheet)
        SheetSummary(
            subtitle = "Brutal • ${stats.archetype.name}",
            detail = "Ferida ${brutalSheet.wound} • sequela ${brutalSheet.sequela}",
            // Na barra e no "PV" dos cartões entra a pilha de dados, que é a vida em Brutal.
            currentHp = brutalSheet.dice,
            maxHp = BrutalRules.MAX_DICE,
            defenseLabel = "PT",
            defenseValue = brutalSheet.tension,
        )
    }
    SheetType.FM -> {
        val stats = FmStats(fmSheet)
        SheetSummary(
            subtitle = "F&M • ${stats.specialization.name} ${stats.level}",
            detail = listOfNotNull(stats.origin.name, stats.clan?.name, stats.grade).joinToString(" • "),
            currentHp = stats.currentHp,
            maxHp = stats.maxHp,
            defenseLabel = "DEF",
            defenseValue = stats.defense,
        )
    }
}
