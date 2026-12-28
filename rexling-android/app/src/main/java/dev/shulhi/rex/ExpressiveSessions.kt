package dev.shulhi.rex

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val ExpressiveSidebarMinWidth=224.dp

@Composable private fun FilterCheckmark() {
    val colors=MaterialTheme.colorScheme
    Box(Modifier.size(26.dp).background(colors.surfaceVariant,CircleShape),contentAlignment=Alignment.Center) {
        ChromeSymbol(ChromeIcon.CHECK,Modifier.size(16.dp),colors.onSurface)
    }
}

private val SidebarButtonSize=Modifier.size(46.dp,44.dp)
private val SidebarGroupStart=RoundedCornerShape(22.dp,7.dp,7.dp,22.dp)
private val SidebarGroupMiddle=RoundedCornerShape(7.dp)
private val SidebarGroupEnd=RoundedCornerShape(7.dp,22.dp,22.dp,7.dp)

@Composable private fun HostLoadingWave(host: String) {
    val phase=rememberInfiniteTransition(label="Loading tabs").animateFloat(
        initialValue=0f,targetValue=1f,
        animationSpec=infiniteRepeatable(tween(900,easing=LinearEasing)),label="Wave phase")
    val ink=MaterialTheme.colorScheme.primary
    val path=remember {Path()}
    Canvas(Modifier.size(48.dp,12.dp).progressSemantics().semantics {contentDescription="Loading tabs for $host"}) {
        val stroke=2.dp.toPx()
        val start=stroke/2
        val width=size.width-stroke
        val amplitude=(size.height-stroke)/2
        val offset=phase.value
        path.reset()
        for(step in 0..72) {
            val t=step/72f
            val x=start+t*width
            val y=center.y+amplitude*sin((t*3-offset)*2*PI).toFloat()
            if(step==0) path.moveTo(x,y) else path.lineTo(x,y)
        }
        drawPath(path,ink,style=Stroke(stroke,cap=StrokeCap.Round))
    }
}

@Composable internal fun ExpressiveSessions(targets: List<SessionTarget>,hosts: List<ServerProfile>,current: String,
    tabId: String,actions: SessionTreeActions,filters: SidebarNavigationState,activity: Boolean,unreadCount: Int,
    working: Map<ServerProfile,Map<Pair<String,String>,SidebarTabActivity>>,onActivity: (Boolean)->Unit,
    onClose: ()->Unit,onMore: ()->Unit,onNew: (ServerProfile?)->Unit,onMarkAllSeen: ()->Unit={},pinned: Boolean=false,onTogglePin: (() -> Unit)?=null,
    footerClearance: androidx.compose.ui.unit.Dp=0.dp,onHide: (() -> Unit)?=null,onKeyboard: (() -> Unit)?=null,onCompose: (() -> Unit)?=null,floatingButton: (@Composable (Modifier)->Unit)?=null,hostsLoadingTabs: Set<String> = emptySet(),activityList: @Composable (String,PaddingValues,Set<ActivityFilter>)->Unit={_,_,_->}) {
    val colors=MaterialTheme.colorScheme
    var pickingHost by remember(activity) {mutableStateOf(false)}
    var filtering by remember {mutableStateOf(false)}
    var searching by rememberSaveable(activity) {mutableStateOf(false)}
    var query by rememberSaveable(activity) {mutableStateOf("")}
    var collapsed by rememberSaveable {mutableStateOf(listOf<String>())}
    var revealed by remember {mutableStateOf<String?>(null)}
    val selectedHosts=hosts.filter {it.id in filters.expressiveHosts}
    val host=selectedHosts.singleOrNull()
    val hostLabel=if(selectedHosts.size>1) "${selectedHosts.size} hosts" else host?.label
    val title=if(activity) "Activity" else hostLabel ?: "Sessions"
    fun back() {
        when {
            filtering -> filtering=false
            searching -> {searching=false;query=""}
            else -> onClose()
        }
    }
    val gap=if(onTogglePin!=null) 4.dp else 2.dp
    BackHandler(enabled=!pinned || filtering || searching) {back()}
    Column(Modifier.fillMaxSize().background(colors.background).statusBarsPadding().imePadding().padding(bottom=footerClearance)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
        val showTitle=!pinned || maxWidth>=280.dp
        val showPin=onTogglePin!=null && !searching
        val showFilter=!(pinned && searching)
        val filterActive=if(activity) filters.activityFilters.isNotEmpty() else hostLabel!=null
        Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal=if(pinned) 8.dp else 12.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=if(pinned && !showTitle && !searching)
                Arrangement.Center else Arrangement.Start) {
            if(!pinned || searching) ExpressiveIcon(ChromeIcon.LEFT,"Back",{back()},Modifier.size(44.dp),shape=CircleShape)
            if(searching) {
                val focus=remember {FocusRequester()}
                BasicTextField(query,{query=it},Modifier.weight(1f).padding(horizontal=10.dp).focusRequester(focus)
                    .semantics {contentDescription="Search"},singleLine=true,textStyle=ExpressiveType.row.copy(color=colors.onSurface),
                    decorationBox={field->Box {if(query.isEmpty()) Text("Search",style=ExpressiveType.row,color=colors.onSurfaceVariant);field()}})
                LaunchedEffect(Unit) {focus.requestFocus()}
            } else if(showTitle) Text(title,Modifier.weight(1f).padding(horizontal=10.dp),color=colors.onSurface,style=ExpressiveType.header,maxLines=1,overflow=TextOverflow.Ellipsis)
            if(showPin && onTogglePin!=null) {
                ExpressiveIcon(ChromeIcon.PIN,if(pinned) "Unpin sidebar" else "Pin sidebar",onTogglePin,Modifier.size(44.dp).semantics {selected=pinned},
                    fill=if(pinned) colors.surfaceContainerHighest else colors.surfaceContainerLowest,
                    shape=SidebarGroupStart)
                Spacer(Modifier.width(gap))
            }
            if(showFilter) {
                ExpressiveIcon(ChromeIcon.FILTER,"Filter",{filtering=!filtering},SidebarButtonSize.semantics { stateDescription=if(filterActive) "Filtered" else "All" },
                    if(filterActive) colors.primary else colors.surfaceContainerLowest,
                    if(filterActive) colors.onPrimary else colors.onSurface,shape=if(showPin) SidebarGroupMiddle else SidebarGroupStart)
                Spacer(Modifier.width(gap))
            }
            ExpressiveIcon(ChromeIcon.SEARCH,"Search",{searching=!searching;query=""},SidebarButtonSize.semantics {selected=searching},
                fill=if(searching) colors.surfaceContainerHighest else colors.surfaceContainerLowest,
                shape=if(showPin || showFilter) SidebarGroupMiddle else SidebarGroupStart)
            Spacer(Modifier.width(gap))
            Box {
                ExpressiveIcon(ChromeIcon.MORE,"More",onMore,SidebarButtonSize,shape=SidebarGroupEnd)
                DropdownMenu(filtering,{filtering=false},modifier=Modifier.width(252.dp),shape=RoundedCornerShape(28.dp),
                    containerColor=colors.surface,border=BorderStroke(1.dp,colors.outlineVariant)) {
                    Column(Modifier.padding(horizontal=6.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        if(activity) {
                            for(status in ActivityFilter.entries) {
                                val all=status==ActivityFilter.ALL
                                val selected=if(all) filters.activityFilters.isEmpty() else status in filters.activityFilters
                                DropdownMenuItem(text={Text(if(all) "All activity" else status.label,style=ExpressiveType.row)},
                                    modifier=Modifier.semantics { this.selected=selected; role=Role.Checkbox },
                                    trailingIcon=if(selected) ({FilterCheckmark()}) else null,
                                    onClick={
                                        filters.activityFilters=when {
                                            all -> emptySet()
                                            selected -> filters.activityFilters-status
                                            else -> filters.activityFilters+status
                                        }
                                        if(all) filtering=false
                                    })
                            }
                        } else for(h in listOf<ServerProfile?>(null)+hosts) {
                            val active=if(h==null) selectedHosts.isEmpty() else h in selectedHosts
                            Row(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(22.dp))
                                .selectable(selected=active,role=Role.Checkbox) {
                                    if(h==null) {
                                        filters.expressiveHosts=emptySet()
                                        filtering=false
                                    } else {
                                        filters.expressiveHosts=if(active) filters.expressiveHosts-h.id else filters.expressiveHosts+h.id
                                    }
                                }
                                .padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                if(h==null) ChromeSymbol(ChromeIcon.WINDOW_STACK,Modifier.size(21.dp),colors.onSurface)
                                else ServerGlyph(h.icon,Modifier.size(21.dp),colors.onSurface)
                                Text(h?.label ?: "All sessions",Modifier.weight(1f),color=colors.onSurface,style=ExpressiveType.row)
                                if(active) FilterCheckmark()
                            }
                        }

                    }
                }
            }
        }
        }
        Box(Modifier.padding(top=6.dp).fillMaxSize().clip(RoundedCornerShape(topStart=32.dp,topEnd=32.dp)).background(colors.surface)) {
            var footerHeightPx by remember { mutableIntStateOf(0) }
            val footerHeight=with(LocalDensity.current) { footerHeightPx.toDp() }
            val listEndClearance=36.dp
            val listPadding = PaddingValues(start=12.dp,end=12.dp,top=8.dp,
                bottom=footerHeight + listEndClearance)
            Box(Modifier.fillMaxSize()) {
                if(activity) activityList(query,listPadding,filters.activityFilters) else {
                    val groups=SessionCatalog.sidebarGroups(hosts,targets,current,query)
                        .filter {selectedHosts.isEmpty() || it.server.id in filters.expressiveHosts}
                    LazyColumn(Modifier.fillMaxSize(),contentPadding=listPadding) {
                        if(groups.isEmpty()) item { Text("Nothing matches.",Modifier.padding(12.dp),color=colors.onSurfaceVariant,style=ExpressiveType.row) }
                        for(group in groups) {
                            item(key="host:${group.server.id}") {
                                var menu by remember { mutableStateOf(false) }
                                val create = actions.newSession
                                Box {
                                    val openMenu = if (create == null) Modifier else Modifier.combinedClickable(
                                        role = Role.Button, onClickLabel = "Host actions", onClick = { menu = true },
                                        onLongClickLabel = "Host actions", onLongClick = { menu = true })
                                    Row(Modifier.fillMaxWidth().then(openMenu).padding(start=8.dp,end=8.dp,top=7.dp),
                                        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                        ServerGlyph(group.server.icon,Modifier.size(15.dp),colors.secondary)
                                        Text(group.server.label,Modifier.weight(1f,fill=false),color=colors.secondary,
                                            style=ExpressiveType.detail.copy(fontSize=12.sp,lineHeight=16.sp),
                                            maxLines=1,overflow=TextOverflow.Ellipsis)
                                        if(group.server.id in hostsLoadingTabs) HostLoadingWave(group.server.label)
                                    }
                                    if (menu && create != null) RowOptions(true, { menu = false }, listOf(
                                        CustomAccessibilityAction("New session") { create(group.server); true }
                                    ))
                                }
                            }
                            for(target in group.sessions) {
                                item(key="session:${target.key}") {
                                    LaunchedEffect(target.key,target.tabItems==null) {if(target.tabItems==null) actions.refreshTabs(target)}
                                    var rowMenu by remember {mutableStateOf(false)}
                                    val options=buildList {
                                        actions.newTab?.let {add(CustomAccessibilityAction("New tab"){it(target);true})}
                                        actions.renameSession?.let {add(CustomAccessibilityAction("Rename session"){it(target);true})}
                                        actions.closeSession?.let {add(CustomAccessibilityAction("Close session"){it(target);true})}
                                    }
                                    Box {
                                    Row(Modifier.fillMaxWidth().padding(start=8.dp,end=3.dp),verticalAlignment=Alignment.CenterVertically) {
                                        Row(Modifier.weight(1f).heightIn(min=44.dp).combinedClickable(onLongClick={rowMenu=true},onClick={
                                            collapsed=if(target.key in collapsed) collapsed-target.key else collapsed+target.key
                                        }).semantics {customActions=options},verticalAlignment=Alignment.CenterVertically,
                                            horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                            Text(target.session.label,Modifier.weight(1f,fill=false),color=colors.onSurface,
                                                style=ExpressiveType.group,maxLines=1,overflow=TextOverflow.Ellipsis)
                                            ChromeSymbol(ChromeIcon.CHEVRON,
                                                Modifier.size(16.dp).rotate(if(target.key in collapsed) -90f else 0f),colors.onSurfaceVariant)
                                        }
                                        actions.newTab?.let { create ->
                                            ChromeButton(ChromeIcon.ADD, "New tab in ${target.session.label}",
                                                modifier=Modifier.size(sidebarActionSize)) { create(target) }
                                        }
                                    }
                                    if(rowMenu) RowOptions(true,{rowMenu=false},options)
                                    }
                                }
                                if(target.key !in collapsed) itemsIndexed(target.tabItems.orEmpty(),key={_,tab->sidebarTabKey(target,tab)}) {i,tab->
                                    val key=sidebarTabKey(target,tab)
                                    val active=target.key==current && tab.id==tabId
                                    WorkspaceMenuRow(tab.program.displayNameForTitle(tab.displayTitle(i+1)),active,revealed==key,{revealed=if(it) key else null},
                                        {actions.openTab(target,tab)},actions.tabActions(SidebarTabTarget(target,tab)),icon={bg->
                                            FannedPrograms(List((tab.blocks?.size ?: 1).coerceIn(1,2)){tab.program},0,bg,
                                                working[target.server]?.get(target.session.id to tab.id)?.working==true,active,useProgramColors=true,iconSize=16.dp,tileSize=32.dp)
                                        },options=reorderRowActions(target.tabItems.orEmpty().map {it.id},tab.id, actions.moveTab?.let {move->
                                            {_,before->move(SidebarTabTarget(target,tab),before)}
                                        }))
                                }
                            }
                        }
                    }
                }
            }
            val fadeHeight = footerHeight + 12.dp
            Spacer(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(fadeHeight)
                .surfaceEdgeFade(colors.surface, atTop = false))
            val navigationButtons: @Composable ()->Unit = {
                if(onHide!=null) ExpressiveIcon(ChromeIcon.SIDEBAR,"Hide sidebar",onHide,SidebarButtonSize,fill=colors.surfaceVariant,shape=SidebarGroupStart)
                Row(Modifier.selectableGroup(), horizontalArrangement=Arrangement.spacedBy(gap)) {
                    for (isActivity in listOf(false, true)) {
                        val selected = isActivity == activity
                        val shape=if(isActivity) SidebarGroupEnd else if(onHide!=null) SidebarGroupMiddle else SidebarGroupStart
                        Box(SidebarButtonSize.clip(shape)
                            .background(if (selected) colors.surfaceContainerHighest else colors.surfaceVariant)
                            .selectable(selected=selected, role=Role.Tab, onClick={onActivity(isActivity)})
                            .semantics {
                                contentDescription=if (isActivity) "Activity" else "Sessions"
                                if (isActivity && unreadCount>0) stateDescription="Unread activity: $unreadCount"
                            },
                            contentAlignment=Alignment.Center) {
                            ChromeSymbol(if (isActivity) ChromeIcon.EYE else ChromeIcon.WINDOW_STACK,
                                Modifier.size(24.dp),colors.onSurface)
                            if (isActivity && unreadCount>0) ExpressiveUnreadDot("Activity unread dot")

                        }
                    }
                }
            }
            val sessionActions: @Composable ()->Unit = {
                if(onKeyboard!=null) floatingButton?.invoke(Modifier.height(44.dp).widthIn(min=46.dp))
                if(onKeyboard!=null) ExpressiveIcon(ChromeIcon.KEYBOARD,"Show keyboard",onKeyboard,SidebarButtonSize
                    .then(if(onCompose!=null) Modifier.upwardFlick("sidebar keyboard","Compose",onCompose) else Modifier),fill=colors.surfaceVariant,shape=if(floatingButton!=null) SidebarGroupMiddle else SidebarGroupStart)
                val density = LocalDensity.current
                val topInset = WindowInsets.safeDrawing.getTop(density)
                var spaceAbove by remember { mutableStateOf(0.dp) }
                Box(Modifier.onGloballyPositioned {
                    spaceAbove = with(density) { (it.boundsInWindow().top - topInset).toDp() }
                }) {
                    DockPrimaryAction(if(activity) ChromeIcon.DOUBLE_CHECK else if(pickingHost) ChromeIcon.CLOSE else ChromeIcon.NEW_SESSION,
                        if(activity) "Mark all seen" else "New session",{
                        if(activity) onMarkAllSeen()
                        else if(host != null || hosts.size <= 1) onNew(host ?: hosts.singleOrNull()) else pickingHost=true
                    },modifier=SidebarButtonSize,iconSize=22.dp,joined=onKeyboard!=null)
                    if (pickingHost) {
                        Popup(AboveTriggerEnd, onDismissRequest = { pickingHost = false },
                            properties = PopupProperties(focusable = true)) {
                            Surface(Modifier.padding(bottom = 2.dp).width(196.dp),
                                shape = RoundedCornerShape(22.dp), color = colors.surface,
                                border = BorderStroke(1.dp, colors.outlineVariant), shadowElevation = 3.dp) {
                                Column(Modifier.heightIn(max = (spaceAbove - 2.dp).coerceAtLeast(0.dp))
                                    .verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                                    Text("New session on", Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                        color = colors.onSurfaceVariant, style = ExpressiveType.detail)
                                    hosts.forEach { server ->
                                        DropdownMenuItem(text = { Text(server.label, style = ExpressiveType.row) },
                                            leadingIcon = { ServerGlyph(server.icon, Modifier.size(20.dp), colors.onSurfaceVariant) },
                                            onClick = { pickingHost = false; onNew(server) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
            BoxWithConstraints(Modifier.align(Alignment.BottomCenter).onSizeChanged { footerHeightPx=it.height }.navigationBarsPadding().fillMaxWidth().padding(bottom=8.dp)) {
                // Five buttons, three internal gaps, a 12 dp group gap and two 4 dp insets.
                if(onHide!=null && onKeyboard!=null && maxWidth<46.dp*5+gap*3+20.dp+(if(floatingButton!=null) 108.dp+gap else 0.dp)) {
                    Column(Modifier.fillMaxWidth().padding(horizontal=8.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.align(Alignment.End),horizontalArrangement=Arrangement.spacedBy(gap)) {sessionActions()}
                        Row(horizontalArrangement=Arrangement.spacedBy(gap)) {navigationButtons()}
                    }
                } else {
                    val inset=if(pinned) 4.dp else 12.dp
                    Row(Modifier.fillMaxWidth().padding(horizontal=inset),verticalAlignment=Alignment.CenterVertically) {
                        Row(horizontalArrangement=Arrangement.spacedBy(gap)) {navigationButtons()}
                        Spacer(Modifier.weight(1f))
                        Row(Modifier.padding(start=if(pinned) 12.dp else 4.dp),horizontalArrangement=Arrangement.spacedBy(gap)) {sessionActions()}
                    }
                }
            }
        }
    }
}

internal val PinnedSidebarGap = 4.dp

@Composable internal fun ExpressiveCatalogPanel(wide: Boolean,onDismiss: ()->Unit,pinnedWidth: androidx.compose.ui.unit.Dp=0.dp,
    resizeHandle: @Composable BoxScope.()->Unit={},content: @Composable ()->Unit) {
    if(pinnedWidth==0.dp) {
        val view=LocalView.current
        LaunchedEffect(view) {
            ViewCompat.getWindowInsetsController(view)?.hide(WindowInsetsCompat.Type.ime())
        }
    }
    if (!wide) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
        return
    }
    Box(Modifier.fillMaxSize()) {
        if(pinnedWidth==0.dp) Spacer(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha=.4f))
            .clickable(indication=null,interactionSource=null,onClick=onDismiss))
        Surface(
            modifier = Modifier.width(if(pinnedWidth>0.dp) pinnedWidth else 440.dp).fillMaxHeight(),
            shape = if(pinnedWidth>0.dp) androidx.compose.ui.graphics.RectangleShape else RoundedCornerShape(topEnd = 32.dp, bottomEnd = 32.dp),
            color = MaterialTheme.colorScheme.background,
            content = content,
        )
        if(pinnedWidth>0.dp) {
            Box(Modifier.width(pinnedWidth+PinnedSidebarGap).fillMaxHeight(),content=resizeHandle)
        }
    }
}
