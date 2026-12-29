package com.example.seacart.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val light = lightColorScheme(
    primary = Ocean, onPrimary = Color.White, secondary = Sea, onSecondary = Color.White,
    secondaryContainer = Color(0xFFC6F5E9), onSecondaryContainer = Color(0xFF003C36),
    primaryContainer = Color(0xFFD9EBF6), onPrimaryContainer = Ocean,
    background = Foam, surface = Color.White, onSurface = Color(0xFF102F40),
    onBackground = Ocean, surfaceVariant = Color(0xFFE7EFF2), onSurfaceVariant = Color(0xFF435B67),
    outline = Color(0xFF677D88), outlineVariant = Color(0xFFD5E3E7)
)
private val dark = darkColorScheme(
    primary = Color(0xFFA5D8F7), onPrimary = Ocean, secondary = Mint,
    secondaryContainer = Color(0xFF08483F), onSecondaryContainer = Mint,
    primaryContainer = Color(0xFF133D56), onPrimaryContainer = Color(0xFFDAEFFF),
    surface = Color(0xFF102C3A), background = Color(0xFF071C28), onSurface = Foam,
    onSurfaceVariant = Color(0xFFBCD1D8), outlineVariant = Color(0xFF31505C)
)
@Composable
fun SeaCartTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) dark else light, typography = Typography, content = content)
}
