package com.reisarthurdev.fichamaker.data.rules

import com.reisarthurdev.fichamaker.data.model.Ability
import kotlin.random.Random

object Rules {
    const val MAX_LEVEL = 20
    val standardArray = listOf(15, 14, 13, 12, 10, 8)
    const val POINT_BUY_BUDGET = 27

    private val xpTable = listOf(
        0, 300, 900, 2_700, 6_500, 14_000, 23_000, 34_000, 48_000, 64_000,
        85_000, 100_000, 120_000, 140_000, 165_000, 195_000, 225_000, 265_000, 305_000, 355_000,
    )

    /** Espaços por círculo (índice 0 = 1º círculo) de um conjurador completo, por nível 1..20. */
    private val fullCasterSlots = listOf(
        listOf(2), listOf(3), listOf(4, 2), listOf(4, 3), listOf(4, 3, 2),
        listOf(4, 3, 3), listOf(4, 3, 3, 1), listOf(4, 3, 3, 2), listOf(4, 3, 3, 3, 1), listOf(4, 3, 3, 3, 2),
        listOf(4, 3, 3, 3, 2, 1), listOf(4, 3, 3, 3, 2, 1), listOf(4, 3, 3, 3, 2, 1, 1), listOf(4, 3, 3, 3, 2, 1, 1),
        listOf(4, 3, 3, 3, 2, 1, 1, 1), listOf(4, 3, 3, 3, 2, 1, 1, 1), listOf(4, 3, 3, 3, 2, 1, 1, 1, 1),
        listOf(4, 3, 3, 3, 3, 1, 1, 1, 1), listOf(4, 3, 3, 3, 3, 2, 1, 1, 1), listOf(4, 3, 3, 3, 3, 2, 2, 1, 1),
    )

    fun modifier(score: Int): Int = Math.floorDiv(score - 10, 2)

    fun proficiencyBonus(level: Int): Int = 2 + (level.coerceIn(1, MAX_LEVEL) - 1) / 4

    fun formatModifier(value: Int): String = if (value >= 0) "+$value" else "$value"

    fun levelForXp(xp: Int): Int = xpTable.indexOfLast { xp >= it } + 1

    fun xpForNextLevel(level: Int): Int? = xpTable.getOrNull(level)

    private fun pointBuyCost(score: Int): Int? = when (score) {
        8 -> 0; 9 -> 1; 10 -> 2; 11 -> 3; 12 -> 4; 13 -> 5; 14 -> 7; 15 -> 9
        else -> null
    }

    /** Custo total em compra de pontos, ou null se algum valor está fora de 8..15. */
    fun pointBuyTotal(scores: Collection<Int>): Int? = scores.sumOf { pointBuyCost(it) ?: return null }

    /** Atribui os valores (do maior para o menor) aos atributos na ordem de prioridade da classe. */
    fun distributeByPriority(values: List<Int>, priority: List<Ability>): Map<Ability, Int> =
        priority.zip(values.sortedDescending()).toMap()

    fun roll4d6DropLowest(random: Random = Random.Default): Int =
        List(4) { random.nextInt(1, 7) }.sorted().drop(1).sum()

    /** Sempre devolve 9 posições (1º ao 9º círculo). */
    fun spellSlots(caster: CasterType, level: Int): List<Int> {
        val lvl = level.coerceIn(1, MAX_LEVEL)
        val row: List<Int> = when (caster) {
            CasterType.NONE -> emptyList()
            CasterType.FULL -> fullCasterSlots[lvl - 1]
            // Meio-conjurador tem os espaços de um conjurador completo com metade do nível (arredondado pra cima).
            CasterType.HALF -> if (lvl < 2) emptyList() else fullCasterSlots[(lvl + 1) / 2 - 1]
            // Artífice: mesma conta, mas já conjura no 1º nível.
            CasterType.ARTIFICER -> fullCasterSlots[(lvl + 1) / 2 - 1]
            // Conjurador de 1/3 (Cavaleiro Arcano, Trapaceiro Arcano): conjurador completo com 1/3 do nível, a partir do 3º.
            CasterType.THIRD -> if (lvl < 3) emptyList() else fullCasterSlots[(lvl + 2) / 3 - 1]
            CasterType.PACT -> {
                val count = when {
                    lvl >= 17 -> 4
                    lvl >= 11 -> 3
                    lvl >= 2 -> 2
                    else -> 1
                }
                val slotLevel = minOf(5, (lvl + 1) / 2)
                List(slotLevel) { if (it == slotLevel - 1) count else 0 }
            }
        }
        return List(9) { row.getOrElse(it) { 0 } }
    }
}
