package com.reisarthurdev.fichamaker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
    NavHost(navController = nav, startDestination = "list") {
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
