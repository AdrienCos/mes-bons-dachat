package io.cosson.bonsdachat

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightGreen = lightColorScheme(
    primary = Color(0xFF29653F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDEBD3),
    onPrimaryContainer = Color(0xFF0A2915),
    secondaryContainer = Color(0xFFDBE7DC),
    onSecondaryContainer = Color(0xFF15241A),
    tertiaryContainer = Color(0xFFFBE3B5),
    onTertiaryContainer = Color(0xFF2B1D00),
    background = Color(0xFFF8FAF5),
    onBackground = Color(0xFF191D19),
    surface = Color(0xFFF8FAF5),
    onSurface = Color(0xFF191D19),
    onSurfaceVariant = Color(0xFF434A43),
    surfaceContainerLow = Color(0xFFF1F4EE),
    surfaceContainer = Color(0xFFEBEFE8),
    surfaceContainerHigh = Color(0xFFE4E9E1),
    inverseSurface = Color(0xFF2E322D),
    inversePrimary = Color(0xFF93D5A5),
    outline = Color(0xFF717970),
    outlineVariant = Color(0xFFC3CABF),
    error = Color(0xFFAD1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

@Composable
fun BonsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightGreen, content = content)
}
