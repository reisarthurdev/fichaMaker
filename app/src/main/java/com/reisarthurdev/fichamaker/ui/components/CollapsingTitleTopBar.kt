package com.reisarthurdev.fichamaker.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private val ExpandedHeight = 152.dp // altura da barra grande do Material 3
private val CollapsedHeight = 64.dp // altura da barra pequena
private val ExpandedTitleStart = 16.dp
private val ExpandedTitleBottom = 28.dp
private val NavigationStart = 4.dp
private val TitleAfterNavigation = 12.dp

/**
 * Barra que recolhe ao rolar com UM título só: ele desliza de baixo (grande) para o lado do
 * ícone de menu (pequeno), encolhendo junto, sem fade. A barra grande do Material 3 usa dois
 * títulos e troca um pelo outro com transparência; aqui a posição e o tamanho do texto são
 * interpolados pela fração de recolhimento, então o movimento acompanha o dedo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollapsingTitleTopBar(
    title: String,
    navigationIcon: @Composable () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val state = scrollBehavior.state

    // Informa quanto a barra pode recolher (o comportamento de rolagem usa isso para consumir o gesto).
    val limitPx = with(density) { (CollapsedHeight - ExpandedHeight).toPx() }
    SideEffect {
        if (state.heightOffsetLimit != limitPx) state.heightOffsetLimit = limitPx
    }

    val fraction = state.collapsedFraction
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val titleStyle = lerp(typography.headlineMedium, typography.titleLarge, fraction)
    val containerColor = lerp(colors.surface, colors.surfaceContainer, fraction)
    val currentHeight = ExpandedHeight + with(density) { state.heightOffset.toDp() }

    Surface(color = containerColor, modifier = modifier) {
        Layout(
            content = {
                Box(Modifier.layoutId("nav")) { navigationIcon() }
                Text(
                    title,
                    style = titleStyle,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.layoutId("title"),
                )
            },
            modifier = Modifier
                .windowInsetsPadding(TopAppBarDefaults.windowInsets)
                .fillMaxWidth()
                .height(currentHeight),
        ) { measurables, constraints ->
            val nav = measurables.first { it.layoutId == "nav" }.measure(Constraints())
            val collapsedPx = CollapsedHeight.roundToPx()
            val expandedPx = ExpandedHeight.roundToPx()
            val navX = NavigationStart.roundToPx()

            // Posição do título nos dois extremos; no meio, interpola pela fração.
            val startX = ExpandedTitleStart.roundToPx()
            val endX = navX + nav.width + TitleAfterNavigation.roundToPx()
            val titleX = (startX + (endX - startX) * fraction).roundToInt()
            val title = measurables.first { it.layoutId == "title" }.measure(
                Constraints(maxWidth = (constraints.maxWidth - titleX - ExpandedTitleStart.roundToPx()).coerceAtLeast(0)),
            )
            val startY = expandedPx - ExpandedTitleBottom.roundToPx() - title.height
            val endY = (collapsedPx - title.height) / 2
            val titleY = (startY + (endY - startY) * fraction).roundToInt()

            layout(constraints.maxWidth, constraints.maxHeight) {
                nav.place(navX, (collapsedPx - nav.height) / 2)
                title.place(titleX, titleY)
            }
        }
    }
}
