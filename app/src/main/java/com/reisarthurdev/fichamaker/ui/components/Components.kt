package com.reisarthurdev.fichamaker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.ImageDecoder
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import com.reisarthurdev.fichamaker.data.storage.PhotoStorage
import java.io.File

/** Coluna rolável padrão de cada aba da ficha. */
@Composable
fun TabColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content,
    )
}

/** Cartão com título, no estilo de "bloco" de ficha. */
@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                action?.invoke()
            }
            content()
        }
    }
}

/** Número grande com legenda (CA, iniciativa, etc.). */
@Composable
fun StatTile(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Botões − valor + para números pequenos (nível, PV, quantidade). */
@Composable
fun Stepper(value: Int, onValueChange: (Int) -> Unit, range: IntRange, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(
            onClick = { onValueChange((value - 1).coerceIn(range)) },
            enabled = value > range.first,
        ) { Icon(Icons.Filled.Remove, contentDescription = "Diminuir") }
        Text(
            "$value",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 44.dp),
        )
        FilledTonalIconButton(
            onClick = { onValueChange((value + 1).coerceIn(range)) },
            enabled = value < range.last,
        ) { Icon(Icons.Filled.Add, contentDescription = "Aumentar") }
    }
}

/** Linha "rótulo ........ controle". */
@Composable
fun LabeledRow(label: String, modifier: Modifier = Modifier, trailing: @Composable () -> Unit) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        trailing()
    }
}

/**
 * Campo numérico. Guarda o texto digitado localmente para permitir apagar tudo e digitar de novo
 * sem o valor "pular" para 0 no meio da edição.
 */
@Composable
fun IntField(
    value: Int,
    onValueChange: (Int) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    range: IntRange = 0..9_999_999,
    supportingText: String? = null,
) {
    var text by remember { mutableStateOf(value.toString()) }
    LaunchedEffect(value) {
        if (text.toIntOrNull() != value) text = value.toString()
    }
    OutlinedTextField(
        value = text,
        onValueChange = { input ->
            val allowNegative = range.first < 0
            val filtered = input.filterIndexed { i, ch -> ch.isDigit() || (allowNegative && ch == '-' && i == 0) }.take(8)
            text = filtered
            filtered.toIntOrNull()?.let { onValueChange(it.coerceIn(range)) }
        },
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        supportingText = supportingText?.let { { Text(it) } },
        modifier = modifier,
    )
}

@Composable
fun TextAreaField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, minLines: Int = 3) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        minLines = minLines,
        modifier = modifier.fillMaxWidth(),
    )
}

/** Explicação curta exibida embaixo de um campo ou seção. */
@Composable
fun HelpText(text: String, modifier: Modifier = Modifier, textAlign: TextAlign? = null) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = textAlign,
        modifier = modifier,
    )
}

/**
 * Menu de seleção. Se [optionDescription] devolver texto, ele aparece embaixo do nome
 * de cada opção, para a pessoa entender o que está escolhendo antes de escolher.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> DropdownField(
    label: String,
    options: List<T>,
    selected: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    optionDescription: ((T) -> String?)? = null,
    enabled: Boolean = true,
    /** Opções visíveis mas travadas (ex.: subclasse antes do nível). */
    optionEnabled: ((T) -> Boolean)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { expanded = it && enabled },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = optionLabel(selected),
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        // Só a 1ª frase no menu: a descrição completa aparece embaixo do campo, se houver.
                        val description = optionDescription?.invoke(option)?.firstSentence()
                        if (description.isNullOrBlank()) {
                            Text(optionLabel(option))
                        } else {
                            Column(Modifier.padding(vertical = 6.dp)) {
                                Text(optionLabel(option))
                                HelpText(description)
                            }
                        }
                    },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                    enabled = optionEnabled?.invoke(option) ?: true,
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

/** Foto de perfil redonda de uma ficha deste aparelho; sem foto, mostra a inicial do nome. */
@Composable
fun Avatar(photoFile: String?, name: String, size: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    AvatarImage(
        model = photoFile?.let { File(PhotoStorage.photosDir(context), it) },
        name = name,
        size = size,
        modifier = modifier,
    )
}

/**
 * Versão genérica: [model] pode ser um arquivo ou os bytes da foto (fichas vindas da sala).
 * Sem foto, mostra a inicial do nome.
 */
@Composable
fun AvatarImage(model: Any?, name: String, size: Dp, modifier: Modifier = Modifier) {
    val sizePx = with(LocalDensity.current) { size.roundToPx() }
    val bitmap = rememberAvatarBitmap(model, sizePx)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        when {
            bitmap != null -> Image(
                bitmap = bitmap,
                contentDescription = "Foto de $name",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Tem foto mas ainda está carregando: fica só o fundo, sem piscar a inicial.
            model != null -> Unit
            else -> Text(
                text = name.trim().firstOrNull()?.uppercase() ?: "?",
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

/**
 * Carrega a foto fora da thread principal, já reduzida ao tamanho em que aparece, e guarda
 * em memória: rolar a lista de fichas não decodifica a mesma foto de novo.
 * Substitui a biblioteca Coil, que trazia OkHttp junto só para ler arquivos locais.
 */
@Composable
private fun rememberAvatarBitmap(model: Any?, sizePx: Int): ImageBitmap? {
    // Calculada uma vez por foto: o hash dos bytes da sala não roda a cada recomposição.
    val key = remember(model, sizePx) {
        when (model) {
            // A data de modificação entra na chave: foto trocada com o mesmo nome não fica velha.
            is File -> "${model.path}:${model.lastModified()}:$sizePx"
            is ByteArray -> "${model.contentHashCode()}:${model.size}:$sizePx"
            else -> null
        }
    }
    val bitmap by produceState(initialValue = key?.let(AvatarCache::get), key) {
        if (value == null && key != null) {
            value = withContext(Dispatchers.IO) { AvatarCache.decode(model, sizePx) }?.also { AvatarCache.put(key, it) }
        }
    }
    return bitmap
}

private object AvatarCache {
    /** Até 8 MB de fotos decodificadas; as menos usadas saem primeiro. */
    private val cache = object : LruCache<String, ImageBitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun put(key: String, bitmap: ImageBitmap) {
        cache.put(key, bitmap)
    }

    /** Decodifica reduzindo até o lado menor caber em [sizePx] (o corte é circular, então basta ele). */
    fun decode(model: Any?, sizePx: Int): ImageBitmap? = runCatching {
        val source = when (model) {
            is File -> ImageDecoder.createSource(model)
            is ByteArray -> ImageDecoder.createSource(ByteBuffer.wrap(model))
            else -> return null
        }
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val shortest = minOf(info.size.width, info.size.height)
            if (shortest > sizePx) {
                val scale = sizePx.toFloat() / shortest
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1),
                )
            }
        }.asImageBitmap()
    }.getOrNull()
}

/** Primeira frase do texto ("Bardo inspira aliados. Usa música..." → "Bardo inspira aliados."). */
fun String.firstSentence(): String {
    val end = Regex("""[.!?](\s+)(?=[A-ZÁÉÍÓÚÂÊÔÃÕÇ])""").find(this)?.range?.first ?: return this
    return substring(0, end + 1)
}
