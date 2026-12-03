package com.reisarthurdev.fichamaker.data.rules

import android.content.Context
import com.reisarthurdev.fichamaker.data.model.SpellInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * Catálogo de magias, lido uma vez do assets/spells.json e guardado em memória.
 * Fica num arquivo (e não em código) porque uma lista Kotlin desse tamanho estoura
 * o limite de 64 KB por método da JVM.
 */
object SpellCatalog {
    @Volatile private var cache: List<SpellInfo>? = null
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun load(context: Context): List<SpellInfo> = cache ?: withContext(Dispatchers.IO) {
        context.assets.open("spells.json").bufferedReader().use { reader ->
            json.decodeFromString(ListSerializer(SpellInfo.serializer()), reader.readText())
        }.also { cache = it }
    }
}

/** Busca sem acento e por palavras, no nome em português, no inglês e no resumo. */
fun SpellInfo.matches(query: String): Boolean {
    val words = normalizeForSearch(query).split(' ').filter { it.isNotEmpty() }
    if (words.isEmpty()) return true
    val haystack = normalizeForSearch("$name $englishName $school $summary")
    return words.all { it in haystack }
}
