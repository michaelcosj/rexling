package dev.shulhi.rex

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Typography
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

private val expressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(7.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

internal object ExpressiveType {
    val header = SettingsType.title.copy(fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight(550))
    val settings = header.copy(fontWeight = FontWeight.SemiBold)
    val row = SettingsType.row.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
    val selected = row.copy(fontWeight = FontWeight.SemiBold)
    val group = row.copy(fontSize = 14.sp, fontWeight = FontWeight(550))
    val detail = row.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal)
    val count = detail.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold)
    val typography = Typography(
        displayLarge = header, displayMedium = header, displaySmall = header,
        headlineLarge = header, headlineMedium = header, headlineSmall = header,
        titleLarge = settings, titleMedium = header, titleSmall = group,
        bodyLarge = row, bodyMedium = row, bodySmall = detail,
        labelLarge = selected, labelMedium = group, labelSmall = count,
    )
}

internal val LocalMaterial3Expressive = compositionLocalOf { false }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable internal fun RexMaterialTheme(dark: Boolean, colors: ColorScheme, content: @Composable () -> Unit) {
    // Keep the open settings page and workspace alive when the user switches themes.
    val currentContent by rememberUpdatedState(content)
    val themedContent = remember { movableContentOf { currentContent() } }
    if (LocalMaterial3Expressive.current) {
        MaterialExpressiveTheme(colorScheme = if (dark) expressiveDark else expressiveLight, typography = ExpressiveType.typography, shapes = expressiveShapes, content = themedContent)
    } else {
        MaterialTheme(colorScheme = colors, typography = SettingsType.material, content = themedContent)
    }
}

@Composable internal fun RexAlertDialog(onDismissRequest: () -> Unit, title: @Composable () -> Unit,
    text: @Composable () -> Unit, confirmButton: @Composable () -> Unit, dismissButton: (@Composable () -> Unit)? = null) {
    if (LocalMaterial3Expressive.current) {
        androidx.compose.material3.AlertDialog(onDismissRequest, confirmButton, dismissButton=dismissButton,
            shape=MaterialTheme.shapes.extraLarge, containerColor=MaterialTheme.colorScheme.surface,
            title={ androidx.compose.material3.ProvideTextStyle(ExpressiveType.header, title) },
            text={ androidx.compose.material3.ProvideTextStyle(ExpressiveType.row, text) })
    } else androidx.compose.material3.AlertDialog(onDismissRequest, confirmButton, title=title, text=text, dismissButton=dismissButton)
}
