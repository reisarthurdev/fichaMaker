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
import com.reisarthurdev.fichamaker.data.rules.CharacterStats
import kotlinx.coroutines.launch

private enum class EditorTab(val label: String, val icon: ImageVector) {
    BASICS("Básico", Icons.Filled.Person),
    ABILITIES("Atributos", Icons.Outlined.FitnessCenter),
    COMBAT("Combate", Icons.Filled.Shield),
    INVENTORY("Inventário", Icons.Filled.Backpack),
    SPELLS("Magias", Icons.Filled.AutoAwesome),
    STORY("História", Icons.Outlined.AutoStories),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    onClose: () -> Unit,
    viewModel: EditorViewModel = viewModel(factory = EditorViewModel.Factory),
) {
    val character by viewModel.draft.collectAsStateWithLifecycle()
    val stats = remember(character) { CharacterStats(character) }
    // Pager guarda a aba atual (sobrevive a rotação) e permite trocar de aba arrastando o dedo.
    val pagerState = rememberPagerState(pageCount = { EditorTab.entries.size })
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
                            // Sem botão Salvar: este texto avisa o que está acontecendo.
                            Text(
                                if (character.name.isBlank()) "Dê um nome para salvar" else "Salvo automaticamente",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (character.name.isBlank()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = requestClose) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                        }
                    },
                )
                ScrollableTabRow(selectedTabIndex = pagerState.currentPage, edgePadding = 8.dp) {
                    EditorTab.entries.forEach { t ->
                        Tab(
                            selected = pagerState.currentPage == t.ordinal,
                            onClick = { scope.launch { pagerState.animateScrollToPage(t.ordinal) } },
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
            when (EditorTab.entries[page]) {
                EditorTab.BASICS -> BasicsTab(
                    character = character,
                    stats = stats,
                    onUpdate = onUpdate,
                    nameError = nameError,
                    onPickPhoto = {
                        pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onRemovePhoto = viewModel::removePhoto,
                    modifier = modifier,
                )
                EditorTab.ABILITIES -> AbilitiesTab(character, stats, onUpdate, modifier)
                EditorTab.COMBAT -> CombatTab(character, stats, onUpdate, onLongRest = viewModel::longRest, modifier = modifier)
                EditorTab.INVENTORY -> InventoryTab(
                    character = character,
                    stats = stats,
                    onUpdate = onUpdate,
                    onAddItem = { viewModel.addItem(it) },
                    onAddStartingEquipment = viewModel::addStartingEquipment,
                    modifier = modifier,
                )
                EditorTab.SPELLS -> SpellsTab(character, stats, onUpdate, modifier)
                EditorTab.STORY -> StoryTab(character, onUpdate, modifier)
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
                    scope.launch { pagerState.animateScrollToPage(EditorTab.BASICS.ordinal) }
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
