package dev.shulhi.rex

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*

internal object AboveTriggerEnd : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect,windowSize: IntSize,layoutDirection: LayoutDirection,popupContentSize: IntSize): IntOffset {
        val left=if(layoutDirection==LayoutDirection.Ltr) anchorBounds.right-popupContentSize.width else anchorBounds.left
        return IntOffset(left.coerceIn(0,(windowSize.width-popupContentSize.width).coerceAtLeast(0)),
            (anchorBounds.top-popupContentSize.height).coerceAtLeast(0))
    }
}

@Composable internal fun ExpressiveFloatingPaneButton(panes: List<BlockItem>,active: String?,programs: Map<String,ProgramIdentity>,
    titles: Map<String,String>,directories: Map<String,String>,unread: Map<String,Int>,enabled: Boolean,
    onChoose: (String)->Unit,onBounds: (Rect)->Unit,modifier: Modifier=Modifier) {
    if(panes.isEmpty()) return
    var expanded by remember(panes.map {it.id},enabled) {mutableStateOf(false)}
    fun title(pane: BlockItem)=(programs[pane.id] ?: ProgramIdentity.Loading).paneTitle(pane.label,titles[pane.id].orEmpty())
    val single=panes.singleOrNull()
    val label=when {
        single==null -> "Floating panes"
        single.id==active -> "Minimize floating pane: ${title(single)}"
        else -> "Open floating pane: ${title(single)}"
    }
    val colors=MaterialTheme.colorScheme
    Box {
        Surface(onClick={if(single==null) expanded=!expanded else onChoose(single.id)},enabled=enabled,
            modifier=modifier.onGloballyPositioned {onBounds(it.boundsInWindow())}.semantics {contentDescription=label;selected=active!=null},
            shape=RoundedCornerShape(26.dp,7.dp,7.dp,26.dp),color=if(active!=null) colors.inverseSurface else colors.surfaceContainer,
            contentColor=if(active!=null) colors.inverseOnSurface else colors.onSurface) {
            Row(Modifier.then(if(enabled) Modifier else Modifier.graphicsLayer {alpha=.38f}),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
                Box {
                    val program=programs[active ?: panes.first().id] ?: ProgramIdentity.Terminal
                    ProgramIcon(program,Modifier.size(18.dp),if(active!=null) colors.inverseOnSurface else null,
                        background=if(active!=null) colors.inverseSurface else colors.surfaceContainer)
                    if(panes.any {(unread[it.id] ?: 0)>0}) ExpressiveUnreadDot("Floating dock unread dot")
                }
                if(single==null) Text(panes.size.toString(),Modifier.padding(start=3.dp),style=ExpressiveType.count)
            }
        }
        if(expanded) {
            BackHandler {expanded=false}
            Popup(AboveTriggerEnd,onDismissRequest={expanded=false},properties=PopupProperties(focusable=false)) {
                Surface(Modifier.padding(bottom=4.dp).widthIn(max=280.dp),shape=MaterialTheme.shapes.large,
                    color=colors.surface,border=BorderStroke(1.dp,colors.outlineVariant)) {
                    val list=rememberLazyListState(initialFirstVisibleItemIndex=panes.indexOfFirst {it.id==active}.coerceAtLeast(0))
                    LazyColumn(Modifier.heightIn(max=256.dp),state=list,contentPadding=PaddingValues(4.dp)) {
                        items(panes,key={it.id}) {pane->
                            val current=pane.id==active
                            DropdownMenuItem(text={
                                Text(listOf(title(pane),directories[pane.id].orEmpty()).filter {it.isNotBlank()}.joinToString(" · "),
                                    color=if(current) colors.inverseOnSurface else colors.onSurface,
                                    style=if(current) ExpressiveType.selected else ExpressiveType.group,
                                    maxLines=1,overflow=TextOverflow.Ellipsis)
                            },leadingIcon={
                                Box(contentAlignment=Alignment.Center) {
                                    ProgramIcon(programs[pane.id] ?: ProgramIdentity.Loading,Modifier.size(18.dp),
                                        if(current) colors.inverseOnSurface else null,
                                        background=if(current) colors.inverseSurface else colors.surface)
                                    if((unread[pane.id] ?: 0)>0) ExpressiveUnreadDot("Floating pane unread dot ${pane.id}")
                                }
                            },trailingIcon=if(current) ({ChromeSymbol(ChromeIcon.CHECK,Modifier.size(18.dp),colors.inverseOnSurface)}) else null,
                                modifier=Modifier.semantics {selected=current}.then(if(current)
                                Modifier.background(colors.inverseSurface,MaterialTheme.shapes.medium) else Modifier),
                                onClick={expanded=false;onChoose(pane.id)})
                        }
                    }
                }
            }
        }
    }
}
