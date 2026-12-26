package dev.shulhi.rex

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

internal val LocalMaterial3Expressive = compositionLocalOf { false }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable internal fun RexMaterialTheme(dark: Boolean, colors: ColorScheme, content: @Composable () -> Unit) {
    // Keep the open settings page and workspace alive when the user switches themes.
    val currentContent by rememberUpdatedState(content)
    val themedContent = remember { movableContentOf { currentContent() } }
    if (LocalMaterial3Expressive.current) {
        MaterialExpressiveTheme(colorScheme = if (dark) expressiveDark else expressiveLight, content = themedContent)
    } else {
        MaterialTheme(colorScheme = colors, typography = SettingsType.material, content = themedContent)
    }
}
