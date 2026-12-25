package csd.elyric.insync.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = InSyncBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7EFFF),
    onPrimaryContainer = Color(0xFF204DC8),
    secondary = Color(0xFF087C70),
    secondaryContainer = Color(0xFFD9F7EF),
    tertiaryContainer = Color(0xFFFFEDD9),
    background = Color(0xFFF5F7FB),
    onBackground = Color(0xFF152139),
    surface = Color.White,
    onSurface = Color(0xFF152139),
    surfaceContainerHigh = Color.White,
    surfaceContainer = Color(0xFFF0F3F9),
    surfaceVariant = Color(0xFFEBF0F7),
    onSurfaceVariant = Color(0xFF63728A),
    outline = Color(0xFF7B889D),
    outlineVariant = Color(0xFFE5EAF2),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF91B1FF),
    onPrimary = Color(0xFF0A276B),
    primaryContainer = Color(0xFF253B65),
    onPrimaryContainer = Color(0xFFB0CAFF),
    secondary = Color(0xFF71DCCC),
    secondaryContainer = Color(0xFF163F3F),
    tertiaryContainer = Color(0xFF50321B),
    background = Color(0xFF10151F),
    onBackground = Color(0xFFE7EEFF),
    surface = Color(0xFF1B2231),
    onSurface = Color(0xFFE7EEFF),
    surfaceContainerHigh = Color(0xFF222D40),
    surfaceContainer = Color(0xFF252F40),
    surfaceVariant = Color(0xFF2B354A),
    onSurfaceVariant = Color(0xFFA7B4CA),
    outline = Color(0xFF94A0B5),
    outlineVariant = Color(0xFF303C51),
)

@Composable
fun InSyncTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content,
    )
}
