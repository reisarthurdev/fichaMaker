package com.reisarthurdev.fichamaker.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.ui.components.HelpText
import com.reisarthurdev.fichamaker.ui.components.SectionCard
import com.reisarthurdev.fichamaker.ui.components.TabColumn
import com.reisarthurdev.fichamaker.ui.components.TextAreaField

/** Um campo de texto curto: rótulo, leitura e escrita na ficha. */
private class ShortField(
    val label: String,
    val get: (Character) -> String,
    val set: (Character, String) -> Character,
)

private val appearanceFields = listOf(
    ShortField("Idade", { it.age }, { c, v -> c.copy(age = v) }),
    ShortField("Altura", { it.height }, { c, v -> c.copy(height = v) }),
    ShortField("Peso", { it.weight }, { c, v -> c.copy(weight = v) }),
    ShortField("Olhos", { it.eyes }, { c, v -> c.copy(eyes = v) }),
    ShortField("Pele", { it.skin }, { c, v -> c.copy(skin = v) }),
    ShortField("Cabelo", { it.hair }, { c, v -> c.copy(hair = v) }),
)

private val personalityFields = listOf(
    ShortField("Traços de personalidade", { it.personalityTraits }, { c, v -> c.copy(personalityTraits = v) }),
    ShortField("Ideais", { it.ideals }, { c, v -> c.copy(ideals = v) }),
    ShortField("Vínculos", { it.bonds }, { c, v -> c.copy(bonds = v) }),
    ShortField("Defeitos", { it.flaws }, { c, v -> c.copy(flaws = v) }),
)

@Composable
fun StoryTab(character: Character, onUpdate: (CharacterUpdate) -> Unit, modifier: Modifier = Modifier) {
    TabColumn(modifier) {
        SectionCard("Aparência") {
            appearanceFields.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { field ->
                        OutlinedTextField(
                            value = field.get(character),
                            onValueChange = { v -> onUpdate { field.set(it, v) } },
                            label = { Text(field.label) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        SectionCard("Personalidade") {
            HelpText(
                "Traços: jeito de ser. Ideais: no que acredita. Vínculos: pessoas, lugares ou coisas que importam. " +
                    "Defeitos: fraquezas que o mestre pode explorar. Ajudam a interpretar e podem render inspiração.",
            )
            personalityFields.forEach { field ->
                TextAreaField(field.get(character), { v -> onUpdate { field.set(it, v) } }, field.label, minLines = 2)
            }
        }
        SectionCard("História") {
            HelpText("De onde veio, o que quer e por que se aventura. Anotações servem para pistas, NPCs e missões.")
            TextAreaField(character.backstory, { v -> onUpdate { it.copy(backstory = v) } }, "História do personagem", minLines = 5)
            TextAreaField(character.allies, { v -> onUpdate { it.copy(allies = v) } }, "Aliados e organizações")
            TextAreaField(character.notes, { v -> onUpdate { it.copy(notes = v) } }, "Anotações da campanha", minLines = 4)
        }
    }
}
