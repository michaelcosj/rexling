package dev.shulhi.rex

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.lerp
import kotlin.math.abs
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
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
import androidx.compose.ui.semantics.stateDescription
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

private val floatingGroupInset=4.dp
private val floatingGroupEndRadius=7.dp
private fun floatingGroupShape(endRadius: Dp)=RoundedCornerShape(
    CornerSize(50),CornerSize(endRadius),CornerSize(endRadius),CornerSize(50))
private val FloatingGroupStart=floatingGroupShape(floatingGroupEndRadius)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable internal fun ExpressiveFloatingPaneButton(panes: List<BlockItem>,active: String?,programs: Map<String,ProgramIdentity>,
    titles: Map<String,String>,directories: Map<String,String>,unread: Map<String,Int>,enabled: Boolean,
    onChoose: (String)->Unit,onBounds: (Rect)->Unit,modifier: Modifier=Modifier,minimizing: String?=null,swipe: SwipeMap?=null) {
    if(panes.isEmpty()) return
    var expanded by remember(panes.map {it.id},enabled,active) {mutableStateOf(false)}
    fun title(pane: BlockItem)=(programs[pane.id] ?: ProgramIdentity.Loading).paneTitle(pane.label,titles[pane.id].orEmpty())
    val single=panes.singleOrNull()
    val label=when {
        single==null -> "Floating panes"
        else -> "Open floating pane: ${title(single)}"
    }
    val colors=MaterialTheme.colorScheme
    Box {
        if(active!=null) {
            val index=panes.indexOfFirst {it.id==active}.coerceAtLeast(0)
            val strip=rememberScrollState()
            val origin=panes.indexOfFirst {it.id==swipe?.origin}
            val highlight=remember(panes.map {it.id},origin>=0) {Animatable(index.toFloat())}
            val spring=MaterialTheme.motionScheme.fastSpatialSpec<Float>()
            LaunchedEffect(highlight,index) {
                if(origin<0) highlight.animateTo(index.toFloat(),spring)
            }
            val position={
                if(origin<0 || swipe==null) highlight.value else {
                    val offset=swipe.offset()
                    val next=Math.floorMod(origin+if(offset<0) -1 else 1,panes.size)
                    origin+(next-origin)*abs(offset)
                }
            }
            BoxWithConstraints(modifier,contentAlignment=Alignment.Center) {
                // Align the first circle with the rounded leading end.
                val diameter=(maxHeight-floatingGroupInset*2).coerceIn(0.dp,44.dp)
                val gap=2.dp
                val density=LocalDensity.current
                LaunchedEffect(index,diameter,strip.maxValue) {
                    val start=with(density) {((diameter+gap)*index).roundToPx()}
                    strip.animateScrollTo(start.coerceAtMost(strip.maxValue))
                }
                Surface(Modifier.fillMaxHeight().width((diameter*panes.size+gap*(panes.size-1)+floatingGroupInset*2).coerceAtMost(108.dp))
                    .onGloballyPositioned {onBounds(it.boundsInWindow())},
                    shape=FloatingGroupStart,color=colors.dockFill,
                    border=BorderStroke(1.dp,colors.outlineVariant)) {
                    Box(Modifier.padding(horizontal=floatingGroupInset).horizontalScroll(strip)) {
                    Row(Modifier.fillMaxHeight().movingPaneHighlight(position,panes.size,diameter,diameter,
                        colors.inverseSurface,gap,floatingGroupEndRadius-floatingGroupInset),
                        horizontalArrangement=Arrangement.spacedBy(gap),verticalAlignment=Alignment.CenterVertically) {
                        panes.forEachIndexed {paneIndex,pane->
                            val current=pane.id==active
                            val pending=pane.id==minimizing
                            val selection=(1f-abs(position()-paneIndex)).coerceIn(0f,1f)
                            val fill=lerp(colors.dockFill,colors.inverseSurface,selection)
                            val ink=lerp(colors.secondary,colors.inverseOnSurface,selection)
                            Box(Modifier.width(diameter).fillMaxHeight().clickable(enabled=enabled && !pending,role=Role.Button) {onChoose(pane.id)}
                                .semantics {
                                    selected=current
                                    if(pending) stateDescription="Minimizing"
                                    contentDescription=(if(current) "Minimize floating pane: " else "Open floating pane: ")+title(pane)
                                },contentAlignment=Alignment.Center) {
                                Box(Modifier.size(diameter),contentAlignment=Alignment.Center) {
                                    ProgramIcon(programs[pane.id] ?: ProgramIdentity.Terminal,Modifier.size(18.dp),
                                        ink,background=fill)
                                    if(pending) CircularWavyProgressIndicator(Modifier.size(30.dp),color=ink)
                                    if((unread[pane.id] ?: 0)>0) ExpressiveUnreadDot("Floating pane unread dot ${pane.id}")
                                }
                            }
                        }
                    }
                    }
                }
            }
        } else Surface(onClick={if(single==null) expanded=!expanded else onChoose(single.id)},enabled=enabled && minimizing==null,
            modifier=modifier.onGloballyPositioned {onBounds(it.boundsInWindow())}.semantics {
                contentDescription=label
                selected=false
                if(minimizing!=null) stateDescription="Minimizing"
            },
            shape=FloatingGroupStart,color=colors.surfaceContainer,
            contentColor=colors.onSurface) {
            Row(Modifier.then(if(enabled || minimizing!=null) Modifier else Modifier.graphicsLayer {alpha=.38f}),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
                Box(contentAlignment=Alignment.Center) {
                    val program=programs[minimizing ?: panes.first().id] ?: ProgramIdentity.Terminal
                    ProgramIcon(program,Modifier.size(if(minimizing==null) 18.dp else 14.dp),background=colors.surfaceContainer)
                    if(minimizing!=null) CircularWavyProgressIndicator(Modifier.size(32.dp),color=colors.onSurface)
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
