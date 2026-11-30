package com.reisarthurdev.fichamaker.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.reisarthurdev.fichamaker.FichaApp
import com.reisarthurdev.fichamaker.data.storage.ThemeMode
import com.reisarthurdev.fichamaker.ui.components.AnimatedSegmentedSelector
import com.reisarthurdev.fichamaker.ui.components.HelpText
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

    // Nesta tela nada anima COR: a barra é própria (a do Material anima a cor de fundo) e o seletor
    // de tema anima só a posição da seleção. Assim, ao trocar o tema, tudo muda no mesmo quadro.
    Scaffold(
        topBar = { SimpleTopBar("Configurações", onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        TabColumn(Modifier.padding(padding)) {
            SectionCard("Aparência") {
                AnimatedSegmentedSelector(
                    options = ThemeMode.entries,
                    selected = theme.mode,
                    label = { it.label },
                    onSelect = viewModel.settings::setThemeMode,
                )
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
                Button(
                    onClick = { exportLauncher.launch("fichamaker-backup-${LocalDate.now()}.json") },
                    enabled = count > 0,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Exportar todas as fichas", Modifier.padding(start = 8.dp))
                }
                if (count == 0) HelpText("Nenhuma ficha para exportar.")
            }
        }
    }
}

/** Barra simples (sem animação de cor), com voltar e título. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleTopBar(title: String, onBack: () -> Unit) {
    Row(
        Modifier
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(TopAppBarDefaults.windowInsets)
            .fillMaxWidth()
            .height(64.dp)
            .padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
        }
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 12.dp))
    }
}
