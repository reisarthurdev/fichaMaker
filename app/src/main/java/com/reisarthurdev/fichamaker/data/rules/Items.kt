package com.reisarthurdev.fichamaker.data.rules

import com.reisarthurdev.fichamaker.data.rules.DamageType.BLUDGEONING
import com.reisarthurdev.fichamaker.data.rules.DamageType.PIERCING
import com.reisarthurdev.fichamaker.data.rules.DamageType.SLASHING
import com.reisarthurdev.fichamaker.data.rules.WeaponProperty.AMMUNITION
import com.reisarthurdev.fichamaker.data.rules.WeaponProperty.FINESSE
import com.reisarthurdev.fichamaker.data.rules.WeaponProperty.HEAVY
import com.reisarthurdev.fichamaker.data.rules.WeaponProperty.LIGHT
import com.reisarthurdev.fichamaker.data.rules.WeaponProperty.LOADING
import com.reisarthurdev.fichamaker.data.rules.WeaponProperty.REACH
import com.reisarthurdev.fichamaker.data.rules.WeaponProperty.SPECIAL
import com.reisarthurdev.fichamaker.data.rules.WeaponProperty.THROWN
import com.reisarthurdev.fichamaker.data.rules.WeaponProperty.TWO_HANDED
import com.reisarthurdev.fichamaker.data.rules.WeaponProperty.VERSATILE

enum class ItemCategory(val label: String) {
    WEAPON("Armas"),
    ARMOR("Armaduras"),
    GEAR("Equipamento"),
    TOOL("Ferramentas"),
    PACK("Pacotes"),
}

enum class DamageType(val label: String) {
    BLUDGEONING("concussão"),
    PIERCING("perfurante"),
    SLASHING("cortante"),
}

enum class WeaponProperty(val label: String) {
    AMMUNITION("Munição"),
    FINESSE("Acuidade"),
    HEAVY("Pesada"),
    LIGHT("Leve"),
    LOADING("Recarga"),
    REACH("Alcance"),
    SPECIAL("Especial"),
    THROWN("Arremesso"),
    TWO_HANDED("Duas mãos"),
    VERSATILE("Versátil"),
}

enum class ArmorType(val label: String) {
    LIGHT("Leve"),
    MEDIUM("Média"),
    HEAVY("Pesada"),
    SHIELD("Escudo"),
}

data class WeaponStats(
    /** Vazio = sem dano (ex.: rede). */
    val damage: String,
    val damageType: DamageType,
    val martial: Boolean,
    val ranged: Boolean,
    val properties: Set<WeaponProperty>,
    val range: String? = null,
    val versatileDamage: String? = null,
)

data class ArmorStats(
    val type: ArmorType,
    val baseAc: Int,
    val strengthRequired: Int = 0,
    val stealthDisadvantage: Boolean = false,
)

data class Item(
    val id: String,
    val name: String,
    val category: ItemCategory,
    val cost: String,
    val weightKg: Double,
    val description: String = "",
    val weapon: WeaponStats? = null,
    val armor: ArmorStats? = null,
) {
    val equippable: Boolean get() = weapon != null || armor != null

    /** Resumo de uma linha para listas: dano/CA, propriedades e peso. */
    fun summary(): String = buildList {
        weapon?.let { w ->
            add(if (w.damage.isBlank()) "Sem dano" else "${w.damage} ${w.damageType.label}")
            w.properties.sortedBy { it.label }.forEach { p ->
                add(
                    when (p) {
                        VERSATILE -> "Versátil (${w.versatileDamage})"
                        THROWN, AMMUNITION -> "${p.label} (${w.range})"
                        else -> p.label
                    },
                )
            }
            if (w.martial) add("Marcial") else add("Simples")
        }
        armor?.let { a ->
            add(
                when (a.type) {
                    ArmorType.LIGHT -> "CA ${a.baseAc} + DES"
                    ArmorType.MEDIUM -> "CA ${a.baseAc} + DES (máx. 2)"
                    ArmorType.HEAVY -> "CA ${a.baseAc}"
                    ArmorType.SHIELD -> "CA +${a.baseAc}"
                },
            )
            add(a.type.label)
            if (a.strengthRequired > 0) add("FOR ${a.strengthRequired}")
            if (a.stealthDisadvantage) add("Furtividade: desvantagem")
        }
        if (description.isNotBlank()) add(description)
        if (weightKg > 0) add(formatKg(weightKg))
    }.joinToString(" • ")
}

fun formatKg(kg: Double): String {
    val text = if (kg % 1.0 == 0.0) kg.toInt().toString() else "%.2f".format(kg).trimEnd('0').trimEnd(',', '.')
    return "$text kg"
}

object ItemCatalog {
    val all: List<Item> = weapons() + armors() + gear() + tools() + packs()
    private val byId = all.associateBy { it.id }

    fun get(id: String?): Item? = id?.let(byId::get)
}

// ---------- Construtores curtos para deixar a tabela legível ----------

private fun weapon(
    id: String,
    name: String,
    cost: String,
    kg: Double,
    damage: String,
    type: DamageType,
    martial: Boolean,
    ranged: Boolean,
    props: Set<WeaponProperty> = emptySet(),
    range: String? = null,
    versatile: String? = null,
) = Item(
    id, name, ItemCategory.WEAPON, cost, kg,
    weapon = WeaponStats(damage, type, martial, ranged, props, range, versatile),
)

private fun armor(
    id: String,
    name: String,
    cost: String,
    kg: Double,
    type: ArmorType,
    ac: Int,
    str: Int = 0,
    stealth: Boolean = false,
) = Item(id, name, ItemCategory.ARMOR, cost, kg, armor = ArmorStats(type, ac, str, stealth))

private fun gear(id: String, name: String, cost: String, kg: Double, desc: String = "") =
    Item(id, name, ItemCategory.GEAR, cost, kg, desc)

private fun tool(id: String, name: String, cost: String, kg: Double, desc: String = "") =
    Item(id, name, ItemCategory.TOOL, cost, kg, desc)

private fun pack(id: String, name: String, cost: String, kg: Double, contents: String) =
    Item(id, name, ItemCategory.PACK, cost, kg, "Contém: $contents")

// ---------- Tabelas (SRD 5.1) ----------

private fun weapons() = listOf(
    // Simples corpo a corpo
    weapon("club", "Clava", "1 pp", 1.0, "1d4", BLUDGEONING, false, false, setOf(LIGHT)),
    weapon("dagger", "Adaga", "2 po", 0.5, "1d4", PIERCING, false, false, setOf(FINESSE, LIGHT, THROWN), "6/18 m"),
    weapon("greatclub", "Clava grande", "2 pp", 5.0, "1d8", BLUDGEONING, false, false, setOf(TWO_HANDED)),
    weapon("handaxe", "Machadinha", "5 po", 1.0, "1d6", SLASHING, false, false, setOf(LIGHT, THROWN), "6/18 m"),
    weapon("javelin", "Azagaia", "5 pp", 1.0, "1d6", PIERCING, false, false, setOf(THROWN), "9/36 m"),
    weapon("light_hammer", "Martelo leve", "2 po", 1.0, "1d4", BLUDGEONING, false, false, setOf(LIGHT, THROWN), "6/18 m"),
    weapon("mace", "Maça", "5 po", 2.0, "1d6", BLUDGEONING, false, false),
    weapon("quarterstaff", "Bordão", "2 pp", 2.0, "1d6", BLUDGEONING, false, false, setOf(VERSATILE), versatile = "1d8"),
    weapon("sickle", "Foice curta", "1 po", 1.0, "1d4", SLASHING, false, false, setOf(LIGHT)),
    weapon("spear", "Lança", "1 po", 1.5, "1d6", PIERCING, false, false, setOf(THROWN, VERSATILE), "6/18 m", "1d8"),
    // Simples à distância
    weapon("light_crossbow", "Besta leve", "25 po", 2.5, "1d8", PIERCING, false, true, setOf(AMMUNITION, LOADING, TWO_HANDED), "24/96 m"),
    weapon("dart", "Dardo", "5 pc", 0.125, "1d4", PIERCING, false, true, setOf(FINESSE, THROWN), "6/18 m"),
    weapon("shortbow", "Arco curto", "25 po", 1.0, "1d6", PIERCING, false, true, setOf(AMMUNITION, TWO_HANDED), "24/96 m"),
    weapon("sling", "Funda", "1 pp", 0.0, "1d4", BLUDGEONING, false, true, setOf(AMMUNITION), "9/36 m"),
    // Marciais corpo a corpo
    weapon("battleaxe", "Machado de batalha", "10 po", 2.0, "1d8", SLASHING, true, false, setOf(VERSATILE), versatile = "1d10"),
    weapon("flail", "Mangual", "10 po", 1.0, "1d8", BLUDGEONING, true, false),
    weapon("glaive", "Glaive", "20 po", 3.0, "1d10", SLASHING, true, false, setOf(HEAVY, REACH, TWO_HANDED)),
    weapon("greataxe", "Machado grande", "30 po", 3.5, "1d12", SLASHING, true, false, setOf(HEAVY, TWO_HANDED)),
    weapon("greatsword", "Espada grande", "50 po", 3.0, "2d6", SLASHING, true, false, setOf(HEAVY, TWO_HANDED)),
    weapon("halberd", "Alabarda", "20 po", 3.0, "1d10", SLASHING, true, false, setOf(HEAVY, REACH, TWO_HANDED)),
    weapon("lance", "Lança de montaria", "10 po", 3.0, "1d12", PIERCING, true, false, setOf(REACH, SPECIAL)),
    weapon("longsword", "Espada longa", "15 po", 1.5, "1d8", SLASHING, true, false, setOf(VERSATILE), versatile = "1d10"),
    weapon("maul", "Malho", "10 po", 5.0, "2d6", BLUDGEONING, true, false, setOf(HEAVY, TWO_HANDED)),
    weapon("morningstar", "Maça-estrela", "15 po", 2.0, "1d8", PIERCING, true, false),
    weapon("pike", "Pique", "5 po", 9.0, "1d10", PIERCING, true, false, setOf(HEAVY, REACH, TWO_HANDED)),
    weapon("rapier", "Rapieira", "25 po", 1.0, "1d8", PIERCING, true, false, setOf(FINESSE)),
    weapon("scimitar", "Cimitarra", "25 po", 1.5, "1d6", SLASHING, true, false, setOf(FINESSE, LIGHT)),
    weapon("shortsword", "Espada curta", "10 po", 1.0, "1d6", PIERCING, true, false, setOf(FINESSE, LIGHT)),
    weapon("trident", "Tridente", "5 po", 2.0, "1d6", PIERCING, true, false, setOf(THROWN, VERSATILE), "6/18 m", "1d8"),
    weapon("war_pick", "Picareta de guerra", "5 po", 1.0, "1d8", PIERCING, true, false),
    weapon("warhammer", "Martelo de guerra", "15 po", 1.0, "1d8", BLUDGEONING, true, false, setOf(VERSATILE), versatile = "1d10"),
    weapon("whip", "Chicote", "2 po", 1.5, "1d4", SLASHING, true, false, setOf(FINESSE, REACH)),
    // Marciais à distância
    weapon("blowgun", "Zarabatana", "10 po", 0.5, "1", PIERCING, true, true, setOf(AMMUNITION, LOADING), "7,5/30 m"),
    weapon("hand_crossbow", "Besta de mão", "75 po", 1.5, "1d6", PIERCING, true, true, setOf(AMMUNITION, LIGHT, LOADING), "9/36 m"),
    weapon("heavy_crossbow", "Besta pesada", "50 po", 9.0, "1d10", PIERCING, true, true, setOf(AMMUNITION, HEAVY, LOADING, TWO_HANDED), "30/120 m"),
    weapon("longbow", "Arco longo", "50 po", 1.0, "1d8", PIERCING, true, true, setOf(AMMUNITION, HEAVY, TWO_HANDED), "45/180 m"),
    weapon("net", "Rede", "1 po", 1.5, "", BLUDGEONING, true, true, setOf(SPECIAL, THROWN), "1,5/4,5 m"),
)

private fun armors() = listOf(
    armor("padded", "Armadura acolchoada", "5 po", 4.0, ArmorType.LIGHT, 11, stealth = true),
    armor("leather", "Armadura de couro", "10 po", 5.0, ArmorType.LIGHT, 11),
    armor("studded_leather", "Couro batido", "45 po", 6.5, ArmorType.LIGHT, 12),
    armor("hide", "Gibão de peles", "10 po", 6.0, ArmorType.MEDIUM, 12),
    armor("chain_shirt", "Camisão de malha", "50 po", 10.0, ArmorType.MEDIUM, 13),
    armor("scale_mail", "Brunea", "50 po", 22.5, ArmorType.MEDIUM, 14, stealth = true),
    armor("breastplate", "Peitoral", "400 po", 10.0, ArmorType.MEDIUM, 14),
    armor("half_plate", "Meia-armadura", "750 po", 20.0, ArmorType.MEDIUM, 15, stealth = true),
    armor("ring_mail", "Cota de anéis", "30 po", 20.0, ArmorType.HEAVY, 14, stealth = true),
    armor("chain_mail", "Cota de malha", "75 po", 27.5, ArmorType.HEAVY, 16, str = 13, stealth = true),
    armor("splint", "Cota de talas", "200 po", 30.0, ArmorType.HEAVY, 17, str = 15, stealth = true),
    armor("plate", "Armadura de placas", "1.500 po", 32.5, ArmorType.HEAVY, 18, str = 15, stealth = true),
    armor("shield", "Escudo", "10 po", 3.0, ArmorType.SHIELD, 2),
)

private fun gear() = listOf(
    gear("abacus", "Ábaco", "2 po", 1.0),
    gear("acid", "Ácido (frasco)", "25 po", 0.5, "2d6 ácido ao arremessar"),
    gear("alchemists_fire", "Fogo alquímico (frasco)", "50 po", 0.5, "1d4 fogo por turno"),
    gear("arrows", "Flechas (20)", "1 po", 0.5, "Munição"),
    gear("blowgun_needles", "Agulhas de zarabatana (50)", "1 po", 0.5, "Munição"),
    gear("bolts", "Virotes (20)", "1 po", 0.75, "Munição"),
    gear("sling_bullets", "Balas de funda (20)", "4 pc", 0.75, "Munição"),
    gear("antitoxin", "Antídoto (frasco)", "50 po", 0.0, "Vantagem contra veneno por 1 hora"),
    gear("crystal", "Foco arcano: cristal", "10 po", 0.5),
    gear("orb", "Foco arcano: orbe", "20 po", 1.5),
    gear("rod", "Foco arcano: bastão", "10 po", 1.0),
    gear("arcane_staff", "Foco arcano: cajado", "5 po", 2.0),
    gear("wand", "Foco arcano: varinha", "10 po", 0.5),
    gear("backpack", "Mochila", "2 po", 2.5),
    gear("ball_bearings", "Rolamentos (1.000)", "1 po", 1.0),
    gear("barrel", "Barril", "2 po", 35.0),
    gear("basket", "Cesto", "4 pp", 1.0),
    gear("bedroll", "Saco de dormir", "1 po", 3.5),
    gear("bell", "Sino", "1 po", 0.0),
    gear("blanket", "Cobertor", "5 pp", 1.5),
    gear("block_and_tackle", "Bloco e talha", "1 po", 2.5),
    gear("book", "Livro", "25 po", 2.5),
    gear("glass_bottle", "Garrafa de vidro", "2 po", 1.0),
    gear("bucket", "Balde", "5 pc", 1.0),
    gear("caltrops", "Estrepes (bolsa com 20)", "1 po", 1.0),
    gear("candle", "Vela", "1 pc", 0.0, "Luz em 1,5 m por 1 hora"),
    gear("crossbow_bolt_case", "Estojo de virotes", "1 po", 0.5),
    gear("map_case", "Estojo de mapas ou pergaminhos", "1 po", 0.5),
    gear("chain", "Corrente (3 m)", "5 po", 5.0),
    gear("chalk", "Giz (1 pedaço)", "1 pc", 0.0),
    gear("chest", "Baú", "5 po", 12.5),
    gear("climbers_kit", "Kit de escalada", "25 po", 6.0),
    gear("common_clothes", "Roupas comuns", "5 pp", 1.5),
    gear("costume", "Fantasia", "5 po", 2.0),
    gear("fine_clothes", "Roupas finas", "15 po", 3.0),
    gear("travelers_clothes", "Roupas de viajante", "2 po", 2.0),
    gear("component_pouch", "Bolsa de componentes", "25 po", 1.0, "Substitui componentes materiais sem custo"),
    gear("crowbar", "Pé de cabra", "2 po", 2.5, "Vantagem em testes de FOR para forçar"),
    gear("sprig_of_mistletoe", "Foco druídico: ramo de visco", "1 po", 0.0),
    gear("totem", "Foco druídico: totem", "1 po", 0.0),
    gear("wooden_staff", "Foco druídico: cajado de madeira", "5 po", 2.0),
    gear("yew_wand", "Foco druídico: varinha de teixo", "10 po", 0.5),
    gear("fishing_tackle", "Equipamento de pesca", "1 po", 2.0),
    gear("flask", "Frasco ou caneca", "2 pc", 0.5),
    gear("grappling_hook", "Gancho de escalada", "2 po", 2.0),
    gear("hammer", "Martelo", "1 po", 1.5),
    gear("sledgehammer", "Marreta", "2 po", 5.0),
    gear("healers_kit", "Kit de curandeiro", "5 po", 1.5, "10 usos; estabiliza criatura com 0 PV"),
    gear("amulet", "Símbolo sagrado: amuleto", "5 po", 0.5),
    gear("emblem", "Símbolo sagrado: emblema", "5 po", 0.0),
    gear("reliquary", "Símbolo sagrado: relicário", "5 po", 1.0),
    gear("holy_water", "Água benta (frasco)", "25 po", 0.5, "2d6 radiante em corruptores e mortos-vivos"),
    gear("hourglass", "Ampulheta", "25 po", 0.5),
    gear("hunting_trap", "Armadilha de caça", "5 po", 12.5),
    gear("ink", "Tinta (vidro de 30 ml)", "10 po", 0.0),
    gear("ink_pen", "Caneta-tinteiro", "2 pc", 0.0),
    gear("jug", "Jarra ou cântaro", "2 pc", 2.0),
    gear("ladder", "Escada (3 m)", "1 pp", 12.5),
    gear("lamp", "Lâmpada", "5 pp", 0.5, "Luz em 4,5 m; 6 horas por frasco de óleo"),
    gear("bullseye_lantern", "Lanterna furta-fogo", "10 po", 1.0, "Cone de luz de 18 m"),
    gear("hooded_lantern", "Lanterna coberta", "5 po", 1.0, "Luz em 9 m"),
    gear("lock", "Cadeado", "10 po", 0.5),
    gear("magnifying_glass", "Lupa", "100 po", 0.0),
    gear("manacles", "Algemas", "2 po", 3.0),
    gear("mess_kit", "Kit de refeição", "2 pp", 0.5),
    gear("steel_mirror", "Espelho de aço", "5 po", 0.25),
    gear("oil", "Óleo (frasco)", "1 pp", 0.5),
    gear("paper", "Papel (folha)", "2 pp", 0.0),
    gear("parchment", "Pergaminho (folha)", "1 pp", 0.0),
    gear("perfume", "Perfume (frasco)", "5 po", 0.0),
    gear("miners_pick", "Picareta de minerador", "2 po", 5.0),
    gear("piton", "Pitão", "5 pc", 0.125),
    gear("basic_poison", "Veneno básico (frasco)", "100 po", 0.0, "1d4 veneno"),
    gear("pole", "Vara (3 m)", "5 pc", 3.5),
    gear("iron_pot", "Panela de ferro", "2 po", 5.0),
    gear("healing_potion", "Poção de cura", "50 po", 0.25, "Recupera 2d4 + 2 PV"),
    gear("pouch", "Algibeira", "5 pp", 0.5),
    gear("quiver", "Aljava", "1 po", 0.5, "Comporta 20 flechas"),
    gear("portable_ram", "Aríete portátil", "4 po", 17.5),
    gear("rations", "Rações (1 dia)", "5 pp", 1.0),
    gear("robes", "Manto", "1 po", 2.0),
    gear("hempen_rope", "Corda de cânhamo (15 m)", "1 po", 5.0),
    gear("silk_rope", "Corda de seda (15 m)", "10 po", 2.5),
    gear("sack", "Saco", "1 pc", 0.25),
    gear("merchants_scale", "Balança de mercador", "5 po", 1.5),
    gear("sealing_wax", "Lacre", "5 pp", 0.0),
    gear("shovel", "Pá", "2 po", 2.5),
    gear("signal_whistle", "Apito de sinalização", "5 pc", 0.0),
    gear("signet_ring", "Anel de sinete", "5 po", 0.0),
    gear("soap", "Sabão", "2 pc", 0.0),
    gear("spellbook", "Grimório", "50 po", 1.5, "100 páginas para magias de mago"),
    gear("iron_spikes", "Cravos de ferro (10)", "1 po", 2.5),
    gear("spyglass", "Luneta", "1.000 po", 0.5),
    gear("tent", "Barraca (2 pessoas)", "2 po", 10.0),
    gear("tinderbox", "Caixa de fogo", "5 pp", 0.5),
    gear("torch", "Tocha", "1 pc", 0.5, "Luz em 6 m por 1 hora"),
    gear("vial", "Frasco de vidro", "1 po", 0.0),
    gear("waterskin", "Odre", "2 pp", 2.5),
    gear("whetstone", "Pedra de amolar", "1 pc", 0.5),
)

private fun tools() = listOf(
    tool("alchemists_supplies", "Suprimentos de alquimista", "50 po", 4.0),
    tool("brewers_supplies", "Suprimentos de cervejeiro", "20 po", 4.5),
    tool("calligraphers_supplies", "Suprimentos de calígrafo", "10 po", 2.5),
    tool("carpenters_tools", "Ferramentas de carpinteiro", "8 po", 3.0),
    tool("cartographers_tools", "Ferramentas de cartógrafo", "15 po", 3.0),
    tool("cobblers_tools", "Ferramentas de sapateiro", "5 po", 2.5),
    tool("cooks_utensils", "Utensílios de cozinheiro", "1 po", 4.0),
    tool("glassblowers_tools", "Ferramentas de vidreiro", "30 po", 2.5),
    tool("jewelers_tools", "Ferramentas de joalheiro", "25 po", 1.0),
    tool("leatherworkers_tools", "Ferramentas de coureiro", "5 po", 2.5),
    tool("masons_tools", "Ferramentas de pedreiro", "10 po", 4.0),
    tool("painters_supplies", "Suprimentos de pintor", "10 po", 2.5),
    tool("potters_tools", "Ferramentas de oleiro", "10 po", 1.5),
    tool("smiths_tools", "Ferramentas de ferreiro", "20 po", 4.0),
    tool("tinkers_tools", "Ferramentas de funileiro", "50 po", 5.0),
    tool("weavers_tools", "Ferramentas de tecelão", "1 po", 2.5),
    tool("woodcarvers_tools", "Ferramentas de entalhador", "1 po", 2.5),
    tool("disguise_kit", "Kit de disfarce", "25 po", 1.5),
    tool("forgery_kit", "Kit de falsificação", "15 po", 2.5),
    tool("dice_set", "Jogo de dados", "1 pp", 0.0),
    tool("playing_cards", "Baralho", "5 pp", 0.0),
    tool("dragonchess_set", "Xadrez dracônico", "1 po", 0.25),
    tool("herbalism_kit", "Kit de herbalismo", "5 po", 1.5),
    tool("bagpipes", "Gaita de foles", "30 po", 3.0, "Instrumento musical"),
    tool("drum", "Tambor", "6 po", 1.5, "Instrumento musical"),
    tool("dulcimer", "Saltério", "25 po", 5.0, "Instrumento musical"),
    tool("flute", "Flauta", "2 po", 0.5, "Instrumento musical"),
    tool("lute", "Alaúde", "35 po", 1.0, "Instrumento musical"),
    tool("lyre", "Lira", "30 po", 1.0, "Instrumento musical"),
    tool("horn", "Trompa", "3 po", 1.0, "Instrumento musical"),
    tool("pan_flute", "Flauta de Pã", "12 po", 1.0, "Instrumento musical"),
    tool("shawm", "Charamela", "2 po", 0.5, "Instrumento musical"),
    tool("viol", "Viola", "30 po", 0.5, "Instrumento musical"),
    tool("navigators_tools", "Ferramentas de navegador", "25 po", 1.0),
    tool("poisoners_kit", "Kit de envenenador", "50 po", 1.0),
    tool("thieves_tools", "Ferramentas de ladrão", "25 po", 0.5),
)

private fun packs() = listOf(
    pack(
        "burglars_pack", "Pacote de assaltante", "16 po", 23.75,
        "mochila, 1.000 rolamentos, 3 m de barbante, sino, 5 velas, pé de cabra, martelo, 10 pitões, " +
            "lanterna coberta, 2 frascos de óleo, 5 dias de rações, caixa de fogo, odre e 15 m de corda de cânhamo",
    ),
    pack(
        "diplomats_pack", "Pacote de diplomata", "39 po", 18.0,
        "baú, 2 estojos para mapas e pergaminhos, roupas finas, tinta, caneta-tinteiro, lâmpada, " +
            "2 frascos de óleo, 5 folhas de papel, perfume, lacre e sabão",
    ),
    pack(
        "dungeoneers_pack", "Pacote de masmorreiro", "12 po", 30.75,
        "mochila, pé de cabra, martelo, 10 pitões, 10 tochas, caixa de fogo, 10 dias de rações, odre e 15 m de corda de cânhamo",
    ),
    pack(
        "entertainers_pack", "Pacote de artista", "40 po", 19.0,
        "mochila, saco de dormir, 2 fantasias, 5 velas, 5 dias de rações, odre e kit de disfarce",
    ),
    pack(
        "explorers_pack", "Pacote de explorador", "10 po", 29.5,
        "mochila, saco de dormir, kit de refeição, caixa de fogo, 10 tochas, 10 dias de rações, odre e 15 m de corda de cânhamo",
    ),
    pack(
        "priests_pack", "Pacote de sacerdote", "19 po", 0.0,
        "mochila, cobertor, 10 velas, caixa de fogo, caixa de esmolas, 2 blocos de incenso, incensário, vestes, 2 dias de rações e odre",
    ),
    pack(
        "scholars_pack", "Pacote de estudioso", "40 po", 5.0,
        "mochila, livro de conhecimento, tinta, caneta-tinteiro, 10 folhas de pergaminho, saquinho de areia e faca pequena",
    ),
)

/**
 * Busca tolerante do catálogo: ignora maiúsculas, acentos e espaços estranhos do teclado
 * (espaço não separável, caracteres invisíveis), e exige que cada palavra digitada apareça
 * no nome, na categoria ou na descrição. "ferramentas de" e "Ferramentas dê" acham o mesmo.
 */
fun Item.matches(query: String): Boolean {
    val words = normalizeForSearch(query).split(' ').filter { it.isNotEmpty() }
    if (words.isEmpty()) return true
    val haystack = normalizeForSearch("$name ${category.label} $description")
    return words.all { it in haystack }
}

private val combiningMarks = Regex("\\p{Mn}+")
private val anyWhitespace = Regex("[\\s\\u00A0\\u2007\\u202F]+")

fun normalizeForSearch(text: String): String =
    java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
        .replace(combiningMarks, "")
        .filterNot { Character.getType(it) == Character.FORMAT.toInt() }
        .replace(anyWhitespace, " ")
        .trim()
        .lowercase()
