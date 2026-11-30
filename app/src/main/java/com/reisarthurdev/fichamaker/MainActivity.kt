package com.reisarthurdev.fichamaker

import android.os.Bundle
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
            val theme by settings.theme.collectAsStateWithLifecycle()
            val darkTheme = when (theme.mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Ícones da barra de status/navegação seguem o tema do app, não o do sistema.
            DisposableEffect(darkTheme) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            FichaMakerTheme(darkTheme = darkTheme, dynamicColor = theme.dynamicColor) {
                AppNavHost()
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
                onCreate = { nav.navigate("editor/$NEW_CHARACTER_ID") },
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
            route = "editor/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType }),
        ) {
            EditorScreen(onClose = { nav.popBackStack() })
        }
    }
}
