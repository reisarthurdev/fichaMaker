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
