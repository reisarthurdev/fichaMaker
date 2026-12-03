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
import com.reisarthurdev.fichamaker.data.model.ClassLevel
import com.reisarthurdev.fichamaker.data.rules.Multiclass
import com.reisarthurdev.fichamaker.data.rules.DndClass
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.remember
import com.reisarthurdev.fichamaker.data.rules.SubclassFeatures
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.width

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

    /** Outra classe no menu de subclasse: escolher adiciona como multiclasse. */
    data class OtherClass(val dndClass: DndClass) : SubclassOption
}

@Composable
private fun ClassSection(character: Character, stats: CharacterStats, onUpdate: (CharacterUpdate) -> Unit) {
    val cls = stats.dndClass
    // Níveis das outras classes: a soma de todas não passa de 20.
    val otherLevels = stats.totalLevel - stats.level
    SectionCard("Classe e nível") {
        DropdownField(
            label = if (stats.isMulticlass) "Classe principal" else "Classe",
            // A principal não pode repetir uma classe que já está na multiclasse.
            options = DndClasses.all.filter { c -> stats.extraClasses.none { it.dndClass.id == c.id } },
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

        SubclassPicker(
            cls = cls,
            savedName = character.subclass,
            classLevel = stats.level,
            onChange = { name -> onUpdate { it.copy(subclass = name) } },
            // Classes que ainda não estão na ficha aparecem no fim do menu, para virar multiclasse.
            otherClasses = if (stats.totalLevel < Rules.MAX_LEVEL) {
                DndClasses.all.filter { c -> c.id != cls.id && stats.extraClasses.none { it.dndClass.id == c.id } }
            } else {
                emptyList()
            },
            onPickClass = { picked -> onUpdate { it.copy(multiclasses = it.multiclasses + ClassLevel(picked.id)) } },
        )

        LabeledRow(if (stats.isMulticlass) "Nível em ${cls.name}" else "Nível") {
            Stepper(character.level, { v -> onUpdate { it.copy(level = v) } }, 1..(Rules.MAX_LEVEL - otherLevels))
        }
        if (stats.isMulticlass) {
            Text(
                "Nível do personagem: ${stats.totalLevel} (${stats.classSummary})",
                style = MaterialTheme.typography.titleSmall,
            )
        }
        HelpText(
            "Define o bônus de proficiência (${Rules.formatModifier(stats.proficiency)}), os PV e as características liberadas. " +
                "Sobe com XP ou quando o mestre decidir.",
        )
        IntField(
            value = character.experience,
            onValueChange = { v -> onUpdate { it.copy(experience = v) } },
            label = "Experiência (XP)",
            supportingText = Rules.xpForNextLevel(stats.totalLevel)?.let { "Próximo nível com $it XP" } ?: "Nível máximo",
            modifier = Modifier.fillMaxWidth(),
        )
        // Com multiclasse o jogador escolhe em qual classe subir, então só avisa.
        if (stats.levelFromXp > stats.totalLevel) {
            AssistChip(
                onClick = {
                    if (!stats.isMulticlass) onUpdate { it.copy(level = stats.levelFromXp) }
                },
                label = {
                    Text(
                        if (stats.isMulticlass) "XP suficiente para o nível ${stats.levelFromXp}: suba uma das classes"
                        else "XP suficiente: subir para nível ${stats.levelFromXp}",
                    )
                },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null) },
            )
        }
        HelpText(
            "Proficiências da classe. Armaduras: ${cls.armorText}. Armas: ${cls.weaponText}. Ferramentas: ${cls.toolText}.",
        )
    }

    MulticlassSection(character, stats, onUpdate)
}

/**
 * Classes extras. Cada uma tem nível e subclasse próprios; a principal continua dando os testes de
 * resistência e as proficiências completas, as extras só o pacote reduzido da multiclasse.
 */
@Composable
private fun MulticlassSection(character: Character, stats: CharacterStats, onUpdate: (CharacterUpdate) -> Unit) {
    var pendingRemoval by remember { mutableStateOf<Int?>(null) }
    fun updateExtra(index: Int, transform: (ClassLevel) -> ClassLevel) = onUpdate { c ->
        c.copy(multiclasses = c.multiclasses.mapIndexed { i, ml -> if (i == index) transform(ml) else ml })
    }

    SectionCard("Multiclasse") {
        HelpText("Níveis em outra classe, como um bardo que também é guerreiro. A soma dos níveis vai até 20.")
        character.multiclasses.forEachIndexed { index, saved ->
            val entry = stats.extraClasses.firstOrNull { it.dndClass.id == saved.classId } ?: return@forEachIndexed
            val cls = entry.dndClass
            val gain = Multiclass.gain(cls.id)
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                DropdownField(
                    label = "Classe extra",
                    // Não repete a principal nem as outras extras.
                    options = DndClasses.all.filter { c ->
                        c.id == cls.id || (c.id != stats.dndClass.id && stats.extraClasses.none { it.dndClass.id == c.id })
                    },
                    selected = cls,
                    optionLabel = { "${it.name} (d${it.hitDie})" },
                    optionDescription = { "Requisito: ${Multiclass.requirementText(it.id)}" },
                    onSelect = { newClass -> updateExtra(index) { it.copy(classId = newClass.id, subclass = "") } },
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { pendingRemoval = index }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Remover ${cls.name}")
                }
            }
            LabeledRow("Nível em ${cls.name}") {
                Stepper(
                    entry.level,
                    { v -> updateExtra(index) { it.copy(level = v) } },
                    1..(Rules.MAX_LEVEL - (stats.totalLevel - entry.level)),
                )
            }
            SubclassPicker(
                cls = cls,
                savedName = saved.subclass,
                classLevel = entry.level,
                onChange = { name -> updateExtra(index) { it.copy(subclass = name) } },
            )
            HelpText("Ganha ao entrar: ${gain.text}.")
            if (!Multiclass.meetsRequirement(cls.id, stats.scores) || !Multiclass.meetsRequirement(stats.dndClass.id, stats.scores)) {
                Text(
                    "Pelas regras precisa de ${Multiclass.requirementText(cls.id)} e ${Multiclass.requirementText(stats.dndClass.id)} " +
                        "(da classe principal). Confirme com o mestre.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        val firstFree = DndClasses.all.firstOrNull { c -> c.id != stats.dndClass.id && stats.extraClasses.none { it.dndClass.id == c.id } }
        FilledTonalButton(
            onClick = {
                firstFree?.let { cls -> onUpdate { it.copy(multiclasses = it.multiclasses + ClassLevel(cls.id)) } }
            },
            // Precisa sobrar pelo menos 1 nível dentro do limite de 20.
            enabled = firstFree != null && stats.totalLevel < Rules.MAX_LEVEL,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Adicionar classe", Modifier.padding(start = 8.dp))
        }
    }

    pendingRemoval?.let { index ->
        val name = character.multiclasses.getOrNull(index)?.let { DndClasses.get(it.classId).name } ?: "classe"
        AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text("Remover $name?") },
            text = { Text("Os níveis nessa classe saem da ficha.") },
            confirmButton = {
                Button(onClick = {
                    onUpdate { c -> c.copy(multiclasses = c.multiclasses.filterIndexed { i, _ -> i != index }) }
                    pendingRemoval = null
                }) { Text("Remover") }
            },
            dismissButton = { TextButton(onClick = { pendingRemoval = null }) { Text("Cancelar") } },
        )
    }
}

/**
 * Menu de subclasse de uma classe (principal ou extra): nenhuma, as oficiais e uma personalizada.
 * Fica travado até o nível da subclasse naquela classe.
 */
@Composable
private fun SubclassPicker(
    cls: DndClass,
    savedName: String,
    classLevel: Int,
    onChange: (String) -> Unit,
    otherClasses: List<DndClass> = emptyList(),
    onPickClass: (DndClass) -> Unit = {},
) {
    val unlocked = classLevel >= cls.subclassLevel
    // Busca pelo nome sem a trava de nível, para mostrar o que já estava salvo mesmo bloqueado.
    val official = cls.subclassNamed(savedName)
    // "Outra" precisa de estado próprio: o nome ainda pode estar vazio enquanto a pessoa digita.
    var customMode by rememberSaveable(cls.id) {
        mutableStateOf(savedName.isNotBlank() && official == null)
    }
    val options = buildList {
        add(SubclassOption.None)
        cls.subclasses.forEach { add(SubclassOption.Official(it)) }
        add(SubclassOption.Custom)
        otherClasses.forEach { add(SubclassOption.OtherClass(it)) }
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
        // Com outras classes no menu ele abre sempre; só as subclasses ficam travadas até o nível.
        enabled = unlocked || otherClasses.isNotEmpty(),
        optionEnabled = { option -> option is SubclassOption.OtherClass || option == SubclassOption.None || unlocked },
        optionLabel = { option ->
            when (option) {
                SubclassOption.None -> "Nenhuma ainda"
                is SubclassOption.Official -> "${option.subclass.name} (${option.subclass.source})"
                SubclassOption.Custom -> "Outra (digitar nome)"
                is SubclassOption.OtherClass -> "${option.dndClass.name} (multiclasse)"
            }
        },
        optionDescription = { option ->
            when (option) {
                is SubclassOption.Official -> option.subclass.description + featureLevelsText(option.subclass)
                SubclassOption.Custom -> "Homebrew ou de outro livro"
                is SubclassOption.OtherClass ->
                    "Adiciona níveis de ${option.dndClass.name}. Requisito: ${Multiclass.requirementText(option.dndClass.id)}."
                SubclassOption.None -> null
            }
        },
        onSelect = { option ->
            when (option) {
                is SubclassOption.OtherClass -> onPickClass(option.dndClass)
                is SubclassOption.Official -> {
                    customMode = false
                    onChange(option.subclass.name)
                }
                SubclassOption.Custom -> {
                    customMode = true
                    onChange(savedName.takeIf { official == null }.orEmpty())
                }
                SubclassOption.None -> {
                    customMode = false
                    onChange("")
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
    if (customMode) {
        OutlinedTextField(
            value = savedName,
            onValueChange = onChange,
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
            else -> "Especialização da classe (${cls.subclassTitle}). Escolhida no nível ${cls.subclassLevel}."
        },
    )
    official?.let { SubclassProgression(it, cls, classLevel) }
}

/** " Características nos níveis 3, 6 e 14." para a descrição no menu. */
private fun featureLevelsText(subclass: Subclass): String {
    val levels = SubclassFeatures.of(subclass.name).map { it.level }.distinct()
    if (levels.isEmpty()) return ""
    val text = if (levels.size == 1) "${levels[0]}" else levels.dropLast(1).joinToString(", ") + " e " + levels.last()
    return " Características nos níveis $text."
}

/**
 * Tudo que a subclasse dá, nível por nível: o que já liberou aparece normal com um ✓,
 * o que falta aparece apagado com o nível em que libera.
 */
@Composable
private fun SubclassProgression(subclass: Subclass, cls: DndClass, classLevel: Int) {
    val features = SubclassFeatures.of(subclass.name)
    if (features.isEmpty()) return
    Text(
        "${subclass.name}: nível ${classLevel} de ${cls.name}",
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 4.dp),
    )
    features.forEach { feature ->
        val unlocked = feature.level <= classLevel
        Row(Modifier.alpha(if (unlocked) 1f else 0.5f)) {
            Text(
                "Nv ${feature.level}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(44.dp).padding(top = 2.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    feature.name + if (unlocked) "  ✓" else "",
                    style = MaterialTheme.typography.titleSmall,
                )
                HelpText(if (unlocked) feature.description else "Libera no nível ${feature.level}. ${feature.description}")
            }
        }
    }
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
