package dev.shulhi.rex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable internal fun ManagePanesDrawer(
    window: WindowItem?,selectedBlock: String,programs: Map<String,ProgramIdentity>,
    titles: Map<String,String>,directories: Map<String,String>,enabled: Boolean,canCreatePane: Boolean,
    onPane: (String)->Unit,onNewPane: (String,PaneSplit)->Unit,onClosePane: (BlockItem)->Unit,onClose: ()->Unit,
    onMovePane: (String,String,String?)->Boolean={_,_,_->false},reorderKey: String="",
    onRenamePane: (String,String,String)->Boolean={_,_,_->false},
    onFloatPane: (String,String)->Boolean={_,_->false},
    onDockPane: (String,String,String,PaneSplit)->Boolean={_,_,_,_->false},
    working: Set<String> = emptySet(),sessionLabel: String="",error: String="",hazeState: dev.chrisbanes.haze.HazeState?=null,onAllPanes: (()->Unit)?=null,
    onOpenFiles: (()->Unit)?=null,
    onDownloadSelected: ((BlockItem)->Unit)?=null,
) {
    val selectedWindow=window?.id.orEmpty()
    val panes=window?.blocks.orEmpty()
    val placements=window?.layout.orEmpty().associateBy {it.id}
    val tiledCount=window?.tiledPanes().orEmpty().size
    val hasLayout=panes.isNotEmpty() && panes.all {it.id in placements}
    var rename by remember(reorderKey,selectedWindow) {mutableStateOf<TerminalRenameTarget?>(null)}
    var dock by remember(reorderKey,selectedWindow) {mutableStateOf<String?>(null)}
    var showLayout by rememberSaveable(reorderKey,selectedWindow) {mutableStateOf(false)}
    val preferredHeight=112.dp+76.dp*panes.size.coerceIn(3,7)
    val paneRows: @Composable ColumnScope.()->Unit={
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f,fill=false)) {
            Column(Modifier.fillMaxWidth().height(minOf(preferredHeight,maxHeight))) {
                if(error.isNotBlank()) Text(error,Modifier.padding(horizontal=16.dp,vertical=4.dp),
                    style=SettingsType.detail,color=MaterialTheme.colorScheme.error,maxLines=2,overflow=TextOverflow.Ellipsis)
                val ids=panes.map {it.id}
                val list=rememberLazyListState()
                val drag=remember(reorderKey,selectedWindow) {TabDrag()}
                var revealedRow by remember(reorderKey,selectedWindow) {mutableStateOf<String?>(null)}
                val haptic=LocalHapticFeedback.current
                val edge=with(LocalDensity.current) {32.dp.toPx()}
                val speed=with(LocalDensity.current) {420.dp.toPx()}
                fun move(id: String,before: String?)=onMovePane(selectedWindow,id,before)
                fun reveal(id: String,open: Boolean) {
                    if(open) revealedRow=id else if(revealedRow==id) revealedRow=null
                }
                fun moveBy(id: String,delta: Int): Boolean {
                    val index=ids.indexOf(id);val to=index+delta
                    if(index<0 || to !in ids.indices) return false
                    val order=ids.toMutableList().apply {removeAt(index);add(to,id)}
                    return move(id,order.getOrNull(to+1))
                }
                fun rowModifier(id: String)=Modifier
                    .zIndex(if(drag.id==id) 1f else 0f).graphicsLayer {translationY=drag.translation(id,list)}
                fun rowActions(id: String): List<CustomAccessibilityAction> =
                        if(enabled) buildList {
                            val index=ids.indexOf(id)
                            if(index>0) add(CustomAccessibilityAction("Move up") {moveBy(id,-1)})
                            if(index>=0 && index<ids.lastIndex) add(CustomAccessibilityAction("Move down") {moveBy(id,1)})
                        } else emptyList()
                LaunchedEffect(ids,enabled) {drag.cancel()}
                LaunchedEffect(drag.id) {
                    var previous=withFrameNanos {it}
                    while(drag.id!=null) {
                        val now=withFrameNanos {it};val dt=((now-previous)/1_000_000_000f).coerceAtMost(.05f);previous=now
                        if(!drag.moved) continue
                        val end=list.layoutInfo.viewportEndOffset.toFloat()
                        val velocity=when {
                            drag.pointer<edge -> -((edge-drag.pointer)/edge).coerceIn(0f,1f)
                            drag.pointer>end-edge -> ((drag.pointer-end+edge)/edge).coerceIn(0f,1f)
                            else -> 0f
                        }
                        if(velocity!=0f) {list.scrollBy(velocity*speed*dt);drag.cross(velocity,list)}
                    }
                }
                if(hasLayout) FilterChip(
                    selected=showLayout,onClick={
                        showLayout=!showLayout
                        if(showLayout) list.requestScrollToItem(0)
                    },
                    label={Text(if(showLayout) "Hide map" else "Show map",style=WorkspaceType.row)},
                    leadingIcon={ChromeSymbol(ChromeIcon.SPLIT,Modifier.size(15.dp),LocalContentColor.current)},
                    shape=RoundedCornerShape(percent=50),
                    modifier=Modifier.align(Alignment.End).padding(horizontal=16.dp),
                )
                LazyColumn(Modifier.fillMaxWidth().weight(1f).selectableGroup().semantics {contentDescription="Reorder panes"}
                    .pointerInput(enabled,ids,reorderKey,selectedWindow) {
                        if(enabled) detectTabDrag(
                            start={point->
                                val started=drag.start(ids,list,point.y)
                                if(started) {revealedRow=null;haptic.performHapticFeedback(HapticFeedbackType.LongPress)}
                                started
                            },
                            move={amount->drag.move(amount.y,viewConfiguration.touchSlop,list)},
                            cancel={drag.cancel()},end={
                                val id=drag.id
                                if(id!=null && drag.changed()) move(id,drag.order.getOrNull(drag.order.indexOf(id)+1))
                                drag.cancel()
                            })
                    },state=list,userScrollEnabled=drag.id==null,
                    contentPadding=PaddingValues(horizontal=16.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    if(panes.isEmpty()) item {SwitcherEmpty("No panes yet","Choose a tab or create a new one.")}
                    else if(hasLayout && showLayout) item(key="layout") {
                        PaneLayoutMap(window!!,selectedBlock,programs,titles,enabled,onSelect=onPane)
                        Spacer(Modifier.height(4.dp))
                    }
                    val displayed=if(drag.id==null) panes else drag.order.mapNotNull {id->panes.firstOrNull {it.id==id}}
                    items(displayed,key={it.id}) {block->
                        val program=programs[block.id] ?: ProgramIdentity.Loading
                        val title=program.paneTitle(block.label,titles[block.id].orEmpty())
                        val placement=placements[block.id]
                        val subtitle=listOfNotNull(if(block.id==selectedBlock) "Viewing" else null,if(placement?.floating==true) "Floating" else null,directories[block.id].orEmpty().ifBlank {program.label}).joinToString(" · ")
                        SwitcherItem(title,subtitle,listOf(program),0,block.id==selectedBlock,
                            "Pane $title",enabled,enabled,{
                                if(revealedRow==block.id) reveal(block.id,false) else onPane(block.id)
                            },
                            Modifier.animateItem(fadeInSpec=null,fadeOutSpec=null,placementSpec=if(drag.id==block.id) null else androidx.compose.animation.core.spring()).then(rowModifier(block.id)),
                            rowActions(block.id),revealedRow==block.id,{reveal(block.id,it)},buildList {
                                add(SwitcherRowAction(PaneSplit.RIGHT.label,ChromeIcon.SPLIT_RIGHT,enabled=canCreatePane) {onNewPane(block.id,PaneSplit.RIGHT)})
                                add(SwitcherRowAction(PaneSplit.BELOW.label,ChromeIcon.SPLIT_BELOW,enabled=canCreatePane) {onNewPane(block.id,PaneSplit.BELOW)})
                                add(SwitcherRowAction("Rename pane",ChromeIcon.EDIT) {rename=TerminalRenameTarget(selectedWindow,block.id,false,block.label)})
                                if(placement?.floating==true) {
                                    add(SwitcherRowAction("Dock pane",ChromeIcon.SPLIT,enabled=tiledCount>0) {dock=block.id})
                                } else if(placement!=null) {
                                    add(SwitcherRowAction("Float pane",ChromeIcon.FLOAT,enabled=tiledCount>1) {onFloatPane(selectedWindow,block.id)})
                                }
                                add(SwitcherRowAction("Close pane",ChromeIcon.CLOSE,destructive=true) {onClosePane(block)})
                            },
                            trailing={
                                if(placement!=null) PanePositionMap(
                                    window?.layout.orEmpty(),block.id,
                                    Modifier.size(34.dp,22.dp).testTag("Pane position: ${block.id}"),
                                    ink=null,showOutline=true,
                                )
                            })
                    }
                }
            }
        }
    }
    if(dock==null) {
        var openRow by remember(selectedWindow) {mutableStateOf<String?>(null)}
        WorkspaceMenu(if(isUnfoldedFullScreen()) 531.dp else androidx.compose.ui.unit.Dp.Infinity,onClose) {
            LazyColumn(Modifier.weight(1f,fill=false)) {
                if (onDownloadSelected != null) items(window?.fileBrowsers.orEmpty(), key={it.id}) { browser ->
                    WorkspaceMenuRow(browser.label, false, false, {}, { onPane(browser.id) },
                        emptyList(), icon={ChromeSymbol(ChromeIcon.FOLDER,Modifier.size(22.dp),MaterialTheme.colorScheme.onSurfaceVariant)},
                        subtitle="Download selected file", enabled=enabled,
                        trailing={ExpressiveIcon(ChromeIcon.DOWN,"Download selected file",{onDownloadSelected(browser)},
                            Modifier.size(48.dp),enabled=enabled)})
                }
                items(panes.filterNot { p -> window?.fileBrowsers.orEmpty().any { it.id == p.id } },key={it.id}) {block->
                    val program=programs[block.id] ?: ProgramIdentity.Terminal
                    val title=program.displayNameForTitle(program.paneTitle(block.label,titles[block.id].orEmpty()))
                    val active=block.id==selectedBlock
                    val floating=placements[block.id]?.floating==true
                    val actions=listOf(
                        SwitcherRowAction(PaneSplit.RIGHT.label,ChromeIcon.SPLIT_RIGHT,canCreatePane){onNewPane(block.id,PaneSplit.RIGHT)},
                        SwitcherRowAction(PaneSplit.BELOW.label,ChromeIcon.SPLIT_BELOW,canCreatePane){onNewPane(block.id,PaneSplit.BELOW)},
                        SwitcherRowAction("Rename pane",ChromeIcon.EDIT,enabled){rename=TerminalRenameTarget(selectedWindow,block.id,false,block.label)},
                        if(floating) SwitcherRowAction("Dock pane",ChromeIcon.SPLIT,enabled && tiledCount>0){dock=block.id}
                        else SwitcherRowAction("Float pane",ChromeIcon.FLOAT,enabled && tiledCount>1){onFloatPane(selectedWindow,block.id)},
                        SwitcherRowAction("Close pane",ChromeIcon.CLOSE,enabled,destructive=true){onClosePane(block)}
                    )
                    WorkspaceMenuRow(title,active,openRow==block.id,{openRow=if(it) block.id else null},
                        {if(enabled) onPane(block.id)},actions,icon={FannedPrograms(listOf(program),0,it,block.id in working,active)},
                        options=if(enabled) reorderRowActions(panes.map {it.id},block.id){id,before->onMovePane(selectedWindow,id,before)} else emptyList(),
                        trailing={PanePositionMap(window?.layout.orEmpty(),block.id,Modifier.size(34.dp,24.dp).testTag("Pane position: ${block.id}"),
                            ink=MaterialTheme.colorScheme.onSurface,showOutline=false)})
                }
            }
            MenuFooter(buildList {
                add(SwitcherRowAction(PaneSplit.RIGHT.label,ChromeIcon.SPLIT_RIGHT,canCreatePane){onNewPane(selectedBlock,PaneSplit.RIGHT)})
                add(SwitcherRowAction(PaneSplit.BELOW.label,ChromeIcon.SPLIT_BELOW,canCreatePane){onNewPane(selectedBlock,PaneSplit.BELOW)})
                onOpenFiles?.let {add(SwitcherRowAction("Open Files",ChromeIcon.FOLDER,canCreatePane,run=it))}
                if(onAllPanes!=null) add(SwitcherRowAction("All panes",ChromeIcon.MULTI_PANE_LAYOUT,run=onAllPanes))
            })
        }
    }
    else if(dock==null) SettingsDrawer("Pane list","Close pane list",onClose,hazeState,
        onBack=onClose,backDescription="Back from pane list",showClose=false,headerActions={
        if(onAllPanes!=null) TextButton(onClick=onAllPanes) {Text("All panes",style=WorkspaceType.row)}
    }) {paneRows()
    }
    rename?.let {target->
        TerminalRenameSheet(target,enabled && panes.any {it.id==target.id},
            onSave={label->onRenamePane(target.window,target.id,label)},onClose={rename=null},hazeState=hazeState)
    }
    dock?.let {id->
        DockPaneSheet(window,programs,titles,enabled && window?.floatingPanes()?.any {it.id==id}==true,hazeState,
            onDock={anchor,split->onDockPane(selectedWindow,id,anchor,split)},onClose={dock=null})
    }
}

@Composable private fun SwitcherEmpty(title: String,description: String) {
    Column(Modifier.fillMaxWidth().padding(vertical=24.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Text(title,style=WorkspaceType.pane)
        Text(description,style=SettingsType.paneDetail,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable private fun SwitcherItem(title: String,subtitle: String,programs: List<ProgramIdentity>,focus: Int,active: Boolean,
    description: String,enabled: Boolean,canOpen: Boolean,onSelect: ()->Unit,modifier: Modifier,
    reorderActions: List<CustomAccessibilityAction>,revealed: Boolean,onReveal: (Boolean)->Unit,actions: List<SwitcherRowAction>,
    trailing: @Composable ()->Unit={}) {
    val scheme=MaterialTheme.colorScheme
    SwitcherSwipeRow(revealed,onReveal,actions,enabled,modifier,
        shape=RoundedCornerShape(33.dp),actionHeight=56.dp) {
        Row(Modifier.fillMaxWidth().heightIn(min=66.dp).background((if(active) scheme.primary else scheme.surface))
            .selectable(active,enabled=canOpen,role=Role.RadioButton,onClick=onSelect)
            .semantics {
                contentDescription=description
                stateDescription=if(active) "Selected" else ""
                customActions=if(enabled) reorderActions+actions.filter {it.enabled}.map {action->
                    CustomAccessibilityAction(action.label) {onReveal(false);action.run();true}
                } else emptyList()
            }.padding(start=8.dp,end=12.dp,top=4.dp,bottom=4.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {

            Box(Modifier.width(36.dp),contentAlignment=Alignment.Center) {ProgramStack(programs,focus,fixedSlot=true)}
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(1.dp)) {
                Text(title,style=WorkspaceType.pane,color=if(active) scheme.onPrimary else if(active) scheme.primary else scheme.onSurface,maxLines=1,overflow=TextOverflow.Ellipsis)
                Text(subtitle,style=SettingsType.paneDetail,color=if(active) scheme.onPrimary else scheme.onSurfaceVariant,maxLines=1,overflow=TextOverflow.Ellipsis)
            }
            trailing()
        }
    }
}
