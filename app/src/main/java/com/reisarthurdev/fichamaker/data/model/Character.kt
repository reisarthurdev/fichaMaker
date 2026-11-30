package com.reisarthurdev.fichamaker.data.model

import kotlinx.serialization.Serializable
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

@Serializable
enum class Ability(val label: String, val short: String) {
    STR("Força", "FOR"),
    DEX("Destreza", "DES"),
    CON("Constituição", "CON"),
    INT("Inteligência", "INT"),
    WIS("Sabedoria", "SAB"),
    CHA("Carisma", "CAR"),
}

@Serializable
enum class Skill(val label: String, val ability: Ability) {
    ACROBATICS("Acrobacia", Ability.DEX),
    ANIMAL_HANDLING("Adestrar Animais", Ability.WIS),
    ARCANA("Arcanismo", Ability.INT),
    ATHLETICS("Atletismo", Ability.STR),
    PERFORMANCE("Atuação", Ability.CHA),
    DECEPTION("Enganação", Ability.CHA),
    STEALTH("Furtividade", Ability.DEX),
    HISTORY("História", Ability.INT),
    INTIMIDATION("Intimidação", Ability.CHA),
    INSIGHT("Intuição", Ability.WIS),
    INVESTIGATION("Investigação", Ability.INT),
    MEDICINE("Medicina", Ability.WIS),
    NATURE("Natureza", Ability.INT),
    PERCEPTION("Percepção", Ability.WIS),
    PERSUASION("Persuasão", Ability.CHA),
    SLEIGHT_OF_HAND("Prestidigitação", Ability.DEX),
    RELIGION("Religião", Ability.INT),
    SURVIVAL("Sobrevivência", Ability.WIS),
}

@Serializable
data class Coins(
    val cp: Int = 0,
    val sp: Int = 0,
    val ep: Int = 0,
    val gp: Int = 0,
    val pp: Int = 0,
)

/** Item no inventário: referência ao catálogo (itemId) ou item personalizado (customName). */
@Serializable
data class InventoryEntry(
    val id: String = newId(),
    val itemId: String? = null,
    val customName: String = "",
    val customWeightKg: Double = 0.0,
    val customDescription: String = "",
    val quantity: Int = 1,
    val equipped: Boolean = false,
)

@Serializable
data class SpellEntry(
    val id: String = newId(),
    val name: String,
    /** 0 = truque, 1..9 = círculo. */
    val level: Int,
    val prepared: Boolean = false,
    val notes: String = "",
)

/**
 * A ficha salva. Guarda só o que o jogador decide; tudo que é derivável
 * (modificadores, CA, perícias, espaços de magia...) é calculado em [com.reisarthurdev.fichamaker.data.rules.CharacterStats].
 */
@Serializable
data class Character(
    val id: String = newId(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),

    // Básico
    val name: String = "",
    val playerName: String = "",
    val classId: String = "fighter",
    val subclass: String = "",
    val level: Int = 1,
    val raceId: String = "human",
    val backgroundId: String = "custom",
    val alignment: String = "",
    val experience: Int = 0,
    val photoFile: String? = null,
    val inspiration: Boolean = false,

    // Atributos e perícias (valores base, sem bônus racial)
    val baseScores: Map<Ability, Int> = Ability.entries.associateWith { 10 },
    val flexibleBonuses: Set<Ability> = emptySet(),
    val skillProficiencies: Set<Skill> = emptySet(),
    val skillExpertise: Set<Skill> = emptySet(),

    // Combate
    val autoMaxHp: Boolean = true,
    val maxHp: Int = 10,
    /** null = vida cheia. */
    val currentHp: Int? = null,
    val tempHp: Int = 0,
    val hitDiceUsed: Int = 0,
    val deathSuccesses: Int = 0,
    val deathFailures: Int = 0,
    val acBonus: Int = 0,

    // Inventário
    val inventory: List<InventoryEntry> = emptyList(),
    val coins: Coins = Coins(),

    // Magias
    val spells: List<SpellEntry> = emptyList(),
    val slotsUsed: List<Int> = List(9) { 0 },

    // Texto livre
    val featuresText: String = "",
    val proficienciesText: String = "",
    val personalityTraits: String = "",
    val ideals: String = "",
    val bonds: String = "",
    val flaws: String = "",
    val age: String = "",
    val height: String = "",
    val weight: String = "",
    val eyes: String = "",
    val skin: String = "",
    val hair: String = "",
    val allies: String = "",
    val backstory: String = "",
    val notes: String = "",
)
