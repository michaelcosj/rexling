package dev.shulhi.rex

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

@Composable internal fun FannedPrograms(programs: List<ProgramIdentity>, focus: Int, backing: Color) {
    val layers=(listOf(focus)+programs.indices.filter {it!=focus}).distinct().mapNotNull(programs::getOrNull).take(3)
    Box(Modifier.width(28.dp+5.dp*(layers.size-1).coerceAtLeast(0)).height(32.dp),contentAlignment=Alignment.CenterStart) {
        for(index in layers.indices.reversed()) {
            Box(Modifier.offset(x=5.dp*index).rotate(if(layers.size==1) 0f else if(index==0) -5f else 7f*index)
                .background(backing,RoundedCornerShape(7.dp)).padding(2.dp)) {ProgramIcon(layers[index],Modifier.size(24.dp))}
        }
    }
}

@Composable internal fun ExpressiveTabs(windows: List<WindowItem>,selected: String,client: RexConnection,state: AppState,
    session: String,host: String,onSidebar: ()->Unit,onDismiss: ()->Unit,onRename: (WindowItem)->Unit,onClose: (WindowItem)->Unit) {
    val colors=MaterialTheme.colorScheme
    var held by remember(selected) {mutableStateOf<String?>(null)}
    val target=windows.firstOrNull {it.id==(held ?: selected)} ?: windows.firstOrNull()
    fun block(w: WindowItem)=w.blocks.getOrNull(client.tabPaneIndex(w))
    fun program(w: WindowItem)=state.programs[block(w)?.id] ?: ProgramIdentity.Terminal
    fun title(w: WindowItem)=program(w).paneTitle(block(w)?.label.orEmpty(),state.titles[block(w)?.id].orEmpty()).ifBlank {w.label}
    fun select(w: WindowItem) {
        if(held!=null) held=null else {client.selectWindow(w.id);onDismiss()}
    }
    BackHandler {if(held!=null) held=null else onDismiss()}
    val palette=LocalTerminalPalette.current
    Column(Modifier.fillMaxSize().background(colors.background).clickable(interactionSource=null,indication=null) {held=null}
        .navigationBarsPadding().padding(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Row(Modifier.weight(1f).fillMaxWidth().padding(top=16.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            val width=androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
            for(w in windows.sortedBy {it.id!=selected}) {
                val frame=client.paneFrames[block(w)?.id]
                Box(Modifier.width(if(w.id==selected) width*.69f else width*.15f).fillMaxHeight().clip(RoundedCornerShape(36.dp))
                    .background(colors.surface),contentAlignment=Alignment.Center) {
                    if(frame!=null) AndroidView(factory={TerminalView(it).apply {interactive=false;isFocusable=false}},
                        update={it.palette=palette;it.screen=frame},modifier=Modifier.fillMaxSize())
                    else ProgramIcon(program(w),Modifier.size(28.dp))
                    Box(Modifier.matchParentSize().clickable(role=Role.Button,onClickLabel="Open "+title(w)) {select(w)})
                }
            }
        }
        if(target!=null) {
            Row(Modifier.fillMaxWidth().padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                ProgramIcon(program(target),Modifier.size(38.dp))
                Text(title(target),Modifier.weight(1f).padding(start=8.dp),fontSize=32.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
                ExpressiveIcon(ChromeIcon.EDIT,"Rename tab",{onRename(target)},Modifier.size(48.dp),colors.primaryContainer,colors.onPrimaryContainer)
                ExpressiveIcon(ChromeIcon.CLOSE,"Close tab",{onClose(target)},Modifier.size(48.dp),colors.errorContainer,colors.onErrorContainer)
            }
            val path=state.directories[block(target)?.id]?.trimEnd('/')?.substringAfterLast('/').orEmpty()
            Text(listOfNotNull(path.takeIf {held!=null && it.isNotBlank()},"$session on $host").joinToString(" · "),
                Modifier.clickable(onClickLabel="Open sidebar",onClick=onSidebar).padding(horizontal=12.dp,vertical=8.dp))
        }
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            ExpressiveIcon(ChromeIcon.CLOSE,"Close tabs",onDismiss,fill=colors.primary,ink=colors.onPrimary,radius=30)
            Row(Modifier.weight(1f).clip(CircleShape).background(colors.surfaceContainer).horizontalScroll(rememberScrollState()).padding(4.dp),
                horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                windows.forEach {w->
                    val fill=when(w.id) {held->colors.primary;selected->colors.primaryContainer;else->colors.surfaceContainerLowest}
                    Row(Modifier.height(52.dp).widthIn(max=140.dp).clip(CircleShape).background(fill)
                        .combinedClickable(onLongClickLabel="Target tab",onLongClick={held=w.id},onClick={select(w)})
                        .semantics {customActions=listOf(CustomAccessibilityAction("Rename tab"){onRename(w);true},CustomAccessibilityAction("Close tab"){onClose(w);true})}
                        .padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically) {
                        FannedPrograms(client.tabPrograms(w),client.tabPaneIndex(w),fill)
                        Text(title(w),maxLines=1,overflow=TextOverflow.Ellipsis,color=if(w.id==held) colors.onPrimary else colors.onSurface)
                    }
                }
            }
            ExpressiveIcon(ChromeIcon.ADD,"New tab",{client.createTab();onDismiss()},fill=colors.tertiaryContainer,ink=colors.onTertiaryContainer,radius=32)
        }
    }
}
