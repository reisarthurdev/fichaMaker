package com.reisarthurdev.fichamaker

import android.os.Bundle
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.reisarthurdev.fichamaker.data.storage.AppSettings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import android.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reisarthurdev.fichamaker.data.storage.ThemeMode
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.reisarthurdev.fichamaker.ui.editor.EditorScreen
import com.reisarthurdev.fichamaker.ui.editor.NEW_CHARACTER_ID
import com.reisarthurdev.fichamaker.ui.list.CharacterListScreen
import com.reisarthurdev.fichamaker.ui.room.MemberSheetScreen
import com.reisarthurdev.fichamaker.ui.room.RoomScreen
import com.reisarthurdev.fichamaker.ui.settings.SettingsScreen
import com.reisarthurdev.fichamaker.ui.theme.FichaMakerTheme
import com.reisarthurdev.fichamaker.ui.theme.slideIn
import com.reisarthurdev.fichamaker.ui.theme.slideOut

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = (application as FichaApp).settings
        setContent {
            ThemedApp(settings)
        }
    }
}

/** Duração do fade entre temas. */
private const val THEME_FADE_MS = 350

/**
 * Aplica o tema escolhido com um fade na tela inteira. Na troca, grava uma "foto" da tela no
 * tema antigo, aplica o tema novo por baixo (tudo de uma vez) e some com a foto aos poucos.
 * Assim nenhum elemento muda de cor no seu próprio ritmo: a tela toda passa de um tema ao outro.
 */
@Composable
private fun ThemedApp(settings: AppSettings) {
    val requested by settings.theme.collectAsStateWithLifecycle()
    // Tema efetivamente aplicado; só alcança o pedido depois que a foto do tema antigo foi tirada.
    var applied by remember { mutableStateOf(requested) }
    val screen = rememberGraphicsLayer()
    var snapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    val snapshotAlpha = remember { Animatable(0f) }

    LaunchedEffect(requested) {
        if (requested == applied) return@LaunchedEffect
        snapshot = runCatching { screen.toImageBitmap() }.getOrNull()
        snapshotAlpha.snapTo(1f)
        applied = requested
        snapshotAlpha.animateTo(0f, tween(THEME_FADE_MS))
        snapshot = null
    }

    val darkTheme = when (applied.mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    // Ícones da barra de status/navegação seguem o tema do app, não o do sistema.
    val activity = LocalContext.current as ComponentActivity
    DisposableEffect(darkTheme) {
        val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        onDispose {}
    }

    FichaMakerTheme(darkTheme = darkTheme, dynamicColor = applied.dynamicColor) {
        Box(Modifier.fillMaxSize()) {
            // Grava cada quadro do app num GraphicsLayer, de onde sai a "foto" na hora da troca.
            Box(
                Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        screen.record { this@drawWithContent.drawContent() }
                        drawLayer(screen)
                    },
            ) {
                AppNavHost()
            }
            snapshot?.let { image ->
                Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = snapshotAlpha.value },
                )
            }
        }
    }
}

@Composable
private fun AppNavHost() {
    val nav = rememberNavController()
    // Avançar: a tela nova entra pela direita e a atual sai pela esquerda.
    // Voltar (botão, gesto ou predictive back): o caminho inverso.
    NavHost(
        navController = nav,
        startDestination = "list",
        enterTransition = { slideIn(SlideDirection.Left) },
        exitTransition = { slideOut(SlideDirection.Left) },
        popEnterTransition = { slideIn(SlideDirection.Right) },
        popExitTransition = { slideOut(SlideDirection.Right) },
    ) {
        composable("list") {
            CharacterListScreen(
                onCreate = { type -> nav.navigate("editor/$NEW_CHARACTER_ID?type=${type.name}") },
                onOpen = { id -> nav.navigate("editor/$id") },
                onOpenRoom = { nav.navigate("room") { launchSingleTop = true } },
                onOpenSettings = { nav.navigate("settings") { launchSingleTop = true } },
            )
        }
        composable("settings") {
            SettingsScreen(onBack = { nav.popBackStack() })
        }
        composable("room") {
            RoomScreen(
                onBack = { nav.popBackStack("list", inclusive = false) },
                onOpenMember = { playerId -> nav.navigate("room/member/$playerId") },
            )
        }
        composable(
            route = "room/member/{playerId}",
            arguments = listOf(navArgument("playerId") { type = NavType.StringType }),
        ) { entry ->
            MemberSheetScreen(
                playerId = entry.arguments?.getString("playerId").orEmpty(),
                onBack = { nav.popBackStack() },
            )
        }
        composable(
            route = "editor/{id}?type={type}",
            arguments = listOf(
                navArgument("id") { type = NavType.StringType },
                // Só usado ao criar: qual tipo de ficha nova abrir.
                navArgument("type") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
        ) {
            EditorScreen(onClose = { nav.popBackStack() })
        }
    }
}
