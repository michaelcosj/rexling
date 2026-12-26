package dev.shulhi.rex

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal val expressiveLight = lightColorScheme(
    primary=Color(0xFF4355B9), onPrimary=Color.White,
    primaryContainer=Color(0xFFDEE0FF), onPrimaryContainer=Color(0xFF142778),
    tertiaryContainer=Color(0xFFFFD7F1), onTertiaryContainer=Color(0xFF5D3C55),
    errorContainer=Color(0xFFF9DEDC), onErrorContainer=Color(0xFF8C1D18),
    background=Color(0xFFE9E7EF), surfaceContainer=Color(0xFFEFEDF5),
    surfaceContainerLowest=Color.White, surfaceContainerHigh=Color(0xFFDCD9E8),
    surface=Color(0xFFFBF9FF), surfaceVariant=Color(0xFFCBC9D4),
    onSurface=Color(0xFF1B1B21), onSurfaceVariant=Color(0xFF46464F))
internal val expressiveDark = darkColorScheme(
    primary=Color(0xFFBAC3FF), onPrimary=Color(0xFF08218A),
    primaryContainer=Color(0xFF293CA0), onPrimaryContainer=Color(0xFFDEE0FF),
    tertiaryContainer=Color(0xFF5D3C55), onTertiaryContainer=Color(0xFFFFD7F1),
    errorContainer=Color(0xFF8C1D18), onErrorContainer=Color(0xFFF9DEDC),
    background=Color(0xFF2A2B33), surfaceContainer=Color(0xFF373842),
    surfaceContainerLowest=Color(0xFF4A4B56), surfaceContainerHigh=Color(0xFF1C1D24),
    surface=Color(0xFF33343D), surfaceVariant=Color(0xFF62636E),
    onSurface=Color(0xFFE4E1E9), onSurfaceVariant=Color(0xFFC7C5D0))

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
