package com.reisarthurdev.fichamaker.data.rules

import com.reisarthurdev.fichamaker.data.model.FmAttribute
import com.reisarthurdev.fichamaker.data.model.FmSave
import com.reisarthurdev.fichamaker.data.model.FmSheet
import com.reisarthurdev.fichamaker.data.model.FmSkill

/*
 * Regras de Feiticeiros & Maldições (Livro de Regras v2.5.2, por Setsugiri).
 * Só o necessário para a ficha calcular sozinha: PV, PE, Defesa, perícias, TRs e grau.
 */

/** Especialização: o equivalente à classe. */
data class FmSpecialization(
    val id: String,
    val name: String,
    val description: String,
    val firstLevelHp: Int,
    val hitDie: Int,
    /** PV fixo por nível depois do 1º (alternativa a rolar o dado). */
    val fixedHpPerLevel: Int,
    /** PE por nível; 0 = não usa energia (Restringido usa estamina). */
    val energyPerLevel: Int,
    /** Soma o modificador do atributo de técnica uma vez no máximo de PE. */
    val addsTechniqueModToEnergy: Boolean,
    val keyAttributes: List<FmAttribute>,
    val saveOptions: List<FmSave>,
    /** Quantos TRs da lista acima ela treina (1 = escolhe um; 2 = os dois). */
    val saveCount: Int,
    val skillCount: Int,
    val fixedSkills: List<FmSkill>,
    val trainingText: String,
)

/** Origem: de onde vem a energia e a técnica do personagem. */
data class FmOrigin(
    val id: String,
    val name: String,
    val description: String,
    /** Pontos de atributo que a origem dá para distribuir. */
    val bonusPoints: Int,
    /** Máximo de pontos da origem num mesmo atributo. */
    val maxPerAttribute: Int,
    /** Atributos que podem receber os pontos (vazio = qualquer). */
    val allowedAttributes: List<FmAttribute> = emptyList(),
    val bonusText: String,
    val extraSkills: Int = 0,
    val hasClans: Boolean = false,
    /** Limite de atributo acima de 20 (Restringido chega a 30 nos físicos). */
    val physicalLimit: Int = 20,
    val extraSpeedSteps: Int = 0,
)

data class FmClan(val id: String, val name: String, val attributes: List<FmAttribute>, val techniques: String)

object FmRules {
    private val physical = listOf(FmAttribute.FOR, FmAttribute.DES, FmAttribute.CON)
    private val body = listOf(FmSave.FORTITUDE, FmSave.REFLEXOS)
    private val mind = listOf(FmSave.ASTUCIA, FmSave.VONTADE)

    val specializations = listOf(
        FmSpecialization(
            id = "lutador", name = "Lutador",
            description = "Combate físico com armas marciais ou o próprio corpo. Ex.: Yuji Itadori, Kinji Hakari.",
            firstLevelHp = 12, hitDie = 10, fixedHpPerLevel = 6, energyPerLevel = 4, addsTechniqueModToEnergy = false,
            keyAttributes = listOf(FmAttribute.FOR, FmAttribute.DES), saveOptions = body, saveCount = 1,
            skillCount = 4, fixedSkills = emptyList(),
            trainingText = "Armas simples, marciais e escudo leve. Fortitude ou Reflexos. Ofício, Atletismo ou Acrobacia e mais 3 perícias.",
        ),
        FmSpecialization(
            id = "combate", name = "Especialista em Combate",
            description = "Domina armas e estilos de luta, versátil no corpo a corpo e à distância. Ex.: Kento Nanami, Yuta Okkotsu.",
            firstLevelHp = 12, hitDie = 10, fixedHpPerLevel = 6, energyPerLevel = 4, addsTechniqueModToEnergy = false,
            keyAttributes = listOf(FmAttribute.FOR, FmAttribute.DES, FmAttribute.SAB), saveOptions = body, saveCount = 1,
            skillCount = 4, fixedSkills = emptyList(),
            trainingText = "Todas as armas e escudos. Fortitude ou Reflexos. Ofício, Atletismo ou Acrobacia e mais 3 perícias.",
        ),
        FmSpecialization(
            id = "tecnica", name = "Especialista em Técnica",
            description = "Foco total na técnica amaldiçoada e em feitiços. Ex.: Satoru Gojo, Ryomen Sukuna.",
            firstLevelHp = 10, hitDie = 8, fixedHpPerLevel = 5, energyPerLevel = 6, addsTechniqueModToEnergy = true,
            keyAttributes = listOf(FmAttribute.INT, FmAttribute.SAB), saveOptions = mind, saveCount = 1,
            skillCount = 4, fixedSkills = listOf(FmSkill.FEITICARIA, FmSkill.OCULTISMO),
            trainingText = "Armas simples e à distância. Astúcia ou Vontade. Feitiçaria, Ocultismo e mais 2 perícias.",
        ),
        FmSpecialization(
            id = "controlador", name = "Controlador",
            description = "Controla o campo com shikigamis, invocações e corpos amaldiçoados. Ex.: Megumi Fushiguro, Suguru Geto.",
            firstLevelHp = 10, hitDie = 8, fixedHpPerLevel = 5, energyPerLevel = 5, addsTechniqueModToEnergy = true,
            keyAttributes = listOf(FmAttribute.PRE, FmAttribute.SAB), saveOptions = mind, saveCount = 1,
            skillCount = 4, fixedSkills = listOf(FmSkill.PERCEPCAO, FmSkill.PERSUASAO),
            trainingText = "Armas simples. Astúcia ou Vontade. Percepção, Persuasão e mais 2 perícias.",
        ),
        FmSpecialization(
            id = "suporte", name = "Suporte",
            description = "Cura, reforça aliados e atrapalha inimigos. Ex.: Shoko Ieiri, Kirara Hoshi.",
            firstLevelHp = 10, hitDie = 8, fixedHpPerLevel = 5, energyPerLevel = 5, addsTechniqueModToEnergy = true,
            keyAttributes = listOf(FmAttribute.PRE, FmAttribute.SAB), saveOptions = mind, saveCount = 1,
            skillCount = 5, fixedSkills = listOf(FmSkill.MEDICINA, FmSkill.PRESTIDIGITACAO),
            trainingText = "Armas simples. Astúcia ou Vontade. Medicina, Prestidigitação e mais 3 perícias.",
        ),
        FmSpecialization(
            id = "restringido", name = "Restringido",
            description = "Sem energia amaldiçoada, compensada por um físico extremo. Usa pontos de estamina. Ex.: Toji Fushiguro.",
            firstLevelHp = 16, hitDie = 12, fixedHpPerLevel = 7, energyPerLevel = 0, addsTechniqueModToEnergy = false,
            keyAttributes = FmAttribute.entries, saveOptions = body, saveCount = 2,
            skillCount = 4, fixedSkills = emptyList(),
            trainingText = "Todas as armas e escudos. Fortitude e Reflexos. 4 perícias quaisquer, menos Feitiçaria. Não faz multiclasse.",
        ),
    )

    val origins = listOf(
        FmOrigin(
            id = "inato", name = "Inato",
            description = "Nasceu com energia e técnica próprias. Talento Natural e Marca Registrada (um feitiço custa 1 PE a menos).",
            bonusPoints = 3, maxPerAttribute = 2, bonusText = "+2 em um atributo e +1 em outro.",
        ),
        FmOrigin(
            id = "herdado", name = "Herdado",
            description = "Herdeiro de um clã jujutsu, com técnica da linhagem e treinamentos do clã.",
            bonusPoints = 3, maxPerAttribute = 2, bonusText = "+2 e +1 nos atributos do clã.",
            extraSkills = 2, hasClans = true,
        ),
        FmOrigin(
            id = "derivado", name = "Derivado",
            description = "A energia veio depois, de forma não natural (objeto amaldiçoado, experimento...). Energia Antinatural.",
            bonusPoints = 3, maxPerAttribute = 2, bonusText = "+2 em um atributo e +1 em outro.",
        ),
        FmOrigin(
            id = "restringido", name = "Restringido",
            description = "Restrição Celestial: corpo extraordinário no lugar da energia. Físicos podem passar de 20 (até 30) e +3 m de deslocamento.",
            bonusPoints = 5, maxPerAttribute = 3, allowedAttributes = physical,
            bonusText = "+1 em FOR, DES e CON e mais 2 pontos entre os físicos.",
            physicalLimit = 30, extraSpeedSteps = 2,
        ),
        FmOrigin(
            id = "feto", name = "Feto Amaldiçoado Híbrido",
            description = "Meio humano, meio maldição. Herança Maldita, traços de anatomia e Vigor Maldito.",
            bonusPoints = 3, maxPerAttribute = 2, bonusText = "+2 em um atributo e +1 em outro.",
        ),
        FmOrigin(
            id = "sem-tecnica", name = "Sem Técnica",
            description = "Tem energia, mas nenhuma técnica nem feitiços. Estudos Dedicados e Empenho Implacável. Não pode ser Especialista em Técnica.",
            bonusPoints = 4, maxPerAttribute = 3, bonusText = "4 pontos para distribuir, no máximo 3 por atributo.",
            extraSkills = 2,
        ),
        FmOrigin(
            id = "mutante", name = "Corpo Amaldiçoado Mutante",
            description = "Forma de vida sintética com consciência própria e vários núcleos.",
            bonusPoints = 2, maxPerAttribute = 2, bonusText = "2 pontos para distribuir.",
        ),
    )

    val clans = listOf(
        FmClan("gojo", "Clã Gojo", listOf(FmAttribute.INT, FmAttribute.SAB), "Seis Olhos, Ilimitado"),
        FmClan("inumaki", "Clã Inumaki", listOf(FmAttribute.INT, FmAttribute.PRE), "Fala Amaldiçoada"),
        FmClan("kamo", "Clã Kamo", listOf(FmAttribute.CON, FmAttribute.SAB), "Manipulação Sanguínea"),
        FmClan("zenin", "Clã Zenin", emptyList(), "Dez Sombras, Projeção"),
    )

    /** XP mínimo de cada nível (índice 0 = nível 1). */
    private val xpTable = listOf(
        0, 1_000, 3_000, 6_000, 10_000, 15_000, 21_000, 28_000, 36_000, 45_000,
        55_000, 66_000, 78_000, 91_000, 105_000, 120_000, 136_000, 153_000, 171_000, 190_000,
    )

    const val MAX_LEVEL = 20
    const val POINT_BUY_BUDGET = 17
    const val POINT_BUY_MIN = 8
    const val POINT_BUY_MAX = 15
    const val SPEED_METERS = 9.0
    const val SPEED_STEP_METERS = 1.5

    /** Valores fixos da criação (método padrão do livro). */
    val standardArray = listOf(15, 14, 13, 12, 10, 8)

    /** Custo total para chegar no valor, partindo de 10 (8 e 9 devolvem pontos). */
    fun pointBuyCost(score: Int): Int? = when (score) {
        8 -> -2
        9 -> -1
        10 -> 0
        11 -> 2
        12 -> 3
        13 -> 4
        14 -> 5
        15 -> 7
        else -> null
    }

    fun specialization(id: String) = specializations.firstOrNull { it.id == id } ?: specializations.first()
    fun origin(id: String) = origins.firstOrNull { it.id == id } ?: origins.first()
    fun clan(id: String) = clans.firstOrNull { it.id == id }

    fun minXpFor(level: Int): Int = xpTable[(level - 1).coerceIn(0, MAX_LEVEL - 1)]
    fun levelForXp(xp: Int): Int = xpTable.indexOfLast { xp >= it } + 1

    /** +2 no 1º nível e +1 nos níveis 5, 9, 13 e 17. */
    fun trainingBonus(level: Int): Int = 2 + (level - 1) / 4

    /** Referência do livro (não é regra): nível 1–4 quarto grau ... 19–20 grau especial. */
    fun grade(level: Int): String = when (level) {
        in 1..4 -> "4º grau"
        in 5..7 -> "3º grau"
        in 8..13 -> "2º grau"
        in 14..18 -> "1º grau"
        else -> "Grau especial"
    }
}

/** Valores derivados da ficha de F&M. */
class FmStats(val sheet: FmSheet) {
    val specialization = FmRules.specialization(sheet.specializationId)
    val origin = FmRules.origin(sheet.originId)
    val clan = FmRules.clan(sheet.clanId).takeIf { origin.hasClans }
    val level = sheet.level.coerceIn(1, FmRules.MAX_LEVEL)
    val trainingBonus = FmRules.trainingBonus(level)
    val halfLevel = level / 2
    val usesStamina = specialization.energyPerLevel == 0

    fun originBonus(attribute: FmAttribute): Int = sheet.originBonuses[attribute] ?: 0
    fun base(attribute: FmAttribute): Int = sheet.baseScores[attribute] ?: 10

    fun limit(attribute: FmAttribute): Int =
        if (attribute in listOf(FmAttribute.FOR, FmAttribute.DES, FmAttribute.CON)) origin.physicalLimit else 20

    fun score(attribute: FmAttribute): Int = base(attribute) + originBonus(attribute)
    fun mod(attribute: FmAttribute): Int = Math.floorDiv(score(attribute) - 10, 2)

    val originPointsUsed: Int get() = FmAttribute.entries.sumOf { originBonus(it) }

    // Perícias: modificador + metade do nível + treinamento; mestre soma mais metade do bônus.
    fun isTrained(skill: FmSkill) = skill in sheet.trainedSkills || skill in sheet.masterSkills
    fun isMaster(skill: FmSkill) = skill in sheet.masterSkills
    fun skillBonus(skill: FmSkill): Int =
        mod(skill.attribute) + halfLevel +
            (if (isTrained(skill)) trainingBonus else 0) +
            (if (isMaster(skill)) trainingBonus / 2 else 0)

    /** Perícias que a ficha espera: especialização + origem + modificador de INT ou SAB. */
    val expectedSkills: Int
        get() = specialization.skillCount + origin.extraSkills + mod(sheet.learningAttribute).coerceAtLeast(0)
    val trainedSkillCount: Int get() = FmSkill.entries.count { isTrained(it) }

    fun isTrained(save: FmSave) = save in sheet.trainedSaves || save in sheet.masterSaves
    fun saveBonus(save: FmSave): Int = mod(save.attribute) + halfLevel + if (isTrained(save)) trainingBonus else 0

    val defense: Int get() = 10 + mod(FmAttribute.DES) + halfLevel + sheet.defenseBonus
    val initiative: Int get() = mod(FmAttribute.DES)
    val attention: Int get() = 10 + skillBonus(FmSkill.PERCEPCAO)
    val speedMeters: Double
        get() = FmRules.SPEED_METERS + (origin.extraSpeedSteps + sheet.speedSteps) * FmRules.SPEED_STEP_METERS

    /** CD das habilidades da especialização. */
    val specializationDc: Int get() = 10 + halfLevel + mod(sheet.keyAttribute) + trainingBonus
    /** CD de feitiços e aptidões (atributo de técnica). */
    val techniqueDc: Int get() = 10 + halfLevel + mod(sheet.techniqueAttribute) + trainingBonus
    /** Ataque amaldiçoado: sempre treinado. */
    val cursedAttack: Int get() = mod(sheet.techniqueAttribute) + halfLevel + trainingBonus

    /** PV pelo valor fixo: base do 1º nível + fixo por nível seguinte, + CON em todos. */
    val averageMaxHp: Int
        get() = (specialization.firstLevelHp + specialization.fixedHpPerLevel * (level - 1) +
            mod(FmAttribute.CON) * level).coerceAtLeast(1)
    val maxHp: Int get() = if (sheet.autoMaxHp) averageMaxHp else sheet.maxHp.coerceAtLeast(1)
    val currentHp: Int get() = (sheet.currentHp ?: maxHp).coerceIn(0, maxHp)

    /** PE (ou estamina: 4 por nível para Restringido). */
    val maxEnergy: Int
        get() {
            val perLevel = if (usesStamina) 4 else specialization.energyPerLevel
            val techniqueMod = if (specialization.addsTechniqueModToEnergy) mod(sheet.techniqueAttribute) else 0
            return (perLevel * level + techniqueMod + sheet.energyBonus).coerceAtLeast(0)
        }
    val currentEnergy: Int get() = (maxEnergy - sheet.energyUsed).coerceIn(0, maxEnergy)
    val energyLabel: String get() = if (usesStamina) "Estamina" else "PE"

    /** Integridade da Alma = PV máximo; dano na alma reduz o valor atual. */
    val soulIntegrity: Int get() = maxHp
    val currentSoul: Int get() = (soulIntegrity - sheet.soulDamage).coerceIn(0, soulIntegrity)

    val grade: String get() = FmRules.grade(level)

    /** O que o nível atual já liberou de forma geral (sem contar habilidades específicas). */
    val levelMilestones: List<String>
        get() = buildList {
            add("Por nível: uma habilidade de especialização ou um talento, PV e ${energyLabel}" +
                if (usesStamina) "." else ", e uma aptidão amaldiçoada.")
            val attributeIncreases = level / 4
            if (attributeIncreases > 0) add("Aumentos de atributo: $attributeIncreases × 2 pontos (níveis 4, 8, 12...).")
            if (level >= 10) add("Nível 10: mestre em uma perícia à escolha.")
        }
}
