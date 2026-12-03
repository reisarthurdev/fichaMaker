package com.reisarthurdev.fichamaker.data.model

import kotlinx.serialization.Serializable
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

@Serializable
enum class Ability(val label: String, val short: String, val description: String) {
    STR("Força", "FOR", "Potência física: Atletismo, ataques corpo a corpo e carga."),
    DEX("Destreza", "DES", "Agilidade e reflexos: CA, iniciativa, ataques à distância e Furtividade."),
    CON("Constituição", "CON", "Vigor: PV a cada nível e manter concentração em magias."),
    INT("Inteligência", "INT", "Raciocínio e memória: conhecimento, Investigação e magia de mago e artífice."),
    WIS("Sabedoria", "SAB", "Sentidos e intuição: Percepção e magia de clérigo, druida e patrulheiro."),
    CHA("Carisma", "CAR", "Presença: convencer, enganar e magia de bardo, feiticeiro, bruxo e paladino."),
}

@Serializable
enum class Skill(val label: String, val ability: Ability, val description: String) {
    // Mesma ordem da ficha oficial (alfabética pelos nomes em inglês).
    ACROBATICS("Acrobacia", Ability.DEX, "Equilíbrio, cambalhotas e manobras ágeis."),
    ANIMAL_HANDLING("Adestrar Animais", Ability.WIS, "Acalmar, conduzir ou entender animais."),
    ARCANA("Arcanismo", Ability.INT, "Saber sobre magia, planos e criaturas mágicas."),
    ATHLETICS("Atletismo", Ability.STR, "Escalar, nadar, saltar, agarrar e empurrar."),
    DECEPTION("Enganação", Ability.CHA, "Mentir, blefar e esconder intenções."),
    HISTORY("História", Ability.INT, "Lembrar eventos, reinos, guerras e lendas."),
    INSIGHT("Intuição", Ability.WIS, "Perceber intenções reais e mentiras."),
    INTIMIDATION("Intimidação", Ability.CHA, "Influenciar alguém com ameaças."),
    INVESTIGATION("Investigação", Ability.INT, "Deduzir a partir de pistas e achar o que está escondido."),
    MEDICINE("Medicina", Ability.WIS, "Estabilizar feridos e diagnosticar doenças."),
    NATURE("Natureza", Ability.INT, "Terrenos, plantas, animais e clima."),
    PERCEPTION("Percepção", Ability.WIS, "Notar coisas com os sentidos: emboscadas, sons, detalhes."),
    PERFORMANCE("Atuação", Ability.CHA, "Entreter com música, dança ou teatro."),
    PERSUASION("Persuasão", Ability.CHA, "Convencer com diplomacia e boa conversa."),
    RELIGION("Religião", Ability.INT, "Deuses, ritos, cultos e símbolos sagrados."),
    SLEIGHT_OF_HAND("Prestidigitação", Ability.DEX, "Truques de mão, bater carteiras, esconder objetos."),
    STEALTH("Furtividade", Ability.DEX, "Mover-se sem ser visto ou ouvido."),
    SURVIVAL("Sobrevivência", Ability.WIS, "Rastrear, caçar, se orientar e prever o tempo."),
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

/** Uma classe extra (multiclasse): a classe principal continua em classId/level/subclass. */
@Serializable
data class ClassLevel(
    val classId: String,
    val level: Int = 1,
    val subclass: String = "",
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
    /** Fichas antigas não têm o campo e abrem como D&D. */
    val sheetType: SheetType = SheetType.DND,
    /** Dados próprios de cada tipo; só o do [sheetType] é preenchido. */
    val monster: MonsterSheet? = null,
    val fm: FmSheet? = null,
    val brutal: BrutalSheet? = null,

    // Básico
    val name: String = "",
    val playerName: String = "",
    val classId: String = "fighter",
    val subclass: String = "",
    /** Nível na classe principal. O nível do personagem soma também as [multiclasses]. */
    val level: Int = 1,
    val multiclasses: List<ClassLevel> = emptyList(),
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
    /** Atributos gerados por compra de pontos: os + e − ficam presos a 8–15 e 27 pontos. */
    val pointBuy: Boolean = false,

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
    /** Espaços de Magia de Pacto gastos, quando o bruxo divide a ficha com outra classe conjuradora. */
    val pactSlotsUsed: Int = 0,
    /** PV máximo extra (talento Vigoroso, Resiliência Dracônica, itens...), somado ao automático ou ao rolado. */
    val hpBonus: Int = 0,

    // Inventário
    val inventory: List<InventoryEntry> = emptyList(),
    val coins: Coins = Coins(),

    // Magias
    val spells: List<SpellEntry> = emptyList(),
    val slotsUsed: List<Int> = List(9) { 0 },

    // Texto livre
    val featuresText: String = "",
    val proficienciesText: String = "",
    /** Idiomas escolhidos (além dos que a raça já dá). */
    val languages: Set<String> = emptySet(),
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

/**
 * Arquivo de compartilhamento (.json). Leva a ficha e a foto embutida em Base64,
 * para quem recebe ver tudo sem precisar de outro arquivo.
 */
@Serializable
data class ExportedCharacter(
    val format: String = FORMAT,
    val version: Int = 1,
    val character: Character,
    val photo: String? = null,
) {
    companion object {
        const val FORMAT = "fichamaker"
    }
}

/** Backup com várias fichas num arquivo só (Configurações → Exportar todas as fichas). */
@Serializable
data class ExportedBackup(
    val format: String = FORMAT,
    val version: Int = 1,
    val characters: List<ExportedCharacter>,
) {
    companion object {
        const val FORMAT = "fichamaker-backup"
    }
}
