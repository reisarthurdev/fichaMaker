package com.reisarthurdev.fichamaker.data.rules

/** Idiomas do Livro do Jogador, separados como no livro. */
object Languages {
    val standard = listOf("Comum", "Anão", "Élfico", "Gigante", "Gnômico", "Goblin", "Halfling", "Orc")
    val exotic = listOf("Abissal", "Celestial", "Dialeto Subterrâneo", "Dracônico", "Infernal", "Primordial", "Silvestre", "Subcomum")

    /** Idiomas "secretos" que vêm de característica de classe. */
    fun fromClass(classId: String): List<String> = when (classId) {
        "druid" -> listOf("Druídico")
        "rogue" -> listOf("Gíria de Ladrão")
        else -> emptyList()
    }
}

/** Ferramentas, instrumentos, jogos e veículos que podem virar proficiência. */
object ToolProficiencies {
    /** Agrupadas para o seletor: nome do grupo → opções. */
    val groups: List<Pair<String, List<String>>> = run {
        val tools = ItemCatalog.all.filter { it.category == ItemCategory.TOOL }
        val instruments = tools.filter { it.description == "Instrumento musical" }.map { it.name }
        val games = listOf("Jogo de dados", "Baralho", "Xadrez dracônico")
        val artisan = tools.map { it.name }.filter { it !in instruments && it !in games && it !in kits }
        listOf(
            "Ferramentas de artesão" to artisan,
            "Kits" to kits,
            "Instrumentos musicais" to instruments,
            "Jogos" to games,
            "Veículos" to listOf("Veículos terrestres", "Veículos aquáticos"),
        )
    }

    private val kits: List<String>
        get() = listOf(
            "Kit de disfarce", "Kit de falsificação", "Kit de herbalismo", "Kit de envenenador",
            "Ferramentas de ladrão", "Ferramentas de navegador",
        )

    /** Ferramentas que a classe já dá prontas (as "à escolha" ficam para o jogador marcar). */
    fun fromClass(classId: String): List<String> = when (classId) {
        "rogue" -> listOf("Ferramentas de ladrão")
        "druid" -> listOf("Kit de herbalismo")
        "artificer" -> listOf("Ferramentas de ladrão", "Ferramentas de funileiro")
        else -> emptyList()
    }
}
