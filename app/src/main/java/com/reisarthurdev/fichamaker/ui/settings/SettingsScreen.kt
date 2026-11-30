package com.reisarthurdev.fichamaker.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.reisarthurdev.fichamaker.FichaApp
import com.reisarthurdev.fichamaker.data.storage.ThemeMode
import com.reisarthurdev.fichamaker.ui.components.LabeledRow
import com.reisarthurdev.fichamaker.ui.components.SectionCard
import com.reisarthurdev.fichamaker.ui.components.TabColumn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class SettingsViewModel(private val app: FichaApp) : ViewModel() {
    val settings = app.settings
    val characters = app.repository.characters

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    /** Grava o backup com todas as fichas no arquivo escolhido. */
    fun exportAll(uri: Uri) = viewModelScope.launch {
        val list = characters.value.orEmpty()
        val result = runCatching {
            withContext(Dispatchers.IO) {
                app.contentResolver.openOutputStream(uri, "wt")?.use { it.write(app.transfer.exportAll(list).toByteArray()) }
                    ?: error("Não foi possível criar o arquivo")
            }
        }
        _messages.send(
            if (result.isSuccess) "${list.size} ficha(s) exportada(s)" else "Não foi possível exportar as fichas",
        )
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { SettingsViewModel(this[APPLICATION_KEY] as FichaApp) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val theme by viewModel.settings.theme.collectAsStateWithLifecycle()
    val characters by viewModel.characters.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.exportAll(uri)
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }

    // Vários componentes do Material 3 (barra do topo, botões segmentados, chave) animam a própria
    // cor; numa troca de tema eles chegariam atrasados. Recriar o conteúdo quando o tema muda faz
    // tudo já nascer com as cores novas, no mesmo quadro.
    key(theme) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Configurações") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                        }
                    },
                )
            },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            TabColumn(Modifier.padding(padding)) {
                SectionCard("Aparência") {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = theme.mode == mode,
                                onClick = { viewModel.settings.setThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
                            ) { Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                    }
                    if (viewModel.settings.supportsDynamicColor) {
                        LabeledRow("Cores dinâmicas (Material You)") {
                            Switch(
                                checked = theme.dynamicColor,
                                onCheckedChange = viewModel.settings::setDynamicColor,
                            )
                        }
                    }
                }

                SectionCard("Dados") {
                    val count = characters.orEmpty().size
                    ListItem(
                        headlineContent = { Text("Exportar todas as fichas") },
                        supportingContent = if (count == 0) ({ Text("Nenhuma ficha para exportar") }) else null,
                        leadingContent = { Icon(Icons.Filled.FileDownload, contentDescription = null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable(enabled = count > 0) {
                            exportLauncher.launch("fichamaker-backup-${LocalDate.now()}.json")
                        },
                    )
                }
            }
        }
    }
}
