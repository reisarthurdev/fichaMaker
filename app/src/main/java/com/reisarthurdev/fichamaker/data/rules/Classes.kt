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

/**
 * Como a classe conjura:
 * FULL = conjurador completo; HALF = metade do nível, a partir do 2º; ARTIFICER = metade arredondada pra cima, desde o 1º;
 * THIRD = um terço do nível, a partir do 3º (subclasses como Cavaleiro Arcano); PACT = magia de pacto do bruxo.
 */
enum class CasterType { NONE, FULL, HALF, ARTIFICER, THIRD, PACT }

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

/**
 * Característica de classe. [subclassSlot] marca as entradas genéricas ("Característica de Caminho"...)
 * que são trocadas pelas características reais quando o personagem tem uma subclasse oficial.
 */
data class Feature(val level: Int, val name: String, val description: String, val subclassSlot: Boolean = false)

data class Subclass(
    val name: String,
    /** Livro de origem, abreviado. */
    val source: String,
    val description: String,
    /** Subclasses que dão magia a classes sem conjuração (conjurador de 1/3). */
    val thirdCasterAbility: Ability? = null,
    /** Armaduras extras que a subclasse ensina (ex.: Domínio da Vida dá armadura pesada). */
    val armorTraining: Set<ArmorType> = emptySet(),
)

data class DndClass(
    val id: String,
    val name: String,
    val description: String,
    val hitDie: Int,
    val savingThrows: Set<Ability>,
    val skillChoices: Int,
    /** Vazio = qualquer perícia (bardo). */
    val skillOptions: Set<Skill>,
    val armorText: String,
    /** Tipos de armadura/escudo que a classe sabe usar; os outros não podem ser equipados. */
    val armorTraining: Set<ArmorType>,
    val weaponText: String,
    val toolText: String,
    val weapons: WeaponTraining,
    /** Ordem de importância dos atributos, usada para distribuir o array padrão / rolagens. */
    val abilityPriority: List<Ability>,
    val casterType: CasterType = CasterType.NONE,
    val spellAbility: Ability? = null,
    val preparesSpells: Boolean = false,
    /** Explica como essa classe lida com magias (preparadas, conhecidas, pacto...). */
    val castingNote: String = "",
    /** Defesa sem Armadura: 10 + DES + este atributo. */
    val unarmoredAbility: Ability? = null,
    val unarmoredAllowsShield: Boolean = false,
    /** Como os livros chamam a subclasse dessa classe (Caminho, Colégio, Domínio...). */
    val subclassTitle: String,
    val subclassLevel: Int,
    val subclasses: List<Subclass>,
    val features: List<Feature>,
    val startingEquipment: List<Pair<String, Int>>,
) {
    fun featuresUpTo(level: Int) = features.filter { it.level <= level }

    fun subclassNamed(name: String): Subclass? = subclasses.firstOrNull { it.name == name }
}

// ---------- Descrições reaproveitadas ----------

private const val ASI_NAME = "Aumento no Valor de Atributo"
private const val ASI_DESC = "+2 em um atributo ou +1 em dois (máx. 20), ou um talento se a mesa usar talentos."
private const val EXTRA_ATTACK_DESC = "Ataca duas vezes ao usar a ação Atacar."
private const val EVASION_DESC = "Em resistências de DES contra área: sucesso não sofre dano, falha sofre metade."
private const val FIGHTING_STYLE_DESC =
    "Escolha um estilo de combate, como Defesa (+1 CA), Duelo (+2 de dano com uma arma) ou Arquearia (+2 no ataque à distância)."

private fun asi(level: Int) = Feature(level, ASI_NAME, ASI_DESC)

private fun sub(level: Int, title: String) =
    Feature(level, "Característica de $title", "Ganha uma característica da subclasse. Escolha a subclasse na aba Básico para ver qual.", subclassSlot = true)

private fun pick(level: Int, title: String) =
    Feature(level, title, "Escolha sua subclasse no campo Subclasse da aba Básico.", subclassSlot = true)

object DndClasses {
    private val casterSimpleWeapons = setOf("dagger", "dart", "sling", "quarterstaff", "light_crossbow")
    private val roguishWeapons = setOf("hand_crossbow", "longsword", "rapier", "shortsword")

    val all: List<DndClass> = listOf(
        // ------------------------------------------------------------------ Artífice
        DndClass(
            id = "artificer", name = "Artífice",
            description = "Inventor que canaliza magia por ferramentas e infunde itens com poderes. Versátil em suporte e criação.",
            hitDie = 8,
            savingThrows = setOf(CON, INT),
            skillChoices = 2,
            skillOptions = setOf(ARCANA, HISTORY, INVESTIGATION, MEDICINE, NATURE, PERCEPTION, SLEIGHT_OF_HAND),
            armorText = "Armaduras leves e médias, escudos",
            armorTraining = setOf(ArmorType.LIGHT, ArmorType.MEDIUM, ArmorType.SHIELD),
            weaponText = "Armas simples",
            toolText = "Ferramentas de ladrão, de funileiro e uma de artesão",
            weapons = WeaponTraining(simple = true, martial = false),
            abilityPriority = listOf(INT, CON, DEX, WIS, CHA, STR),
            casterType = CasterType.ARTIFICER, spellAbility = INT, preparesSpells = true,
            castingNote = "Prepara magias da lista de artífice após descanso longo (INT + metade do nível). Precisa de ferramentas como foco.",
            subclassTitle = "Especialista", subclassLevel = 3,
            subclasses = listOf(
                Subclass("Alquimista", "Tasha", "Cria elixires experimentais e reforça curas e dano de ácido, fogo e veneno."),
                Subclass("Armeiro", "Tasha", "Transforma a armadura em arma: modelo Guardião (tanque) ou Infiltrador (furtivo).", armorTraining = setOf(ArmorType.HEAVY)),
                Subclass("Artilheiro", "Tasha", "Cria um canhão arcano que dispara, protege ou explode."),
                Subclass("Ferreiro de Batalha", "Tasha", "Ataca usando INT e luta ao lado de um defensor de aço construído por você."),
            ),
            features = listOf(
                Feature(1, "Funilaria Mágica", "Dá a um objeto pequeno um efeito simples: luz, som gravado, cheiro ou mensagem."),
                Feature(1, "Conjuração", "Conjura magias de artífice com Inteligência, usando ferramentas como foco."),
                Feature(2, "Infundir Item", "Aprende infusões e transforma itens comuns em itens mágicos após descanso longo."),
                pick(3, "Especialista em Artífice"),
                Feature(3, "A Ferramenta Certa", "Cria qualquer ferramenta de artesão em 1 hora."),
                asi(4), sub(5, "Especialista"),
                Feature(6, "Especialização em Ferramentas", "Dobra a proficiência em testes com ferramentas."),
                Feature(7, "Lampejo de Gênio", "Reação: soma INT a um teste ou resistência seu ou de um aliado próximo."),
                asi(8), sub(9, "Especialista"),
                Feature(10, "Adepto de Itens Mágicos", "Sintoniza até 4 itens e cria itens comuns e incomuns mais rápido e barato."),
                Feature(11, "Item Armazenador de Magia", "Guarda uma magia de 1º ou 2º círculo num item para ser usada várias vezes."),
                asi(12),
                Feature(14, "Sábio de Itens Mágicos", "Sintoniza até 5 itens e ignora requisitos de classe, raça e nível."),
                sub(15, "Especialista"), asi(16),
                Feature(18, "Mestre de Itens Mágicos", "Sintoniza até 6 itens."),
                asi(19),
                Feature(20, "Alma da Invenção", "+1 nas resistências por item sintonizado e pode evitar cair a 0 PV sacrificando uma infusão."),
            ),
            startingEquipment = listOf(
                "light_crossbow" to 1, "bolts" to 1, "dagger" to 1, "scale_mail" to 1,
                "thieves_tools" to 1, "dungeoneers_pack" to 1,
            ),
        ),
        // ------------------------------------------------------------------ Bárbaro
        DndClass(
            id = "barbarian", name = "Bárbaro",
            description = "Guerreiro movido pela fúria. Muitos PV, resiste a dano físico e bate forte em combate corpo a corpo.",
            hitDie = 12,
            savingThrows = setOf(STR, CON),
            skillChoices = 2,
            skillOptions = setOf(ANIMAL_HANDLING, ATHLETICS, INTIMIDATION, NATURE, PERCEPTION, SURVIVAL),
            armorText = "Armaduras leves e médias, escudos",
            armorTraining = setOf(ArmorType.LIGHT, ArmorType.MEDIUM, ArmorType.SHIELD),
            weaponText = "Armas simples e marciais",
            toolText = "Nenhuma",
            weapons = WeaponTraining(simple = true, martial = true),
            abilityPriority = listOf(STR, CON, DEX, WIS, CHA, INT),
            unarmoredAbility = CON, unarmoredAllowsShield = true,
            subclassTitle = "Caminho", subclassLevel = 3,
            subclasses = listOf(
                Subclass("Caminho do Furioso", "LDJ", "Fúria frenética: ataque extra como ação bônus, ao custo de exaustão."),
                Subclass("Caminho do Guerreiro Totêmico", "LDJ", "Um espírito animal (urso, águia, lobo...) dá resistências e bônus na fúria."),
                Subclass("Caminho do Guardião Ancestral", "Xanathar", "Espíritos dos ancestrais atrapalham quem você ataca e protegem aliados."),
                Subclass("Caminho do Arauto da Tempestade", "Xanathar", "Aura elemental de deserto, mar ou tundra durante a fúria."),
                Subclass("Caminho do Fanático", "Xanathar", "Fúria divina com dano extra; muito difícil de matar."),
                Subclass("Caminho da Fera", "Tasha", "Garras, mordida ou cauda surgem quando entra em fúria."),
                Subclass("Caminho da Magia Selvagem", "Tasha", "Efeitos mágicos aleatórios explodem ao entrar em fúria."),
                Subclass("Caminho do Gigante", "Bigby", "Cresce de tamanho e arremessa armas com força de gigante."),
            ),
            features = listOf(
                Feature(1, "Fúria", "Ação bônus: vantagem em FOR, dano extra corpo a corpo e resistência a dano físico por 1 minuto."),
                Feature(1, "Defesa sem Armadura", "Sem armadura, CA = 10 + DES + CON (escudo permitido)."),
                Feature(2, "Ataque Descuidado", "Ganha vantagem nos ataques de FOR do turno, mas inimigos também ganham vantagem contra você."),
                Feature(2, "Sentido de Perigo", "Vantagem em resistências de DES contra efeitos que você consegue ver."),
                pick(3, "Caminho Primitivo"), asi(4),
                Feature(5, "Ataque Extra", EXTRA_ATTACK_DESC),
                Feature(5, "Movimento Rápido", "+3 m de deslocamento sem armadura pesada."),
                sub(6, "Caminho"),
                Feature(7, "Instinto Selvagem", "Vantagem na iniciativa; pode agir mesmo surpreso se entrar em fúria."),
                asi(8),
                Feature(9, "Crítico Brutal", "Rola um dado de arma extra no dano de acertos críticos (2 dados no 13º, 3 no 17º)."),
                sub(10, "Caminho"),
                Feature(11, "Fúria Implacável", "Em fúria, ao cair a 0 PV, uma resistência de CON deixa você com 1 PV."),
                asi(12), sub(14, "Caminho"),
                Feature(15, "Fúria Persistente", "A fúria só acaba antes se você ficar inconsciente ou quiser."),
                asi(16),
                Feature(18, "Força Indomável", "Testes de FOR nunca ficam abaixo do seu valor de Força."),
                asi(19),
                Feature(20, "Campeão Primitivo", "FOR e CON aumentam em 4 (máximo 24)."),
            ),
            startingEquipment = listOf("greataxe" to 1, "handaxe" to 2, "explorers_pack" to 1, "javelin" to 4),
        ),
        // ------------------------------------------------------------------ Bardo
        DndClass(
            id = "bard", name = "Bardo",
            description = "Artista mágico que inspira aliados. Bom em perícias, suporte e controle; conjura com Carisma.",
            hitDie = 8,
            savingThrows = setOf(DEX, CHA),
            skillChoices = 3, skillOptions = emptySet(),
            armorText = "Armaduras leves",
            armorTraining = setOf(ArmorType.LIGHT),
            weaponText = "Armas simples, bestas de mão, espadas longas, rapieiras, espadas curtas",
            toolText = "Três instrumentos musicais",
            weapons = WeaponTraining(simple = true, martial = false, specific = roguishWeapons),
            abilityPriority = listOf(CHA, DEX, CON, WIS, INT, STR),
            casterType = CasterType.FULL, spellAbility = CHA,
            castingNote = "Conhece um número fixo de magias e pode trocar uma ao subir de nível. Instrumento pode ser foco.",
            subclassTitle = "Colégio", subclassLevel = 3,
            subclasses = listOf(
                Subclass("Colégio do Conhecimento", "LDJ", "Mais perícias, Palavras Cortantes e magias de outras classes mais cedo."),
                Subclass("Colégio da Bravura", "LDJ", "Armadura média, escudo e armas marciais; inspiração ajuda no combate.", armorTraining = setOf(ArmorType.MEDIUM, ArmorType.SHIELD)),
                Subclass("Colégio do Glamour", "Xanathar", "Magia feérica para encantar plateias e reposicionar aliados."),
                Subclass("Colégio das Espadas", "Xanathar", "Floreios com armas que gastam inspiração para dano e manobras.", armorTraining = setOf(ArmorType.MEDIUM)),
                Subclass("Colégio dos Sussurros", "Xanathar", "Espião que causa dano psíquico e rouba identidades."),
                Subclass("Colégio da Criação", "Tasha", "A Canção da Criação faz surgir e anima objetos."),
                Subclass("Colégio da Eloquência", "Tasha", "Orador nato: nunca rola abaixo de 10 em Persuasão e Enganação."),
                Subclass("Colégio dos Espíritos", "Van Richten", "Conta histórias que invocam efeitos de espíritos aleatórios."),
            ),
            features = listOf(
                Feature(1, "Conjuração", "Conjura magias de bardo usando Carisma."),
                Feature(1, "Inspiração de Bardo", "Ação bônus: um aliado ganha um dado para somar a um teste, ataque ou resistência."),
                Feature(2, "Versatilidade", "Soma metade da proficiência em testes de atributo nos quais não é proficiente."),
                Feature(2, "Canção de Descanso", "Aliados que gastam dados de vida no descanso curto recuperam PV extras."),
                pick(3, "Colégio de Bardo"),
                Feature(3, "Especialização", "Escolha 2 perícias proficientes para dobrar a proficiência (mais 2 no 10º)."),
                asi(4),
                Feature(5, "Fonte de Inspiração", "Inspiração de Bardo passa a voltar também no descanso curto."),
                Feature(6, "Contraencanto", "Ação: você e aliados próximos ganham vantagem contra medo e encantamento."),
                sub(6, "Colégio"), asi(8),
                Feature(10, "Segredos Mágicos", "Aprende 2 magias de qualquer classe (mais 2 no 14º e no 18º)."),
                asi(12), sub(14, "Colégio"), asi(16), asi(19),
                Feature(20, "Inspiração Superior", "Ao rolar iniciativa sem inspirações sobrando, recupera uma."),
            ),
            startingEquipment = listOf("rapier" to 1, "diplomats_pack" to 1, "lute" to 1, "leather" to 1, "dagger" to 1),
        ),
        // ------------------------------------------------------------------ Bruxo
        DndClass(
            id = "warlock", name = "Bruxo",
            description = "Ganhou poder num pacto com um ser poderoso. Poucos espaços de magia, mas que voltam em descanso curto.",
            hitDie = 8,
            savingThrows = setOf(WIS, CHA),
            skillChoices = 2,
            skillOptions = setOf(ARCANA, DECEPTION, HISTORY, INTIMIDATION, INVESTIGATION, NATURE, RELIGION),
            armorText = "Armaduras leves",
            armorTraining = setOf(ArmorType.LIGHT),
            weaponText = "Armas simples",
            toolText = "Nenhuma",
            weapons = WeaponTraining(simple = true, martial = false),
            abilityPriority = listOf(CHA, CON, DEX, WIS, INT, STR),
            casterType = CasterType.PACT, spellAbility = CHA,
            castingNote = "Conhece magias fixas. Todos os espaços são do mesmo círculo (o mais alto que você tem) e voltam em descanso curto.",
            subclassTitle = "Patrono", subclassLevel = 1,
            subclasses = listOf(
                Subclass("A Arquifada", "LDJ", "Pacto com uma fada poderosa: encanta, assusta e some em névoa."),
                Subclass("O Corruptor", "LDJ", "Pacto com um demônio ou diabo: PV temporários ao derrubar inimigos e resistências infernais."),
                Subclass("O Grande Antigo", "LDJ", "Entidade alienígena: telepatia e domínio mental."),
                Subclass("O Celestial", "Xanathar", "Ser celestial: cura com luz e magias de fogo sagrado."),
                Subclass("O Lâmina Maldita", "Xanathar", "Arma consciente das sombras: ataca com CAR e amaldiçoa alvos.", armorTraining = setOf(ArmorType.MEDIUM, ArmorType.SHIELD)),
                Subclass("O Insondável", "Tasha", "Entidade das profundezas: tentáculos espectrais e poderes aquáticos."),
                Subclass("O Gênio", "Tasha", "Pacto com um gênio: refúgio num recipiente e dano elemental extra."),
                Subclass("O Imorrível", "SCAG", "Ser que venceu a morte: resiste a doenças e a morrer."),
                Subclass("O Morto-Vivo", "Van Richten", "Lorde morto-vivo: forma aterradora e dano necrótico."),
            ),
            features = listOf(
                pick(1, "Patrono Transcendental"),
                Feature(1, "Magia de Pacto", "Conjura com Carisma; poucos espaços, todos no círculo mais alto, recuperados em descanso curto."),
                Feature(2, "Invocações Místicas", "Poderes permanentes à escolha, como Rajada Agonizante (soma CAR no dano da Rajada Mística)."),
                Feature(3, "Dádiva do Pacto", "Escolha Lâmina (arma de pacto), Corrente (familiar especial), Tomo (truques extras) ou Talismã."),
                asi(4), sub(6, "Patrono"), asi(8), sub(10, "Patrono"),
                Feature(11, "Arcana Mística", "Uma magia de 6º círculo 1× por descanso longo sem gastar espaço (7º no 13º, 8º no 15º, 9º no 17º)."),
                asi(12), sub(14, "Patrono"), asi(16), asi(19),
                Feature(20, "Mestre Místico", "1× por descanso longo, recupera todos os espaços de pacto em 1 minuto."),
            ),
            startingEquipment = listOf(
                "light_crossbow" to 1, "bolts" to 1, "component_pouch" to 1,
                "scholars_pack" to 1, "leather" to 1, "dagger" to 2,
            ),
        ),
        // ------------------------------------------------------------------ Clérigo
        DndClass(
            id = "cleric", name = "Clérigo",
            description = "Conjurador divino a serviço de uma divindade. Cura, protege, e o domínio define o estilo.",
            hitDie = 8,
            savingThrows = setOf(WIS, CHA),
            skillChoices = 2, skillOptions = setOf(HISTORY, INSIGHT, MEDICINE, PERSUASION, RELIGION),
            armorText = "Armaduras leves e médias, escudos",
            armorTraining = setOf(ArmorType.LIGHT, ArmorType.MEDIUM, ArmorType.SHIELD),
            weaponText = "Armas simples",
            toolText = "Nenhuma",
            weapons = WeaponTraining(simple = true, martial = false),
            abilityPriority = listOf(WIS, CON, STR, DEX, CHA, INT),
            casterType = CasterType.FULL, spellAbility = WIS, preparesSpells = true,
            castingNote = "Prepara qualquer magia da lista de clérigo após descanso longo (SAB + nível). Magias do domínio ficam sempre preparadas.",
            subclassTitle = "Domínio", subclassLevel = 1,
            subclasses = listOf(
                Subclass("Domínio do Conhecimento", "LDJ", "Perícias de saber com especialização e leitura de pensamentos."),
                Subclass("Domínio da Vida", "LDJ", "Curas mais fortes e armadura pesada: o curandeiro clássico.", armorTraining = setOf(ArmorType.HEAVY)),
                Subclass("Domínio da Luz", "LDJ", "Fogo e radiância; ofusca quem ataca você."),
                Subclass("Domínio da Natureza", "LDJ", "Armadura pesada, encanta animais e plantas.", armorTraining = setOf(ArmorType.HEAVY)),
                Subclass("Domínio da Tempestade", "LDJ", "Trovão e relâmpago, revida quem acerta você.", armorTraining = setOf(ArmorType.HEAVY)),
                Subclass("Domínio da Enganação", "LDJ", "Ilusões, furtividade e uma duplicata mágica."),
                Subclass("Domínio da Guerra", "LDJ", "Armas marciais, ataques extras e bônus para acertar.", armorTraining = setOf(ArmorType.HEAVY)),
                Subclass("Domínio da Morte", "LDM", "Necromancia e dano necrótico ampliado."),
                Subclass("Domínio Arcano", "SCAG", "Magias de mago e expulsa criaturas de outros planos."),
                Subclass("Domínio da Forja", "Xanathar", "Abençoa armas e armaduras; resistência a fogo.", armorTraining = setOf(ArmorType.HEAVY)),
                Subclass("Domínio da Sepultura", "Xanathar", "Guardião entre vida e morte: impede aliados de morrer."),
                Subclass("Domínio da Ordem", "Tasha", "Comanda aliados a atacar fora do turno deles.", armorTraining = setOf(ArmorType.HEAVY)),
                Subclass("Domínio da Paz", "Tasha", "Vínculo que protege e teleporta aliados."),
                Subclass("Domínio do Crepúsculo", "Tasha", "Visão no escuro e um santuário que dá PV temporários.", armorTraining = setOf(ArmorType.HEAVY)),
            ),
            features = listOf(
                Feature(1, "Conjuração", "Conjura magias de clérigo com Sabedoria. Símbolo sagrado serve de foco."),
                pick(1, "Domínio Divino"),
                Feature(2, "Canalizar Divindade", "Efeito divino especial, como Expulsar Mortos-Vivos; recarrega em descanso curto ou longo."),
                sub(2, "Domínio"), asi(4),
                Feature(5, "Destruir Mortos-Vivos", "Mortos-vivos fracos que você expulsa são destruídos na hora."),
                sub(6, "Domínio"), asi(8), sub(8, "Domínio"),
                Feature(10, "Intervenção Divina", "Pede ajuda direta à divindade; funciona se o d100 tirar seu nível ou menos."),
                asi(12), asi(16), sub(17, "Domínio"), asi(19),
                Feature(20, "Intervenção Divina Aprimorada", "A Intervenção Divina funciona automaticamente."),
            ),
            startingEquipment = listOf(
                "mace" to 1, "scale_mail" to 1, "light_crossbow" to 1, "bolts" to 1,
                "priests_pack" to 1, "shield" to 1, "amulet" to 1,
            ),
        ),
        // ------------------------------------------------------------------ Druida
        DndClass(
            id = "druid", name = "Druida",
            description = "Guardião da natureza que conjura com Sabedoria e se transforma em animais.",
            hitDie = 8,
            savingThrows = setOf(INT, WIS),
            skillChoices = 2,
            skillOptions = setOf(ARCANA, ANIMAL_HANDLING, INSIGHT, MEDICINE, NATURE, PERCEPTION, RELIGION, SURVIVAL),
            armorText = "Armaduras leves e médias, escudos (não metálicos)",
            armorTraining = setOf(ArmorType.LIGHT, ArmorType.MEDIUM, ArmorType.SHIELD),
            weaponText = "Clavas, adagas, dardos, azagaias, maças, bordões, cimitarras, foices curtas, fundas, lanças",
            toolText = "Kit de herbalismo",
            weapons = WeaponTraining(
                simple = false, martial = false,
                specific = setOf("club", "dagger", "dart", "javelin", "mace", "quarterstaff", "scimitar", "sickle", "sling", "spear"),
            ),
            abilityPriority = listOf(WIS, CON, DEX, INT, CHA, STR),
            casterType = CasterType.FULL, spellAbility = WIS, preparesSpells = true,
            castingNote = "Prepara qualquer magia da lista de druida após descanso longo (SAB + nível). Foco druídico serve de foco.",
            subclassTitle = "Círculo", subclassLevel = 2,
            subclasses = listOf(
                Subclass("Círculo da Terra", "LDJ", "Magias extras do terreno escolhido e recupera espaços no descanso curto."),
                Subclass("Círculo da Lua", "LDJ", "Forma Selvagem de combate: vira feras fortes e cura na forma animal."),
                Subclass("Círculo dos Sonhos", "Xanathar", "Cura feérica e teleporte entre aliados."),
                Subclass("Círculo do Pastor", "Xanathar", "Totens espirituais e criaturas invocadas mais fortes."),
                Subclass("Círculo dos Esporos", "Tasha", "Fungos necróticos e animar cadáveres."),
                Subclass("Círculo das Estrelas", "Tasha", "Forma estrelada (arqueiro, cálice ou dragão) e presságios."),
                Subclass("Círculo do Fogo Selvagem", "Tasha", "Espírito de fogo que queima inimigos e teleporta aliados."),
            ),
            features = listOf(
                Feature(1, "Druídico", "Idioma secreto dos druidas, com mensagens escondidas."),
                Feature(1, "Conjuração", "Conjura magias de druida com Sabedoria."),
                Feature(2, "Forma Selvagem", "Ação: vira uma fera que já viu (ND 1/4, sem voo/natação); 2× por descanso curto."),
                pick(2, "Círculo Druídico"),
                Feature(4, "Forma Selvagem Aprimorada", "ND máximo 1/2 e libera natação."),
                asi(4), sub(6, "Círculo"),
                Feature(8, "Forma Selvagem Aprimorada", "ND máximo 1 e libera voo."),
                asi(8), sub(10, "Círculo"), asi(12), sub(14, "Círculo"), asi(16),
                Feature(18, "Corpo Atemporal", "Envelhece apenas 1 ano a cada 10."),
                Feature(18, "Magias de Fera", "Conjura magias mesmo na Forma Selvagem."),
                asi(19),
                Feature(20, "Arquidruida", "Forma Selvagem ilimitada e ignora componentes simples das magias."),
            ),
            startingEquipment = listOf("shield" to 1, "scimitar" to 1, "leather" to 1, "explorers_pack" to 1, "sprig_of_mistletoe" to 1),
        ),
        // ------------------------------------------------------------------ Feiticeiro
        DndClass(
            id = "sorcerer", name = "Feiticeiro",
            description = "Magia inata no sangue. Conhece poucas magias, mas as molda com Metamagia.",
            hitDie = 6,
            savingThrows = setOf(CON, CHA),
            skillChoices = 2, skillOptions = setOf(ARCANA, DECEPTION, INSIGHT, INTIMIDATION, PERSUASION, RELIGION),
            armorText = "Nenhuma",
            armorTraining = emptySet(),
            weaponText = "Adagas, dardos, fundas, bordões, bestas leves",
            toolText = "Nenhuma",
            weapons = WeaponTraining(simple = false, martial = false, specific = casterSimpleWeapons),
            abilityPriority = listOf(CHA, CON, DEX, WIS, INT, STR),
            casterType = CasterType.FULL, spellAbility = CHA,
            castingNote = "Conhece um número fixo de magias; pode trocar uma ao subir de nível.",
            subclassTitle = "Origem", subclassLevel = 1,
            subclasses = listOf(
                Subclass("Linhagem Dracônica", "LDJ", "Sangue de dragão: escamas (CA 13 + DES), dano elemental extra e asas."),
                Subclass("Magia Selvagem", "LDJ", "Surtos mágicos aleatórios e manipulação da sorte."),
                Subclass("Alma Divina", "Xanathar", "Centelha divina: acesso também à lista de magias de clérigo."),
                Subclass("Magia das Sombras", "Xanathar", "Cão das sombras, visão no escuro e teleporte entre sombras."),
                Subclass("Feitiçaria da Tempestade", "Xanathar", "Voo curto ao conjurar e dano de trovão e relâmpago."),
                Subclass("Mente Aberrante", "Tasha", "Telepatia e magias psiônicas sem componentes."),
                Subclass("Alma Mecânica", "Tasha", "Ordem cósmica: anula vantagens e desvantagens e protege aliados."),
                Subclass("Feitiçaria Lunar", "Dragonlance", "Poderes que mudam com as fases da lua."),
            ),
            features = listOf(
                Feature(1, "Conjuração", "Conjura magias de feiticeiro com Carisma."),
                pick(1, "Origem de Feitiçaria"),
                Feature(2, "Fonte de Magia", "Pontos de feitiçaria (= nível) que viram espaços de magia e vice-versa."),
                Feature(3, "Metamagia", "Gasta pontos para alterar magias: dobrar alcance, conjurar como ação bônus, sem som..."),
                asi(4), sub(6, "Origem"), asi(8),
                Feature(10, "Metamagia", "Aprende mais uma opção de Metamagia (e outra no 17º)."),
                asi(12), sub(14, "Origem"), asi(16), sub(18, "Origem"), asi(19),
                Feature(20, "Restauração Mística", "Recupera 4 pontos de feitiçaria em descanso curto."),
            ),
            startingEquipment = listOf("light_crossbow" to 1, "bolts" to 1, "component_pouch" to 1, "dungeoneers_pack" to 1, "dagger" to 2),
        ),
        // ------------------------------------------------------------------ Guerreiro
        DndClass(
            id = "fighter", name = "Guerreiro",
            description = "Mestre de armas e armaduras. O combatente mais consistente, com mais ataques que qualquer outra classe.",
            hitDie = 10,
            savingThrows = setOf(STR, CON),
            skillChoices = 2,
            skillOptions = setOf(ACROBATICS, ANIMAL_HANDLING, ATHLETICS, HISTORY, INSIGHT, INTIMIDATION, PERCEPTION, SURVIVAL),
            armorText = "Todas as armaduras, escudos",
            armorTraining = ArmorType.entries.toSet(),
            weaponText = "Armas simples e marciais",
            toolText = "Nenhuma",
            weapons = WeaponTraining(simple = true, martial = true),
            abilityPriority = listOf(STR, CON, DEX, WIS, CHA, INT),
            subclassTitle = "Arquétipo", subclassLevel = 3,
            subclasses = listOf(
                Subclass("Campeão", "LDJ", "Simples e eficiente: crítico com 19-20 e corpo mais atlético."),
                Subclass("Mestre de Batalha", "LDJ", "Manobras táticas com dados de superioridade."),
                Subclass("Cavaleiro Arcano", "LDJ", "Combina armas com magias de mago (abjuração e evocação) usando INT.", thirdCasterAbility = INT),
                Subclass("Cavaleiro Púrpura", "SCAG", "Líder que inspira e cura aliados no campo de batalha."),
                Subclass("Arqueiro Arcano", "Xanathar", "Flechas mágicas com efeitos especiais."),
                Subclass("Cavaleiro", "Xanathar", "Combate montado e marcar inimigos para proteger aliados."),
                Subclass("Samurai", "Xanathar", "Espírito de luta: vantagem e PV temporários."),
                Subclass("Guerreiro Psiônico", "Tasha", "Dados psiônicos para empurrar, proteger e se mover."),
                Subclass("Cavaleiro Rúnico", "Tasha", "Runas de gigantes e crescer de tamanho."),
                Subclass("Cavaleiro Eco", "Wildemount", "Projeta um eco de si mesmo para atacar e trocar de lugar."),
            ),
            features = listOf(
                Feature(1, "Estilo de Luta", FIGHTING_STYLE_DESC),
                Feature(1, "Retomar o Fôlego", "Ação bônus: recupera 1d10 + nível em PV, 1× por descanso."),
                Feature(2, "Surto de Ação", "Ganha uma ação extra no turno, 1× por descanso (2× no 17º)."),
                pick(3, "Arquétipo Marcial"), asi(4),
                Feature(5, "Ataque Extra", EXTRA_ATTACK_DESC),
                asi(6), sub(7, "Arquétipo"), asi(8),
                Feature(9, "Indomável", "Rerrola uma resistência que falhou, 1× por descanso longo (2× no 13º, 3× no 17º)."),
                sub(10, "Arquétipo"),
                Feature(11, "Ataque Extra (2)", "Ataca três vezes ao usar a ação Atacar."),
                asi(12), asi(14), sub(15, "Arquétipo"), asi(16), sub(18, "Arquétipo"), asi(19),
                Feature(20, "Ataque Extra (3)", "Ataca quatro vezes ao usar a ação Atacar."),
            ),
            startingEquipment = listOf(
                "chain_mail" to 1, "longsword" to 1, "shield" to 1, "light_crossbow" to 1,
                "bolts" to 1, "dungeoneers_pack" to 1,
            ),
        ),
        // ------------------------------------------------------------------ Ladino
        DndClass(
            id = "rogue", name = "Ladino",
            description = "Furtivo e habilidoso. Muitas perícias e dano alto com Ataque Furtivo.",
            hitDie = 8,
            savingThrows = setOf(DEX, INT),
            skillChoices = 4,
            skillOptions = setOf(
                ACROBATICS, ATHLETICS, DECEPTION, INSIGHT, INTIMIDATION, INVESTIGATION,
                PERCEPTION, PERFORMANCE, PERSUASION, SLEIGHT_OF_HAND, STEALTH,
            ),
            armorText = "Armaduras leves",
            armorTraining = setOf(ArmorType.LIGHT),
            weaponText = "Armas simples, bestas de mão, espadas longas, rapieiras, espadas curtas",
            toolText = "Ferramentas de ladrão",
            weapons = WeaponTraining(simple = true, martial = false, specific = roguishWeapons),
            abilityPriority = listOf(DEX, CON, INT, WIS, CHA, STR),
            subclassTitle = "Arquétipo", subclassLevel = 3,
            subclasses = listOf(
                Subclass("Ladrão", "LDJ", "Mãos rápidas, escala melhor e usa itens mágicos com facilidade."),
                Subclass("Assassino", "LDJ", "Acertos críticos automáticos em alvos surpresos e disfarces."),
                Subclass("Trapaceiro Arcano", "LDJ", "Magias de mago (ilusão e encantamento) com INT e Mão Mágica invisível.", thirdCasterAbility = INT),
                Subclass("Inquisitivo", "Xanathar", "Detecta mentiras e consegue Ataque Furtivo usando Intuição."),
                Subclass("Mentor", "Xanathar", "Ajuda aliados à distância como ação bônus e imita sotaques."),
                Subclass("Batedor", "Xanathar", "Mobilidade e sobrevivência; escapa quando atacado."),
                Subclass("Espadachim", "Xanathar", "Duelista charmoso: Ataque Furtivo sem precisar de aliado ao lado."),
                Subclass("Fantasma", "Tasha", "Fala com os mortos e espalha dano necrótico extra."),
                Subclass("Lâmina Psíquica", "Tasha", "Cria lâminas psíquicas e se comunica por telepatia."),
            ),
            features = listOf(
                Feature(1, "Especialização", "Dobra a proficiência em 2 perícias ou ferramentas de ladrão (mais 2 no 6º)."),
                Feature(1, "Ataque Furtivo", "1× por turno, dano extra se tiver vantagem ou um aliado ao lado do alvo (arma de acuidade ou à distância)."),
                Feature(1, "Gíria de Ladrão", "Código secreto de sinais e expressões entre criminosos."),
                Feature(2, "Ação Ardilosa", "Disparada, Desengajar ou Esconder como ação bônus."),
                pick(3, "Arquétipo Ladino"), asi(4),
                Feature(5, "Esquiva Sobrenatural", "Reação: reduz à metade o dano de um ataque que você vê."),
                Feature(6, "Especialização", "Mais 2 perícias com proficiência dobrada."),
                Feature(7, "Evasão", EVASION_DESC),
                asi(8), sub(9, "Arquétipo"), asi(10),
                Feature(11, "Talento Confiável", "Em perícias proficientes, qualquer d20 abaixo de 10 conta como 10."),
                asi(12), sub(13, "Arquétipo"),
                Feature(14, "Sentido Cego", "Sente criaturas escondidas ou invisíveis a até 3 m."),
                Feature(15, "Mente Escorregadia", "Proficiência em resistências de Sabedoria."),
                asi(16), sub(17, "Arquétipo"),
                Feature(18, "Elusivo", "Ninguém tem vantagem contra você enquanto não estiver incapacitado."),
                asi(19),
                Feature(20, "Golpe de Sorte", "Transforma um erro em acerto ou trata um teste como 20, 1× por descanso."),
            ),
            startingEquipment = listOf(
                "rapier" to 1, "shortbow" to 1, "quiver" to 1, "arrows" to 1,
                "burglars_pack" to 1, "leather" to 1, "dagger" to 2, "thieves_tools" to 1,
            ),
        ),
        // ------------------------------------------------------------------ Mago
        DndClass(
            id = "wizard", name = "Mago",
            description = "Estudioso da magia arcana com a maior lista de magias do jogo. Frágil, mas versátil.",
            hitDie = 6,
            savingThrows = setOf(INT, WIS),
            skillChoices = 2, skillOptions = setOf(ARCANA, HISTORY, INSIGHT, INVESTIGATION, MEDICINE, RELIGION),
            armorText = "Nenhuma",
            armorTraining = emptySet(),
            weaponText = "Adagas, dardos, fundas, bordões, bestas leves",
            toolText = "Nenhuma",
            weapons = WeaponTraining(simple = false, martial = false, specific = casterSimpleWeapons),
            abilityPriority = listOf(INT, CON, DEX, WIS, CHA, STR),
            casterType = CasterType.FULL, spellAbility = INT, preparesSpells = true,
            castingNote = "Copia magias no grimório (2 por nível, mais as que encontrar) e prepara INT + nível delas por dia.",
            subclassTitle = "Escola", subclassLevel = 2,
            subclasses = listOf(
                Subclass("Escola de Abjuração", "LDJ", "Escudo arcano que absorve dano; especialista em proteção."),
                Subclass("Escola de Conjuração", "LDJ", "Cria objetos do nada e teleporta curtas distâncias."),
                Subclass("Escola de Adivinhação", "LDJ", "Portento: rola dois d20 por dia e usa no lugar de qualquer rolagem."),
                Subclass("Escola de Encantamento", "LDJ", "Hipnotiza e divide encantamentos entre alvos."),
                Subclass("Escola de Evocação", "LDJ", "Protege aliados das próprias explosões e aumenta o dano."),
                Subclass("Escola de Ilusão", "LDJ", "Ilusões mais convincentes e que podem virar reais."),
                Subclass("Escola de Necromancia", "LDJ", "Mortos-vivos mais fortes e cura ao matar com magia."),
                Subclass("Escola de Transmutação", "LDJ", "Pedra do transmutador e alteração da matéria."),
                Subclass("Lâmina Cantante", "Tasha", "Dança com a espada usando INT na CA e nas resistências de concentração.", armorTraining = setOf(ArmorType.LIGHT)),
                Subclass("Magia de Guerra", "Xanathar", "Defesa arcana reativa e bônus na iniciativa."),
                Subclass("Ordem dos Escribas", "Tasha", "Grimório desperto que muda o tipo de dano das magias."),
                Subclass("Cronurgia", "Wildemount", "Manipula o tempo: força rerrolagens e congela alvos."),
                Subclass("Graviturgia", "Wildemount", "Controla a gravidade: empurra, puxa e altera peso."),
            ),
            features = listOf(
                Feature(1, "Conjuração", "Conjura magias de mago com Inteligência a partir do grimório."),
                Feature(1, "Recuperação Arcana", "1× por dia, no descanso curto, recupera espaços que somem até metade do nível."),
                pick(2, "Tradição Arcana"),
                asi(4), sub(6, "Escola"), asi(8), sub(10, "Escola"), asi(12), sub(14, "Escola"), asi(16),
                Feature(18, "Domínio de Magia", "Uma magia de 1º e uma de 2º círculo podem ser conjuradas à vontade."),
                asi(19),
                Feature(20, "Assinatura Mágica", "Duas magias de 3º sempre preparadas, cada uma grátis 1× por descanso."),
            ),
            startingEquipment = listOf("quarterstaff" to 1, "component_pouch" to 1, "scholars_pack" to 1, "spellbook" to 1),
        ),
        // ------------------------------------------------------------------ Monge
        DndClass(
            id = "monk", name = "Monge",
            description = "Artista marcial rápido que luta desarmado e usa ki para golpes e movimentos especiais.",
            hitDie = 8,
            savingThrows = setOf(STR, DEX),
            skillChoices = 2, skillOptions = setOf(ACROBATICS, ATHLETICS, HISTORY, INSIGHT, RELIGION, STEALTH),
            armorText = "Nenhuma",
            armorTraining = emptySet(),
            weaponText = "Armas simples, espadas curtas",
            toolText = "Uma ferramenta de artesão ou instrumento musical",
            weapons = WeaponTraining(simple = true, martial = false, specific = setOf("shortsword")),
            abilityPriority = listOf(DEX, WIS, CON, STR, INT, CHA),
            unarmoredAbility = WIS, unarmoredAllowsShield = false,
            subclassTitle = "Tradição", subclassLevel = 3,
            subclasses = listOf(
                Subclass("Caminho da Mão Aberta", "LDJ", "Golpes que derrubam e empurram, e cura do próprio corpo."),
                Subclass("Caminho da Sombra", "LDJ", "Magias de sombra e teleporte entre áreas escuras."),
                Subclass("Caminho dos Quatro Elementos", "LDJ", "Disciplinas elementais pagas com ki."),
                Subclass("Caminho do Mestre Bêbado", "Xanathar", "Movimento imprevisível e redireciona ataques."),
                Subclass("Caminho do Kensei", "Xanathar", "Domínio de armas escolhidas como armas de monge."),
                Subclass("Caminho da Alma Solar", "Xanathar", "Dispara raios de energia radiante."),
                Subclass("Caminho da Longa Morte", "SCAG", "Ganha PV temporários ao matar e aterroriza inimigos."),
                Subclass("Caminho da Misericórdia", "Tasha", "Cura e causa dano necrótico com as mãos."),
                Subclass("Caminho do Eu Astral", "Tasha", "Braços espectrais que golpeiam usando SAB."),
                Subclass("Caminho do Dragão Ascendente", "Fizban", "Sopro e asas dracônicas."),
            ),
            features = listOf(
                Feature(1, "Defesa sem Armadura", "Sem armadura e sem escudo, CA = 10 + DES + SAB."),
                Feature(1, "Artes Marciais", "Usa DES nos golpes desarmados e armas de monge, dano pelo dado de artes marciais e golpe extra como ação bônus."),
                Feature(2, "Ki", "Pontos (= nível) para Rajada de Golpes, Defesa Paciente e Passo do Vento; voltam em descanso curto."),
                Feature(2, "Movimento sem Armadura", "Deslocamento extra sem armadura e sem escudo."),
                pick(3, "Tradição Monástica"),
                Feature(3, "Defletir Projéteis", "Reação: reduz o dano de um ataque à distância e pode devolver o projétil."),
                asi(4),
                Feature(4, "Queda Lenta", "Reação: reduz dano de queda em 5 × nível."),
                Feature(5, "Ataque Extra", EXTRA_ATTACK_DESC),
                Feature(5, "Golpe Atordoante", "1 ki ao acertar: o alvo faz resistência de CON ou fica atordoado até seu próximo turno."),
                Feature(6, "Golpes de Ki", "Golpes desarmados contam como mágicos."),
                sub(6, "Tradição"),
                Feature(7, "Evasão", EVASION_DESC),
                Feature(7, "Mente Tranquila", "Ação: encerra um efeito de encantado ou amedrontado em você."),
                asi(8),
                Feature(9, "Movimento sem Armadura Aprimorado", "Corre por paredes verticais e sobre líquidos."),
                Feature(10, "Pureza Corporal", "Imune a doenças e veneno."),
                sub(11, "Tradição"), asi(12),
                Feature(13, "Idioma do Sol e da Lua", "Entende qualquer idioma falado e é entendido por quem fala algum."),
                Feature(14, "Alma de Diamante", "Proficiência em todas as resistências; 1 ki para rerrolar uma falha."),
                Feature(15, "Corpo Atemporal", "Não sofre com a velhice e não precisa comer nem beber."),
                asi(16), sub(17, "Tradição"),
                Feature(18, "Corpo Vazio", "Gasta ki para ficar invisível e resistente a quase todo dano."),
                asi(19),
                Feature(20, "Autoperfeição", "Recupera 4 ki ao rolar iniciativa sem ki sobrando."),
            ),
            startingEquipment = listOf("shortsword" to 1, "dungeoneers_pack" to 1, "dart" to 10),
        ),
        // ------------------------------------------------------------------ Paladino
        DndClass(
            id = "paladin", name = "Paladino",
            description = "Guerreiro sagrado ligado a um juramento. Armadura pesada, magia divina e dano explosivo com Destruição Divina.",
            hitDie = 10,
            savingThrows = setOf(WIS, CHA),
            skillChoices = 2, skillOptions = setOf(ATHLETICS, INSIGHT, INTIMIDATION, MEDICINE, PERSUASION, RELIGION),
            armorText = "Todas as armaduras, escudos",
            armorTraining = ArmorType.entries.toSet(),
            weaponText = "Armas simples e marciais",
            toolText = "Nenhuma",
            weapons = WeaponTraining(simple = true, martial = true),
            abilityPriority = listOf(STR, CHA, CON, WIS, DEX, INT),
            casterType = CasterType.HALF, spellAbility = CHA, preparesSpells = true,
            castingNote = "A partir do 2º nível, prepara magias de paladino (CAR + metade do nível). Magias do juramento ficam sempre preparadas.",
            subclassTitle = "Juramento", subclassLevel = 3,
            subclasses = listOf(
                Subclass("Juramento de Devoção", "LDJ", "O cavaleiro sagrado clássico: arma sagrada e proteção contra encantamento."),
                Subclass("Juramento dos Anciões", "LDJ", "Protetor da luz e da natureza; resiste a magias."),
                Subclass("Juramento de Vingança", "LDJ", "Caçador implacável de um inimigo jurado."),
                Subclass("Juramento da Coroa", "SCAG", "Leal à lei e à civilização: provoca inimigos e protege aliados."),
                Subclass("Juramento de Conquista", "Xanathar", "Domina pelo medo."),
                Subclass("Juramento de Redenção", "Xanathar", "Pacifista que recebe dano no lugar dos aliados."),
                Subclass("Juramento de Glória", "Tasha", "Herói atlético: mais rápido, mais forte e inspirador."),
                Subclass("Juramento dos Sentinelas", "Tasha", "Caça ameaças de outros planos e protege mentes."),
                Subclass("Quebrador de Juramento", "LDM", "Traiu o juramento: aura sombria e comando de mortos-vivos."),
            ),
            features = listOf(
                Feature(1, "Sentido Divino", "Detecta celestiais, corruptores e mortos-vivos a até 18 m."),
                Feature(1, "Cura pelas Mãos", "Reserva de cura (5 × nível PV) usada com um toque."),
                Feature(2, "Estilo de Luta", FIGHTING_STYLE_DESC),
                Feature(2, "Conjuração", "Conjura magias de paladino com Carisma."),
                Feature(2, "Destruição Divina", "Ao acertar corpo a corpo, gasta um espaço de magia para causar dano radiante extra."),
                Feature(3, "Saúde Divina", "Imune a doenças."),
                pick(3, "Juramento Sagrado"), asi(4),
                Feature(5, "Ataque Extra", EXTRA_ATTACK_DESC),
                Feature(6, "Aura de Proteção", "Você e aliados próximos somam seu CAR em todas as resistências."),
                sub(7, "Juramento"), asi(8),
                Feature(10, "Aura de Coragem", "Você e aliados próximos não podem ficar amedrontados."),
                Feature(11, "Destruição Divina Aprimorada", "Todo acerto corpo a corpo causa +1d8 radiante."),
                asi(12),
                Feature(14, "Toque Purificador", "Encerra uma magia em você ou num aliado com um toque."),
                sub(15, "Juramento"), asi(16),
                Feature(18, "Auras Aprimoradas", "O alcance das auras aumenta para 9 m."),
                asi(19), sub(20, "Juramento"),
            ),
            startingEquipment = listOf(
                "longsword" to 1, "shield" to 1, "javelin" to 5, "priests_pack" to 1,
                "chain_mail" to 1, "amulet" to 1,
            ),
        ),
        // ------------------------------------------------------------------ Patrulheiro
        DndClass(
            id = "ranger", name = "Patrulheiro",
            description = "Caçador e explorador das terras selvagens. Arqueiro ou duas armas, com um pouco de magia da natureza.",
            hitDie = 10,
            savingThrows = setOf(STR, DEX),
            skillChoices = 3,
            skillOptions = setOf(ANIMAL_HANDLING, ATHLETICS, INSIGHT, INVESTIGATION, NATURE, PERCEPTION, STEALTH, SURVIVAL),
            armorText = "Armaduras leves e médias, escudos",
            armorTraining = setOf(ArmorType.LIGHT, ArmorType.MEDIUM, ArmorType.SHIELD),
            weaponText = "Armas simples e marciais",
            toolText = "Nenhuma",
            weapons = WeaponTraining(simple = true, martial = true),
            abilityPriority = listOf(DEX, WIS, CON, STR, INT, CHA),
            casterType = CasterType.HALF, spellAbility = WIS,
            castingNote = "A partir do 2º nível, conhece um número fixo de magias de patrulheiro.",
            subclassTitle = "Arquétipo", subclassLevel = 3,
            subclasses = listOf(
                Subclass("Caçador", "LDJ", "Técnicas contra hordas ou contra monstros grandes."),
                Subclass("Mestre das Feras", "LDJ", "Um companheiro animal luta ao seu lado."),
                Subclass("Perseguidor Sombrio", "Xanathar", "Invisível no escuro e ataque extra no primeiro turno."),
                Subclass("Andarilho do Horizonte", "Xanathar", "Guardião dos planos com teleporte curto e dano de força."),
                Subclass("Matador de Monstros", "Xanathar", "Especialista em caçar criaturas mágicas."),
                Subclass("Andarilho Feérico", "Tasha", "Dano psíquico extra e charme feérico."),
                Subclass("Guardião do Enxame", "Tasha", "Um enxame de espíritos fere, empurra e move você."),
                Subclass("Guardião Dracônico", "Fizban", "Um parceiro dracônico que cresce com você."),
            ),
            features = listOf(
                Feature(1, "Inimigo Favorito", "Vantagem para rastrear e lembrar informações sobre tipos de criatura escolhidos."),
                Feature(1, "Explorador Natural", "Viagens mais seguras e rápidas no terreno favorito."),
                Feature(2, "Estilo de Luta", FIGHTING_STYLE_DESC),
                Feature(2, "Conjuração", "Conjura magias de patrulheiro com Sabedoria."),
                pick(3, "Arquétipo de Patrulheiro"),
                Feature(3, "Consciência Primitiva", "Gasta um espaço de magia para sentir certos tipos de criatura por perto."),
                asi(4),
                Feature(5, "Ataque Extra", EXTRA_ATTACK_DESC),
                Feature(6, "Inimigo Favorito e Explorador Aprimorados", "Mais um inimigo favorito e mais um terreno favorito."),
                sub(7, "Arquétipo"), asi(8),
                Feature(8, "Passo da Terra", "Terreno difícil não mágico não atrasa; vantagem contra plantas mágicas."),
                Feature(10, "Esconder-se à Plena Vista", "Camuflagem que dá +10 em Furtividade enquanto parado."),
                sub(11, "Arquétipo"), asi(12),
                Feature(14, "Desaparecer", "Esconder-se como ação bônus; não pode ser rastreado sem magia."),
                sub(15, "Arquétipo"), asi(16),
                Feature(18, "Sentidos Selvagens", "Percebe criaturas invisíveis a até 9 m."),
                asi(19),
                Feature(20, "Matador de Inimigos", "1× por turno soma SAB ao ataque ou dano contra inimigo favorito."),
            ),
            startingEquipment = listOf(
                "scale_mail" to 1, "shortsword" to 2, "dungeoneers_pack" to 1,
                "longbow" to 1, "quiver" to 1, "arrows" to 1,
            ),
        ),
    )

    private val byId = all.associateBy { it.id }

    fun get(id: String): DndClass = byId[id] ?: byId.getValue("fighter")
}
