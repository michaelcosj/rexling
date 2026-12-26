package dev.shulhi.rex

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import androidx.compose.ui.unit.sp

@Composable internal fun ExpressiveIcon(icon: ChromeIcon, label: String, onClick: ()->Unit,
    modifier: Modifier=Modifier.size(52.dp), fill: Color=MaterialTheme.colorScheme.surfaceContainerLowest,
    ink: Color=MaterialTheme.colorScheme.onSurface, radius: Int=20, badge: Int=0,showDot: Boolean=false,enabled: Boolean=true,onHold: (() -> Unit)?=null,
    shape: androidx.compose.ui.graphics.Shape=RoundedCornerShape(radius.dp),
    iconSize: androidx.compose.ui.unit.Dp=24.dp) {
    val interaction=remember {MutableInteractionSource()}
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if(pressed) .95f else 1f,MaterialTheme.motionScheme.fastSpatialSpec(),label="Control press")
    Box(modifier.graphicsLayer {scaleX=scale;scaleY=scale}.clip(shape).background(fill).combinedClickable(interactionSource=interaction,indication=LocalIndication.current,enabled=enabled,role=Role.Button,onLongClick=onHold,onClick=onClick)
        .semantics {contentDescription=label},contentAlignment=Alignment.Center) {
        ChromeSymbol(icon,Modifier.size(iconSize),ink)
        if(showDot) Badge(Modifier.align(Alignment.TopEnd).padding(4.dp),containerColor=MaterialTheme.colorScheme.primary)
        if(badge>0) Badge(Modifier.align(Alignment.TopEnd).padding(top=2.dp,end=2.dp),containerColor=MaterialTheme.colorScheme.onTertiaryContainer) {
            Text(badge.toString(),color=MaterialTheme.colorScheme.tertiaryContainer)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable internal fun WorkingTile(modifier: Modifier, color: Color, glyphScale: Float = 1f) {
    if (android.animation.ValueAnimator.areAnimatorsEnabled()) {
        LoadingIndicator(modifier.scale(glyphScale), color = color)
    } else {
        LoadingIndicator(progress = { 0f }, modifier = modifier.scale(glyphScale), color = color)
    }
}

private val ColorScheme.dockFill: Color
    get() = if (surface.luminance() > .5f) surface else surfaceContainer

private val ColorScheme.dockHighlight: Color
    get() = if (surface.luminance() > .5f) surfaceVariant else surfaceContainerHigh

@Composable internal fun BoxScope.ExpressiveUnreadDot(tag: String) {
    UnreadDot(tag, outline=Color.White, fill=expressiveLight.onSecondaryContainer)
}

@Composable internal fun ExpressivePanePill(blocks: List<BlockItem>, selected: String,
    programs: Map<String,ProgramIdentity>, working: Set<String>, onPane: (String)->Unit,onList: ()->Unit, unreadPanes: Map<String,Int> = emptyMap()) {
    if (blocks.size < 2 && blocks.none { it.id in unreadPanes }) return
    val colors = MaterialTheme.colorScheme
    Row(Modifier.padding(start = 4.dp).horizontalScroll(rememberScrollState())) {
        for (block in blocks) {
            val active = block.id == selected
            val busy = block.id in working
            Box(Modifier.size(46.dp,44.dp).clip(CircleShape)
                .background(if(active && !busy) colors.dockHighlight else Color.Transparent)
                .combinedClickable(role=Role.Button, onLongClickLabel="Pane list", onLongClick=onList, onClick={onPane(block.id)})
                .semantics {
                    contentDescription = block.label.ifBlank { "Pane" }
                    this.selected = active
                    when {
                        block.id in unreadPanes -> stateDescription = if (busy) "Working, unread activity" else "Unread activity"
                        busy -> stateDescription = "Working"
                    }
                },
                contentAlignment=Alignment.Center) {
                if (busy) WorkingTile(Modifier.size(44.dp),
                    if (active && colors.surface.luminance() < .5f) colors.dockHighlight else colors.surfaceContainerHighest, glyphScale = 1.38f)
                ProgramIcon(programs[block.id] ?: ProgramIdentity.Terminal, Modifier.size(if (busy) 16.dp else 21.dp),
                    if(active) colors.onSurface else colors.secondary)
                if (block.id in unreadPanes) ExpressiveUnreadDot("Pane unread dot ${block.id}")
            }
        }
    }
}

@Composable internal fun ExpressiveDock(tabTitle: String, session: String, tabs: Int, attention: Int, menuOpen: Boolean,
    anotherTabWorking: Boolean, onTabs: ()->Unit, onSessions: ()->Unit, onPrevious: (()->Unit)?,
    onActivity: ()->Unit, onKeyboard: ()->Unit, wide: Boolean=false, haze: HazeState?=null, panes: @Composable ()->Unit) {
    val colors=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(start=12.dp,end=12.dp,bottom=8.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        BoxWithConstraints((if(wide) Modifier.width(531.dp) else Modifier.weight(1f)).height(52.dp)
            .clip(CircleShape)
            .then(if (haze == null) Modifier.background(colors.dockFill)
                else Modifier.chromeBlur(haze, colors.dockFill, opacity = .68f, radius = 18.dp, desaturate = false))
            .border(1.dp,colors.outlineVariant,CircleShape).padding(3.dp)) {
            val narrow = maxWidth < 260.dp
            val paneLimit=(maxWidth-96.dp-if(attention>0) 44.dp else 0.dp).coerceAtLeast(0.dp)
            Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically) {
                Row(Modifier.weight(1f).height(44.dp).clip(CircleShape)
                    .background(if(menuOpen) colors.dockHighlight else Color.Transparent)
                    .then(if(onPrevious!=null) Modifier.upwardFlick("tabs","Previous tab",onPrevious) else Modifier)
                    .combinedClickable(role=Role.Button,onLongClickLabel="Sessions",onLongClick=onSessions,onClick=onTabs)
                    .semantics {
                        contentDescription="Tabs, $tabs"
                        if (anotherTabWorking) stateDescription="Another tab is working"
                    }.padding(horizontal=if(narrow) 5.dp else 10.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(if(narrow) 4.dp else 8.dp)) {
                    Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                        if (anotherTabWorking) {
                            WorkingTile(Modifier.fillMaxSize(), colors.surfaceContainerHighest)
                        } else {
                            Spacer(Modifier.size(24.dp).background(colors.outlineVariant.copy(alpha = .65f), CircleShape))
                        }
                        Text(tabs.toString(), color = colors.onSurfaceVariant,
                            style = ExpressiveType.count.copy(fontWeight = FontWeight.Medium), maxLines = 1)
                    }
                    Column(verticalArrangement = Arrangement.Center) {
                        Text(tabTitle, color = colors.onSurface, style = ExpressiveType.group,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (session.isNotBlank()) Text(session, color = colors.secondary,
                            style = ExpressiveType.detail.copy(fontSize = 12.sp, lineHeight = 16.sp),
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Box(Modifier.widthIn(max=paneLimit)) { panes() }
                if(attention>0) ExpressiveIcon(ChromeIcon.EYE,"Activity",onActivity,Modifier.size(44.dp),
                    fill=colors.secondaryContainer,ink=colors.onSecondaryContainer,shape=CircleShape)
            }
        }
        if(wide) Spacer(Modifier.weight(1f))
        ExpressiveIcon(ChromeIcon.KEYBOARD,"Show keyboard",onKeyboard,Modifier.size(56.dp,52.dp),
            colors.primary,colors.onPrimary,18)
    }
}

@Composable internal fun PaneNameNotice(id: Pair<String,String>, title: String, modifier: Modifier = Modifier) {
    var previous by remember { mutableStateOf(id) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(id) {
        if(id != previous) {
            previous=id
            shown=true
            kotlinx.coroutines.delay(1800)
            shown=false
        }
    }
    if(shown) Box(modifier.height(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary)
        .semantics { liveRegion=LiveRegionMode.Polite }.padding(horizontal=14.dp),contentAlignment=Alignment.Center) {
        Text(title,style=ExpressiveType.group,color=MaterialTheme.colorScheme.onPrimary,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

@Composable internal fun TypingControls(showActivityEye: Boolean, onActivity: ()->Unit,
    onKeyboard: ()->Unit, ready: Boolean, onPaste: (() -> Unit)?, panes: @Composable () -> Unit = {}) {
    val colors=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(end=12.dp,bottom=8.dp),horizontalArrangement=Arrangement.End) {
        Box(Modifier.weight(1f), contentAlignment=Alignment.CenterEnd) { panes() }
        if(showActivityEye) {
            ExpressiveIcon(ChromeIcon.EYE,"Activity",onActivity,Modifier.size(50.dp,44.dp),
                colors.secondaryContainer,colors.onSecondaryContainer,shape=RoundedCornerShape(22.dp,7.dp,7.dp,22.dp))
            Spacer(Modifier.width(2.dp))
        }
        ExpressiveIcon(ChromeIcon.HIDE_KEYBOARD,"Hide keyboard",onKeyboard,Modifier.size(50.dp,44.dp),
            fill=colors.surfaceContainer,enabled=ready,onHold=onPaste,
            shape=if(showActivityEye) RoundedCornerShape(7.dp,22.dp,22.dp,7.dp) else CircleShape)
    }
}
