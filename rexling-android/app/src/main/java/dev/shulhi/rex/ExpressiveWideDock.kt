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
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable internal fun ExpressiveWideDock(windows: List<WindowItem>,selected: String,focused: String,
    title: (WindowItem)->String,programs: (WindowItem)->List<ProgramIdentity>,paneIndex: (WindowItem)->Int,
    onSelect: (String)->Unit,onRename: (WindowItem)->Unit,onClose: (WindowItem)->Unit,onNew: ()->Unit,
    onSidebar: ()->Unit,onActivity: ()->Unit,attention: Int,onSettings: ()->Unit,onKeyboard: ()->Unit,
    multiple: Boolean,onLayout: (Boolean)->Unit) {
    val scheme=MaterialTheme.colorScheme
    val tab=windows.firstOrNull {it.id==selected}
    var menu by remember {mutableStateOf<String?>(null)}
    var layoutMenu by remember {mutableStateOf(false)}
    val spacing=LocalExpressiveSpacing.current ?: if((tab?.blocks?.size ?: 0)>=3) ExpressiveSpacing.Compact else ExpressiveSpacing.Comfortable
    Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal=spacing.margin,vertical=4.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Row(Modifier.weight(1f).height(spacing.barHeight).clip(CircleShape).background(scheme.surfaceContainer).padding(spacing.padding),
            verticalAlignment=Alignment.CenterVertically) {
            ExpressiveIcon(ChromeIcon.SESSIONS,"Toggle sidebar",onSidebar,Modifier.size(48.dp))
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                windows.forEach {w->
                    val fill=when(w.id) {menu->scheme.primary;selected->scheme.primaryContainer;else->scheme.surfaceContainerLowest}
                    Box {
                        Row(Modifier.width(if(w.id==selected) 182.dp else 112.dp).height(spacing.button).clip(CircleShape).background(fill)
                            .combinedClickable(onLongClickLabel="Tab menu",onLongClick={menu=w.id},onClick={if(menu==null) onSelect(w.id) else menu=null})
                            .semantics {customActions=listOf(CustomAccessibilityAction("Rename tab"){onRename(w);true},CustomAccessibilityAction("Close tab"){onClose(w);true})}
                            .padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically) {
                            FannedPrograms(programs(w),paneIndex(w),fill)
                            Text(title(w),style=WorkspaceType.row,maxLines=1,overflow=TextOverflow.Ellipsis,color=if(w.id==menu) scheme.onPrimary else scheme.onSurface)
                        }
                        DropdownMenu(expanded=menu==w.id,onDismissRequest={menu=null},modifier=Modifier.width(176.dp),
                            shape=RoundedCornerShape(28.dp),containerColor=scheme.surfaceContainer) {
                            DropdownMenuItem(text={Text("Rename",style=WorkspaceType.menu)},leadingIcon={ChromeSymbol(ChromeIcon.EDIT)},onClick={menu=null;onRename(w)},
                                modifier=Modifier.padding(horizontal=6.dp).height(52.dp).background(scheme.surface,RoundedCornerShape(22.dp)))
                            DropdownMenuItem(text={Text("Close",style=WorkspaceType.menu,color=scheme.onErrorContainer)},leadingIcon={ChromeSymbol(ChromeIcon.CLOSE,color=scheme.onErrorContainer)},
                                onClick={menu=null;onClose(w)},modifier=Modifier.padding(horizontal=6.dp).height(52.dp).background(scheme.errorContainer,RoundedCornerShape(22.dp)))
                        }
                    }
                }
            }
            ExpressiveIcon(ChromeIcon.ADD,"New tab",onNew,Modifier.size(48.dp))
        }
        Row(Modifier.height(spacing.barHeight).clip(CircleShape).background(scheme.surfaceContainer).padding(horizontal=4.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Box {
                Box(Modifier.size(48.dp).clip(CircleShape).clickable(role=Role.Button) {layoutMenu=true}
                    .semantics {contentDescription="Pane layout"},contentAlignment=Alignment.Center) {
                    PanePositionMap(tab?.layout.orEmpty(),focused,Modifier.size(34.dp,26.dp),ink=scheme.onSurface,showOutline=false)
                }
                DropdownMenu(layoutMenu,{layoutMenu=false}) {
                    listOf(true to "Multiple panes",false to "Single pane").forEach {(value,label)->
                        DropdownMenuItem(text={Text(label)},trailingIcon={if(value==multiple) ChromeSymbol(ChromeIcon.CHECK)},onClick={layoutMenu=false;onLayout(value)})
                    }
                }
            }
            ExpressiveIcon(ChromeIcon.EYE,"Activity",onActivity,Modifier.size(48.dp),badge=attention)
            ExpressiveIcon(ChromeIcon.MORE,"Settings",onSettings,Modifier.size(48.dp))
        }
        ExpressiveIcon(ChromeIcon.KEYBOARD,"Show keyboard",onKeyboard,Modifier.size(spacing.barHeight),scheme.primary,scheme.onPrimary,18)
    }
}
