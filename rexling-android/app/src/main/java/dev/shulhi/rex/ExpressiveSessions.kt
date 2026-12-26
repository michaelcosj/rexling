package dev.shulhi.rex

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable internal fun ExpressiveSessions(targets: List<SessionTarget>,hosts: List<ServerProfile>,current: String,
    tabId: String,actions: SessionTreeActions,filters: SidebarNavigationState,activity: Boolean,unreadCount: Int,
    working: Map<ServerProfile,Map<Pair<String,String>,SidebarTabActivity>>,onActivity: (Boolean)->Unit,
    onClose: ()->Unit,onMore: ()->Unit,onNew: (ServerProfile?)->Unit,activityList: @Composable (String)->Unit={}) {
    val colors=MaterialTheme.colorScheme
    var filtering by remember {mutableStateOf(false)}
    var searching by rememberSaveable(activity) {mutableStateOf(false)}
    var query by rememberSaveable(activity) {mutableStateOf("")}
    var collapsed by rememberSaveable {mutableStateOf(listOf<String>())}
    var revealed by remember {mutableStateOf<String?>(null)}
    val selectedHosts=hosts.filter {it.id in filters.expressiveHosts}
    val host=selectedHosts.singleOrNull()
    val hostLabel=if(selectedHosts.size>1) "${selectedHosts.size} hosts" else host?.label
    val programs=targets.flatMap {it.tabItems.orEmpty()}.map {it.program}.distinctBy {it.label}.sortedBy {it.label}
    val program=filters.expressiveProgram
    val title=when {
        activity -> "Activity"
        program!=null && hostLabel!=null -> "$program on $hostLabel"
        else -> program ?: hostLabel ?: "Sessions"
    }
    fun back() {
        when {
            filtering -> filtering=false
            searching -> {searching=false;query=""}
            else -> onClose()
        }
    }
    BackHandler {back()}
    Column(Modifier.fillMaxSize().background(colors.background).statusBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().height(44.dp).padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically) {
            ExpressiveIcon(ChromeIcon.LEFT,"Back",{back()},Modifier.size(44.dp),shape=CircleShape)
            if(searching) {
                val focus=remember {FocusRequester()}
                BasicTextField(query,{query=it},Modifier.weight(1f).padding(horizontal=10.dp).focusRequester(focus)
                    .semantics {contentDescription="Search"},singleLine=true,textStyle=ExpressiveType.row.copy(color=colors.onSurface),
                    decorationBox={field->Box {if(query.isEmpty()) Text("Search",style=ExpressiveType.row,color=colors.onSurfaceVariant);field()}})
                LaunchedEffect(Unit) {focus.requestFocus()}
            } else Text(title,Modifier.weight(1f).padding(horizontal=10.dp),color=colors.onSurface,style=ExpressiveType.header,maxLines=1,overflow=TextOverflow.Ellipsis)
            if(!activity) {
                ExpressiveIcon(ChromeIcon.FILTER,"Filter",{filtering=!filtering},Modifier.size(46.dp,44.dp),
                    if(hostLabel!=null || program!=null) colors.primary else colors.surfaceContainerLowest,
                    if(hostLabel!=null || program!=null) colors.onPrimary else colors.onSurface,shape=RoundedCornerShape(22.dp,7.dp,7.dp,22.dp))

            }
            Spacer(Modifier.width(2.dp))
            ExpressiveIcon(ChromeIcon.SEARCH,"Search",{searching=!searching;query=""},Modifier.size(46.dp,44.dp),
                shape=RoundedCornerShape(if(activity) 22.dp else 7.dp,7.dp,7.dp,if(activity) 22.dp else 7.dp))
            Spacer(Modifier.width(2.dp))
            Box {
                ExpressiveIcon(ChromeIcon.MORE,"More",onMore,Modifier.size(46.dp,44.dp),shape=RoundedCornerShape(7.dp,22.dp,22.dp,7.dp))
                DropdownMenu(filtering,{filtering=false},modifier=Modifier.width(252.dp),shape=RoundedCornerShape(28.dp),
                    containerColor=colors.surface,border=BorderStroke(1.dp,colors.outlineVariant)) {
                    Column(Modifier.padding(horizontal=6.dp)) {
                        for(h in listOf<ServerProfile?>(null)+hosts) {
                            val active=if(h==null) selectedHosts.isEmpty() && program==null else h in selectedHosts
                            Row(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(22.dp)).background(if(active) colors.surfaceVariant else colors.surface)
                                .selectable(selected=active,role=Role.Checkbox) {
                                    if(h==null) {
                                        filters.expressiveHosts=emptySet()
                                        filters.expressiveProgram=null
                                        filtering=false
                                    } else {
                                        filters.expressiveHosts=if(active) filters.expressiveHosts-h.id else filters.expressiveHosts+h.id
                                    }
                                }
                                .padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                if(h==null) ChromeSymbol(ChromeIcon.WINDOW_STACK,Modifier.size(21.dp),colors.onSurface)
                                Text(h?.label ?: "All sessions",Modifier.weight(1f),color=colors.onSurface,style=if(active) ExpressiveType.selected else ExpressiveType.row)
                                if(active && h!=null) ChromeSymbol(ChromeIcon.CHECK,Modifier.size(18.dp),colors.onSurface)
                            }
                        }
                        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                            for(item in programs) Box(Modifier.heightIn(min=44.dp).clip(CircleShape)
                                .background(if(program==item.label) colors.primary else colors.surfaceVariant)
                                .clickable {filters.expressiveProgram=item.label.takeUnless {it==program};filtering=false}
                                .semantics {contentDescription="Filter by ${item.label}"}.padding(horizontal=12.dp),contentAlignment=Alignment.Center) {
                                Text(item.label, style=ExpressiveType.detail, color=if(program==item.label) colors.onPrimary else colors.onSurface)
                            }
                        }
                    }
                }
            }
        }
        Column(Modifier.padding(top=6.dp).fillMaxSize().clip(RoundedCornerShape(topStart=32.dp,topEnd=32.dp)).background(colors.surface)) {
            Box(Modifier.weight(1f)) {
                if(activity) activityList(query) else {
                    val matches=SessionCatalog.sidebarGroups(hosts,targets,current,query).flatMap {it.sessions}
                        .filter {selectedHosts.isEmpty() || it.server.id in filters.expressiveHosts}.mapNotNull {target->
                            val tabs=target.tabItems.orEmpty().filter { program==null || it.program.label==program }
                            if(program!=null && tabs.isEmpty()) null else target to tabs
                        }
                    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(horizontal=12.dp,vertical=8.dp)) {
                        if(matches.isEmpty()) item { Text("Nothing matches.",Modifier.padding(12.dp),color=colors.onSurfaceVariant,style=ExpressiveType.row) }
                        for((target,tabs) in matches) {
                            item(key=target.key) {
                                LaunchedEffect(target.key,target.tabItems==null) {if(target.tabItems==null) actions.refreshTabs(target)}
                                var rowMenu by remember {mutableStateOf(false)}
                                val options=buildList {
                                    actions.newTab?.let {add(CustomAccessibilityAction("New tab"){it(target);true})}
                                    actions.renameSession?.let {add(CustomAccessibilityAction("Rename session"){it(target);true})}
                                    actions.closeSession?.let {add(CustomAccessibilityAction("Close session"){it(target);true})}
                                }
                                Box {
                                Row(Modifier.fillMaxWidth().heightIn(min=36.dp).combinedClickable(onLongClick={rowMenu=true},onClick={
                                    collapsed=if(target.key in collapsed) collapsed-target.key else collapsed+target.key
                                }).semantics {customActions=options}.padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                    Text(target.session.label,color=colors.onSurfaceVariant,style=ExpressiveType.group)
                                    if(host==null) Text(target.server.label,color=colors.secondary,style=ExpressiveType.detail)
                                }
                                if(rowMenu) RowOptions(true,{rowMenu=false},options)
                                }
                            }
                            if(target.key !in collapsed) itemsIndexed(tabs,key={_,tab->sidebarTabKey(target,tab)}) {i,tab->
                                val key=sidebarTabKey(target,tab)
                                val active=target.key==current && tab.id==tabId
                                WorkspaceMenuRow(tab.program.displayNameForTitle(tab.displayTitle(i+1)),active,revealed==key,{revealed=if(it) key else null},
                                    {actions.openTab(target,tab)},actions.tabActions(SidebarTabTarget(target,tab)),icon={bg->
                                        FannedPrograms(List((tab.blocks?.size ?: 1).coerceIn(1,2)){tab.program},0,bg,
                                            working[target.server]?.get(target.session.id to tab.id)?.working==true,active,useProgramColors=true)
                                    },options=reorderRowActions(target.tabItems.orEmpty().map {it.id},tab.id, actions.moveTab?.let {move->
                                        {_,before->move(SidebarTabTarget(target,tab),before)}
                                    }))
                            }
                        }
                    }
                }
            }
            Row(Modifier.navigationBarsPadding().fillMaxWidth().padding(start=12.dp,end=12.dp,bottom=8.dp),
                horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
                Row(Modifier.selectableGroup(), horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                    for (isActivity in listOf(false, true)) {
                        val selected = isActivity == activity
                        val shape = if (isActivity) RoundedCornerShape(6.dp,24.dp,24.dp,6.dp)
                            else RoundedCornerShape(24.dp,6.dp,6.dp,24.dp)
                        Box(Modifier.size(52.dp,48.dp).clip(shape)
                            .background(if (selected) colors.surfaceContainerHighest else colors.surfaceContainer)
                            .selectable(selected=selected, role=Role.Tab, onClick={onActivity(isActivity)})
                            .semantics {
                                contentDescription=if (isActivity) "Activity" else "Sessions"
                                if (isActivity && unreadCount>0) stateDescription="Unread activity: $unreadCount"
                            },
                            contentAlignment=Alignment.Center) {
                            BadgedBox(badge={
                                if (isActivity && unreadCount>0) Badge(containerColor=if (LocalTerminalPalette.current.dark)
                                    colors.secondaryContainer else colors.onSecondaryContainer)
                            }) {
                                ChromeSymbol(if (isActivity) ChromeIcon.EYE else ChromeIcon.WINDOW_STACK,
                                    Modifier.size(22.dp),if (selected) colors.onSurface else colors.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                ExpressiveIcon(ChromeIcon.ADD,"New session",{onNew(host)},Modifier.size(56.dp,52.dp),colors.primary,colors.onPrimary,18)
            }
        }
    }
}

@Composable internal fun ExpressiveCatalogPanel(wide: Boolean,onDismiss: ()->Unit,content: @Composable ()->Unit) {
    if (!wide) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
        return
    }
    Box(Modifier.fillMaxSize()) {
        Spacer(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha=.4f))
            .clickable(indication=null,interactionSource=null,onClick=onDismiss))
        Surface(
            modifier = Modifier.width(440.dp).fillMaxHeight(),
            shape = RoundedCornerShape(topEnd = 32.dp, bottomEnd = 32.dp),
            color = MaterialTheme.colorScheme.background,
        ) { content() }
    }
}
