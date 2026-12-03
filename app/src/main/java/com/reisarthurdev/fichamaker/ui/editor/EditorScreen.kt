package com.reisarthurdev.fichamaker.ui.editor

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.model.SheetType
import com.reisarthurdev.fichamaker.data.rules.CharacterStats
import com.reisarthurdev.fichamaker.ui.editor.brutal.BrutalPage
import com.reisarthurdev.fichamaker.ui.editor.fm.FmPage
import com.reisarthurdev.fichamaker.ui.editor.monster.MonsterPage
import kotlinx.coroutines.launch

/** Uma aba do editor. Cada tipo de ficha tem sua lista; a 1ª é sempre a do nome. */
private data class EditorPage(val label: String, val icon: ImageVector)

private val dndPages = listOf(
    EditorPage("Básico", Icons.Filled.Person),
    EditorPage("Atributos", Icons.Outlined.FitnessCenter),
    EditorPage("Combate", Icons.Filled.Shield),
    EditorPage("Inventário", Icons.Filled.Backpack),
    EditorPage("Magias", Icons.Filled.AutoAwesome),
    EditorPage("História", Icons.Outlined.AutoStories),
)

private val monsterPages = listOf(
    EditorPage("Básico", Icons.Filled.Pets),
    EditorPage("Atributos", Icons.Outlined.FitnessCenter),
    EditorPage("Combate", Icons.Filled.Shield),
    EditorPage("Ações", Icons.Filled.Bolt),
    EditorPage("Notas", Icons.Outlined.AutoStories),
)

private val fmPages = listOf(
    EditorPage("Básico", Icons.Filled.Person),
    EditorPage("Atributos", Icons.Outlined.FitnessCenter),
    EditorPage("Combate", Icons.Filled.Shield),
    EditorPage("Técnica", Icons.Filled.Whatshot),
    EditorPage("Habilidades", Icons.Filled.Star),
    EditorPage("Inventário", Icons.Filled.Backpack),
    EditorPage("História", Icons.Outlined.AutoStories),
)

private val brutalPages = listOf(
    EditorPage("Básico", Icons.Filled.Person),
    EditorPage("Sobrevivência", Icons.Filled.Casino),
    EditorPage("Habilidades", Icons.Filled.Star),
    EditorPage("Apegos", Icons.Filled.Favorite),
)

private fun pagesFor(type: SheetType) = when (type) {
    SheetType.DND -> dndPages
    SheetType.MONSTER -> monsterPages
    SheetType.FM -> fmPages
    SheetType.BRUTAL -> brutalPages
}

/** Aba do nome: é para onde o aviso "Ficha sem nome" leva. */
private const val NAME_PAGE = 0

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    onClose: () -> Unit,
    viewModel: EditorViewModel = viewModel(factory = EditorViewModel.Factory),
) {
    val character by viewModel.draft.collectAsStateWithLifecycle()
    // O tipo não muda depois de criada a ficha, então as abas também não.
    val pages = pagesFor(character.sheetType)
    // Pager guarda a aba atual (sobrevive a rotação) e permite trocar de aba arrastando o dedo.
    val pagerState = rememberPagerState(pageCount = { pages.size })
    var showDiscardDialog by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.setPhoto(context, uri)
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }

    // Sair: grava o que faltar. Ficha sem nome não pode ser salva, então pergunta antes de descartar.
    val requestClose: () -> Unit = {
        scope.launch {
            when {
                viewModel.flush() -> onClose()
                viewModel.hasUnsavedChanges() -> {
                    nameError = true
                    showDiscardDialog = true
                }
                else -> onClose()
            }
        }
    }

    BackHandler(onBack = requestClose)

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                if (viewModel.isNew && character.name.isBlank()) "Nova ficha" else character.name.ifBlank { "Ficha" },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            // Salva sozinho; só avisa quando não dá para salvar (sem nome).
                            if (character.name.isBlank()) {
                                Text(
                                    "Dê um nome para salvar",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = requestClose) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                        }
                    },
                )
                ScrollableTabRow(selectedTabIndex = pagerState.currentPage, edgePadding = 8.dp) {
                    pages.forEachIndexed { index, t ->
                        Tab(
                            selected = pagerState.currentPage == index,
                            onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                            text = { Text(t.label) },
                            icon = { Icon(t.icon, contentDescription = null) },
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val onUpdate = viewModel::update
        val modifier = Modifier.fillMaxSize()
        // Arrastar para os lados troca de aba; tocar numa aba anima até ela.
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding(),
        ) { page ->
            val identity = SheetIdentity(
                nameError = nameError,
                onPickPhoto = {
                    pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onRemovePhoto = viewModel::removePhoto,
            )
            when (character.sheetType) {
                SheetType.DND -> DndPage(page, character, viewModel, identity, modifier)
                SheetType.MONSTER -> MonsterPage(page, character, onUpdate, identity, modifier)
                SheetType.FM -> FmPage(page, character, onUpdate, identity, modifier)
                SheetType.BRUTAL -> BrutalPage(page, character, onUpdate, identity, modifier)
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Ficha sem nome") },
            text = { Text("A ficha só é salva quando tem nome. Se sair agora, o que não foi salvo será perdido.") },
            // "Cancelar" (ficar na ficha) é o botão de destaque: é a opção segura.
            confirmButton = {
                Button(onClick = {
                    showDiscardDialog = false
                    scope.launch { pagerState.animateScrollToPage(NAME_PAGE) }
                }) { Text("Cancelar") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onClose()
                }) { Text("Descartar") }
            },
        )
    }
}

/** Páginas da ficha de D&D, na ordem de [dndPages]. */
@Composable
private fun DndPage(page: Int, character: Character, viewModel: EditorViewModel, identity: SheetIdentity, modifier: Modifier) {
    val stats = remember(character) { CharacterStats(character) }
    val onUpdate = viewModel::update
    when (page) {
        0 -> BasicsTab(
            character = character,
            stats = stats,
            onUpdate = onUpdate,
            nameError = identity.nameError,
            onPickPhoto = identity.onPickPhoto,
            onRemovePhoto = identity.onRemovePhoto,
            modifier = modifier,
        )
        1 -> AbilitiesTab(character, stats, onUpdate, modifier)
        2 -> CombatTab(character, stats, onUpdate, onLongRest = viewModel::longRest, modifier = modifier)
        3 -> InventoryTab(
            character = character,
            stats = stats,
            onUpdate = onUpdate,
            onAddItem = { viewModel.addItem(it) },
            onAddStartingEquipment = viewModel::addStartingEquipment,
            modifier = modifier,
        )
        4 -> SpellsTab(character, stats, onUpdate, modifier)
        else -> StoryTab(character, onUpdate, modifier)
    }
}
