package com.reisarthurdev.fichamaker.data.rules

import com.reisarthurdev.fichamaker.data.model.Ability
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.model.InventoryEntry
import com.reisarthurdev.fichamaker.data.model.Skill

data class Attack(val name: String, val bonus: Int, val damage: String, val details: String)

data class SpellcastingInfo(
    val ability: Ability,
    val saveDc: Int,
    val attackBonus: Int,
    /** Quantas magias pode preparar por dia, se a classe prepara magias. */
    val preparedLimit: Int?,
)

/** Item do inventário já resolvido contra o catálogo (item == null para itens personalizados). */
data class ResolvedEntry(val entry: InventoryEntry, val item: Item?) {
    val name: String get() = item?.name ?: entry.customName.ifBlank { "Item sem nome" }
    val unitWeightKg: Double get() = item?.weightKg ?: entry.customWeightKg
    val details: String get() = item?.summary() ?: buildList {
        if (entry.customDescription.isNotBlank()) add(entry.customDescription)
        if (entry.customWeightKg > 0) add(formatKg(entry.customWeightKg))
    }.joinToString(" • ")
}

/**
 * Tudo que a ficha mostra mas não precisa ser salvo: é recalculado a partir do [Character].
 * Instanciar é barato; a UI faz `remember(character) { CharacterStats(character) }`.
 */
class CharacterStats(val character: Character) {
    val dndClass: DndClass = DndClasses.get(character.classId)
    val race: Race = Races.get(character.raceId)
    val background: Background = Backgrounds.get(character.backgroundId)
    val level: Int = character.level.coerceIn(1, Rules.MAX_LEVEL)
    val proficiency: Int = Rules.proficiencyBonus(level)

    /** Já tem nível para ter subclasse? */
    val subclassUnlocked: Boolean = level >= dndClass.subclassLevel

    /**
     * Subclasse oficial em efeito. Texto livre, ou nível abaixo do exigido, fica null:
     * nada dela (características, magias, armaduras) vale antes da hora.
     */
    val subclass: Subclass? = dndClass.subclassNamed(character.subclass)?.takeIf { subclassUnlocked }

    // ---------- Atributos ----------

    fun racialBonus(ability: Ability): Int =
        (race.bonuses[ability] ?: 0) + if (ability in character.flexibleBonuses) 1 else 0

    val scores: Map<Ability, Int> = Ability.entries.associateWith {
        ((character.baseScores[it] ?: 10) + racialBonus(it)).coerceIn(1, 30)
    }

    fun mod(ability: Ability): Int = Rules.modifier(scores.getValue(ability))

    fun savingThrow(ability: Ability): Int =
        mod(ability) + if (ability in dndClass.savingThrows) proficiency else 0

    // ---------- Perícias ----------

    /** Perícias concedidas automaticamente (não dá pra desmarcar), com a origem. */
    val grantedSkills: Map<Skill, String> =
        background.skills.associateWith { "antecedente" } + race.skills.associateWith { "raça" }

    fun isProficient(skill: Skill): Boolean = skill in character.skillProficiencies || skill in grantedSkills

    /**
     * Quantas perícias podem ter Especialização (proficiência dobrada) no nível atual:
     * ladino 2 no 1º e 4 no 6º; bardo 2 no 3º e 4 no 10º; Domínio do Conhecimento +2.
     */
    val expertiseAllowed: Int = when (dndClass.id) {
        "rogue" -> if (level >= 6) 4 else 2
        "bard" -> when {
            level >= 10 -> 4
            level >= 3 -> 2
            else -> 0
        }
        else -> 0
    } + if (subclass?.name == "Domínio do Conhecimento") 2 else 0

    private val expertiseMarked = character.skillExpertise.filter { isProficient(it) }

    /** Marcações acima do permitido (ex.: nível foi reduzido) são ignoradas no cálculo, na ordem em que aparecem. */
    private val effectiveExpertise: Set<Skill> = expertiseMarked.take(expertiseAllowed).toSet()

    val expertiseUsed: Int = expertiseMarked.size

    fun hasExpertise(skill: Skill): Boolean = skill in effectiveExpertise

    /** Pode ligar/desligar a especialização? Desligar sempre pode; ligar só com proficiência e vaga sobrando. */
    fun canToggleExpertise(skill: Skill): Boolean =
        skill in character.skillExpertise || (isProficient(skill) && expertiseUsed < expertiseAllowed)

    fun skillBonus(skill: Skill): Int = mod(skill.ability) + when {
        hasExpertise(skill) -> proficiency * 2
        isProficient(skill) -> proficiency
        else -> 0
    }

    fun isClassSkill(skill: Skill): Boolean = dndClass.skillOptions.isEmpty() || skill in dndClass.skillOptions

    /** Perícias escolhidas pelo jogador (as dadas por raça/antecedente não contam). */
    private val chosenSkills = character.skillProficiencies.filter { it !in grantedSkills }

    /** Total que pode escolher: cota da classe + extras da raça. */
    val skillPicksAllowed: Int = dndClass.skillChoices + race.extraSkillChoices
    val skillPicksUsed: Int = chosenSkills.size

    /** Escolhas fora da lista da classe só cabem nos extras da raça. */
    private val outsideClassPicks = chosenSkills.count { !isClassSkill(it) }

    /** Pode marcar esta perícia agora sem passar dos limites? */
    fun canPickSkill(skill: Skill): Boolean =
        skill !in grantedSkills &&
            !isProficient(skill) &&
            skillPicksUsed < skillPicksAllowed &&
            (isClassSkill(skill) || outsideClassPicks < race.extraSkillChoices)

    val passivePerception: Int = 10 + skillBonus(Skill.PERCEPTION)

    // ---------- Inventário ----------

    val inventory: List<ResolvedEntry> = character.inventory.map { ResolvedEntry(it, ItemCatalog.get(it.itemId)) }

    val carriedKg: Double = inventory.sumOf { it.unitWeightKg * it.entry.quantity }

    /** Capacidade de carga: FOR × 7,5 kg. */
    val capacityKg: Double = scores.getValue(Ability.STR) * 7.5

    /** Armaduras e escudos que o personagem sabe usar: classe + raça + subclasse (se já liberada). */
    val armorTraining: Set<ArmorType> =
        dndClass.armorTraining + race.armorTraining + subclass?.armorTraining.orEmpty()

    /** Armas sempre podem ser equipadas (sem proficiência só não somam o bônus); armaduras exigem treino. */
    fun canEquip(item: Item): Boolean = item.armor?.let { it.type in armorTraining } ?: item.equippable

    private val equipped = inventory.filter { it.entry.equipped && it.item != null }

    /** Armadura equipada sem treino não conta na CA. */
    val equippedArmor: Item? = equipped.mapNotNull { it.item }
        .filter { it.armor != null && it.armor.type != ArmorType.SHIELD && canEquip(it) }
        .maxByOrNull { it.armor!!.baseAc }

    val hasShield: Boolean = equipped.any { entry ->
        entry.item?.let { it.armor?.type == ArmorType.SHIELD && canEquip(it) } == true
    }

    /**
     * Itens do kit inicial da classe que ainda faltam no inventário, com a quantidade que falta.
     * Vazio = kit completo (o botão "Equip. inicial" fica desativado).
     */
    val missingStartingEquipment: List<Pair<Item, Int>> = dndClass.startingEquipment.mapNotNull { (itemId, quantity) ->
        val item = ItemCatalog.get(itemId) ?: return@mapNotNull null
        val have = character.inventory.filter { it.itemId == itemId }.sumOf { it.quantity }
        (item to quantity - have).takeIf { it.second > 0 }
    }

    // ---------- Idiomas ----------

    /** Idiomas que já vêm prontos: raça e classe (Druídico, Gíria de Ladrão). */
    val fixedLanguages: List<String> = (race.fixedLanguages + Languages.fromClass(dndClass.id)).distinct()

    /** Quantos idiomas o jogador pode escolher: extras da raça + do antecedente. */
    val languagePicksAllowed: Int = race.extraLanguages + background.extraLanguages

    val chosenLanguages: List<String> = character.languages.filter { it !in fixedLanguages }.sorted()

    val canAddLanguage: Boolean get() = chosenLanguages.size < languagePicksAllowed

    // ---------- Combate ----------

    val armorClass: Int = run {
        val dex = mod(Ability.DEX)
        val armor = equippedArmor?.armor
        val base = when {
            armor != null -> when (armor.type) {
                ArmorType.LIGHT -> armor.baseAc + dex
                ArmorType.MEDIUM -> armor.baseAc + minOf(dex, 2)
                else -> armor.baseAc
            }
            dndClass.unarmoredAbility != null && (dndClass.unarmoredAllowsShield || !hasShield) ->
                10 + dex + mod(dndClass.unarmoredAbility)
            else -> 10 + dex
        }
        base + (if (hasShield) 2 else 0) + character.acBonus
    }

    val armorDescription: String = buildList {
        add(equippedArmor?.name ?: if (dndClass.unarmoredAbility != null) "Defesa sem Armadura" else "Sem armadura")
        if (hasShield) add("escudo")
        if (character.acBonus != 0) add("bônus ${Rules.formatModifier(character.acBonus)}")
    }.joinToString(" + ")

    val initiative: Int = mod(Ability.DEX)

    val speedMeters: Double = race.speedMeters

    val hitDie: Int = dndClass.hitDie

    /** PV máximo pela média: dado cheio no 1º nível, (dado/2 + 1) nos demais, + CON (+ bônus racial) por nível. */
    val averageMaxHp: Int = run {
        val perLevelBonus = mod(Ability.CON) + race.hpPerLevel
        val first = hitDie + perLevelBonus
        val others = (level - 1) * (hitDie / 2 + 1 + perLevelBonus)
        maxOf(1, first + others)
    }

    /** PV máximo antes do bônus: média automática ou o valor rolado que o jogador digitou. */
    val baseMaxHp: Int = if (character.autoMaxHp) averageMaxHp else maxOf(1, character.maxHp)

    val maxHp: Int = maxOf(1, baseMaxHp + character.hpBonus)

    val currentHp: Int = (character.currentHp ?: maxHp).coerceIn(0, maxHp)

    val attacks: List<Attack> = equipped.mapNotNull { resolved ->
        val item = resolved.item ?: return@mapNotNull null
        val weapon = item.weapon ?: return@mapNotNull null
        val str = mod(Ability.STR)
        val dex = mod(Ability.DEX)
        val abilityMod = when {
            WeaponProperty.FINESSE in weapon.properties -> maxOf(str, dex)
            weapon.ranged -> dex
            else -> str
        }
        val proficient = dndClass.weapons.covers(item)
        val damage = if (weapon.damage.isBlank()) {
            "Especial"
        } else {
            val versatile = weapon.versatileDamage?.let { " (${it}${Rules.formatModifier(abilityMod)} duas mãos)" }.orEmpty()
            "${weapon.damage}${Rules.formatModifier(abilityMod)} ${weapon.damageType.label}$versatile"
        }
        Attack(
            name = item.name,
            bonus = abilityMod + if (proficient) proficiency else 0,
            damage = damage,
            details = listOfNotNull(
                weapon.range?.let { "Alcance $it" },
                if (proficient) null else "sem proficiência",
            ).joinToString(" • "),
        )
    }

    // ---------- Magia ----------

    /** De onde vem a magia: da classe ou, se ela não conjura, de uma subclasse conjuradora (1/3). */
    private val casterType: CasterType
    private val castingAbility: Ability?

    init {
        val subclassAbility = subclass?.thirdCasterAbility
        when {
            dndClass.casterType != CasterType.NONE -> {
                casterType = dndClass.casterType
                castingAbility = dndClass.spellAbility
            }
            subclassAbility != null -> {
                casterType = CasterType.THIRD
                castingAbility = subclassAbility
            }
            else -> {
                casterType = CasterType.NONE
                castingAbility = null
            }
        }
    }

    val isPactCaster: Boolean get() = casterType == CasterType.PACT

    val spellcasting: SpellcastingInfo? = castingAbility?.let { ability ->
        val m = mod(ability)
        val prepared = if (dndClass.preparesSpells) {
            // Meio-conjuradores (paladino, artífice) somam metade do nível.
            val casterLevel = if (casterType == CasterType.HALF || casterType == CasterType.ARTIFICER) level / 2 else level
            maxOf(1, m + casterLevel)
        } else {
            null
        }
        SpellcastingInfo(ability, 8 + proficiency + m, proficiency + m, prepared)
    }

    val spellSlots: List<Int> = Rules.spellSlots(casterType, level)

    /** Só conjura de fato quando tem espaços de magia no nível atual (paladino e patrulheiro começam no 2º). */
    val canCastSpells: Boolean = spellcasting != null && spellSlots.any { it > 0 }

    /** Nível em que a conjuração começa, para explicar o bloqueio. null = a classe não conjura. */
    val castingStartsAt: Int? = when (casterType) {
        CasterType.NONE -> null
        CasterType.HALF -> 2
        CasterType.THIRD -> 3
        else -> 1
    }

    /** Paladino e patrulheiro não têm truques. */
    val hasCantrips: Boolean = canCastSpells && casterType != CasterType.HALF

    /** Maior círculo de magia acessível agora (bruxo ganha 6º–9º pela Arcana Mística). */
    val maxSpellLevel: Int = when {
        !canCastSpells -> 0
        casterType == CasterType.PACT && level >= 17 -> 9
        casterType == CasterType.PACT && level >= 15 -> 8
        casterType == CasterType.PACT && level >= 13 -> 7
        casterType == CasterType.PACT && level >= 11 -> 6
        else -> spellSlots.indexOfLast { it > 0 } + 1
    }

    /**
     * De qual lista do catálogo o personagem aprende. Subclasses conjuradoras de classes que não
     * conjuram (Cavaleiro Arcano, Trapaceiro Arcano) usam a lista do mago.
     */
    val spellListClassId: String = if (dndClass.casterType == CasterType.NONE) "wizard" else dndClass.id

    /** Círculos que podem ser adicionados à lista de magias (0 = truque). */
    val learnableSpellLevels: List<Int> = buildList {
        if (hasCantrips) add(0)
        addAll(1..maxSpellLevel)
    }

    // ---------- Progressão ----------

    /**
     * Características liberadas até o nível atual. Com uma subclasse oficial escolhida, as entradas genéricas
     * de subclasse dão lugar às características reais dela, na ordem dos níveis.
     */
    val unlockedFeatures: List<Feature> = run {
        val classFeatures = dndClass.featuresUpTo(level)
        if (subclass == null) {
            classFeatures
        } else {
            val subclassFeatures = SubclassFeatures.of(subclass.name)
                .filter { it.level <= level }
                .map { it.copy(name = "${it.name} (${subclass.name})") }
            (classFeatures.filterNot { it.subclassSlot } + subclassFeatures).sortedBy { it.level }
        }
    }

    val levelFromXp: Int = Rules.levelForXp(character.experience)

    /** Recursos numéricos da classe no nível atual (fúrias, ki, ataque furtivo...). */
    val classResources: List<Pair<String, String>> = buildList {
        val cha = mod(Ability.CHA)
        when (dndClass.id) {
            "barbarian" -> {
                val rages = when {
                    level >= 20 -> "Ilimitadas"
                    level >= 17 -> "6"
                    level >= 12 -> "5"
                    level >= 6 -> "4"
                    level >= 3 -> "3"
                    else -> "2"
                }
                add("Fúrias por descanso longo" to rages)
                add("Dano de fúria" to if (level >= 16) "+4" else if (level >= 9) "+3" else "+2")
            }
            "bard" -> {
                val die = when {
                    level >= 15 -> "d12"
                    level >= 10 -> "d10"
                    level >= 5 -> "d8"
                    else -> "d6"
                }
                add("Inspiração de Bardo" to "${maxOf(1, cha)}× $die")
            }
            "cleric" -> if (level >= 2) {
                add("Canalizar Divindade" to "${if (level >= 18) 3 else if (level >= 6) 2 else 1}× por descanso")
            }
            "druid" -> if (level >= 2) {
                add("Forma Selvagem" to "2× por descanso")
                add("ND máximo" to if (level >= 8) "1" else if (level >= 4) "1/2" else "1/4")
            }
            "fighter" -> {
                add("Retomar o Fôlego" to "1d10+$level PV")
                if (level >= 2) add("Surto de Ação" to "${if (level >= 17) 2 else 1}× por descanso")
                if (level >= 9) add("Indomável" to "${if (level >= 17) 3 else if (level >= 13) 2 else 1}× por descanso longo")
            }
            "monk" -> {
                add("Dado de Artes Marciais" to when {
                    level >= 17 -> "d10"
                    level >= 11 -> "d8"
                    level >= 5 -> "d6"
                    else -> "d4"
                })
                if (level >= 2) {
                    add("Pontos de Ki" to "$level")
                    val bonus = when {
                        level >= 18 -> "9"
                        level >= 14 -> "7,5"
                        level >= 10 -> "6"
                        level >= 6 -> "4,5"
                        else -> "3"
                    }
                    add("Movimento sem Armadura" to "+$bonus m")
                }
            }
            "paladin" -> {
                add("Cura pelas Mãos" to "${5 * level} PV")
                add("Sentido Divino" to "${1 + maxOf(0, cha)}× por descanso longo")
            }
            "ranger" -> add("Inimigos favoritos" to if (level >= 14) "3" else if (level >= 6) "2" else "1")
            "rogue" -> add("Ataque Furtivo" to "${(level + 1) / 2}d6")
            "sorcerer" -> if (level >= 2) add("Pontos de Feitiçaria" to "$level")
            "warlock" -> if (level >= 2) {
                val invocations = when {
                    level >= 18 -> 8
                    level >= 15 -> 7
                    level >= 12 -> 6
                    level >= 9 -> 5
                    level >= 7 -> 4
                    level >= 5 -> 3
                    else -> 2
                }
                add("Invocações conhecidas" to "$invocations")
            }
            "wizard" -> add("Recuperação Arcana" to "${(level + 1) / 2} níveis de espaço")
            "artificer" -> if (level >= 2) {
                val tier = minOf(4, (level - 2) / 4) // sobe nos níveis 6, 10, 14 e 18
                add("Infusões conhecidas" to "${4 + 2 * tier}")
                add("Itens infundidos ao mesmo tempo" to "${2 + tier}")
                if (level >= 7) add("Lampejo de Gênio" to "${maxOf(1, mod(Ability.INT))}× por descanso longo")
            }
        }
    }
}

fun formatMeters(m: Double): String =
    if (m % 1.0 == 0.0) "${m.toInt()} m" else "${m.toString().replace('.', ',')} m"
