package dev.shulhi.rex

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState

internal class KeyboardPopupBackdrop(val haze: HazeState) {
    var visiblePanels by mutableStateOf(0)
}

internal val LocalKeyboardPopupBackdrop=staticCompositionLocalOf<KeyboardPopupBackdrop?> {null}

@Composable internal fun KeyboardPopupPanel(modifier: Modifier=Modifier,content: @Composable ()->Unit) {
    val backdrop=LocalKeyboardPopupBackdrop.current
    val standaloneHaze=remember {HazeState()}
    if(backdrop!=null && LocalGlassEffects.current) DisposableEffect(backdrop) {
        backdrop.visiblePanels++
        onDispose {backdrop.visiblePanels--}
    }
    Box(modifier.paneFrost(backdrop?.haze ?: standaloneHaze,RoundedCornerShape(16.dp),
        opacity=.72f,blur=16.dp,refraction=8.dp,darkOutline=false)) {
        content()
    }
}
