package com.reisarthurdev.fichamaker.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Uma magia do catálogo (assets/spells.json): Livro do Jogador, Xanathar, Tasha e Fizban.
 * Nomes curtos no JSON para o arquivo ficar pequeno; a descrição é um resumo de uma linha.
 */
@Serializable
data class SpellInfo(
    @SerialName("n") val name: String,
    @SerialName("e") val englishName: String,
    @SerialName("l") val level: Int,
    @SerialName("s") val school: String,
    @SerialName("t") val castingTime: String,
    @SerialName("r") val range: String,
    @SerialName("c") val components: String,
    @SerialName("d") val duration: String,
    @SerialName("rit") val ritual: Boolean = false,
    /** Ids das classes que têm a magia na lista (mesmos ids de [com.reisarthurdev.fichamaker.data.rules.DndClass]). */
    @SerialName("cls") val classes: List<String> = emptyList(),
    @SerialName("x") val summary: String = "",
) {
    val concentration: Boolean get() = duration.startsWith("Concentração")

    /** Linha de detalhes no formato do livro: escola, tempo, alcance, componentes e duração. */
    val details: String
        get() = listOf(school + if (ritual) " (ritual)" else "", castingTime, range, components, duration).joinToString(" • ")

    /** Vira entrada da ficha, com detalhes e resumo nas notas. */
    fun toEntry(): SpellEntry = SpellEntry(name = name, level = level, notes = "$details\n$summary")
}
