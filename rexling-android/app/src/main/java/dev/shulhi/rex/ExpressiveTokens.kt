package dev.shulhi.rex

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal val expressiveLight = lightColorScheme(
    background = Color(0xFFE4E6EB),
    surface = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFE9EBF0),
    outlineVariant = Color(0xFFD9DCE3),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEBEDF1),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    outline = Color(0xFFC6CAD4),
    surfaceContainerHighest = Color(0xFFD3D7E1),
    primary = Color(0xFF1A1B1F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEBEDF1),
    onPrimaryContainer = Color(0xFF1A1B1F),
    secondaryContainer = Color(0xFFD8DEFF),
    onSecondaryContainer = Color(0xFF1D2F86),
    tertiaryContainer = Color(0xFFEBEDF1),
    onTertiaryContainer = Color(0xFF4E515A),
    error = Color(0xFFB3261E),
    errorContainer = Color(0xFFEBEDF1),
    onErrorContainer = Color(0xFFB3261E),
    onSurface = Color(0xFF1A1B1F),
    onSurfaceVariant = Color(0xFF4E515A),
    secondary = Color(0xFF6C6F79),
)

internal val expressiveDark = darkColorScheme(
    background = Color(0xFF0A0B0D),
    surface = Color(0xFF17181B),
    surfaceContainer = Color(0xFF1F2125),
    outlineVariant = Color(0xFF383B42),
    surfaceContainerLowest = Color(0xFF2B2D32),
    surfaceVariant = Color(0xFF2B2D32),
    surfaceContainerHigh = Color(0xFF4A4D55),
    outline = Color(0xFF6A6E79),
    surfaceContainerHighest = Color(0xFF454952),
    primary = Color(0xFFF0F1F4),
    onPrimary = Color(0xFF17181B),
    primaryContainer = Color(0xFF2B2D32),
    onPrimaryContainer = Color(0xFFF0F1F4),
    secondaryContainer = Color(0xFFB9C4FF),
    onSecondaryContainer = Color(0xFF13205F),
    tertiaryContainer = Color(0xFF2B2D32),
    onTertiaryContainer = Color(0xFFB9BCC5),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF2B2D32),
    onErrorContainer = Color(0xFFFFB4AB),
    onSurface = Color(0xFFF0F1F4),
    onSurfaceVariant = Color(0xFFB9BCC5),
    secondary = Color(0xFF9699A3),
)

internal enum class ExpressiveSpacing(val compact: Boolean) {
    Comfortable(false), Compact(true);
    val barHeight get()=if(compact) 52.dp else 64.dp
    val button get()=if(compact) 44.dp else 52.dp
    val padding get()=if(compact) 4.dp else 6.dp
    val margin get()=if(compact) 8.dp else 12.dp
    val bottom get()=if(compact) 16.dp else 20.dp
    val pill get()=if(compact) 28.dp else 32.dp
    val reserved get()=if(compact) 98.dp else 118.dp
    val tabRow get()=if(compact) 40.dp else 46.dp
    val sessionRow get()=if(compact) 38.dp else 44.dp
    val paneGap get()=if(compact) 5.dp else 8.dp
}

internal val LocalExpressiveSpacing=androidx.compose.runtime.compositionLocalOf<ExpressiveSpacing?> {null}
