package com.reisarthurdev.fichamaker.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Paleta de fallback (Android < 12, sem Material You): vermelho "pergaminho e sangue de dragão".
private val LightFallback = lightColorScheme(
    primary = Color(0xFF9A2B2B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD6),
    onPrimaryContainer = Color(0xFF410004),
    secondary = Color(0xFF775653),
    secondaryContainer = Color(0xFFFFDAD6),
    tertiary = Color(0xFF715B2E),
    tertiaryContainer = Color(0xFFFDDFA6),
)

private val DarkFallback = darkColorScheme(
    primary = Color(0xFFFFB3AC),
    onPrimary = Color(0xFF680009),
    primaryContainer = Color(0xFF7C1A1B),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFFE7BDB8),
    secondaryContainer = Color(0xFF5D3F3C),
    tertiary = Color(0xFFE0C38C),
    tertiaryContainer = Color(0xFF574419),
)

/** Material You: usa as cores do papel de parede no Android 12+; senão, a paleta acima. */
@Composable
fun FichaMakerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    // Sem animação aqui de propósito: o esquema inteiro troca num único quadro, então
    // todos os elementos mudam de cor exatamente ao mesmo tempo.
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkFallback
        else -> LightFallback
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}
