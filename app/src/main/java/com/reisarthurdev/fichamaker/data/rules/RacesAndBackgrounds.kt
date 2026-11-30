package com.reisarthurdev.fichamaker.data.rules

import com.reisarthurdev.fichamaker.data.model.Ability
import com.reisarthurdev.fichamaker.data.model.Ability.CHA
import com.reisarthurdev.fichamaker.data.model.Ability.CON
import com.reisarthurdev.fichamaker.data.model.Ability.DEX
import com.reisarthurdev.fichamaker.data.model.Ability.INT
import com.reisarthurdev.fichamaker.data.model.Ability.STR
import com.reisarthurdev.fichamaker.data.model.Ability.WIS
import com.reisarthurdev.fichamaker.data.model.Skill

data class Race(
    val id: String,
    val name: String,
    val description: String,
    val bonuses: Map<Ability, Int>,
    /** Quantos atributos à escolha recebem +1 (Meio-Elfo). */
    val flexibleBonusCount: Int = 0,
    val speedMeters: Double,
    val size: String,
    val skills: Set<Skill> = emptySet(),
    /** Perícias extras à escolha, de qualquer lista (Meio-Elfo). */
    val extraSkillChoices: Int = 0,
    /** Armaduras que a raça ensina (Anão da Montanha). */
    val armorTraining: Set<ArmorType> = emptySet(),
    val hpPerLevel: Int = 0,
    val languages: String,
    val traits: List<String>,
) {
    /** Idiomas que a raça já fala ("Comum, Élfico + 1 à escolha" → Comum, Élfico). */
    val fixedLanguages: List<String>
        get() = languages.substringBefore("+").split(",").map { it.trim() }.filter { it.isNotEmpty() }

    /** Quantos idiomas extras a raça deixa escolher ("+ 1 à escolha" → 1). */
    val extraLanguages: Int
        get() = Regex("""\+\s*(\d+)""").find(languages)?.groupValues?.get(1)?.toInt() ?: 0
}

object Races {
    private val dwarfTraits = listOf("Visão no Escuro (18 m)", "Resiliência Anã", "Treinamento Anão em Combate", "Especialização em Rochas")
    private val elfTraits = listOf("Visão no Escuro (18 m)", "Sentidos Aguçados", "Ancestral Feérico", "Transe")
    private val halflingTraits = listOf("Sortudo", "Bravura", "Agilidade Halfling")
    private val gnomeTraits = listOf("Visão no Escuro (18 m)", "Esperteza Gnômica")

    val all: List<Race> = listOf(
        Race("hill_dwarf", "Anão da Colina", "Resistente e sábio, com PV extras por nível.", mapOf(CON to 2, WIS to 1), speedMeters = 7.5, size = "Médio",
            hpPerLevel = 1, languages = "Comum, Anão", traits = dwarfTraits + "Robustez Anã (+1 PV por nível)"),
        Race("mountain_dwarf", "Anão da Montanha", "Forte e robusto, treinado em armaduras médias e leves.", mapOf(CON to 2, STR to 2), speedMeters = 7.5, size = "Médio",
            languages = "Comum, Anão", traits = dwarfTraits + "Treinamento Anão com Armaduras",
            armorTraining = setOf(ArmorType.LIGHT, ArmorType.MEDIUM)),
        Race("high_elf", "Alto Elfo", "Elfo erudito que conhece um truque de mago.", mapOf(DEX to 2, INT to 1), speedMeters = 9.0, size = "Médio",
            skills = setOf(Skill.PERCEPTION), languages = "Comum, Élfico + 1 à escolha",
            traits = elfTraits + listOf("Treinamento Élfico com Armas", "Truque de mago")),
        Race("wood_elf", "Elfo da Floresta", "Elfo ágil e rápido, que se esconde bem na natureza.", mapOf(DEX to 2, WIS to 1), speedMeters = 10.5, size = "Médio",
            skills = setOf(Skill.PERCEPTION), languages = "Comum, Élfico",
            traits = elfTraits + listOf("Treinamento Élfico com Armas", "Pés Ligeiros", "Máscara da Natureza")),
        Race("drow", "Elfo Negro (Drow)", "Elfo do Subterrâneo com visão no escuro superior e magia inata, mas sensível ao sol.", mapOf(DEX to 2, CHA to 1), speedMeters = 9.0, size = "Médio",
            skills = setOf(Skill.PERCEPTION), languages = "Comum, Élfico",
            traits = listOf("Visão no Escuro Superior (36 m)", "Sentidos Aguçados", "Ancestral Feérico", "Transe",
                "Sensibilidade à Luz Solar", "Magia Drow", "Treinamento Drow com Armas")),
        Race("lightfoot_halfling", "Halfling Pés-Leves", "Pequeno, sortudo e sociável; se esconde atrás de criaturas maiores.", mapOf(DEX to 2, CHA to 1), speedMeters = 7.5, size = "Pequeno",
            languages = "Comum, Halfling", traits = halflingTraits + "Furtividade Natural"),
        Race("stout_halfling", "Halfling Robusto", "Pequeno e sortudo, resistente a veneno.", mapOf(DEX to 2, CON to 1), speedMeters = 7.5, size = "Pequeno",
            languages = "Comum, Halfling", traits = halflingTraits + "Resiliência dos Robustos"),
        Race("human", "Humano", "Versátil e ambicioso: +1 em todos os atributos.", Ability.entries.associateWith { 1 }, speedMeters = 9.0, size = "Médio",
            languages = "Comum + 1 à escolha", traits = listOf("Versátil (+1 em todos os atributos)")),
        Race("dragonborn", "Draconato", "Descendente de dragões, com sopro elemental e resistência ao mesmo tipo de dano.", mapOf(STR to 2, CHA to 1), speedMeters = 9.0, size = "Médio",
            languages = "Comum, Dracônico", traits = listOf("Ancestral Dracônico", "Arma de Sopro", "Resistência a Dano")),
        Race("forest_gnome", "Gnomo da Floresta", "Gnomo curioso com ilusões simples e que conversa com animais pequenos.", mapOf(INT to 2, DEX to 1), speedMeters = 7.5, size = "Pequeno",
            languages = "Comum, Gnômico", traits = gnomeTraits + listOf("Ilusionista Nato", "Falar com Bestas Pequenas")),
        Race("rock_gnome", "Gnomo das Rochas", "Gnomo inventor que monta pequenos mecanismos.", mapOf(INT to 2, CON to 1), speedMeters = 7.5, size = "Pequeno",
            languages = "Comum, Gnômico", traits = gnomeTraits + listOf("Conhecimento de Artífice", "Engenhoqueiro")),
        Race("half_elf", "Meio-Elfo", "Carismático e versátil: +2 CAR, +1 em dois atributos e duas perícias à escolha.", mapOf(CHA to 2), flexibleBonusCount = 2, extraSkillChoices = 2, speedMeters = 9.0, size = "Médio",
            languages = "Comum, Élfico + 1 à escolha",
            traits = listOf("Visão no Escuro (18 m)", "Ancestral Feérico", "Versatilidade em Perícias (2 perícias à escolha)")),
        Race("half_orc", "Meio-Orc", "Forte e intimidador; resiste a cair com 0 PV uma vez por descanso.", mapOf(STR to 2, CON to 1), speedMeters = 9.0, size = "Médio",
            skills = setOf(Skill.INTIMIDATION), languages = "Comum, Orc",
            traits = listOf("Visão no Escuro (18 m)", "Ameaçador", "Resistência Implacável", "Ataques Selvagens")),
        Race("tiefling", "Tiefling", "Herança infernal: resistente a fogo e com magia inata.", mapOf(CHA to 2, INT to 1), speedMeters = 9.0, size = "Médio",
            languages = "Comum, Infernal", traits = listOf("Visão no Escuro (18 m)", "Resistência Infernal (fogo)", "Legado Infernal")),
    )

    private val byId = all.associateBy { it.id }

    fun get(id: String): Race = byId[id] ?: byId.getValue("human")
}

data class Background(
    val id: String,
    val name: String,
    val skills: Set<Skill>,
    val extra: String = "",
) {
    /** Idiomas extras do antecedente ("2 idiomas" → 2). */
    val extraLanguages: Int
        get() = Regex("""(\d+) idioma""").find(extra)?.groupValues?.get(1)?.toInt() ?: 0
}

object Backgrounds {
    val all: List<Background> = listOf(
        Background("custom", "Personalizado / nenhum", emptySet()),
        Background("acolyte", "Acólito", setOf(Skill.INSIGHT, Skill.RELIGION), "2 idiomas"),
        Background("guild_artisan", "Artesão de Guilda", setOf(Skill.INSIGHT, Skill.PERSUASION), "1 ferramenta de artesão, 1 idioma"),
        Background("entertainer", "Artista", setOf(Skill.ACROBATICS, Skill.PERFORMANCE), "Kit de disfarce, 1 instrumento"),
        Background("charlatan", "Charlatão", setOf(Skill.DECEPTION, Skill.SLEIGHT_OF_HAND), "Kits de disfarce e falsificação"),
        Background("criminal", "Criminoso", setOf(Skill.DECEPTION, Skill.STEALTH), "1 jogo, ferramentas de ladrão"),
        Background("hermit", "Eremita", setOf(Skill.MEDICINE, Skill.RELIGION), "Kit de herbalismo, 1 idioma"),
        Background("outlander", "Forasteiro", setOf(Skill.ATHLETICS, Skill.SURVIVAL), "1 instrumento, 1 idioma"),
        Background("folk_hero", "Herói do Povo", setOf(Skill.ANIMAL_HANDLING, Skill.SURVIVAL), "1 ferramenta de artesão, veículos terrestres"),
        Background("sailor", "Marinheiro", setOf(Skill.ATHLETICS, Skill.PERCEPTION), "Ferramentas de navegador, veículos aquáticos"),
        Background("noble", "Nobre", setOf(Skill.HISTORY, Skill.PERSUASION), "1 jogo, 1 idioma"),
        Background("urchin", "Órfão", setOf(Skill.SLEIGHT_OF_HAND, Skill.STEALTH), "Kit de disfarce, ferramentas de ladrão"),
        Background("sage", "Sábio", setOf(Skill.ARCANA, Skill.HISTORY), "2 idiomas"),
        Background("soldier", "Soldado", setOf(Skill.ATHLETICS, Skill.INTIMIDATION), "1 jogo, veículos terrestres"),
    )

    private val byId = all.associateBy { it.id }

    fun get(id: String): Background = byId[id] ?: all.first()
}

val ALIGNMENTS = listOf(
    "", "Leal e Bom", "Neutro e Bom", "Caótico e Bom",
    "Leal e Neutro", "Neutro", "Caótico e Neutro",
    "Leal e Mau", "Neutro e Mau", "Caótico e Mau",
)
