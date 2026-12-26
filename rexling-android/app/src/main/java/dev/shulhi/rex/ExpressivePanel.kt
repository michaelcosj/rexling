package dev.shulhi.rex

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable internal fun ExpressivePanel(onDismiss: ()->Unit, bar: @Composable RowScope.()->Unit,
    end: @Composable ()->Unit,content: @Composable ColumnScope.()->Unit) {
    val colors=MaterialTheme.colorScheme
    Dialog(onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
            BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
                val wide=isUnfoldedFullScreen()
                val dialogWindow=(androidx.compose.ui.platform.LocalView.current.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
                SideEffect {dialogWindow?.setDimAmount(if(wide) 0f else .32f)}
                val panelHeight=(maxHeight-112.dp).coerceAtLeast(0.dp)
                Box(Modifier.matchParentSize().clickable(interactionSource=null,indication=null,onClick=onDismiss))
                Column(Modifier.align(if(wide) Alignment.BottomEnd else Alignment.BottomCenter).widthIn(max=584.dp)
                    .fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.fillMaxWidth().heightIn(max=panelHeight).clip(RoundedCornerShape(36.dp))
                        .background(colors.background).padding(12.dp),content=content)
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.weight(1f).height(64.dp).clip(CircleShape).background(colors.surfaceContainer).padding(6.dp),
                            verticalAlignment=Alignment.CenterVertically) {
                            ExpressiveIcon(ChromeIcon.CLOSE,"Close panel",onDismiss,fill=colors.primary,ink=colors.onPrimary,radius=26)
                            bar()
                        }
                        end()
                    }
                }
            }
    }
    }
}
