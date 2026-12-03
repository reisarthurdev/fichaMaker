package com.reisarthurdev.fichamaker.data.rules

import com.reisarthurdev.fichamaker.data.model.Ability

/*
 * Multiclasse (Livro do Jogador, cap. 6). A classe principal dá testes de resistência e
 * proficiências completas; cada classe extra dá só um pacote reduzido, listado aqui.
 */

/** O que se ganha ao entrar numa classe por multiclasse. */
data class MulticlassGain(
    val armor: Set<ArmorType> = emptySet(),
    val weapons: WeaponTraining = WeaponTraining(simple = false, martial = false),
    /** Perícias extras escolhidas da lista da classe (bardo: qualquer uma). */
    val skills: Int = 0,
    val text: String,
)

object Multiclass {
    private val lightMediumShield = setOf(ArmorType.LIGHT, ArmorType.MEDIUM, ArmorType.SHIELD)
    private val allWeapons = WeaponTraining(simple = true, martial = true)

    /**
     * Pré-requisitos: valor 13 ou mais. Cada lista interna é um "ou" (guerreiro: FOR ou DES);
     * todas as listas precisam ser cumpridas (monge: DES e SAB).
     */
    private val requirements: Map<String, List<List<Ability>>> = mapOf(
        "artificer" to listOf(listOf(Ability.INT)),
        "barbarian" to listOf(listOf(Ability.STR)),
        "bard" to listOf(listOf(Ability.CHA)),
        "cleric" to listOf(listOf(Ability.WIS)),
        "druid" to listOf(listOf(Ability.WIS)),
        "fighter" to listOf(listOf(Ability.STR, Ability.DEX)),
        "monk" to listOf(listOf(Ability.DEX), listOf(Ability.WIS)),
        "paladin" to listOf(listOf(Ability.STR), listOf(Ability.CHA)),
        "ranger" to listOf(listOf(Ability.DEX), listOf(Ability.WIS)),
        "rogue" to listOf(listOf(Ability.DEX)),
        "sorcerer" to listOf(listOf(Ability.CHA)),
        "warlock" to listOf(listOf(Ability.CHA)),
        "wizard" to listOf(listOf(Ability.INT)),
    )

    private val gains: Map<String, MulticlassGain> = mapOf(
        "artificer" to MulticlassGain(lightMediumShield, text = "Armaduras leves e médias, escudos, ferramentas de ladrão e de funileiro"),
        "barbarian" to MulticlassGain(setOf(ArmorType.SHIELD), allWeapons, text = "Escudos, armas simples e marciais"),
        "bard" to MulticlassGain(setOf(ArmorType.LIGHT), skills = 1, text = "Armadura leve, 1 perícia qualquer e 1 instrumento musical"),
        "cleric" to MulticlassGain(lightMediumShield, text = "Armaduras leves e médias, escudos"),
        "druid" to MulticlassGain(lightMediumShield, text = "Armaduras leves e médias, escudos (não metálicos)"),
        "fighter" to MulticlassGain(lightMediumShield, allWeapons, text = "Armaduras leves e médias, escudos, armas simples e marciais"),
        "monk" to MulticlassGain(
            weapons = WeaponTraining(simple = true, martial = false, specific = setOf("shortsword")),
            text = "Armas simples e espada curta",
        ),
        "paladin" to MulticlassGain(lightMediumShield, allWeapons, text = "Armaduras leves e médias, escudos, armas simples e marciais"),
        "ranger" to MulticlassGain(lightMediumShield, allWeapons, skills = 1, text = "Armaduras leves e médias, escudos, armas simples e marciais, 1 perícia da lista"),
        "rogue" to MulticlassGain(setOf(ArmorType.LIGHT), skills = 1, text = "Armadura leve, 1 perícia da lista, ferramentas de ladrão"),
        "sorcerer" to MulticlassGain(text = "Nenhuma proficiência nova"),
        "warlock" to MulticlassGain(setOf(ArmorType.LIGHT), WeaponTraining(simple = true, martial = false), text = "Armadura leve, armas simples"),
        "wizard" to MulticlassGain(text = "Nenhuma proficiência nova"),
    )

    fun gain(classId: String): MulticlassGain = gains[classId] ?: MulticlassGain(text = "")

    /** "FOR ou DES 13" / "DES 13 e SAB 13". */
    fun requirementText(classId: String): String =
        requirements[classId].orEmpty().joinToString(" e ") { group -> group.joinToString(" ou ") { it.short } + " 13" }

    /** Cumpre o pré-requisito da classe com os atributos finais (já com bônus de raça)? */
    fun meetsRequirement(classId: String, scores: Map<Ability, Int>): Boolean =
        requirements[classId].orEmpty().all { group -> group.any { (scores[it] ?: 10) >= 13 } }
}
