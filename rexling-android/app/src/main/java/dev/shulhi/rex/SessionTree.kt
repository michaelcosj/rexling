package dev.shulhi.rex

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val hostRadius=27.dp
private val sessionInset=5.dp
private val sessionRadius=hostRadius-sessionInset
private fun cardEnds(radius: Dp,top: Boolean,bottom: Boolean)=RoundedCornerShape(
    topStart=if(top) radius else 0.dp,topEnd=if(top) radius else 0.dp,
    bottomStart=if(bottom) radius else 0.dp,bottomEnd=if(bottom) radius else 0.dp)

private val sidebarHostGlyphOffset=(-2).dp

internal data class SessionTreeActions(
    val refreshTabs: (SessionTarget)->Unit,
    val openTab: (SessionTarget,SessionTab)->Unit,
    val newTab: ((SessionTarget)->Unit)?=null,
    val newSession: ((ServerProfile)->Unit)?=null,
    val tabActions: (SidebarTabTarget)->List<SwitcherRowAction> = {emptyList()},
    val moveTab: ((SidebarTabTarget,String?)->Boolean)?=null,
    val renameSession: ((SessionTarget)->Unit)?=null,
    val closeSession: ((SessionTarget)->Unit)?=null,
)

internal fun sidebarTabKey(target: SessionTarget,tab: SessionTab)="tab:${target.key}:${tab.id}"

internal fun LazyListScope.sessionTree(
    groups: List<SessionGroup>,current: String,collapsed: List<String>,actions: SessionTreeActions,
    activity: Map<ServerProfile,Map<Pair<String,String>,SidebarTabActivity>>,animateWorking: Boolean,
    onlineHosts: Set<String>,offlineHosts: Set<String>,revealedTab: String?,onTabReveal: (String,Boolean)->Unit,
    drag: TabDrag,tabPlacement: LazyItemScope.(String)->Modifier,canReorder: Boolean,
    expressive: Boolean=false,sessionRow: @Composable (SessionTarget)->Unit,currentTabs: LazyListScope.(List<SessionTab>?)->Unit,
) {
    groups.forEach {group->
        item(key="server:${group.server.id}") {
            Row(
                Modifier.fillMaxWidth().then(if(LocalMaterial3Expressive.current) Modifier.padding(horizontal=6.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh,cardEnds(hostRadius,true,group.sessions.isEmpty())).heightIn(min=48.dp) else Modifier).padding(start = sidebarLeadingInset, end = sidebarActionEndInset, top = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(sidebarActionSpacing),
            ) {
                val ink = MaterialTheme.colorScheme.onSurfaceVariant
                ServerGlyph(group.server.icon, Modifier.offset(x=sidebarHostGlyphOffset).size(sidebarHostIconSize), ink,
                    offline=group.server.id in offlineHosts)
                Column(Modifier.weight(1f)) {
                    Text(group.server.label, style = ChromeType.section,
                        color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (group.sessions.isEmpty()) {
                        Text(if (group.server.id in onlineHosts) "No sessions" else "Offline",
                            style = ChromeType.detail, color = ink)
                    }
                }
                actions.newSession?.let { create ->
                    ChromeButton(ChromeIcon.NEW_SESSION, "New session on ${group.server.label}",
                        modifier = Modifier.size(sidebarActionSize)) { create(group.server) }
                }
            }
        }
        group.sessions.forEach {target->
            item(key="session:${target.key}") {
                val closed=target.key in collapsed
                val lastHost=closed && target==group.sessions.last()
                if(expressive) Box(Modifier.fillMaxWidth().padding(horizontal=6.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh,cardEnds(hostRadius,false,lastHost))
                    .padding(start=sessionInset,end=sessionInset,top=if(target==group.sessions.first()) 0.dp else 4.dp,bottom=if(lastHost) sessionInset else 0.dp)
                    .clip(cardEnds(sessionRadius,true,closed)).background(MaterialTheme.colorScheme.surface)) {sessionRow(target)}
                else sessionRow(target)
            }
            if(target.key !in collapsed) {
                if(target.key==current) currentTabs(target.tabItems)
                else {
                    val original=target.tabItems
                    val tabs=original?.let {items->
                        if(items.any {sidebarTabKey(target,it)==drag.id}) {
                            val byKey=items.associateBy {sidebarTabKey(target,it)}
                            drag.order.mapNotNull(byKey::get)
                        } else items
                    }
                    if(tabs.isNullOrEmpty()) item(key="empty-tabs:${target.key}") {
                        Box(if(expressive) Modifier.fillMaxWidth().sessionTabBackground(cardEnds(sessionRadius,false,true),target==group.sessions.last()) else Modifier) {
                        if(tabs==null) TextButton(onClick={actions.refreshTabs(target)},modifier=Modifier.padding(start=sidebarLeadingInset)) {
                            Text("Load tabs",style=WorkspaceType.row)
                        }
                        else Text("No tabs yet",Modifier.padding(start=sidebarLeadingInset,top=6.dp,bottom=6.dp),
                            style=ChromeType.detail,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    else itemsIndexed(tabs,key={_,tab->sidebarTabKey(target,tab)}) {index,tab->
                        val status=activity[target.server]?.get(target.session.id to tab.id)
                        val key=sidebarTabKey(target,tab)
                        val destination=SidebarTabTarget(target,tab)
                        val move=actions.moveTab
                        val reorder=if(canReorder && move!=null) buildList {
                            val ids=original.orEmpty().map {it.id}
                            val i=ids.indexOf(tab.id)
                            fun moveBy(delta: Int): Boolean {
                                val to=i+delta
                                if(to !in ids.indices) return false
                                val order=ids.toMutableList().apply {removeAt(i);add(to,tab.id)}
                                return move(destination,order.getOrNull(to+1))
                            }
                            if(i>0) add(CustomAccessibilityAction("Move up") {moveBy(-1)})
                            if(i<ids.lastIndex) add(CustomAccessibilityAction("Move down") {moveBy(1)})
                        } else emptyList()
                        RemoteSessionTabRow(tab,index,tabs.size,target==group.sessions.last(),status,animateWorking,
                            actions.tabActions(destination),reorder,revealedTab==key,tabPlacement(key),
                            {onTabReveal(key,it)}) {actions.openTab(target,tab)}
                    }
                }
            }
        }
        if(expressive) item(key="host-end:${group.server.id}") {
            Spacer(Modifier.height(6.dp))
        }

    }
}

@Composable internal fun SessionExpandButton(target: SessionTarget,expanded: Boolean,onToggle: ()->Unit) {
    val name=target.session.label
    Box(Modifier.size(sidebarActionSize).clip(RoundedCornerShape(12.dp))
        .clickable(role=Role.Button,onClick=onToggle)
        .semantics {
            contentDescription=if(expanded) "Collapse tabs for $name" else "Expand tabs for $name"
            stateDescription=if(expanded) "Expanded" else "Collapsed"
        },contentAlignment=Alignment.Center) {
        ChromeSymbol(ChromeIcon.CHEVRON,Modifier
            .offset(x=(sidebarActionSize-sidebarHostIconSize)/2+sidebarHostGlyphOffset)
            .graphicsLayer {rotationZ=if(expanded) 0f else -90f},
            MaterialTheme.colorScheme.onSurface.copy(alpha=.85f))
    }
}

@Composable internal fun SessionAddButton(target: SessionTarget,enabled: Boolean,onAdd: ()->Unit) {
    ChromeButton(if(LocalMaterial3Expressive.current) ChromeIcon.ADD else ChromeIcon.ADD_CIRCLE,"New tab in ${target.session.label}",enabled=enabled,
        modifier=Modifier.size(sidebarActionSize),onClick=onAdd)
}

internal val sidebarSessionCardRadius=12.dp

@Composable internal fun sessionTabShape(index: Int,count: Int): RoundedCornerShape {
    if(LocalMaterial3Expressive.current) return cardEnds(sessionRadius,false,index==count-1)
    val top=if(index==0) sidebarSessionCardRadius else 0.dp
    val bottom=if(index==count-1) sidebarSessionCardRadius else 0.dp
    return RoundedCornerShape(topStart=top,topEnd=top,bottomStart=bottom,bottomEnd=bottom)
}

@Composable internal fun sessionTabBackgroundColor(): Color {
    val scheme=MaterialTheme.colorScheme
    if(LocalMaterial3Expressive.current) return scheme.surface
    return if(scheme.surface.luminance()<.45f) {
        lerp(scheme.surface,scheme.onSurface,.10f).copy(alpha=1f)
    } else {
        scheme.switcherSearchTint.compositeOver(scheme.surface)
    }
}

@Composable internal fun Modifier.sessionTabBackground(shape: RoundedCornerShape,lastHostRow: Boolean=false): Modifier =
    if(LocalMaterial3Expressive.current) padding(horizontal=6.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh,cardEnds(hostRadius,false,lastHostRow))
        .padding(start=sessionInset,end=sessionInset,bottom=if(lastHostRow) sessionInset else 0.dp).clip(shape).background(MaterialTheme.colorScheme.surface,shape)
    else padding(start=sidebarTabRowInset,end=sidebarTabTrailingInset).background(sessionTabBackgroundColor(),shape)

@Composable internal fun SessionTabTitle(title: String,directory: String,color: Color,modifier: Modifier=Modifier) {
    val expressive=LocalMaterial3Expressive.current
    val muted=if(expressive) color.copy(alpha=.8f) else MaterialTheme.colorScheme.onSurfaceVariant
    Text(buildAnnotatedString {
        append(title)
        if(directory.isNotBlank()) withStyle(SpanStyle(color=muted,fontSize=ChromeType.detail.fontSize)) {
            append("  ");append(if(expressive) directory.trimEnd('/').substringAfterLast('/') else directory)
        }
    },modifier,style=if(expressive) WorkspaceType.row else ChromeType.row,color=color,maxLines=1,overflow=TextOverflow.Ellipsis)
}

@Composable internal fun SidebarTabIcon(id: String,programs: List<ProgramIdentity>,focus: Int,unread: Int,background: Color,
    frontOutline: Color?=null,alignStart: Boolean=false) {
    Box(Modifier.then(if(LocalMaterial3Expressive.current) Modifier.width(44.dp) else Modifier).semantics {testTag="Tab program icon $id"},contentAlignment=Alignment.Center) {
        if(LocalMaterial3Expressive.current) FannedPrograms(programs,focus,background) else ProgramStack(programs.map {if(it.pending) ProgramIdentity.Terminal else it},focus,fixedSlot=!alignStart,
            frontOutline=frontOutline,leadingSlotWidth=sidebarIconWidth.takeIf {alignStart},
            unreadTag="Tab unread dot $id".takeIf {unread>0},unreadOutline=background)
    }
}

@Composable private fun RemoteSessionTabRow(tab: SessionTab,index: Int,count: Int,lastSession: Boolean,status: SidebarTabActivity?,
    animateWorking: Boolean,actions: List<SwitcherRowAction>,reorder: List<CustomAccessibilityAction>,revealed: Boolean,
    modifier: Modifier,onReveal: (Boolean)->Unit,onClick: ()->Unit) {
    val scheme=MaterialTheme.colorScheme
    val title=tab.displayTitle(index+1)
    val unread=status?.unread ?: 0
    val busy=status?.working==true
    val progress=status?.progress
    val breathe=busy && animateWorking && progress?.percent==null
    val phase=rememberWorkingPhase(breathe)
    val indicator=terminalProgressColor(progress)
    val shape=sessionTabShape(index,count)
    SwitcherSwipeRow(revealed,onReveal,actions,enabled=actions.isNotEmpty(),
        modifier=modifier.sessionTabBackground(shape,lastSession && index==count-1),shape=shape,actionHeight=34.dp,transparentAtRest=true,sidebarActions=true) {
        Row(Modifier.fillMaxWidth().clickable(interactionSource=null,indication=null,
            enabled=tab.block.isNotBlank() || revealed,role=Role.Tab,
            onClick={if(revealed) onReveal(false) else onClick()})
            .heightIn(min=if(LocalMaterial3Expressive.current) (LocalExpressiveSpacing.current ?: ExpressiveSpacing.Comfortable).tabRow else 38.dp)
            .drawBehind {
                if(busy) {
                    val bounds=tabMarkerBounds(size,layoutDirection,vertical=true,leading=groupedSidebarMarkerInset)
                    val brightness=if(breathe) workingBarBrightness(phase.value) else 1f
                    drawTabMarker(indicator,bounds.topLeft,bounds.size,progress?.percent,brightness,vertical=true,rimFrame=null)
                }
            }
            .semantics {
                contentDescription="Tab $title, ${tab.program.label}"+(progress?.let {", ${it.description}"} ?: if(busy) ", working" else "")
                if(unread>0) stateDescription="$unread new activity items"
                customActions=reorder+actions.filter {it.enabled}.map {action->CustomAccessibilityAction(action.label) {
                    onReveal(false);action.run();true
                }}
            }
            .padding(start=sidebarLeadingInset-sidebarTabRowInset,end=8.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(sidebarTitleGap)) {
            SidebarTabIcon(tab.id,listOf(tab.program),0,unread,scheme.surface,alignStart=true)
            SessionTabTitle(title,tab.directory,scheme.onSurface,Modifier.weight(1f))
        }
    }
}
