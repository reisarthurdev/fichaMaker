package com.reisarthurdev.fichamaker.data.model

import kotlinx.serialization.Serializable

/** Tipo de ficha. Define qual editor abre e como a ficha aparece na lista e na sala. */
@Serializable
enum class SheetType(val label: String, val description: String) {
    DND("D&D 5e", "Personagem jogador com classe, raça, magias e inventário."),
    MONSTER("Monstro", "Bloco de estatísticas de criatura para o mestre: ND, ações e defesas."),
    FM("Feiticeiros & Maldições", "Feiticeiro jujutsu: especialização, origem, energia amaldiçoada e técnica."),
    BRUTAL("Brutal", "Sobrevivente de slasher: arquétipo, pilha de dados, tensão e feridas."),
}

/**
 * Entrada genérica com nome e texto: ação de monstro, feitiço, talento, item...
 * [amount] é um número opcional cujo sentido depende da lista (custo em PE, quantidade).
 */
@Serializable
data class NamedEntry(
    val id: String = newId(),
    val name: String = "",
    val description: String = "",
    val amount: Int = 0,
)

/** Bloco de estatísticas de monstro (D&D 5e). Nome, foto e anotações ficam no [Character]. */
@Serializable
data class MonsterSheet(
    val size: String = "Médio",
    val creatureType: String = "",
    val alignment: String = "",
    val challenge: String = "1",

    val armorClass: Int = 12,
    val armorNote: String = "",
    val maxHp: Int = 10,
    val hitDice: String = "",
    /** null = vida cheia. */
    val currentHp: Int? = null,
    val tempHp: Int = 0,
    val speed: String = "9 m",

    val scores: Map<Ability, Int> = Ability.entries.associateWith { 10 },
    val saveProficiencies: Set<Ability> = emptySet(),
    val skillProficiencies: Set<Skill> = emptySet(),
    val skillExpertise: Set<Skill> = emptySet(),

    val vulnerabilities: String = "",
    val resistances: String = "",
    val immunities: String = "",
    val conditionImmunities: String = "",
    val senses: String = "",
    val languages: String = "",

    val traits: List<NamedEntry> = emptyList(),
    val actions: List<NamedEntry> = emptyList(),
    val bonusActions: List<NamedEntry> = emptyList(),
    val reactions: List<NamedEntry> = emptyList(),
    val legendaryActions: List<NamedEntry> = emptyList(),
    val legendaryPerRound: Int = 0,
    val legendaryUsed: Int = 0,
)

/** Atributos de Feiticeiros & Maldições (Presença no lugar de Carisma). */
@Serializable
enum class FmAttribute(val label: String, val short: String, val description: String) {
    FOR("Força", "FOR", "Potência física: Atletismo e ataques corpo a corpo."),
    DES("Destreza", "DES", "Agilidade: Defesa, Iniciativa, Reflexos e ataques à distância."),
    CON("Constituição", "CON", "Vigor: PV por nível, Fortitude e Integridade."),
    INT("Inteligência", "INT", "Raciocínio: Astúcia, Feitiçaria e conhecimento."),
    SAB("Sabedoria", "SAB", "Percepção e intuição: Vontade, Atenção e Ocultismo."),
    PRE("Presença", "PRE", "Força de personalidade: Persuasão, Intimidação e Enganação."),
}

@Serializable
enum class FmSkill(val label: String, val attribute: FmAttribute, val requiresTraining: Boolean = false) {
    ACROBACIA("Acrobacia", FmAttribute.DES),
    ATLETISMO("Atletismo", FmAttribute.FOR),
    DIRECAO("Direção", FmAttribute.SAB),
    ENGANACAO("Enganação", FmAttribute.PRE),
    FEITICARIA("Feitiçaria", FmAttribute.INT, requiresTraining = true),
    FURTIVIDADE("Furtividade", FmAttribute.DES),
    HISTORIA("História", FmAttribute.INT),
    INTIMIDACAO("Intimidação", FmAttribute.PRE),
    INTUICAO("Intuição", FmAttribute.SAB),
    INVESTIGACAO("Investigação", FmAttribute.INT),
    MEDICINA("Medicina", FmAttribute.SAB, requiresTraining = true),
    OCULTISMO("Ocultismo", FmAttribute.SAB),
    OFICIO("Ofício", FmAttribute.INT, requiresTraining = true),
    PERCEPCAO("Percepção", FmAttribute.SAB),
    PERFORMANCE("Performance", FmAttribute.PRE),
    PERSUASAO("Persuasão", FmAttribute.PRE),
    PRESTIDIGITACAO("Prestidigitação", FmAttribute.DES, requiresTraining = true),
    SOBREVIVENCIA("Sobrevivência", FmAttribute.SAB),
    TECNOLOGIA("Tecnologia", FmAttribute.INT),
    TEOLOGIA("Teologia", FmAttribute.INT),
}

@Serializable
enum class FmSave(val label: String, val attribute: FmAttribute, val description: String) {
    ASTUCIA("Astúcia", FmAttribute.INT, "Sobrecarga de informação e ataques à mente pelo raciocínio."),
    FORTITUDE("Fortitude", FmAttribute.CON, "Efeitos que debilitam o corpo, como venenos."),
    INTEGRIDADE("Integridade", FmAttribute.CON, "Efeitos que danificam ou modificam a alma."),
    REFLEXOS("Reflexos", FmAttribute.DES, "Reagir e desviar de efeitos em área."),
    VONTADE("Vontade", FmAttribute.SAB, "Influência e perturbação contra mente e espírito."),
}

/**
 * Ficha de Feiticeiros & Maldições. Nome, jogador, foto e os textos de história
 * (traços, ideais, ligações, complicações, aparência) ficam no [Character].
 */
@Serializable
data class FmSheet(
    val specializationId: String = "lutador",
    val originId: String = "inato",
    val clanId: String = "",
    val level: Int = 1,
    val experience: Int = 0,

    val baseScores: Map<FmAttribute, Int> = FmAttribute.entries.associateWith { 10 },
    val originBonuses: Map<FmAttribute, Int> = emptyMap(),
    val pointBuy: Boolean = false,
    /** Atributo da técnica (jujutsu): ataques amaldiçoados, CD de feitiços e PE extra. */
    val techniqueAttribute: FmAttribute = FmAttribute.INT,
    /** Atributo chave da especialização (CD das habilidades dela). */
    val keyAttribute: FmAttribute = FmAttribute.FOR,
    /** INT ou SAB: o modificador dele vira perícias extras (escolha definitiva). */
    val learningAttribute: FmAttribute = FmAttribute.INT,

    val trainedSkills: Set<FmSkill> = emptySet(),
    val masterSkills: Set<FmSkill> = emptySet(),
    val trainedSaves: Set<FmSave> = emptySet(),
    val masterSaves: Set<FmSave> = emptySet(),

    val autoMaxHp: Boolean = true,
    val maxHp: Int = 12,
    val currentHp: Int? = null,
    val tempHp: Int = 0,
    /** PE (ou estamina, para Restringido) gastos. */
    val energyUsed: Int = 0,
    val energyBonus: Int = 0,
    val soulDamage: Int = 0,
    val hitDiceUsed: Int = 0,
    val defenseBonus: Int = 0,
    /** Deslocamento extra em passos de 1,5 m. */
    val speedSteps: Int = 0,

    val techniqueName: String = "",
    val techniqueDescription: String = "",
    val spells: List<NamedEntry> = emptyList(),
    val aptitudes: List<NamedEntry> = emptyList(),
    val specializationFeatures: List<NamedEntry> = emptyList(),
    val talents: List<NamedEntry> = emptyList(),
    val vows: List<NamedEntry> = emptyList(),
    val inventory: List<NamedEntry> = emptyList(),
    val innateDomain: String = "",
)

/** Ficha nova e vazia do tipo pedido. */
fun newSheet(type: SheetType): Character = when (type) {
    SheetType.DND -> Character()
    SheetType.MONSTER -> Character(sheetType = type, monster = MonsterSheet())
    SheetType.FM -> Character(sheetType = type, fm = FmSheet())
    SheetType.BRUTAL -> Character(sheetType = type, brutal = BrutalSheet())
}

/** Dados de monstro garantidos (fichas importadas podem vir sem o bloco). */
val Character.monsterSheet: MonsterSheet get() = monster ?: MonsterSheet()

/** Dados de F&M garantidos. */
val Character.fmSheet: FmSheet get() = fm ?: FmSheet()

/** Dados de Brutal garantidos. */
val Character.brutalSheet: BrutalSheet get() = brutal ?: BrutalSheet()

/** Os cinco atributos de Brutal; cada arquétipo é especialista em dois. */
@Serializable
enum class BrutalAttribute(val label: String, val description: String) {
    FORCA("Força", "Potência física"),
    AGILIDADE("Agilidade", "Velocidade, destreza, reflexos"),
    ASTUCIA("Astúcia", "Conhecimento, raciocínio"),
    VIGOR("Vigor", "Resiliência física"),
    CARISMA("Carisma", "Habilidade interpessoal"),
}

/**
 * Ficha de Brutal RPG (playtest). Nome, jogador, foto, idade e história ficam no [Character].
 * A pilha de dados é a vida da sobrevivente: chega a 0 e ela não testa mais.
 */
@Serializable
data class BrutalSheet(
    val archetypeId: String = "atleta",
    val pronouns: String = "",
    /** Nomes das habilidades do arquétipo que a sobrevivente tem (1 na criação, mais com cicatrizes). */
    val abilities: Set<String> = emptySet(),
    /** Habilidades vindas de outros arquétipos (cicatriz de quem morreu no thriller). */
    val borrowedAbilities: List<NamedEntry> = emptyList(),
    val dice: Int = 6,
    val escapeDice: Int = 0,
    val tension: Int = 0,
    /** Dado marcador de ferida: chegar a 6 é morte. */
    val wound: Int = 0,
    /** Sequelas acumulam até 5 e são o piso da ferida. */
    val sequela: Int = 0,
    /** Especialidades incapacitadas (recuperadas com Tomar Jeito). */
    val incapacitated: Set<BrutalAttribute> = emptySet(),
    /** Recursos da cena: [NamedEntry.amount] são os usos restantes (1 a 3). */
    val resources: List<NamedEntry> = emptyList(),
    val iconicItem: String = "",
    val affectiveRelation: String = "",
    val darkDesire: String = "",
    val appearance: String = "",
)
