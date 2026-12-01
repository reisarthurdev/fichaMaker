package com.reisarthurdev.fichamaker.ui.room

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reisarthurdev.fichamaker.FichaApp
import com.reisarthurdev.fichamaker.data.room.RoomManager
import com.reisarthurdev.fichamaker.data.room.RoomMember
import com.reisarthurdev.fichamaker.data.room.RoomState
import com.reisarthurdev.fichamaker.data.room.RoomStatus
import com.reisarthurdev.fichamaker.data.rules.summary
import com.reisarthurdev.fichamaker.ui.components.AvatarImage
import kotlinx.coroutines.launch

@Composable
fun rememberRoomManager(): RoomManager {
    val context = LocalContext.current
    return remember { (context.applicationContext as FichaApp).rooms }
}

fun RoomState.statusText(): String = when {
    // O IP fica à vista para quem não vê a sala aparecer sozinha poder entrar digitando.
    isHost -> (hostAddresses.firstOrNull()?.let { "IP $it • " } ?: "Sem Wi-Fi • ") +
        (if (nearbyActive) "Bluetooth • " else "") + "${members.count { it.online }} online"
    status == RoomStatus.CONNECTING -> "Conectando…"
    status == RoomStatus.RECONNECTING -> problem ?: "Conexão perdida, tentando de novo…"
    status == RoomStatus.CLOSED -> "Sala fechada pelo mestre"
    viaNearby -> "Conectado direto (Bluetooth/Wi-Fi Direct)"
    else -> "Conectado"
}

/** Tela da sala: lista de jogadores com resumo da ficha, atualizada em tempo real. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomScreen(onBack: () -> Unit, onOpenMember: (String) -> Unit) {
    val rooms = rememberRoomManager()
    val state by rooms.session.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var confirmLeave by remember { mutableStateOf(false) }

    // Saiu da sala (por aqui ou por outra tela): volta para o início.
    LaunchedEffect(state == null) { if (state == null) onBack() }
    val room = state ?: return

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(room.roomName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            room.statusText(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (room.status == RoomStatus.CONNECTED) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar (continua na sala)")
                    }
                },
                actions = {
                    // Botão preenchido (fundo claro no tema escuro) para destacar a saída.
                    Button(onClick = { confirmLeave = true }, modifier = Modifier.padding(end = 8.dp)) {
                        Text(if (room.isHost) "Fechar sala" else "Sair")
                    }
                },
            )
        },
    ) { padding ->
        when {
            room.status == RoomStatus.CLOSED -> CenteredMessage(
                modifier = Modifier.padding(padding),
                title = "O mestre fechou a sala",
                body = "As fichas continuam salvas no seu aparelho.",
                action = "Voltar ao início",
                onAction = { scope.launch { rooms.leave() } },
            )
            room.members.isEmpty() -> CenteredMessage(
                modifier = Modifier.padding(padding),
                title = if (room.isHost) "Aguardando jogadores..." else "Carregando a sala...",
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(room.members.sortedBy { it.character.name.lowercase() }, key = { it.playerId }) { member ->
                    MemberCard(
                        member = member,
                        isYou = member.playerId == room.ownPlayerId,
                        onClick = { onOpenMember(member.playerId) },
                    )
                }
            }
        }
    }

    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(if (room.isHost) "Fechar a sala?" else "Sair da sala?") },
            text = {
                Text(
                    if (room.isHost) {
                        "Todos os jogadores serão desconectados."
                    } else {
                        "O mestre deixa de ver sua ficha. Ela continua salva no seu aparelho."
                    },
                )
            },
            confirmButton = {
                Button(onClick = { confirmLeave = false }) { Text("Cancelar") }
            },
            dismissButton = {
                TextButton(onClick = {
                    confirmLeave = false
                    scope.launch { rooms.leave() }
                }) { Text(if (room.isHost) "Fechar" else "Sair") }
            },
        )
    }
}

@Composable
private fun MemberCard(member: RoomMember, isYou: Boolean, onClick: () -> Unit) {
    val summary = remember(member.character) { member.character.summary() }
    ElevatedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                AvatarImage(member.photo, member.character.name, 56.dp)
                OnlineDot(member.online, Modifier.align(Alignment.BottomEnd))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    member.character.name + if (isYou) " (você)" else "",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    summary.subtitle +
                        member.character.playerName.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Favorite, contentDescription = "PV", modifier = Modifier.size(14.dp))
                    Text("${summary.currentHp}/${summary.maxHp}", style = MaterialTheme.typography.labelLarge)
                    Icon(Icons.Filled.Shield, contentDescription = summary.defenseLabel, modifier = Modifier.size(14.dp))
                    Text("${summary.defenseValue}", style = MaterialTheme.typography.labelLarge)
                    if (!member.online) {
                        Text("offline", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                    }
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
private fun OnlineDot(online: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(14.dp)
            .background(MaterialTheme.colorScheme.surface, CircleShape)
            .padding(2.dp)
            .background(if (online) Color(0xFF3DDC84) else MaterialTheme.colorScheme.outline, CircleShape),
    )
}

@Composable
private fun CenteredMessage(
    modifier: Modifier,
    title: String,
    body: String? = null,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        if (body != null) {
            Spacer(Modifier.height(8.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        if (action != null) {
            Spacer(Modifier.height(24.dp))
            Button(onClick = onAction) { Text(action) }
        }
    }
}

/** Ficha de um participante, só leitura, atualizando ao vivo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberSheetScreen(playerId: String, onBack: () -> Unit) {
    val rooms = rememberRoomManager()
    val state by rooms.session.collectAsStateWithLifecycle()
    val member = state?.members?.firstOrNull { it.playerId == playerId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(member?.character?.name ?: "Ficha", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            when {
                                member == null -> "Saiu da sala"
                                member.online -> "Ao vivo"
                                else -> "Offline: última versão recebida"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
            )
        },
    ) { padding ->
        if (member == null) {
            CenteredMessage(Modifier.padding(padding), "Ficha indisponível", "Este jogador saiu da sala.")
        } else {
            SheetViewer(member.character, member.photo, Modifier.padding(padding))
        }
    }
}
