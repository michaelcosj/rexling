package dev.shulhi.rex

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.lerp
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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

@Composable internal fun ExpressiveTabs(windows: List<WindowItem>,selected: String,state: AppState,
    frames: Map<String,TerminalScreen>,live: kotlinx.coroutines.flow.StateFlow<TerminalScreen?>,paneIndex: (WindowItem)->Int,
    onSelect: (String)->Unit,onNew: ()->Unit,
    session: String,host: String,onSidebar: ()->Unit,onDismiss: ()->Unit,onRename: (WindowItem)->Unit,onClose: (WindowItem)->Unit,
    barBackdrop: dev.chrisbanes.haze.HazeState?=null) {
    val colors=MaterialTheme.colorScheme
    var held by remember(selected) {mutableStateOf<String?>(null)}
    val ids=windows.map {it.id}
    val swipe=remember(selected) { AnchoredDraggableState(selected) }
    var viewportWidth by remember {mutableIntStateOf(0)}
    val stepPx=(viewportWidth*.72f).coerceAtLeast(1f)
    val anchors=remember(ids,stepPx) { DraggableAnchors { ids.forEachIndexed {i,id->id at -i*stepPx} } }
    SideEffect {
        if(ids.isNotEmpty() && anchors!=swipe.anchors) {
            swipe.updateAnchors(anchors,swipe.currentValue.takeIf {it in ids} ?: selected.takeIf {it in ids} ?: ids.first())
        }
    }
    val position=if(swipe.offset.isFinite()) (-swipe.offset/stepPx).coerceIn(0f,ids.lastIndex.coerceAtLeast(0).toFloat())
        else ids.indexOf(selected).coerceAtLeast(0).toFloat()
    val index=position.roundToInt()
    val previewed=ids.getOrNull(index) ?: selected
    LaunchedEffect(previewed) {held=null}
    val threshold=with(LocalDensity.current) {32.dp.toPx()}
    val fling=AnchoredDraggableDefaults.flingBehavior(swipe,positionalThreshold={minOf(threshold,it/2)})
    val drag=Modifier.anchoredDraggable(swipe,Orientation.Horizontal,enabled=ids.size>1,flingBehavior=fling)
    val scope=rememberCoroutineScope()
    val target=windows.firstOrNull {it.id==(held ?: previewed)} ?: windows.firstOrNull()
    fun block(w: WindowItem)=w.blocks.getOrNull(paneIndex(w))
    fun program(w: WindowItem)=state.programs[block(w)?.id] ?: ProgramIdentity.Terminal
    fun title(w: WindowItem)=program(w).tabTitle(w.label,block(w)?.label.orEmpty(),windows.indexOf(w)+1,state.titles[block(w)?.id].orEmpty())
    fun select(w: WindowItem) {
        if(held!=null) held=null else {onSelect(w.id);onDismiss()}
    }
    BackHandler {if(held!=null) held=null else onDismiss()}
    val palette=LocalTerminalPalette.current
    Column(Modifier.fillMaxSize().background(colors.background).clickable(interactionSource=null,indication=null) {held=null}
        .navigationBarsPadding().padding(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        val spacing=LocalExpressiveSpacing.current ?: ExpressiveSpacing.Comfortable
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top=24.dp,bottom=12.dp)) {
            val count=windows.size.coerceIn(1,3)
            val usable=maxWidth-8.dp*(count-1)
            val weights=if(spacing.compact) listOf(392,68,40) else listOf(378,80,42)
            val total=weights.take(count).sum()
            val previewHeight=maxHeight
            val primaryWidth=usable*(weights[0].toFloat()/total)
            // One keyed card per real tab. Interpolate between adjacent layouts during a drag.
            fun bounds(focus: Int,item: Int): Pair<androidx.compose.ui.unit.Dp,androidx.compose.ui.unit.Dp> {
                val start=(focus-1).coerceIn(0,(windows.size-count).coerceAtLeast(0))
                if(item<start) return 0.dp to 0.dp
                if(item>=start+count) return maxWidth to 0.dp
                var x=0.dp
                for(i in start..item) {
                    val slot=when {
                        i==focus -> 0
                        i<focus -> focus-i
                        else -> i-start
                    }
                    val width=usable*(weights[slot].toFloat()/total)
                    if(i==item) return x to width
                    x+=width+8.dp
                }
                error("Tab outside visible range")
            }
            val left=position.toInt()
            val right=(left+1).coerceAtMost(ids.lastIndex)
            val fraction=position-left
            Box(Modifier.fillMaxSize().onSizeChanged {viewportWidth=it.width}.then(drag).semantics {
                contentDescription="Tab previews"
                customActions=listOfNotNull(
                    ids.getOrNull(index-1)?.let {CustomAccessibilityAction("Previous preview"){scope.launch {swipe.animateTo(it)};true}},
                    ids.getOrNull(index+1)?.let {CustomAccessibilityAction("Next preview"){scope.launch {swipe.animateTo(it)};true}})
            }) {
                if(ids.isNotEmpty()) for(i in (left-2).coerceAtLeast(0)..(right+2).coerceAtMost(ids.lastIndex)) {
                    val (startX,startWidth)=bounds(left,i)
                    val (endX,endWidth)=bounds(right,i)
                    val width=lerp(startWidth,endWidth,fraction)
                    if(width<=0.dp) continue
                    val w=windows[i]
                    key(w.id) {
                    val x=lerp(startX,endX,fraction)
                    val frame=if(w.id==selected) live.collectAsState().value ?: frames[block(w)?.id] else frames[block(w)?.id]
                    Box(Modifier.offset(x=x).width(width).fillMaxHeight().clip(RoundedCornerShape(minOf(36.dp,width/2)))
                        .background(colors.surface),contentAlignment=Alignment.Center) {
                        if(frame!=null) {
                            val previewSize=with(androidx.compose.ui.platform.LocalDensity.current) {
                                minOf((primaryWidth-8.dp).toSp().value/(frame.columns.coerceAtLeast(1)*.61f),
                                    (previewHeight-8.dp).toSp().value/(frame.rows.coerceAtLeast(1)*1.35f)).coerceIn(2f,16f)
                            }
                            AndroidView(factory={TerminalView(it).apply {interactive=false;isFocusable=false}},
                                update={it.palette=palette;it.textSp=previewSize;it.screen=frame},
                                modifier=Modifier.fillMaxHeight().wrapContentWidth(
                                    align=if(i<position) Alignment.End else Alignment.Start,unbounded=true
                                ).width(primaryWidth))
                        } else ProgramIcon(program(w),Modifier.size(28.dp))
                        Box(Modifier.matchParentSize().semantics {contentDescription="Preview "+title(w)}.clickable(role=Role.Button,onClickLabel="Open "+title(w)) {select(w)})
                    }
                }
                }
            }
        }
        if(target!=null) {
            Row(Modifier.fillMaxWidth().padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                ProgramIcon(program(target),Modifier.size(38.dp))
                Text(title(target),Modifier.weight(1f).padding(start=8.dp),color=colors.onSurface,fontSize=20.sp,lineHeight=25.sp,letterSpacing=0.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
                ExpressiveIcon(ChromeIcon.EDIT,"Rename tab",{onRename(target)},Modifier.size(48.dp),colors.primaryContainer,colors.onPrimaryContainer,
                    shape=RoundedCornerShape(topStart=24.dp,topEnd=8.dp,bottomEnd=8.dp,bottomStart=24.dp))
                ExpressiveIcon(ChromeIcon.CLOSE,"Close tab",{onClose(target)},Modifier.size(48.dp),colors.errorContainer,colors.onErrorContainer,
                    shape=RoundedCornerShape(topStart=8.dp,topEnd=24.dp,bottomEnd=24.dp,bottomStart=8.dp))
            }
            val path=state.directories[block(target)?.id]?.trimEnd('/')?.substringAfterLast('/').orEmpty()
            Row(Modifier.padding(horizontal=8.dp).heightIn(min=48.dp).clickable(onClickLabel="Open sidebar",onClick=onSidebar),
                verticalAlignment=Alignment.CenterVertically) {
                Text(listOfNotNull(path.takeIf {held!=null && it.isNotBlank()},"$session on $host").joinToString(" · "),
                    Modifier.weight(1f,fill=false),fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis,color=colors.onSurfaceVariant)
                ChromeSymbol(ChromeIcon.CHEVRON,Modifier.size(20.dp).rotate(-90f),colors.onSurfaceVariant)
            }
        }
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Row(Modifier.weight(1f).height(spacing.barHeight).shadow(6.dp,CircleShape).clip(CircleShape)
                .then(if(barBackdrop!=null) Modifier.chromeBlur(barBackdrop,colors.surfaceContainer,.55f,radius=16.dp,desaturate=false)
                    else Modifier.background(colors.surfaceContainer))
                .padding(spacing.padding),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                ExpressiveIcon(ChromeIcon.CLOSE,"Close tabs",onDismiss,Modifier.size(spacing.button),fill=colors.primary,ink=colors.onPrimary,radius=30)
                BoxWithConstraints(Modifier.weight(1f)) {
                    val chipWidth=((maxWidth-4.dp*(windows.size-1).coerceAtLeast(0))/windows.size.coerceAtLeast(1)).coerceAtLeast(88.dp)
                    val strip=rememberScrollState()
                    val density=LocalDensity.current
                    val step=with(density) { (chipWidth+4.dp).toPx() }
                    val centerInset=with(density) { ((maxWidth-chipWidth)/2).toPx() }
                    LaunchedEffect(swipe,strip,step,centerInset,stepPx) {
                        snapshotFlow {
                            ((if(swipe.offset.isFinite()) -swipe.offset/stepPx else 0f)*step-centerInset)
                                .roundToInt().coerceIn(0,strip.maxValue)
                        }.collect {strip.scrollTo(it)}
                    }
                    val edgeRadius=spacing.barHeight/2-spacing.padding
                    val stripShape=RoundedCornerShape(topEnd=edgeRadius,bottomEnd=edgeRadius)
                    Row(Modifier.clip(stripShape)
                        .then(drag)
                        .horizontalScroll(strip,enabled=false),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                        windows.forEachIndexed {index,w->
                            val fill=when(w.id) {held->colors.primary;previewed->colors.primaryContainer;else->colors.surfaceContainerLowest}
                            val ink=when(w.id) {held->colors.onPrimary;previewed->colors.onPrimaryContainer;else->colors.onSurface}
                            val innerRadius=if(w.id==previewed || w.id==held) edgeRadius else 14.dp
                            val endRadius=if(index==windows.lastIndex) edgeRadius else innerRadius
                            val shape=RoundedCornerShape(topStart=innerRadius,bottomStart=innerRadius,topEnd=endRadius,bottomEnd=endRadius)
                            Row(Modifier.height(spacing.barHeight-spacing.padding*2).width(chipWidth).clip(shape).background(if(barBackdrop!=null && w.id!=held && w.id!=previewed) fill.copy(alpha=.65f) else fill)
                                .combinedClickable(onLongClickLabel="Target tab",onLongClick={held=w.id},onClick={select(w)})
                                .semantics {contentDescription="Tab "+title(w);this.selected=w.id==previewed;customActions=listOf(CustomAccessibilityAction("Rename tab"){onRename(w);true},CustomAccessibilityAction("Close tab"){onClose(w);true})}
                                .padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically) {
                                FannedPrograms(w.blocks.map {state.programs[it.id] ?: ProgramIdentity.Terminal},paneIndex(w),fill)
                                Column(Modifier.padding(start=4.dp)) {
                                    val folder=state.directories[block(w)?.id]?.trimEnd('/')?.substringAfterLast('/').orEmpty()
                                    Text(program(w).label,color=ink,fontWeight=FontWeight.Bold,fontSize=15.sp,lineHeight=19.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                                    Text(folder.ifBlank {title(w)},color=ink,fontSize=12.sp,lineHeight=15.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
            ExpressiveIcon(ChromeIcon.ADD,"New tab",{onNew();onDismiss()},Modifier.size(spacing.barHeight).shadow(6.dp,CircleShape),fill=colors.tertiaryContainer,ink=colors.onTertiaryContainer,radius=32)
        }
    }
}
