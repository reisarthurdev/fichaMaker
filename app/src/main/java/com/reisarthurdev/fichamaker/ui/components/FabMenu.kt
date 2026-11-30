package com.reisarthurdev.fichamaker.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

data class FabMenuItem(val label: String, val icon: ImageVector, val onClick: () -> Unit)

/**
 * FAB que abre um menu, no estilo do Material 3: ao tocar, o "+" gira até virar "×",
 * o quadrado de cantos arredondados vira círculo, e as opções surgem empilhadas acima dele.
 */
@Composable
fun ExpandableFab(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    items: List<FabMenuItem>,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    // Mola com um leve quique: o mesmo "feel" dos componentes expressivos do M3.
    val bouncy = spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
    val corner by animateDpAsState(
        targetValue = if (expanded) 28.dp else 16.dp, // 28dp num FAB de 56dp = círculo
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "fabCorner",
    )
    val rotation by animateFloatAsState(if (expanded) 135f else 0f, bouncy, label = "fabRotation") // + girado 135° = ×
    // Anima só o "quanto está aberto" (0..1) e mistura as cores do tema atual. Assim, ao trocar
    // o tema, o FAB muda junto com o resto da tela, sem uma transição de cor atrasada.
    val openFraction by animateFloatAsState(if (expanded) 1f else 0f, tween(200), label = "fabOpen")
    val container = lerp(colors.primaryContainer, colors.primary, openFraction)
    val content = lerp(colors.onPrimaryContainer, colors.onPrimary, openFraction)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items.forEachIndexed { index, item ->
            // O item mais perto do FAB aparece primeiro, como se "saísse" dele.
            val delay = (items.lastIndex - index) * 40
            val origin = TransformOrigin(1f, 1f)
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(150, delay)) +
                    scaleIn(tween(220, delay), initialScale = 0.6f, transformOrigin = origin) +
                    slideInVertically(tween(220, delay)) { it / 2 },
                exit = fadeOut(tween(100)) + scaleOut(tween(120), targetScale = 0.6f, transformOrigin = origin),
            ) {
                Surface(
                    onClick = {
                        onExpandedChange(false)
                        item.onClick()
                    },
                    shape = CircleShape,
                    color = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                    shadowElevation = 3.dp,
                ) {
                    Row(
                        Modifier
                            .height(56.dp)
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(item.icon, contentDescription = null)
                        Text(item.label, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { onExpandedChange(!expanded) },
            shape = RoundedCornerShape(corner),
            containerColor = container,
            contentColor = content,
        ) {
            Icon(
                Icons.Filled.Add,
                contentDescription = if (expanded) "Fechar menu" else "Abrir menu",
                modifier = Modifier.rotate(rotation),
            )
        }
    }
}
