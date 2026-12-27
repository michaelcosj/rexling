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
        .semantics {contentDescription=label;if(showDot) stateDescription="Unread activity"},contentAlignment=Alignment.Center) {
        ChromeSymbol(icon,Modifier.size(iconSize),ink)
        if(showDot) ExpressiveUnreadDot("Unread dot $label")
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
    UnreadDot(tag, outline=Color.White)
}

internal data class SwipeMap(val layout: List<PanePlacement>, val pane: String)

@Composable internal fun ExpressivePanePill(blocks: List<BlockItem>, selected: String,
    programs: Map<String,ProgramIdentity>, working: Set<String>, onPane: (String)->Unit,onList: ()->Unit, unreadPanes: Map<String,Int> = emptyMap(), swipeMap: SwipeMap?=null, compactIcons: Boolean=false) {
    if (blocks.size < 2 && blocks.none { it.id in unreadPanes }) return
    val colors = MaterialTheme.colorScheme
    val scroll=rememberScrollState()
    if(swipeMap!=null) {
        Box(Modifier.padding(start=4.dp).size(46.dp*blocks.size,44.dp),contentAlignment=Alignment.Center) {
            PanePositionMap(swipeMap.layout,swipeMap.pane,Modifier.size(58.dp,36.dp).semantics {
                contentDescription="Pane switch layout"
                stateDescription=swipeMap.pane
            }, highContrast=colors.surface.luminance()<.45f)
        }
        return
    }
    Row(Modifier.padding(start = 4.dp).horizontalScroll(scroll)) {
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
                ProgramIcon(programs[block.id] ?: ProgramIdentity.Terminal, Modifier.size(if(compactIcons) 15.dp else if (busy) 16.dp else 21.dp),
                    if(active) colors.onSurface else colors.secondary)
                if (block.id in unreadPanes) ExpressiveUnreadDot("Pane unread dot ${block.id}")
            }
        }
    }
}

@Composable internal fun ExpressiveTopActions(showEye: Boolean, showMenu: Boolean,
    onActivity: () -> Unit, onMenu: () -> Unit, modifier: Modifier=Modifier) {
    if(!showEye && !showMenu) return
    val colors=MaterialTheme.colorScheme
    Row(modifier.shadow(3.dp,CircleShape),horizontalArrangement=Arrangement.spacedBy(2.dp)) {
        if(showEye) ExpressiveIcon(ChromeIcon.EYE,"Activity",onActivity,Modifier.size(44.dp),
            fill=colors.secondaryContainer,ink=colors.onSecondaryContainer,iconSize=22.dp,showDot=true,
            shape=if(showMenu) RoundedCornerShape(22.dp,7.dp,7.dp,22.dp) else CircleShape)
        if(showMenu) ExpressiveIcon(ChromeIcon.MORE,"Terminal menu",onMenu,Modifier.size(44.dp),
            fill=colors.surfaceContainerLowest,iconSize=22.dp,
            shape=if(showEye) RoundedCornerShape(7.dp,22.dp,22.dp,7.dp) else CircleShape)
    }
}

internal val DockKeyboardShape=RoundedCornerShape(18.dp)

internal val DockActionWidth = 56.dp
internal val DockActionHeight = 52.dp

@Composable internal fun DockPrimaryAction(icon: ChromeIcon, label: String, onClick: () -> Unit,
    modifier: Modifier = Modifier, gesture: Modifier = Modifier, joined: Boolean = false,
    iconSize: androidx.compose.ui.unit.Dp = 24.dp) {
    val colors = MaterialTheme.colorScheme
    ExpressiveIcon(icon,label,onClick,modifier.size(DockActionWidth,DockActionHeight).then(gesture),
        fill=colors.primary,ink=colors.onPrimary,iconSize=iconSize,
        shape=if(joined) RoundedCornerShape(7.dp,26.dp,26.dp,7.dp) else DockKeyboardShape)
}

@Composable internal fun SidebarVisibilityButton(expand: Boolean,onClick: ()->Unit,modifier: Modifier,
    shape: androidx.compose.ui.graphics.Shape=DockKeyboardShape) {
    ExpressiveIcon(ChromeIcon.SIDEBAR,
        if(expand) "Show pinned sidebar" else "Hide sidebar",onClick,modifier,
        fill=MaterialTheme.colorScheme.surfaceContainer,iconSize=24.dp,shape=shape)
}

@Composable internal fun ExpressiveDock(tabTitle: String, session: String, tabs: Int, menuOpen: Boolean,
    anotherTabWorking: Boolean, onTabs: ()->Unit, onSessions: ()->Unit, onPrevious: (()->Unit)?,
    onKeyboard: ()->Unit, wide: Boolean=false, haze: HazeState?=null, onLatest: (() -> Unit)?=null, onCompose: (() -> Unit)?=null,onRestoreSidebar: (() -> Unit)?=null, panes: @Composable ()->Unit) {
    val colors=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(start=12.dp,end=12.dp,bottom=8.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        if(onRestoreSidebar!=null) SidebarVisibilityButton(true,onRestoreSidebar,Modifier.size(56.dp,52.dp))
        Box(Modifier.weight(1f)) {
        BoxWithConstraints((if(wide) Modifier.widthIn(max=531.dp) else Modifier).dockMorph(DockPart.Title).fillMaxWidth().height(52.dp)
            .clip(CircleShape)
            .then(if (haze == null) Modifier.background(colors.dockFill)
                else Modifier.chromeBlur(haze, colors.dockFill, opacity = .68f, radius = 18.dp, desaturate = false))
            .border(1.dp,colors.outlineVariant,CircleShape).padding(3.dp)) {
            val narrow = maxWidth < 260.dp
            val paneLimit=(maxWidth-96.dp).coerceAtLeast(0.dp)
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

            }
        }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(2.dp)) {
            if(onLatest!=null) ExpressiveIcon(ChromeIcon.CHEVRONS_DOWN,"Scroll to latest",onLatest,Modifier.size(48.dp,52.dp),
                shape=RoundedCornerShape(26.dp,7.dp,7.dp,26.dp))
            DockPrimaryAction(ChromeIcon.KEYBOARD,"Show keyboard",onKeyboard,Modifier.dockMorph(DockPart.Keyboard),
                gesture=if(onCompose!=null) Modifier.upwardFlick("keyboard","Compose",onCompose) else Modifier,
                joined=onLatest!=null)
        }
    }
}

@Composable internal fun TypingControls(onKeyboard: ()->Unit, ready: Boolean, onPaste: (() -> Unit)?, tabTitle: String="",
    program: ProgramIdentity=ProgramIdentity.Terminal, onTabs: ()->Unit={}, onSessions: (() -> Unit)?=null, onLatest: (() -> Unit)?=null, onCompose: (() -> Unit)?=null,onRestoreSidebar: (() -> Unit)?=null, panes: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal=12.dp).padding(bottom=8.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.End) {
        if(onRestoreSidebar!=null) SidebarVisibilityButton(true,onRestoreSidebar,Modifier.padding(end=4.dp).size(50.dp,44.dp),shape=CircleShape)
        Row(Modifier.weight(1f).padding(end=6.dp),verticalAlignment=Alignment.CenterVertically) {
            if(tabTitle.isNotBlank()) Box(Modifier.weight(1f),contentAlignment=Alignment.CenterStart) {
                TypingTabTitle(tabTitle,program,onTabs,onSessions)
            }
            Box(Modifier.widthIn(max=132.dp)) { panes() }
        }
        TypingKeyboardButtons(onKeyboard,ready,onPaste,onLatest,onCompose)
    }
}

@Composable internal fun TypingTabTitle(tabTitle: String,program: ProgramIdentity,onTabs: ()->Unit,
    onSessions: (() -> Unit)?,panes: (@Composable ()->Unit)?=null) {
    val colors=MaterialTheme.colorScheme
    val surface=Modifier.dockMorph(DockPart.Title).shadow(2.dp,CircleShape).background(colors.surfaceVariant,CircleShape).clip(CircleShape)
    val title: @Composable (Modifier)->Unit = {modifier->
        Row(modifier.combinedClickable(role=Role.Button,onClickLabel="Open tabs",onClick=onTabs,
            onLongClickLabel="Sessions",onLongClick=onSessions)
            .heightIn(min=28.dp).padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            ProgramIcon(program,Modifier.size(14.dp),colors.onSurface)
            Text(tabTitle,style=ExpressiveType.detail.copy(fontWeight=FontWeight.SemiBold),
                color=colors.onSurface,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
    }
    if(panes==null) title(surface) else BoxWithConstraints(surface.fillMaxSize()) {
        val paneLimit=minOf(142.dp,maxWidth*.48f)
        Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically) {
            title(Modifier.weight(1f).fillMaxHeight())
            Box(Modifier.widthIn(max=paneLimit).padding(end=3.dp)) {panes()}
        }
    }
}

@Composable internal fun RowScope.TypingKeyboardButtons(onKeyboard: ()->Unit,ready: Boolean,onPaste: (() -> Unit)?,
    onLatest: (() -> Unit)?,onCompose: (() -> Unit)?) {
    val colors=MaterialTheme.colorScheme
    if(onLatest!=null) {
        ExpressiveIcon(ChromeIcon.CHEVRONS_DOWN,"Scroll to latest",onLatest,Modifier.size(50.dp,44.dp),
            fill=colors.surfaceContainer,shape=RoundedCornerShape(22.dp,7.dp,7.dp,22.dp))
        Spacer(Modifier.width(2.dp))
    }
    ExpressiveIcon(ChromeIcon.HIDE_KEYBOARD,"Hide keyboard",onKeyboard,Modifier.dockMorph(DockPart.Keyboard).size(50.dp,44.dp)
        .then(if(ready && onCompose!=null) Modifier.upwardFlick("keyboard","Compose",onCompose) else Modifier),
        fill=colors.surfaceContainer,enabled=ready,onHold=onPaste,
        shape=if(onLatest!=null) RoundedCornerShape(7.dp,22.dp,22.dp,7.dp) else CircleShape)
}
