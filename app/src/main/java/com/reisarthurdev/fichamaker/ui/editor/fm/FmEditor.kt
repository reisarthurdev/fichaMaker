package com.reisarthurdev.fichamaker.ui.editor.fm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.model.FmAttribute
import com.reisarthurdev.fichamaker.data.model.FmSave
import com.reisarthurdev.fichamaker.data.model.FmSheet
import com.reisarthurdev.fichamaker.data.model.FmSkill
import com.reisarthurdev.fichamaker.data.model.fmSheet
import com.reisarthurdev.fichamaker.data.rules.FmRules
import com.reisarthurdev.fichamaker.data.rules.FmStats
import com.reisarthurdev.fichamaker.data.rules.Rules
import com.reisarthurdev.fichamaker.data.rules.formatMeters
import com.reisarthurdev.fichamaker.ui.components.DropdownField
import com.reisarthurdev.fichamaker.ui.components.HelpText
import com.reisarthurdev.fichamaker.ui.components.IntField
import com.reisarthurdev.fichamaker.ui.components.LabeledRow
import com.reisarthurdev.fichamaker.ui.components.SectionCard
import com.reisarthurdev.fichamaker.ui.components.StatTile
import com.reisarthurdev.fichamaker.ui.components.Stepper
import com.reisarthurdev.fichamaker.ui.components.TabColumn
import com.reisarthurdev.fichamaker.ui.components.TextAreaField
import com.reisarthurdev.fichamaker.ui.editor.AttributeCard
import com.reisarthurdev.fichamaker.ui.editor.CharacterUpdate
import com.reisarthurdev.fichamaker.ui.editor.EntryListSection
import com.reisarthurdev.fichamaker.ui.editor.HitPointsCard
import com.reisarthurdev.fichamaker.ui.editor.IdentityFields
import com.reisarthurdev.fichamaker.ui.editor.ResourceCard
import com.reisarthurdev.fichamaker.ui.editor.SheetIdentity
import com.reisarthurdev.fichamaker.ui.editor.rememberRollingValue

/** Altera só o bloco de F&M da ficha. */
private typealias FmUpdate = ((FmSheet) -> FmSheet) -> Unit

/** Abas da ficha de F&M: Básico, Atributos, Combate, Técnica, Habilidades, Inventário e História. */
@Composable
fun FmPage(
    page: Int,
    character: Character,
    onUpdate: (CharacterUpdate) -> Unit,
    identity: SheetIdentity,
    modifier: Modifier = Modifier,
) {
    val sheet = character.fmSheet
    val stats = remember(sheet) { FmStats(sheet) }
    val update: FmUpdate = { transform -> onUpdate { it.copy(fm = transform(it.fmSheet)) } }
    when (page) {
        0 -> BasicsPage(character, stats, onUpdate, update, identity, modifier)
        1 -> AttributesPage(stats, update, modifier)
        2 -> CombatPage(stats, update, modifier)
        3 -> TechniquePage(stats, update, modifier)
        4 -> FeaturesPage(stats, update, modifier)
        5 -> InventoryPage(sheet, update, modifier)
        else -> StoryPage(character, onUpdate, update, modifier)
    }
}

// ---------------------------------------------------------------- Básico

@Composable
private fun BasicsPage(
    character: Character,
    stats: FmStats,
    onUpdate: (CharacterUpdate) -> Unit,
    update: FmUpdate,
    identity: SheetIdentity,
    modifier: Modifier,
) {
    val sheet = stats.sheet
    TabColumn(modifier) {
        IdentityFields(character, onUpdate, identity, nameLabel = "Nome do feiticeiro")

        SectionCard("Origem") {
            DropdownField(
                label = "Origem",
                options = FmRules.origins,
                selected = stats.origin,
                optionLabel = { it.name },
                optionDescription = { it.bonusText },
                // Trocar de origem zera os bônus de atributo, que dependem dela.
                onSelect = { origin ->
                    update {
                        val keepSpec = !(origin.id == "sem-tecnica" && it.specializationId == "tecnica")
                        it.copy(
                            originId = origin.id,
                            originBonuses = emptyMap(),
                            specializationId = if (keepSpec) it.specializationId else FmRules.specializations.first().id,
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            HelpText(stats.origin.description)
            if (stats.origin.hasClans) {
                DropdownField(
                    label = "Clã",
                    options = listOf<String?>(null) + FmRules.clans.map { it.id },
                    selected = stats.clan?.id,
                    optionLabel = { id -> id?.let { FmRules.clan(it)?.name } ?: "—" },
                    optionDescription = { id -> id?.let { FmRules.clan(it)?.techniques } },
                    onSelect = { id -> update { it.copy(clanId = id.orEmpty(), originBonuses = emptyMap()) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                stats.clan?.let { clan ->
                    val attributes = clan.attributes.takeIf { it.isNotEmpty() }?.joinToString(" e ") { it.label } ?: "quaisquer"
                    HelpText("Atributos do clã: $attributes. Técnicas herdadas: ${clan.techniques}. Treina 2 perícias do clã.")
                }
            }
        }

        SectionCard("Especialização") {
            // Sem Técnica não pode ser Especialista em Técnica.
            val options = FmRules.specializations.filterNot { stats.origin.id == "sem-tecnica" && it.id == "tecnica" }
            DropdownField(
                label = "Especialização",
                options = options,
                selected = stats.specialization,
                optionLabel = { it.name },
                optionDescription = { it.description },
                onSelect = { spec ->
                    update { it.copy(specializationId = spec.id, keyAttribute = spec.keyAttributes.first()) }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            HelpText(stats.specialization.description)
            HelpText("Treinamentos: ${stats.specialization.trainingText}")
            DropdownField(
                label = "Atributo chave",
                options = stats.specialization.keyAttributes,
                selected = sheet.keyAttribute.takeIf { it in stats.specialization.keyAttributes } ?: stats.specialization.keyAttributes.first(),
                optionLabel = { it.label },
                onSelect = { a -> update { it.copy(keyAttribute = a) } },
                modifier = Modifier.fillMaxWidth(),
            )
            HelpText("Usado na CD das habilidades da especialização.")
            if (!stats.usesStamina) {
                DropdownField(
                    label = "Atributo da técnica",
                    options = FmAttribute.entries,
                    selected = sheet.techniqueAttribute,
                    optionLabel = { it.label },
                    onSelect = { a -> update { it.copy(techniqueAttribute = a) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                HelpText("Atributo do seu jujutsu: ataques amaldiçoados, CD de feitiços e aptidões.")
            }
        }

        SectionCard("Nível") {
            LabeledRow("Nível") {
                Stepper(stats.level, { v -> update { it.copy(level = v) } }, 1..FmRules.MAX_LEVEL)
            }
            Text(
                "${stats.grade} • Bônus de treinamento ${Rules.formatModifier(stats.trainingBonus)}",
                style = MaterialTheme.typography.titleSmall,
            )
            IntField(
                value = sheet.experience,
                onValueChange = { v -> update { it.copy(experience = v) } },
                label = "Experiência (XP)",
                supportingText = if (stats.level < FmRules.MAX_LEVEL) {
                    "Próximo nível com ${FmRules.minXpFor(stats.level + 1)} XP"
                } else {
                    "Nível máximo"
                },
                modifier = Modifier.fillMaxWidth(),
            )
            val levelFromXp = FmRules.levelForXp(sheet.experience)
            if (levelFromXp > stats.level) {
                AssistChip(
                    onClick = { update { it.copy(level = levelFromXp) } },
                    label = { Text("XP suficiente: subir para nível $levelFromXp") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null) },
                )
            }
            stats.levelMilestones.forEach { HelpText(it) }
        }
    }
}

// ---------------------------------------------------------------- Atributos

@Composable
private fun AttributesPage(stats: FmStats, update: FmUpdate, modifier: Modifier) {
    val sheet = stats.sheet
    // Muda a cada rolagem: sinal para os cartões "girarem" os números.
    var rollKey by remember { mutableIntStateOf(0) }
    // Valores mais altos vão primeiro para o atributo chave e o da técnica.
    val priority = (
        listOf(sheet.keyAttribute, sheet.techniqueAttribute) +
            listOf(FmAttribute.CON, FmAttribute.DES, FmAttribute.SAB, FmAttribute.INT, FmAttribute.FOR, FmAttribute.PRE)
        ).distinct()
    fun distribute(values: List<Int>) = priority.zip(values.sortedDescending()).toMap()

    TabColumn(modifier) {
        SectionCard("Gerar atributos") {
            HelpText(
                "Valores fixos: 15, 14, 13, 12, 10, 8. Rolar: 4d6 descartando o menor, seis vezes. " +
                    "Compra de pontos: tudo começa em 10 e você tem ${FmRules.POINT_BUY_BUDGET} pontos (8 a 15). " +
                    "Os maiores vão para o atributo chave e o da técnica.",
            )
            val buttonPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { update { it.copy(baseScores = distribute(FmRules.standardArray), pointBuy = false) } },
                    contentPadding = buttonPadding,
                    modifier = Modifier.weight(1f),
                ) { Text("Valores fixos", textAlign = TextAlign.Center, maxLines = 2) }
                val startPointBuy = { update { it.copy(baseScores = FmAttribute.entries.associateWith { 10 }, pointBuy = true) } }
                if (sheet.pointBuy) {
                    FilledTonalButton(onClick = startPointBuy, contentPadding = buttonPadding, modifier = Modifier.weight(1f)) {
                        Text("Compra de pontos", textAlign = TextAlign.Center, maxLines = 2)
                    }
                } else {
                    OutlinedButton(onClick = startPointBuy, contentPadding = buttonPadding, modifier = Modifier.weight(1f)) {
                        Text("Compra de pontos", textAlign = TextAlign.Center, maxLines = 2)
                    }
                }
            }
            OutlinedButton(
                onClick = {
                    update { it.copy(baseScores = distribute(List(6) { Rules.roll4d6DropLowest() }), pointBuy = false) }
                    rollKey++
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Rolar 4d6", Modifier.padding(start = 8.dp))
            }
            if (sheet.pointBuy) {
                val spent = pointsSpent(sheet)
                Text(
                    "Pontos: $spent/${FmRules.POINT_BUY_BUDGET} (restam ${FmRules.POINT_BUY_BUDGET - spent})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        OriginBonusSection(stats, update)

        FmAttribute.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { attribute ->
                    val base = stats.base(attribute)
                    val bonus = stats.originBonus(attribute)
                    val limits = baseLimits(stats, attribute)
                    AttributeCard(
                        label = attribute.label,
                        description = attribute.description,
                        shownValue = rememberRollingValue(stats.score(attribute), rollKey),
                        modifierValue = stats.mod(attribute),
                        baseLabel = "base $base",
                        canDecrease = limits.first,
                        canIncrease = limits.second,
                        onDecrease = { update { it.copy(baseScores = it.baseScores + (attribute to base - 1)) } },
                        onIncrease = { update { it.copy(baseScores = it.baseScores + (attribute to base + 1)) } },
                        note = if (bonus > 0) "+$bonus origem" else null,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        SkillsSection(stats, update)
        SavesSection(stats, update)
    }
}

/** Pontos que a origem dá: + e − por atributo, respeitando o total e o máximo por atributo. */
@Composable
private fun OriginBonusSection(stats: FmStats, update: FmUpdate) {
    val origin = stats.origin
    // Clã com atributos fixos (Gojo, Inumaki, Kamo) só aceita bônus neles.
    val allowed = stats.clan?.attributes?.takeIf { it.isNotEmpty() } ?: origin.allowedAttributes.ifEmpty { FmAttribute.entries }
    val used = stats.originPointsUsed
    SectionCard("Bônus de origem (${origin.name})") {
        Text(
            "Distribuídos: $used de ${origin.bonusPoints}",
            style = MaterialTheme.typography.labelLarge,
            color = if (used == origin.bonusPoints) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        )
        HelpText(origin.bonusText)
        allowed.forEach { attribute ->
            val bonus = stats.originBonus(attribute)
            LabeledRow(attribute.label) {
                Stepper(
                    value = bonus,
                    onValueChange = { v -> update { it.copy(originBonuses = it.originBonuses + (attribute to v)) } },
                    // O teto desta linha é o que ainda cabe no total, sem passar do máximo por atributo.
                    range = 0..minOf(origin.maxPerAttribute, bonus + origin.bonusPoints - used),
                )
            }
        }
    }
}

@Composable
private fun SkillsSection(stats: FmStats, update: FmUpdate) {
    val sheet = stats.sheet
    SectionCard("Perícias") {
        DropdownField(
            label = "Perícias extras por",
            options = listOf(FmAttribute.INT, FmAttribute.SAB),
            selected = sheet.learningAttribute,
            optionLabel = { it.label },
            onSelect = { a -> update { it.copy(learningAttribute = a) } },
            modifier = Modifier.fillMaxWidth(),
        )
        HelpText("Você treina perícias extras igual ao modificador escolhido. A escolha é definitiva.")
        val count = stats.trainedSkillCount
        Text(
            "Treinadas: $count de ${stats.expectedSkills}",
            style = MaterialTheme.typography.labelLarge,
            color = if (count > stats.expectedSkills) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        )
        HelpText(
            "Especialização ${stats.specialization.skillCount}" +
                (if (stats.origin.extraSkills > 0) " + origem ${stats.origin.extraSkills}" else "") +
                " + ${sheet.learningAttribute.short} ${stats.mod(sheet.learningAttribute).coerceAtLeast(0)}. " +
                "Caixa: treinada. Estrela: mestre (+metade do bônus de treinamento).",
        )
        FmSkill.entries.forEach { skill ->
            TrainingRow(
                label = skill.label,
                tags = listOfNotNull(skill.attribute.short, "só treinada".takeIf { skill.requiresTraining }).joinToString(" • "),
                trained = stats.isTrained(skill),
                master = stats.isMaster(skill),
                bonus = stats.skillBonus(skill),
                onTrained = { on ->
                    update {
                        if (on) it.copy(trainedSkills = it.trainedSkills + skill)
                        else it.copy(trainedSkills = it.trainedSkills - skill, masterSkills = it.masterSkills - skill)
                    }
                },
                onMaster = { on ->
                    update {
                        if (on) it.copy(masterSkills = it.masterSkills + skill, trainedSkills = it.trainedSkills + skill)
                        else it.copy(masterSkills = it.masterSkills - skill)
                    }
                },
            )
        }
    }
}

@Composable
private fun SavesSection(stats: FmStats, update: FmUpdate) {
    val spec = stats.specialization
    SectionCard("Testes de resistência") {
        val options = spec.saveOptions.joinToString(if (spec.saveCount > 1) " e " else " ou ") { it.label }
        HelpText("Da especialização: $options. Estrela: mestre (sucesso crítico ao passar a CD por 10).")
        FmSave.entries.forEach { save ->
            TrainingRow(
                label = save.label,
                tags = save.attribute.short + " • " + save.description,
                trained = stats.isTrained(save),
                master = save in stats.sheet.masterSaves,
                bonus = stats.saveBonus(save),
                onTrained = { on ->
                    update {
                        if (on) it.copy(trainedSaves = it.trainedSaves + save)
                        else it.copy(trainedSaves = it.trainedSaves - save, masterSaves = it.masterSaves - save)
                    }
                },
                onMaster = { on ->
                    update {
                        if (on) it.copy(masterSaves = it.masterSaves + save, trainedSaves = it.trainedSaves + save)
                        else it.copy(masterSaves = it.masterSaves - save)
                    }
                },
            )
        }
    }
}

/** Linha com caixa (treinado), nome, estrela (mestre) e o bônus total. */
@Composable
private fun TrainingRow(
    label: String,
    tags: String,
    trained: Boolean,
    master: Boolean,
    bonus: Int,
    onTrained: (Boolean) -> Unit,
    onMaster: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = trained, onCheckedChange = onTrained)
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            HelpText(tags)
        }
        IconToggleButton(checked = master, onCheckedChange = onMaster) {
            Icon(if (master) Icons.Filled.Star else Icons.Outlined.StarOutline, contentDescription = "Mestre")
        }
        Text(
            Rules.formatModifier(bonus),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.width(40.dp),
        )
    }
}

private fun pointsSpent(sheet: FmSheet): Int =
    FmAttribute.entries.sumOf { FmRules.pointBuyCost(sheet.baseScores[it] ?: 10) ?: 0 }

/**
 * Se o valor base pode descer/subir. Livre: de 1 até o limite (20, ou 30 nos físicos do
 * Restringido) já contando o bônus de origem. Compra de pontos: 8 a 15 dentro dos 17 pontos.
 */
private fun baseLimits(stats: FmStats, attribute: FmAttribute): Pair<Boolean, Boolean> {
    val sheet = stats.sheet
    val base = stats.base(attribute)
    if (!sheet.pointBuy) return (base > 1) to (stats.score(attribute) < stats.limit(attribute))
    val nextCost = FmRules.pointBuyCost(base + 1)
    val fits = nextCost != null &&
        pointsSpent(sheet) - (FmRules.pointBuyCost(base) ?: 0) + nextCost <= FmRules.POINT_BUY_BUDGET
    return (base > FmRules.POINT_BUY_MIN) to (base < FmRules.POINT_BUY_MAX && fits)
}

// ---------------------------------------------------------------- Combate

@Composable
private fun CombatPage(stats: FmStats, update: FmUpdate, modifier: Modifier) {
    val sheet = stats.sheet
    TabColumn(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Defesa", "${stats.defense}", Icons.Filled.Shield, Modifier.weight(1f))
            StatTile("Atenção", "${stats.attention}", Icons.Filled.Visibility, Modifier.weight(1f))
            StatTile("Iniciativa", Rules.formatModifier(stats.initiative), Icons.Filled.Bolt, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Deslocamento", formatMeters(stats.speedMeters), Icons.AutoMirrored.Filled.DirectionsRun, Modifier.weight(1f))
            StatTile("Treinamento", Rules.formatModifier(stats.trainingBonus), Icons.Filled.MilitaryTech, Modifier.weight(1f))
            StatTile("CD especialização", "${stats.specializationDc}", Icons.Outlined.Adjust, Modifier.weight(1f))
        }
        if (!stats.usesStamina) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile("CD da técnica", "${stats.techniqueDc}", Icons.Filled.Whatshot, Modifier.weight(1f))
                StatTile("Ataque amaldiçoado", Rules.formatModifier(stats.cursedAttack), Icons.Filled.Bolt, Modifier.weight(1f))
            }
        }
        HelpText(
            "Defesa: 10 + DES + metade do nível. Atenção: 10 + Percepção. " +
                "CDs: 10 + metade do nível + atributo + treinamento.",
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = { update { it.copy(energyUsed = (it.energyUsed - stats.maxEnergy / 2).coerceAtLeast(0)) } },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Filled.Coffee, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Descanso curto", Modifier.padding(start = 8.dp))
            }
            FilledTonalButton(
                onClick = { update { it.copy(currentHp = null, tempHp = 0, energyUsed = 0, hitDiceUsed = 0) } },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Filled.Bedtime, contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Descanso longo", Modifier.padding(start = 8.dp))
            }
        }
        HelpText("Curto: recupera metade do ${stats.energyLabel} máximo. Longo: PV, ${stats.energyLabel} e dados de vida cheios.")

        HitPointsCard(
            current = stats.currentHp,
            max = stats.maxHp,
            temp = sheet.tempHp,
            onCurrentChange = { v -> update { it.copy(currentHp = v) } },
            onTempChange = { v -> update { it.copy(tempHp = v) } },
        ) {
            HorizontalDivider()
            LabeledRow("PV máximo automático (valor fixo)") {
                Switch(
                    checked = sheet.autoMaxHp,
                    onCheckedChange = { auto -> update { it.copy(autoMaxHp = auto, maxHp = stats.maxHp) } },
                )
            }
            val spec = stats.specialization
            if (sheet.autoMaxHp) {
                HelpText(
                    "${spec.firstLevelHp} no 1º nível + ${spec.fixedHpPerLevel} por nível seguinte, + CON por nível = ${stats.averageMaxHp}",
                )
            } else {
                IntField(
                    value = sheet.maxHp,
                    onValueChange = { v -> update { it.copy(maxHp = v) } },
                    label = "PV máximo (rolado)",
                    range = 1..9_999,
                    supportingText = "Com valor fixo seria ${stats.averageMaxHp}",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        ResourceCard(
            title = if (stats.usesStamina) "Pontos de estamina" else "Energia amaldiçoada (PE)",
            remaining = stats.currentEnergy,
            max = stats.maxEnergy,
            onRemainingChange = { v -> update { it.copy(energyUsed = stats.maxEnergy - v) } },
            help = if (stats.usesStamina) {
                "4 por nível. Abastece as habilidades e técnicas marciais do Restringido."
            } else {
                "${stats.specialization.energyPerLevel} por nível" +
                    (if (stats.specialization.addsTechniqueModToEnergy) " + modificador da técnica" else "") +
                    ". Gasta em feitiços, aptidões e reforços."
            },
        )
        IntField(
            value = sheet.energyBonus,
            onValueChange = { v -> update { it.copy(energyBonus = v) } },
            label = "${stats.energyLabel} extra (habilidades, talentos)",
            range = -99..999,
            modifier = Modifier.fillMaxWidth(),
        )

        ResourceCard(
            title = "Integridade da alma",
            remaining = stats.currentSoul,
            max = stats.soulIntegrity,
            onRemainingChange = { v -> update { it.copy(soulDamage = stats.soulIntegrity - v) } },
            help = "Igual ao PV máximo. Só cai com dano na alma.",
        )

        SectionCard("Dados de vida") {
            LabeledRow("Usados de ${stats.level}d${stats.specialization.hitDie}") {
                Stepper(sheet.hitDiceUsed, { v -> update { it.copy(hitDiceUsed = v) } }, 0..stats.level)
            }
            HelpText("No descanso curto, role os dados gastos e some CON em cada um para curar.")
        }

        SectionCard("Ajustes") {
            IntField(
                value = sheet.defenseBonus,
                onValueChange = { v -> update { it.copy(defenseBonus = v) } },
                label = "Bônus de Defesa (uniforme, escudo, habilidades)",
                range = -20..40,
                modifier = Modifier.fillMaxWidth(),
            )
            LabeledRow("Deslocamento extra (×1,5 m)") {
                Stepper(sheet.speedSteps, { v -> update { it.copy(speedSteps = v) } }, -6..20)
            }
        }
    }
}

// ---------------------------------------------------------------- Técnica

@Composable
private fun TechniquePage(stats: FmStats, update: FmUpdate, modifier: Modifier) {
    val sheet = stats.sheet
    val hasTechnique = !stats.usesStamina && stats.origin.id != "sem-tecnica"
    TabColumn(modifier) {
        if (hasTechnique) {
            SectionCard("Técnica amaldiçoada") {
                OutlinedTextField(
                    value = sheet.techniqueName,
                    onValueChange = { v -> update { it.copy(techniqueName = v) } },
                    label = { Text("Nome da técnica") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextAreaField(sheet.techniqueDescription, { v -> update { it.copy(techniqueDescription = v) } }, "Como funciona")
                HelpText("Começa com 2 feitiços. CD ${stats.techniqueDc}, ataque ${Rules.formatModifier(stats.cursedAttack)}.")
            }
            EntryListSection(
                title = "Feitiços",
                entries = sheet.spells,
                onChange = { v -> update { it.copy(spells = v) } },
                addLabel = "Adicionar feitiço",
                amountLabel = "PE",
                emptyText = "Nenhum feitiço.",
            )
        } else if (stats.usesStamina) {
            EntryListSection(
                title = "Estilo e técnicas marciais",
                entries = sheet.spells,
                onChange = { v -> update { it.copy(spells = v) } },
                addLabel = "Adicionar técnica marcial",
                amountLabel = "Estam.",
                help = "Restringidos não têm técnica amaldiçoada: anote aqui o estilo marcial e as técnicas.",
                emptyText = "Nenhuma técnica marcial.",
            )
        } else {
            HelpText("Sem Técnica: sem técnica inata nem feitiços. Use aptidões e o domínio de técnicas básicas.")
        }
        if (!stats.usesStamina) {
            EntryListSection(
                title = "Aptidões amaldiçoadas",
                entries = sheet.aptitudes,
                onChange = { v -> update { it.copy(aptitudes = v) } },
                addLabel = "Adicionar aptidão",
                help = "Uma por nível (capítulo 8 do livro): reforço, barreiras, domínio, energia reversa...",
                emptyText = "Nenhuma aptidão.",
            )
        }
    }
}

// ---------------------------------------------------------------- Habilidades

@Composable
private fun FeaturesPage(stats: FmStats, update: FmUpdate, modifier: Modifier) {
    val sheet = stats.sheet
    TabColumn(modifier) {
        EntryListSection(
            title = "Habilidades de ${stats.specialization.name}",
            entries = sheet.specializationFeatures,
            onChange = { v -> update { it.copy(specializationFeatures = v) } },
            addLabel = "Adicionar habilidade",
            help = "Habilidades base da especialização e as que escolher ao subir de nível.",
            emptyText = "Nenhuma habilidade.",
        )
        EntryListSection(
            title = "Talentos",
            entries = sheet.talents,
            onChange = { v -> update { it.copy(talents = v) } },
            addLabel = "Adicionar talento",
            help = "A cada nível: uma habilidade de especialização ou um talento.",
            emptyText = "Nenhum talento.",
        )
        EntryListSection(
            title = "Votos de restrição",
            entries = sheet.vows,
            onChange = { v -> update { it.copy(vows = v) } },
            addLabel = "Adicionar voto",
            help = "Uma restrição autoimposta em troca de um benefício.",
            emptyText = "Nenhum voto.",
        )
    }
}

// ---------------------------------------------------------------- Inventário

@Composable
private fun InventoryPage(sheet: FmSheet, update: FmUpdate, modifier: Modifier) {
    TabColumn(modifier) {
        EntryListSection(
            title = "Itens",
            entries = sheet.inventory,
            onChange = { v -> update { it.copy(inventory = v) } },
            addLabel = "Adicionar item",
            amountLabel = "Qtd.",
            defaultAmount = 1,
            help = "Início: 2 itens de custo 1 (arma, escudo ou item especial), uniforme comum e 1 kit de ferramentas.",
            emptyText = "Inventário vazio.",
        )
    }
}

// ---------------------------------------------------------------- História

@Composable
private fun StoryPage(character: Character, onUpdate: (CharacterUpdate) -> Unit, update: FmUpdate, modifier: Modifier) {
    TabColumn(modifier) {
        SectionCard("Aspectos pessoais") {
            TextAreaField(character.personalityTraits, { v -> onUpdate { it.copy(personalityTraits = v) } }, "Traços de personalidade", minLines = 2)
            TextAreaField(character.ideals, { v -> onUpdate { it.copy(ideals = v) } }, "Ideais", minLines = 2)
            TextAreaField(character.bonds, { v -> onUpdate { it.copy(bonds = v) } }, "Ligações", minLines = 2)
            TextAreaField(character.flaws, { v -> onUpdate { it.copy(flaws = v) } }, "Complicações", minLines = 2)
            TextAreaField(character.fmSheet.innateDomain, { v -> update { it.copy(innateDomain = v) } }, "Domínio inato", minLines = 2)
            HelpText("Domínio inato: o \"espaço interior\" do personagem. Qual lugar define quem ele é?")
        }
        SectionCard("Aparência") {
            listOf(
                Triple("Idade", character.age) { c: Character, v: String -> c.copy(age = v) },
                Triple("Altura", character.height) { c: Character, v: String -> c.copy(height = v) },
                Triple("Peso", character.weight) { c: Character, v: String -> c.copy(weight = v) },
                Triple("Olhos", character.eyes) { c: Character, v: String -> c.copy(eyes = v) },
                Triple("Pele", character.skin) { c: Character, v: String -> c.copy(skin = v) },
                Triple("Cabelo", character.hair) { c: Character, v: String -> c.copy(hair = v) },
            ).chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { (label, value, set) ->
                        OutlinedTextField(
                            value = value,
                            onValueChange = { v -> onUpdate { set(it, v) } },
                            label = { Text(label) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        SectionCard("História") {
            TextAreaField(character.backstory, { v -> onUpdate { it.copy(backstory = v) } }, "História do personagem", minLines = 5)
            TextAreaField(character.allies, { v -> onUpdate { it.copy(allies = v) } }, "Aliados, escola e clã")
            TextAreaField(character.notes, { v -> onUpdate { it.copy(notes = v) } }, "Anotações da campanha", minLines = 4)
        }
    }
}
