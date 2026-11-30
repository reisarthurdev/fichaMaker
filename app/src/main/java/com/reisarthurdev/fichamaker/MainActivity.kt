package com.reisarthurdev.fichamaker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import com.reisarthurdev.fichamaker.ui.theme.FichaMakerTheme
import com.reisarthurdev.fichamaker.ui.theme.slideIn
import com.reisarthurdev.fichamaker.ui.theme.slideOut

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FichaMakerTheme {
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
