package com.reisarthurdev.fichamaker.data.rules

import com.reisarthurdev.fichamaker.data.model.Ability
import com.reisarthurdev.fichamaker.data.model.MonsterSheet
import com.reisarthurdev.fichamaker.data.model.Skill

/** Nível de desafio (ND) com o XP que vale e o bônus de proficiência da criatura. */
data class ChallengeRating(val label: String, val xp: Int, val proficiency: Int)

object Monsters {
    val sizes = listOf("Miúdo", "Pequeno", "Médio", "Grande", "Enorme", "Imenso")

    val types = listOf(
        "Aberração", "Besta", "Celestial", "Constructo", "Corruptor", "Dragão", "Elemental", "Fada",
        "Gigante", "Humanoide", "Limo", "Monstruosidade", "Morto-vivo", "Planta",
    )

    /** XP dos NDs inteiros 1 a 30, na ordem (Livro dos Monstros). */
    private val wholeCrXp = listOf(
        200, 450, 700, 1_100, 1_800, 2_300, 2_900, 3_900, 5_000, 5_900,
        7_200, 8_400, 10_000, 11_500, 13_000, 15_000, 18_000, 20_000, 22_000, 25_000,
        33_000, 41_000, 50_000, 62_000, 75_000, 90_000, 105_000, 120_000, 135_000, 155_000,
    )

    /** NDs fracionários primeiro; proficiência +2 até ND 4 e +1 a cada 4 NDs depois disso. */
    val challengeRatings: List<ChallengeRating> =
        listOf(
            ChallengeRating("0", 10, 2),
            ChallengeRating("1/8", 25, 2),
            ChallengeRating("1/4", 50, 2),
            ChallengeRating("1/2", 100, 2),
        ) + wholeCrXp.mapIndexed { i, xp ->
            val cr = i + 1
            ChallengeRating("$cr", xp, 2 + (cr - 1) / 4)
        }

    fun challenge(label: String): ChallengeRating =
        challengeRatings.firstOrNull { it.label == label } ?: challengeRatings[4]
}

/** Tudo que se calcula a partir do bloco de um monstro. */
class MonsterStats(val sheet: MonsterSheet) {
    val challenge = Monsters.challenge(sheet.challenge)
    val proficiency = challenge.proficiency

    fun score(ability: Ability): Int = sheet.scores[ability] ?: 10
    fun mod(ability: Ability): Int = Rules.modifier(score(ability))

    fun savingThrow(ability: Ability): Int =
        mod(ability) + if (ability in sheet.saveProficiencies) proficiency else 0

    fun skillBonus(skill: Skill): Int = mod(skill.ability) + when (skill) {
        in sheet.skillExpertise -> proficiency * 2
        in sheet.skillProficiencies -> proficiency
        else -> 0
    }

    val initiative: Int get() = mod(Ability.DEX)
    val passivePerception: Int get() = 10 + skillBonus(Skill.PERCEPTION)
    val maxHp: Int get() = sheet.maxHp.coerceAtLeast(1)
    val currentHp: Int get() = (sheet.currentHp ?: maxHp).coerceIn(0, maxHp)

    /** Perícias com algum treino, no formato do bloco de estatísticas: "Furtividade +6". */
    val trainedSkillsLine: String
        get() = Skill.entries
            .filter { it in sheet.skillProficiencies || it in sheet.skillExpertise }
            .joinToString(", ") { "${it.label} ${Rules.formatModifier(skillBonus(it))}" }

    val savesLine: String
        get() = Ability.entries
            .filter { it in sheet.saveProficiencies }
            .joinToString(", ") { "${it.short} ${Rules.formatModifier(savingThrow(it))}" }
}
