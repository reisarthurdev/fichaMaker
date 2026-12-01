package com.reisarthurdev.fichamaker.ui.list

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.reisarthurdev.fichamaker.data.model.Character
import com.reisarthurdev.fichamaker.data.rules.summary
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.Pets
import com.reisarthurdev.fichamaker.data.model.SheetType
import com.reisarthurdev.fichamaker.ui.components.Avatar
import com.reisarthurdev.fichamaker.ui.components.CollapsingTitleTopBar
import com.reisarthurdev.fichamaker.ui.components.ExpandableFab
import com.reisarthurdev.fichamaker.ui.components.FabMenuItem
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.LifecycleStartEffect
import com.reisarthurdev.fichamaker.data.room.DiscoveredRoom
import com.reisarthurdev.fichamaker.data.room.nearbyPermissions
import com.reisarthurdev.fichamaker.data.room.RoomState
import com.reisarthurdev.fichamaker.ui.room.rememberRoomManager
import com.reisarthurdev.fichamaker.ui.room.statusText
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterListScreen(
    onCreate: (SheetType) -> Unit,
    onOpen: (String) -> Unit,
    onOpenRoom: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: CharacterListViewModel = viewModel(factory = CharacterListViewModel.Factory),
) {
    val characters by viewModel.characters.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var pendingDelete by remember { mutableStateOf<Character?>(null) }
    var pendingSave by remember { mutableStateOf<Character?>(null) }
    var fabExpanded by rememberSaveable { mutableStateOf(false) }
    var showCreateRoom by remember { mutableStateOf(false) }
    var choosingSheetType by remember { mutableStateOf(false) }
    var joiningRoom by remember { mutableStateOf<DiscoveredRoom?>(null) }
    var askingAddress by remember { mutableStateOf(false) }
    var joiningAddress by remember { mutableStateOf<String?>(null) }

    val rooms = rememberRoomManager()
    val session by rooms.session.collectAsStateWithLifecycle()
    val discovered by rooms.discoveredRooms.collectAsStateWithLifecycle()
    // A sala em que já estamos aparece como banner, não na lista de salas para entrar.
    val joinableRooms = discovered.filterNot { it.id == session?.roomId }

    // Procura salas só enquanto a tela inicial está visível.
    // "Dispositivos próximos": sem ela a sala só funciona pelo Wi-Fi. Pede uma vez por abertura do app.
    val nearbyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        rooms.retryNearbyDiscovery()
    }
    LaunchedEffect(Unit) {
        if (!rooms.nearbyAllowed && !rooms.nearbyPermissionAsked) {
            rooms.nearbyPermissionAsked = true
            nearbyPermission.launch(nearbyPermissions())
        }
    }
    LifecycleStartEffect(rooms) {
        rooms.startDiscovery()
        onStopOrDispose { rooms.stopDiscovery() }
    }
    // Barra grande: "Fichas" começa grande embaixo do ☰ e sobe para o lado dele ao rolar.
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }

    // Seletor de arquivos do sistema. "*/*" porque muitos apps mandam .json como tipo genérico;
    // o conteúdo é validado na importação.
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.import(uri)
    }
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val character = pendingSave
        if (uri != null && character != null) viewModel.exportTo(uri, character)
        pendingSave = null
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbar.showSnackbar(it) }
    }
    BackHandler(enabled = fabExpanded) { fabExpanded = false }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawer(
                onFichas = { scope.launch { drawerState.close() } },
                onSettings = {
                    // Navega na hora; o menu fecha ao mesmo tempo, sem a tela esperar a animação dele.
                    onOpenSettings()
                    scope.launch { drawerState.close() }
                },
            )
        },
    ) {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                CollapsingTitleTopBar(
                    title = "Fichas",
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Filled.Menu, contentDescription = "Menu")
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
            },
            floatingActionButton = {
                ExpandableFab(
                    expanded = fabExpanded,
                    onExpandedChange = { fabExpanded = it },
                    items = listOf(
                        FabMenuItem("Entrar por IP", Icons.Filled.Lan) { askingAddress = true },
                        FabMenuItem("Criar sala", Icons.Filled.Groups) { showCreateRoom = true },
                        FabMenuItem("Importar ficha", Icons.Filled.FileOpen) { importLauncher.launch(arrayOf("*/*")) },
                        FabMenuItem("Criar ficha", Icons.Filled.PersonAdd) { choosingSheetType = true },
                    ),
                )
            },
            snackbarHost = { SnackbarHost(snackbar) },
        ) { padding ->
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val list = characters
                val screenHeight = maxHeight
                // O Android só "estica" quando a lista consegue rolar. Com poucas fichas ela cabe na tela,
                // então o conteúdo tem sempre pelo menos 1 dp a mais que a tela: a esticada aparece sempre,
                // e a barra grande também recolhe ao arrastar.
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = screenHeight + 1.dp)
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = padding.calculateTopPadding() + 8.dp,
                                bottom = padding.calculateBottomPadding() + 96.dp, // espaço para o FAB não cobrir o último card
                            ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        session?.let { current -> SessionBanner(current, onOpenRoom) }
                        joinableRooms.forEach { room ->
                            key("room-" + room.id) { RoomCard(room) { joiningRoom = room } }
                        }
                        when {
                            list == null -> Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) {
                                CircularProgressIndicator()
                            }
                            list.isEmpty() -> EmptyState(Modifier.height(screenHeight * 0.6f).fillMaxWidth())
                            else -> list.forEach { character ->
                                key(character.id) {
                                    CharacterCard(
                                        character = character,
                                        onClick = { onOpen(character.id) },
                                        onShare = {
                                            scope.launch { shareFile(context, viewModel.exportToCache(character), character.name) }
                                        },
                                        onSaveFile = {
                                            pendingSave = character
                                            saveLauncher.launch(CharacterListViewModel.exportFileName(character))
                                        },
                                        onDelete = { pendingDelete = character },
                                    )
                                }
                            }
                        }
                    }
                }

                // Véu atrás do menu do FAB: escurece a lista e fecha o menu ao tocar fora.
                AnimatedVisibility(visible = fabExpanded, enter = fadeIn(), exit = fadeOut()) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { fabExpanded = false },
                    )
                }
            }
        }
    }

    if (choosingSheetType) {
        SheetTypeDialog(
            onDismiss = { choosingSheetType = false },
            onPick = { type ->
                choosingSheetType = false
                onCreate(type)
            },
        )
    }

    if (showCreateRoom) {
        CreateRoomDialog(
            initialName = rooms.lastMasterName,
            onDismiss = { showCreateRoom = false },
            onCreate = { name ->
                showCreateRoom = false
                scope.launch {
                    rooms.host(name)
                        .onSuccess { onOpenRoom() }
                        .onFailure { snackbar.showSnackbar("Não foi possível criar a sala. Verifique o Wi-Fi.") }
                }
            },
        )
    }

    if (askingAddress) {
        JoinByAddressDialog(
            onDismiss = { askingAddress = false },
            onConfirm = { address ->
                askingAddress = false
                joiningAddress = address
            },
        )
    }

    joiningAddress?.let { address ->
        PickCharacterDialog(
            title = "Entrar em $address",
            characters = characters.orEmpty(),
            onDismiss = { joiningAddress = null },
            onPick = { character ->
                joiningAddress = null
                scope.launch {
                    rooms.joinByAddress(address, character.id)
                    onOpenRoom()
                }
            },
        )
    }

    joiningRoom?.let { room ->
        PickCharacterDialog(
            title = "Entrar em ${room.name}",
            characters = characters.orEmpty(),
            onDismiss = { joiningRoom = null },
            onPick = { character ->
                joiningRoom = null
                scope.launch {
                    rooms.join(room, character.id)
                    onOpenRoom()
                }
            },
        )
    }

    pendingDelete?.let { character ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text("Excluir ficha?") },
            text = { Text("\"${character.name}\" será apagada deste aparelho, junto com a foto. Não dá pra desfazer.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(character)
                    pendingDelete = null
                }) { Text("Excluir") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") } },
        )
    }
}

/** Abre o "Compartilhar" do Android com o .json (WhatsApp, Drive, e-mail...). */
private fun shareFile(context: Context, file: File, characterName: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Ficha de $characterName")
        clipData = ClipData.newRawUri(file.name, uri) // garante a permissão de leitura também no seletor
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, "Compartilhar ficha"))
}

@Composable
private fun EmptyState(modifier: Modifier) {
    Column(
        modifier.padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Outlined.AutoStories,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(16.dp))
        Text("Nenhuma ficha ainda", style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun CharacterCard(
    character: Character,
    onClick: () -> Unit,
    onShare: () -> Unit,
    onSaveFile: () -> Unit,
    onDelete: () -> Unit,
) {
    val summary = remember(character) { character.summary() }
    var menuOpen by remember { mutableStateOf(false) }

    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(character.photoFile, character.name, 64.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    character.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    summary.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                summary.detail?.let { detail ->
                    Text(
                        detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatPill(Icons.Filled.Favorite, "${summary.currentHp}/${summary.maxHp}")
                    StatPill(Icons.Filled.Shield, "${summary.defenseLabel} ${summary.defenseValue}")
                }
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Mais opções")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    CardMenuItem("Compartilhar (.json)", Icons.Filled.Share) { menuOpen = false; onShare() }
                    CardMenuItem("Salvar arquivo (.json)", Icons.Filled.FileDownload) { menuOpen = false; onSaveFile() }
                    HorizontalDivider()
                    CardMenuItem("Excluir", Icons.Filled.Delete) { menuOpen = false; onDelete() }
                }
            }
        }
        LinearProgressIndicator(
            progress = { summary.hpFraction },
            modifier = Modifier.fillMaxWidth().height(4.dp),
        )
    }
}

@Composable
private fun CardMenuItem(label: String, icon: ImageVector, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick,
    )
}

@Composable
private fun StatPill(icon: ImageVector, text: String) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(text, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Banner da sala em que este aparelho está; toque para abrir. */
@Composable
private fun SessionBanner(state: RoomState, onOpen: () -> Unit) {
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Groups, contentDescription = null)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (state.isHost) "Sua sala está aberta" else "Você está em ${state.roomName}",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(state.statusText(), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Sala encontrada na rede local. */
@Composable
private fun RoomCard(room: DiscoveredRoom, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            // Ícone mostra por onde a sala foi achada: Wi-Fi ou só por perto (Bluetooth).
            val onlyNearby = room.host.isBlank()
            Icon(
                if (onlyNearby) Icons.Filled.Bluetooth else Icons.Filled.Wifi,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(room.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (onlyNearby) "Por perto • toque para entrar" else "Na sua rede • toque para entrar",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = "Entrar")
        }
    }
}

@Composable
private fun CreateRoomDialog(initialName: String, onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Groups, contentDescription = null) },
        title = { Text("Criar sala") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Os jogadores no mesmo Wi-Fi vão ver a sala no topo da tela inicial e entrar com uma ficha.")
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text("Seu nome (mestre)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(name.trim()) }, enabled = name.isNotBlank()) { Text("Criar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** "Criar ficha": escolhe o sistema antes de abrir o modelo vazio. */
@Composable
private fun SheetTypeDialog(onDismiss: () -> Unit, onPick: (SheetType) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.PersonAdd, contentDescription = null) },
        title = { Text("Tipo de ficha") },
        text = {
            Column {
                SheetType.entries.forEach { type ->
                    ListItem(
                        headlineContent = { Text(type.label) },
                        supportingContent = { Text(type.description) },
                        leadingContent = { Icon(type.icon, contentDescription = null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onPick(type) },
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Ícone de cada tipo de ficha. */
private val SheetType.icon: ImageVector
    get() = when (this) {
        SheetType.DND -> Icons.Filled.Shield
        SheetType.MONSTER -> Icons.Filled.Pets
        SheetType.FM -> Icons.Filled.Whatshot
    }

/** Escolha da ficha com que o jogador entra na sala. */
@Composable
private fun PickCharacterDialog(
    title: String,
    characters: List<Character>,
    onDismiss: () -> Unit,
    onPick: (Character) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            if (characters.isEmpty()) {
                Text("Crie uma ficha antes de entrar na sala.")
            } else {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "Escolha a ficha. O mestre e os outros jogadores vão vê-la, atualizada em tempo real.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(8.dp))
                    characters.forEach { character ->
                        val summary = remember(character) { character.summary() }
                        ListItem(
                            headlineContent = { Text(character.name) },
                            supportingContent = { Text(summary.subtitle) },
                            leadingContent = { Avatar(character.photoFile, character.name, 40.dp) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { onPick(character) },
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/**
 * Menu lateral: 80% da largura da tela (com teto de 360 dp em telas grandes), deixando uma
 * faixa da lista visível à direita, como no app mirr.
 */
@Composable
private fun AppDrawer(onFichas: () -> Unit, onSettings: () -> Unit) {
    val width = (LocalConfiguration.current.screenWidthDp * 0.8f).dp.coerceAtMost(360.dp)
    ModalDrawerSheet(Modifier.width(width)) {
        Text(
            "fichamaker",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(start = 28.dp, top = 24.dp, bottom = 20.dp),
        )
        NavigationDrawerItem(
            label = { Text("Fichas") },
            icon = { Icon(Icons.Filled.Home, contentDescription = null) },
            selected = true,
            onClick = onFichas,
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
        )
        NavigationDrawerItem(
            label = { Text("Configurações") },
            icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
            selected = false,
            onClick = onSettings,
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
        )
    }
}

/**
 * Entrada manual na sala: para redes em que ela não aparece sozinha. O IP aparece no topo
 * da tela da sala, no celular do mestre.
 */
@Composable
private fun JoinByAddressDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var address by remember { mutableStateOf("") }
    // Aceita "192.168.0.12" ou "192.168.0.12:porta".
    val valid = Regex("""^\d{1,3}(\.\d{1,3}){3}(:\d{1,5})?$""").matches(address.trim())
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Lan, contentDescription = null) },
        title = { Text("Entrar por IP") },
        text = {
            OutlinedTextField(
                value = address,
                onValueChange = { address = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ':' }.take(21) },
                label = { Text("IP do mestre") },
                placeholder = { Text("192.168.0.12") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(address.trim()) }, enabled = valid) { Text("Continuar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
