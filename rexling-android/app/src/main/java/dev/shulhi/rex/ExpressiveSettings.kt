package dev.shulhi.rex

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun settingsGroupShape(index: Int,lastIndex: Int): RoundedCornerShape {
    val top=if(index==0) 22.dp else 7.dp
    val bottom=if(index==lastIndex) 22.dp else 7.dp
    return RoundedCornerShape(top,top,bottom,bottom)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun ExpressiveSettingsSheet(
    title: String,
    buttons: List<TerminalDrawerAction>,sessionActions: List<TerminalDrawerAction>,
    showResume: Boolean,resume: ProgramResumeStatus?,onDismiss: ()->Unit,
) {
    val colors=MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest=onDismiss,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),
        sheetMaxWidth=560.dp,shape=RoundedCornerShape(topStart=32.dp,topEnd=32.dp),containerColor=colors.surface,
        contentColor=colors.onSurface,scrimColor=Color.Black.copy(alpha=.5f),dragHandle=null) {
        Column(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=12.dp),horizontalAlignment=Alignment.CenterHorizontally) {
            Spacer(Modifier.size(36.dp,4.dp).background(colors.outline,CircleShape))
            Text(title,Modifier.padding(top=14.dp,bottom=16.dp),style=ExpressiveType.settings,
                maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom=8.dp)) {
                    val minTileWidth = with(androidx.compose.ui.platform.LocalDensity.current) { 86.sp.toDp() }
                    val columns = ((maxWidth + 2.dp) / (minTileWidth + 2.dp)).toInt().coerceIn(1,buttons.size.coerceAtLeast(1))
                    val rowCount = (buttons.size + columns - 1) / columns
                    val perRow = if (rowCount == 0) 1 else (buttons.size + rowCount - 1) / rowCount
                    Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
                        buttons.chunked(perRow).forEach { TerminalActionButtons(it,onDismiss,expressive=true) }
                    }
                }
                if(showResume) ProgramResumeRow(resume)
                val rows=sessionActions
                rows.forEachIndexed {i,action->
                    val ink=when {
                        !action.enabled -> colors.onSurface.copy(alpha=.38f)
                        action.destructive -> colors.error
                        else -> colors.onSurface
                    }
                    val detailInk=if(action.enabled && !action.destructive) colors.onSurfaceVariant else ink
                    Row(Modifier.fillMaxWidth().height(58.dp).clip(settingsGroupShape(i,rows.lastIndex)).background(colors.surfaceVariant)
                        .clickable(enabled=action.enabled){if(!action.opensDrawer) onDismiss();action.run()}
                        .padding(horizontal=20.dp),verticalAlignment=Alignment.CenterVertically) {
                        Text(action.label,Modifier.weight(1f),style=ExpressiveType.row,color=ink)
                        action.onlineHostCount?.let { Text(it.toString(),style=ExpressiveType.count,color=detailInk) }
                        if(action.opensDrawer || action.destructive) ChromeSymbol(if(action.destructive) ChromeIcon.CLOSE else ChromeIcon.RIGHT,
                            Modifier.size(20.dp),detailInk)
                    }
                }
            }
        }
    }
}
