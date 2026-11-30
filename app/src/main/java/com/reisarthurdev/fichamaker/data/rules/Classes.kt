package com.reisarthurdev.fichamaker.data.rules

import com.reisarthurdev.fichamaker.data.model.Ability
import com.reisarthurdev.fichamaker.data.model.Ability.CHA
import com.reisarthurdev.fichamaker.data.model.Ability.CON
import com.reisarthurdev.fichamaker.data.model.Ability.DEX
import com.reisarthurdev.fichamaker.data.model.Ability.INT
import com.reisarthurdev.fichamaker.data.model.Ability.STR
import com.reisarthurdev.fichamaker.data.model.Ability.WIS
import com.reisarthurdev.fichamaker.data.model.Skill
import com.reisarthurdev.fichamaker.data.model.Skill.ACROBATICS
import com.reisarthurdev.fichamaker.data.model.Skill.ANIMAL_HANDLING
import com.reisarthurdev.fichamaker.data.model.Skill.ARCANA
import com.reisarthurdev.fichamaker.data.model.Skill.ATHLETICS
import com.reisarthurdev.fichamaker.data.model.Skill.DECEPTION
import com.reisarthurdev.fichamaker.data.model.Skill.HISTORY
import com.reisarthurdev.fichamaker.data.model.Skill.INSIGHT
import com.reisarthurdev.fichamaker.data.model.Skill.INTIMIDATION
import com.reisarthurdev.fichamaker.data.model.Skill.INVESTIGATION
import com.reisarthurdev.fichamaker.data.model.Skill.MEDICINE
import com.reisarthurdev.fichamaker.data.model.Skill.NATURE
import com.reisarthurdev.fichamaker.data.model.Skill.PERCEPTION
import com.reisarthurdev.fichamaker.data.model.Skill.PERFORMANCE
import com.reisarthurdev.fichamaker.data.model.Skill.PERSUASION
import com.reisarthurdev.fichamaker.data.model.Skill.RELIGION
import com.reisarthurdev.fichamaker.data.model.Skill.SLEIGHT_OF_HAND
import com.reisarthurdev.fichamaker.data.model.Skill.STEALTH
import com.reisarthurdev.fichamaker.data.model.Skill.SURVIVAL

enum class CasterType { NONE, FULL, HALF, PACT }

/** Quais armas a classe sabe usar: categorias inteiras e/ou armas específicas do catálogo. */
data class WeaponTraining(
    val simple: Boolean,
    val martial: Boolean,
    val specific: Set<String> = emptySet(),
) {
    fun covers(item: Item): Boolean {
        val w = item.weapon ?: return false
        return (w.martial && martial) || (!w.martial && simple) || item.id in specific
    }
}

data class DndClass(
    val id: String,
    val name: String,
    val hitDie: Int,
    val savingThrows: Set<Ability>,
    val skillChoices: Int,
    /** Vazio = qualquer perícia (bardo). */
    val skillOptions: Set<Skill>,
    val armorText: String,
    val weaponText: String,
    val toolText: String,
    val weapons: WeaponTraining,
    /** Ordem de importância dos atributos, usada para distribuir o array padrão / rolagens. */
    val abilityPriority: List<Ability>,
    val casterType: CasterType = CasterType.NONE,
    val spellAbility: Ability? = null,
    val preparesSpells: Boolean = false,
    /** Defesa sem Armadura: 10 + DES + este atributo. */
    val unarmoredAbility: Ability? = null,
    val unarmoredAllowsShield: Boolean = false,
    val subclassHint: String,
    val features: List<Pair<Int, String>>,
    val startingEquipment: List<Pair<String, Int>>,
) {
    fun featuresUpTo(level: Int) = features.filter { it.first <= level }
}

object DndClasses {
    private val anyFinesseCaster = setOf("dagger", "dart", "sling", "quarterstaff", "light_crossbow")
    private val roguishWeapons = setOf("hand_crossbow", "longsword", "rapier", "shortsword")
    private const val ASI = "Aumento no Valor de Atributo"

    val all: List<DndClass> = listOf(
        DndClass(
            id = "barbarian", name = "Bárbaro", hitDie = 12,
            savingThrows = setOf(STR, CON),
            skillChoices = 2,
            skillOptions = setOf(ANIMAL_HANDLING, ATHLETICS, INTIMIDATION, NATURE, PERCEPTION, SURVIVAL),
            armorText = "Armaduras leves e médias, escudos",
            weaponText = "Armas simples e marciais",
            toolText = "Nenhuma",
            weapons = WeaponTraining(simple = true, martial = true),
            abilityPriority = listOf(STR, CON, DEX, WIS, CHA, INT),
            unarmoredAbility = CON, unarmoredAllowsShield = true,
            subclassHint = "Caminho do Furioso",
            features = listOf(
                1 to "Fúria", 1 to "Defesa sem Armadura",
                2 to "Ataque Descuidado", 2 to "Sentido de Perigo",
                3 to "Caminho Primitivo", 4 to ASI,
                5 to "Ataque Extra", 5 to "Movimento Rápido",
                6 to "Característica do Caminho", 7 to "Instinto Selvagem", 8 to ASI,
                9 to "Crítico Brutal (1 dado)", 10 to "Característica do Caminho",
                11 to "Fúria Implacável", 12 to ASI, 13 to "Crítico Brutal (2 dados)",
                14 to "Característica do Caminho", 15 to "Fúria Persistente", 16 to ASI,
                17 to "Crítico Brutal (3 dados)", 18 to "Força Indomável", 19 to ASI,
                20 to "Campeão Primitivo",
            ),
            startingEquipment = listOf("greataxe" to 1, "handaxe" to 2, "explorers_pack" to 1, "javelin" to 4),
        ),
        DndClass(
            id = "bard", name = "Bardo", hitDie = 8,
            savingThrows = setOf(DEX, CHA),
            skillChoices = 3, skillOptions = emptySet(),
            armorText = "Armaduras leves",
            weaponText = "Armas simples, bestas de mão, espadas longas, rapieiras, espadas curtas",
            toolText = "Três instrumentos musicais",
            weapons = WeaponTraining(simple = true, martial = false, specific = roguishWeapons),
            abilityPriority = listOf(CHA, DEX, CON, WIS, INT, STR),
            casterType = CasterType.FULL, spellAbility = CHA,
            subclassHint = "Colégio do Conhecimento",
            features = listOf(
                1 to "Conjuração", 1 to "Inspiração de Bardo",
                2 to "Versatilidade", 2 to "Canção de Descanso",
                3 to "Colégio de Bardo", 3 to "Aptidão", 4 to ASI,
                5 to "Fonte de Inspiração", 6 to "Contraencanto", 6 to "Característica do Colégio",
                8 to ASI, 10 to "Aptidão", 10 to "Segredos Mágicos", 12 to ASI,
                14 to "Segredos Mágicos", 14 to "Característica do Colégio", 16 to ASI,
                18 to "Segredos Mágicos", 19 to ASI, 20 to "Inspiração Superior",
            ),
            startingEquipment = listOf("rapier" to 1, "diplomats_pack" to 1, "lute" to 1, "leather" to 1, "dagger" to 1),
        ),
        DndClass(
            id = "cleric", name = "Clérigo", hitDie = 8,
            savingThrows = setOf(WIS, CHA),
            skillChoices = 2, skillOptions = setOf(HISTORY, INSIGHT, MEDICINE, PERSUASION, RELIGION),
            armorText = "Armaduras leves e médias, escudos",
            weaponText = "Armas simples",
            toolText = "Nenhuma",
            weapons = WeaponTraining(simple = true, martial = false),
            abilityPriority = listOf(WIS, CON, STR, DEX, CHA, INT),
            casterType = CasterType.FULL, spellAbility = WIS, preparesSpells = true,
            subclassHint = "Domínio da Vida",
            features = listOf(
                1 to "Conjuração", 1 to "Domínio Divino",
                2 to "Canalizar Divindade", 2 to "Característica do Domínio", 4 to ASI,
                5 to "Destruir Mortos-Vivos", 6 to "Característica do Domínio",
                8 to ASI, 8 to "Característica do Domínio", 10 to "Intervenção Divina",
                12 to ASI, 16 to ASI, 17 to "Característica do Domínio", 19 to ASI,
                20 to "Intervenção Divina Aprimorada",
            ),
            startingEquipment = listOf(
                "mace" to 1, "scale_mail" to 1, "light_crossbow" to 1, "bolts" to 1,
                "priests_pack" to 1, "shield" to 1, "amulet" to 1,
            ),
        ),
        DndClass(
            id = "druid", name = "Druida", hitDie = 8,
            savingThrows = setOf(INT, WIS),
            skillChoices = 2,
            skillOptions = setOf(ARCANA, ANIMAL_HANDLING, INSIGHT, MEDICINE, NATURE, PERCEPTION, RELIGION, SURVIVAL),
            armorText = "Armaduras leves e médias, escudos (não metálicos)",
            weaponText = "Clavas, adagas, dardos, azagaias, maças, bordões, cimitarras, foices curtas, fundas, lanças",
            toolText = "Kit de herbalismo",
            weapons = WeaponTraining(
                simple = false, martial = false,
                specific = setOf("club", "dagger", "dart", "javelin", "mace", "quarterstaff", "scimitar", "sickle", "sling", "spear"),
            ),
            abilityPriority = listOf(WIS, CON, DEX, INT, CHA, STR),
            casterType = CasterType.FULL, spellAbility = WIS, preparesSpells = true,
            subclassHint = "Círculo da Terra",
            features = listOf(
                1 to "Druídico", 1 to "Conjuração",
                2 to "Forma Selvagem", 2 to "Círculo Druídico", 4 to ASI,
                6 to "Característica do Círculo", 8 to ASI, 10 to "Característica do Círculo",
                12 to ASI, 14 to "Característica do Círculo", 16 to ASI,
                18 to "Corpo Atemporal", 18 to "Magias de Fera", 19 to ASI, 20 to "Arquidruida",
            ),
            startingEquipment = listOf("shield" to 1, "scimitar" to 1, "leather" to 1, "explorers_pack" to 1, "sprig_of_mistletoe" to 1),
        ),
        DndClass(
            id = "fighter", name = "Guerreiro", hitDie = 10,
            savingThrows = setOf(STR, CON),
            skillChoices = 2,
            skillOptions = setOf(ACROBATICS, ANIMAL_HANDLING, ATHLETICS, HISTORY, INSIGHT, INTIMIDATION, PERCEPTION, SURVIVAL),
            armorText = "Todas as armaduras, escudos",
            weaponText = "Armas simples e marciais",
            toolText = "Nenhuma",
            weapons = WeaponTraining(simple = true, martial = true),
            abilityPriority = listOf(STR, CON, DEX, WIS, CHA, INT),
            subclassHint = "Campeão",
            features = listOf(
                1 to "Estilo de Luta", 1 to "Retomar o Fôlego", 2 to "Surto de Ação",
                3 to "Arquétipo Marcial", 4 to ASI, 5 to "Ataque Extra", 6 to ASI,
                7 to "Característica do Arquétipo", 8 to ASI, 9 to "Indomável",
                10 to "Característica do Arquétipo", 11 to "Ataque Extra (2)", 12 to ASI,
                13 to "Indomável (2 usos)", 14 to ASI, 15 to "Característica do Arquétipo",
                16 to ASI, 17 to "Surto de Ação (2 usos)", 17 to "Indomável (3 usos)",
                18 to "Característica do Arquétipo", 19 to ASI, 20 to "Ataque Extra (3)",
            ),
            startingEquipment = listOf(
                "chain_mail" to 1, "longsword" to 1, "shield" to 1, "light_crossbow" to 1,
                "bolts" to 1, "dungeoneers_pack" to 1,
            ),
        ),
        DndClass(
            id = "monk", name = "Monge", hitDie = 8,
            savingThrows = setOf(STR, DEX),
            skillChoices = 2, skillOptions = setOf(ACROBATICS, ATHLETICS, HISTORY, INSIGHT, RELIGION, STEALTH),
            armorText = "Nenhuma",
            weaponText = "Armas simples, espadas curtas",
            toolText = "Uma ferramenta de artesão ou instrumento musical",
            weapons = WeaponTraining(simple = true, martial = false, specific = setOf("shortsword")),
            abilityPriority = listOf(DEX, WIS, CON, STR, INT, CHA),
            unarmoredAbility = WIS, unarmoredAllowsShield = false,
            subclassHint = "Caminho da Mão Aberta",
            features = listOf(
                1 to "Defesa sem Armadura", 1 to "Artes Marciais",
                2 to "Ki", 2 to "Movimento sem Armadura",
                3 to "Tradição Monástica", 3 to "Defletir Projéteis",
                4 to ASI, 4 to "Queda Lenta", 5 to "Ataque Extra", 5 to "Golpe Atordoante",
                6 to "Golpes de Ki", 6 to "Característica da Tradição",
                7 to "Evasão", 7 to "Mente Tranquila", 8 to ASI,
                9 to "Movimento sem Armadura Aprimorado", 10 to "Pureza Corporal",
                11 to "Característica da Tradição", 12 to ASI, 13 to "Idioma do Sol e da Lua",
                14 to "Alma de Diamante", 15 to "Corpo Atemporal", 16 to ASI,
                17 to "Característica da Tradição", 18 to "Corpo Vazio", 19 to ASI, 20 to "Autoperfeição",
            ),
            startingEquipment = listOf("shortsword" to 1, "dungeoneers_pack" to 1, "dart" to 10),
        ),
        DndClass(
            id = "paladin", name = "Paladino", hitDie = 10,
            savingThrows = setOf(WIS, CHA),
            skillChoices = 2, skillOptions = setOf(ATHLETICS, INSIGHT, INTIMIDATION, MEDICINE, PERSUASION, RELIGION),
            armorText = "Todas as armaduras, escudos",
            weaponText = "Armas simples e marciais",
            toolText = "Nenhuma",
            weapons = WeaponTraining(simple = true, martial = true),
            abilityPriority = listOf(STR, CHA, CON, WIS, DEX, INT),
            casterType = CasterType.HALF, spellAbility = CHA, preparesSpells = true,
            subclassHint = "Juramento de Devoção",
            features = listOf(
                1 to "Sentido Divino", 1 to "Cura pelas Mãos",
                2 to "Estilo de Luta", 2 to "Conjuração", 2 to "Destruição Divina",
                3 to "Saúde Divina", 3 to "Juramento Sagrado", 4 to ASI,
                5 to "Ataque Extra", 6 to "Aura de Proteção", 7 to "Característica do Juramento",
                8 to ASI, 10 to "Aura de Coragem", 11 to "Destruição Divina Aprimorada",
                12 to ASI, 14 to "Toque Purificador", 15 to "Característica do Juramento",
                16 to ASI, 18 to "Auras Aprimoradas", 19 to ASI, 20 to "Característica do Juramento",
            ),
            startingEquipment = listOf(
                "longsword" to 1, "shield" to 1, "javelin" to 5, "priests_pack" to 1,
                "chain_mail" to 1, "amulet" to 1,
            ),
        ),
        DndClass(
            id = "ranger", name = "Patrulheiro", hitDie = 10,
            savingThrows = setOf(STR, DEX),
            skillChoices = 3,
            skillOptions = setOf(ANIMAL_HANDLING, ATHLETICS, INSIGHT, INVESTIGATION, NATURE, PERCEPTION, STEALTH, SURVIVAL),
            armorText = "Armaduras leves e médias, escudos",
            weaponText = "Armas simples e marciais",
            toolText = "Nenhuma",
            weapons = WeaponTraining(simple = true, martial = true),
            abilityPriority = listOf(DEX, WIS, CON, STR, INT, CHA),
            casterType = CasterType.HALF, spellAbility = WIS,
            subclassHint = "Caçador",
            features = listOf(
                1 to "Inimigo Favorito", 1 to "Explorador Natural",
                2 to "Estilo de Luta", 2 to "Conjuração",
                3 to "Arquétipo de Patrulheiro", 3 to "Consciência Primitiva", 4 to ASI,
                5 to "Ataque Extra", 6 to "Inimigo Favorito e Explorador Natural Aprimorados",
                7 to "Característica do Arquétipo", 8 to ASI, 8 to "Passo da Terra",
                10 to "Explorador Natural Aprimorado", 10 to "Esconder-se à Plena Vista",
                11 to "Característica do Arquétipo", 12 to ASI,
                14 to "Inimigo Favorito Aprimorado", 14 to "Desaparecer",
                15 to "Característica do Arquétipo", 16 to ASI, 18 to "Sentidos Selvagens",
                19 to ASI, 20 to "Matador de Inimigos",
            ),
            startingEquipment = listOf(
                "scale_mail" to 1, "shortsword" to 2, "dungeoneers_pack" to 1,
                "longbow" to 1, "quiver" to 1, "arrows" to 1,
            ),
        ),
        DndClass(
            id = "rogue", name = "Ladino", hitDie = 8,
            savingThrows = setOf(DEX, INT),
            skillChoices = 4,
            skillOptions = setOf(
                ACROBATICS, ATHLETICS, DECEPTION, INSIGHT, INTIMIDATION, INVESTIGATION,
                PERCEPTION, PERFORMANCE, PERSUASION, SLEIGHT_OF_HAND, STEALTH,
            ),
            armorText = "Armaduras leves",
            weaponText = "Armas simples, bestas de mão, espadas longas, rapieiras, espadas curtas",
            toolText = "Ferramentas de ladrão",
            weapons = WeaponTraining(simple = true, martial = false, specific = roguishWeapons),
            abilityPriority = listOf(DEX, CON, INT, WIS, CHA, STR),
            subclassHint = "Ladrão",
            features = listOf(
                1 to "Especialização", 1 to "Ataque Furtivo", 1 to "Gíria de Ladrão",
                2 to "Ação Ardilosa", 3 to "Arquétipo Ladino", 4 to ASI,
                5 to "Esquiva Sobrenatural", 6 to "Especialização", 7 to "Evasão", 8 to ASI,
                9 to "Característica do Arquétipo", 10 to ASI, 11 to "Talento Confiável",
                12 to ASI, 13 to "Característica do Arquétipo", 14 to "Sentido Cego",
                15 to "Mente Escorregadia", 16 to ASI, 17 to "Característica do Arquétipo",
                18 to "Elusivo", 19 to ASI, 20 to "Golpe de Sorte",
            ),
            startingEquipment = listOf(
                "rapier" to 1, "shortbow" to 1, "quiver" to 1, "arrows" to 1,
                "burglars_pack" to 1, "leather" to 1, "dagger" to 2, "thieves_tools" to 1,
            ),
        ),
        DndClass(
            id = "sorcerer", name = "Feiticeiro", hitDie = 6,
            savingThrows = setOf(CON, CHA),
            skillChoices = 2, skillOptions = setOf(ARCANA, DECEPTION, INSIGHT, INTIMIDATION, PERSUASION, RELIGION),
            armorText = "Nenhuma",
            weaponText = "Adagas, dardos, fundas, bordões, bestas leves",
            toolText = "Nenhuma",
            weapons = WeaponTraining(simple = false, martial = false, specific = anyFinesseCaster),
            abilityPriority = listOf(CHA, CON, DEX, WIS, INT, STR),
            casterType = CasterType.FULL, spellAbility = CHA,
            subclassHint = "Linhagem Dracônica",
            features = listOf(
                1 to "Conjuração", 1 to "Origem de Feitiçaria", 2 to "Fonte de Magia",
                3 to "Metamagia", 4 to ASI, 6 to "Característica da Origem", 8 to ASI,
                10 to "Metamagia", 12 to ASI, 14 to "Característica da Origem", 16 to ASI,
                17 to "Metamagia", 18 to "Característica da Origem", 19 to ASI,
                20 to "Restauração Mística",
            ),
            startingEquipment = listOf("light_crossbow" to 1, "bolts" to 1, "component_pouch" to 1, "dungeoneers_pack" to 1, "dagger" to 2),
        ),
        DndClass(
            id = "warlock", name = "Bruxo", hitDie = 8,
            savingThrows = setOf(WIS, CHA),
            skillChoices = 2,
            skillOptions = setOf(ARCANA, DECEPTION, HISTORY, INTIMIDATION, INVESTIGATION, NATURE, RELIGION),
            armorText = "Armaduras leves",
            weaponText = "Armas simples",
            toolText = "Nenhuma",
            weapons = WeaponTraining(simple = true, martial = false),
            abilityPriority = listOf(CHA, CON, DEX, WIS, INT, STR),
            casterType = CasterType.PACT, spellAbility = CHA,
            subclassHint = "O Corruptor",
            features = listOf(
                1 to "Patrono Transcendental", 1 to "Magia de Pacto",
                2 to "Invocações Místicas", 3 to "Dádiva do Pacto", 4 to ASI,
                6 to "Característica do Patrono", 8 to ASI, 10 to "Característica do Patrono",
                11 to "Arcana Mística (6º círculo)", 12 to ASI, 13 to "Arcana Mística (7º círculo)",
                14 to "Característica do Patrono", 15 to "Arcana Mística (8º círculo)", 16 to ASI,
                17 to "Arcana Mística (9º círculo)", 19 to ASI, 20 to "Mestre Místico",
            ),
            startingEquipment = listOf(
                "light_crossbow" to 1, "bolts" to 1, "component_pouch" to 1,
                "scholars_pack" to 1, "leather" to 1, "dagger" to 2,
            ),
        ),
        DndClass(
            id = "wizard", name = "Mago", hitDie = 6,
            savingThrows = setOf(INT, WIS),
            skillChoices = 2, skillOptions = setOf(ARCANA, HISTORY, INSIGHT, INVESTIGATION, MEDICINE, RELIGION),
            armorText = "Nenhuma",
            weaponText = "Adagas, dardos, fundas, bordões, bestas leves",
            toolText = "Nenhuma",
            weapons = WeaponTraining(simple = false, martial = false, specific = anyFinesseCaster),
            abilityPriority = listOf(INT, CON, DEX, WIS, CHA, STR),
            casterType = CasterType.FULL, spellAbility = INT, preparesSpells = true,
            subclassHint = "Escola de Evocação",
            features = listOf(
                1 to "Conjuração", 1 to "Recuperação Arcana", 2 to "Tradição Arcana",
                4 to ASI, 6 to "Característica da Tradição", 8 to ASI,
                10 to "Característica da Tradição", 12 to ASI, 14 to "Característica da Tradição",
                16 to ASI, 18 to "Domínio de Magia", 19 to ASI, 20 to "Assinatura Mágica",
            ),
            startingEquipment = listOf("quarterstaff" to 1, "component_pouch" to 1, "scholars_pack" to 1, "spellbook" to 1),
        ),
    )

    private val byId = all.associateBy { it.id }

    fun get(id: String): DndClass = byId[id] ?: all.first()
}
