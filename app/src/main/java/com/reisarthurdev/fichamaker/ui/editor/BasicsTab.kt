package com.reisarthurdev.fichamaker.ui.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.reisarthurdev.fichamaker.data.model.Ability
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.rules.ALIGNMENTS
import com.reisarthurdev.fichamaker.data.rules.Backgrounds
import com.reisarthurdev.fichamaker.data.rules.CharacterStats
import com.reisarthurdev.fichamaker.data.rules.DndClasses
import com.reisarthurdev.fichamaker.data.rules.Races
import com.reisarthurdev.fichamaker.data.rules.Rules
import com.reisarthurdev.fichamaker.data.rules.Subclass
import com.reisarthurdev.fichamaker.data.rules.formatMeters
import com.reisarthurdev.fichamaker.ui.components.Avatar
import com.reisarthurdev.fichamaker.ui.components.DropdownField
import com.reisarthurdev.fichamaker.ui.components.HelpText
import com.reisarthurdev.fichamaker.ui.components.IntField
import com.reisarthurdev.fichamaker.ui.components.LabeledRow
import com.reisarthurdev.fichamaker.ui.components.SectionCard
import com.reisarthurdev.fichamaker.ui.components.Stepper
import com.reisarthurdev.fichamaker.ui.components.TabColumn

@Composable
fun BasicsTab(
    character: Character,
    stats: CharacterStats,
    onUpdate: (CharacterUpdate) -> Unit,
    nameError: Boolean,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TabColumn(modifier) {
        PhotoHeader(character, onPickPhoto, onRemovePhoto)

        OutlinedTextField(
            value = character.name,
            onValueChange = { v -> onUpdate { it.copy(name = v) } },
            label = { Text("Nome do personagem *") },
            isError = nameError && character.name.isBlank(),
            supportingText = if (nameError && character.name.isBlank()) ({ Text("Obrigatório") }) else null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = character.playerName,
            onValueChange = { v -> onUpdate { it.copy(playerName = v) } },
            label = { Text("Jogador") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        VitalsCard(character, stats, onUpdate)
        ClassSection(character, stats, onUpdate)
        RaceSection(character, stats, onUpdate)

        SectionCard("Antecedente e tendência") {
            DropdownField(
                label = "Antecedente",
                options = Backgrounds.all,
                selected = stats.background,
                optionLabel = { it.name },
                optionDescription = { bg -> bg.skills.takeIf { it.isNotEmpty() }?.joinToString(", ") { it.label } },
                onSelect = { bg -> onUpdate { it.copy(backgroundId = bg.id) } },
                modifier = Modifier.fillMaxWidth(),
            )
            HelpText("O que o personagem fazia antes de aventurar. Dá 2 perícias (marcadas sozinhas em Atributos) e outras proficiências.")
            if (stats.background.skills.isNotEmpty()) {
                Text(
                    "Perícias: ${stats.background.skills.joinToString(", ") { it.label }}" +
                        stats.background.extra.takeIf { it.isNotBlank() }?.let { "\nOutros: $it" }.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            DropdownField(
                label = "Tendência",
                options = ALIGNMENTS,
                selected = character.alignment,
                optionLabel = { it.ifBlank { "—" } },
                onSelect = { a -> onUpdate { it.copy(alignment = a) } },
                modifier = Modifier.fillMaxWidth(),
            )
            HelpText("Bússola moral: Leal × Caótico (respeito a regras) e Bom × Mau (altruísmo). Guia a interpretação, não muda números.")
        }

        SectionCard("Inspiração") {
            LabeledRow("O mestre concedeu inspiração") {
                Switch(checked = character.inspiration, onCheckedChange = { v -> onUpdate { it.copy(inspiration = v) } })
            }
            HelpText("Prêmio por boa interpretação. Gaste para ter vantagem em uma rolagem.")
        }
    }
}

@Composable
internal fun PhotoHeader(character: Character, onPickPhoto: () -> Unit, onRemovePhoto: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            Avatar(
                character.photoFile,
                character.name,
                size = 132.dp,
                modifier = Modifier.clickable(onClick = onPickPhoto),
            )
            SmallFloatingActionButton(onClick = onPickPhoto, modifier = Modifier.align(Alignment.BottomEnd)) {
                Icon(Icons.Filled.PhotoCamera, contentDescription = "Escolher foto")
            }
        }
        if (character.photoFile != null) {
            TextButton(onClick = onRemovePhoto) { Text("Remover foto") }
        }
    }
}

/** Opções do menu de subclasse: nenhuma, as oficiais da classe e uma personalizada. */
private sealed interface SubclassOption {
    data object None : SubclassOption
    data class Official(val subclass: Subclass) : SubclassOption
    data object Custom : SubclassOption
}

@Composable
private fun ClassSection(character: Character, stats: CharacterStats, onUpdate: (CharacterUpdate) -> Unit) {
    val cls = stats.dndClass
    SectionCard("Classe e nível") {
        DropdownField(
            label = "Classe",
            options = DndClasses.all,
            selected = cls,
            optionLabel = { "${it.name} (d${it.hitDie})" },
            optionDescription = { it.description },
            onSelect = { newClass ->
                onUpdate { c ->
                    // Subclasse oficial da classe antiga não vale pra nova; nome personalizado é mantido.
                    val keepSubclass = cls.subclassNamed(c.subclass) == null
                    c.copy(classId = newClass.id, subclass = if (keepSubclass) c.subclass else "")
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        HelpText(cls.description)

        SubclassPicker(character, stats, onUpdate)

        LabeledRow("Nível") {
            Stepper(character.level, { v -> onUpdate { it.copy(level = v) } }, 1..Rules.MAX_LEVEL)
        }
        HelpText(
            "Define o bônus de proficiência (${Rules.formatModifier(stats.proficiency)}), os PV e as características liberadas. " +
                "Sobe com XP ou quando o mestre decidir.",
        )
        IntField(
            value = character.experience,
            onValueChange = { v -> onUpdate { it.copy(experience = v) } },
            label = "Experiência (XP)",
            supportingText = Rules.xpForNextLevel(stats.level)?.let { "Próximo nível com $it XP" } ?: "Nível máximo",
            modifier = Modifier.fillMaxWidth(),
        )
        if (stats.levelFromXp > stats.level) {
            AssistChip(
                onClick = { onUpdate { it.copy(level = stats.levelFromXp) } },
                label = { Text("XP suficiente: subir para nível ${stats.levelFromXp}") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null) },
            )
        }
        HelpText(
            "Proficiências da classe. Armaduras: ${cls.armorText}. Armas: ${cls.weaponText}. Ferramentas: ${cls.toolText}.",
        )
    }
}

@Composable
private fun SubclassPicker(character: Character, stats: CharacterStats, onUpdate: (CharacterUpdate) -> Unit) {
    val cls = stats.dndClass
    val unlocked = stats.subclassUnlocked
    // Busca pelo nome sem a trava de nível, para mostrar o que já estava salvo mesmo bloqueado.
    val official = cls.subclassNamed(character.subclass)
    // "Outra" precisa de estado próprio: o nome ainda pode estar vazio enquanto a pessoa digita.
    var customMode by rememberSaveable(cls.id) {
        mutableStateOf(character.subclass.isNotBlank() && official == null)
    }
    val options = buildList {
        add(SubclassOption.None)
        cls.subclasses.forEach { add(SubclassOption.Official(it)) }
        add(SubclassOption.Custom)
    }
    val selected = when {
        customMode -> SubclassOption.Custom
        official != null -> SubclassOption.Official(official)
        else -> SubclassOption.None
    }

    DropdownField(
        label = "Subclasse (${cls.subclassTitle})",
        options = options,
        selected = selected,
        enabled = unlocked,
        optionLabel = { option ->
            when (option) {
                SubclassOption.None -> "Nenhuma ainda"
                is SubclassOption.Official -> "${option.subclass.name} (${option.subclass.source})"
                SubclassOption.Custom -> "Outra (digitar nome)"
            }
        },
        optionDescription = { option ->
            when (option) {
                is SubclassOption.Official -> option.subclass.description
                SubclassOption.Custom -> "Homebrew ou de outro livro"
                SubclassOption.None -> null
            }
        },
        onSelect = { option ->
            customMode = option == SubclassOption.Custom
            val name = when (option) {
                is SubclassOption.Official -> option.subclass.name
                SubclassOption.Custom -> character.subclass.takeIf { official == null }.orEmpty()
                SubclassOption.None -> ""
            }
            onUpdate { it.copy(subclass = name) }
        },
        modifier = Modifier.fillMaxWidth(),
    )
    if (customMode) {
        OutlinedTextField(
            value = character.subclass,
            onValueChange = { v -> onUpdate { it.copy(subclass = v) } },
            label = { Text("Nome da subclasse") },
            singleLine = true,
            enabled = unlocked,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    HelpText(
        when {
            !unlocked -> "Especialização da classe (${cls.subclassTitle}). Não disponível: libera no nível ${cls.subclassLevel}."
            official != null -> official.description +
                if (official.thirdCasterAbility != null) " Dá magias: veja a aba Magias." else ""
            else -> "Especialização da classe (${cls.subclassTitle})."
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RaceSection(character: Character, stats: CharacterStats, onUpdate: (CharacterUpdate) -> Unit) {
    val race = stats.race
    SectionCard("Raça") {
        DropdownField(
            label = "Raça",
            options = Races.all,
            selected = race,
            optionLabel = { it.name },
            optionDescription = { it.description },
            onSelect = { newRace -> onUpdate { it.copy(raceId = newRace.id, flexibleBonuses = emptySet()) } },
            modifier = Modifier.fillMaxWidth(),
        )
        HelpText(race.description)
        val bonusText = race.bonuses.entries.joinToString(", ") { (a, v) -> "${a.short} +$v" }
        Text(
            "$bonusText • ${race.size} • Deslocamento ${formatMeters(race.speedMeters)}",
            style = MaterialTheme.typography.bodyMedium,
        )
        if (race.flexibleBonusCount > 0) {
            Text(
                "Escolha ${race.flexibleBonusCount} atributos para +1 (${character.flexibleBonuses.size}/${race.flexibleBonusCount}):",
                style = MaterialTheme.typography.bodySmall,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Ability.entries.filter { it !in race.bonuses }.forEach { ability ->
                    val selected = ability in character.flexibleBonuses
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onUpdate { c ->
                                val set = c.flexibleBonuses
                                when {
                                    selected -> c.copy(flexibleBonuses = set - ability)
                                    set.size < race.flexibleBonusCount -> c.copy(flexibleBonuses = set + ability)
                                    else -> c
                                }
                            }
                        },
                        label = { Text(ability.short) },
                    )
                }
            }
        }
        HelpText("Traços: ${race.traits.joinToString(", ")}. Idiomas: ${race.languages}.")
        HelpText("Os bônus da raça são somados nos atributos automaticamente.")
    }
}
