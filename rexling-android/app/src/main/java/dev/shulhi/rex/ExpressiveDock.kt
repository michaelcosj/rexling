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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable internal fun WorkingWave(modifier: Modifier) {
    val phase=if(android.animation.ValueAnimator.areAnimatorsEnabled()) {
        androidx.compose.animation.core.rememberInfiniteTransition(label="Working wave").animateFloat(
            0f,1f,androidx.compose.animation.core.infiniteRepeatable(
                androidx.compose.animation.core.tween(1600,easing=androidx.compose.animation.core.LinearEasing)),label="Wave phase")
    } else remember {mutableFloatStateOf(0f)}
    val ink=MaterialTheme.colorScheme.primary
    Canvas(modifier.semantics {stateDescription="Working"}) {
        val path=androidx.compose.ui.graphics.Path()
        for(x in 0..size.width.toInt()) {
            val y=size.height*(.5f+.28f*kotlin.math.sin((x/size.width*3f-phase.value)*2f*Math.PI.toFloat()))
            if(x==0) path.moveTo(0f,y) else path.lineTo(x.toFloat(),y)
        }
        drawPath(path,ink,style=androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
    }
}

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

@Composable internal fun ExpressivePanePill(blocks: List<BlockItem>, selected: String,
    programs: Map<String,ProgramIdentity>, working: Set<String>, onPane: (String)->Unit,onList: ()->Unit) {
    if(blocks.size<2) return
    val colors=MaterialTheme.colorScheme
    val pillHeight=(LocalExpressiveSpacing.current ?: ExpressiveSpacing.Comfortable).pill
    Row(Modifier.widthIn(max=260.dp).shadow(5.dp,CircleShape,clip=false).clip(CircleShape).background(colors.surfaceContainer)
        .horizontalScroll(rememberScrollState()).padding(3.dp),verticalAlignment=Alignment.CenterVertically) {
        blocks.forEach {block->
            val active=block.id==selected
            val width by androidx.compose.animation.core.animateDpAsState(if(active) 46.dp else 34.dp,MaterialTheme.motionScheme.fastSpatialSpec(),label="Selected pane width")
            Box(Modifier.size(width,pillHeight-6.dp).clip(CircleShape)
                .background(if(active) colors.surfaceVariant else Color.Transparent)
                .combinedClickable(onLongClickLabel="Pane list",onLongClick=onList,onClick={onPane(block.id)})
                .semantics {contentDescription=block.label.ifBlank {"Pane"};this.selected=active},contentAlignment=Alignment.Center) {
                ProgramIcon(programs[block.id] ?: ProgramIdentity.Loading,Modifier.size(16.dp),colors.onSurface)
                if(block.id in working) WorkingWave(Modifier.align(Alignment.BottomCenter).size(18.dp,4.dp))
            }
        }
    }
}

@Composable internal fun ExpressiveDock(title: String,context: String,tabs: Int,attention: Int,
    onTabs: ()->Unit,onSidebar: ()->Unit,onPrevious: (()->Unit)?,onNext: ()->Unit,onActivity: ()->Unit,
    onSettings: ()->Unit,onKeyboard: ()->Unit,externalKeyboard: Boolean=false,pill: @Composable ()->Unit) {
    val colors=MaterialTheme.colorScheme
    val spacing=LocalExpressiveSpacing.current ?: ExpressiveSpacing.Comfortable
    Box(Modifier.fillMaxWidth().background(Color(LocalTerminalPalette.current.background)).windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
        .height(spacing.reserved-spacing.bottom).padding(horizontal=spacing.margin)) {
        Row(Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(bottom=4.dp),
            horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
            Row(Modifier.weight(1f).height(spacing.barHeight).shadow(6.dp,CircleShape,clip=false).clip(CircleShape).background(colors.surfaceContainer)
                .padding(spacing.padding),verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.size(spacing.button).clip(CircleShape)
                    .then(if(onPrevious!=null) Modifier.upwardFlick("tabs","Previous tab",onPrevious) else Modifier)
                    .combinedClickable(onLongClickLabel="Open sidebar",onLongClick=onSidebar,onClick=onTabs)
                    .semantics {contentDescription="Tabs, $tabs"},contentAlignment=Alignment.Center) {
                    Box(Modifier.size(if(tabs<100) 27.dp else 32.dp).border(2.5.dp,colors.onSurface,RoundedCornerShape(8.dp)),
                        contentAlignment=Alignment.Center) {
                        Text(tabs.toString(),color=colors.onSurface,fontSize=14.sp,lineHeight=16.sp,fontWeight=FontWeight.Bold,maxLines=1)
                    }
                }
                Column(Modifier.weight(1f).clickable(onClickLabel="Next pane",onClick=onNext).padding(horizontal=4.dp)) {
                    Text(title,color=colors.onSurface,fontWeight=FontWeight.Bold,fontSize=15.sp,lineHeight=19.sp,letterSpacing=0.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                    Text(context,fontSize=12.sp,lineHeight=16.sp,letterSpacing=0.sp,maxLines=1,overflow=TextOverflow.Ellipsis,color=colors.onSurfaceVariant)
                }
                ExpressiveIcon(ChromeIcon.EYE,"Activity",onActivity,Modifier.size(spacing.button),fill=Color.Transparent,badge=attention,iconSize=28.dp,shape=RoundedCornerShape(8.dp))
                ExpressiveIcon(ChromeIcon.MORE,"Settings",onSettings,Modifier.size(spacing.button),fill=Color.Transparent,iconSize=28.dp)
            }
            if(externalKeyboard) Spacer(Modifier.size(spacing.barHeight)) else ExpressiveIcon(ChromeIcon.KEYBOARD,"Show keyboard",onKeyboard,Modifier.size(spacing.barHeight).shadow(6.dp,RoundedCornerShape(22.dp)),colors.primary,colors.onPrimary,22,iconSize=34.dp)
        }
        Box(Modifier.align(Alignment.TopCenter).offset(y=spacing.reserved-spacing.bottom-4.dp-spacing.barHeight-spacing.pill+8.dp)) {pill()}
    }
}

@Composable internal fun ExpressiveKeyboardButton(typing: Boolean,onClick: ()->Unit,modifier: Modifier=Modifier,enabled: Boolean=true,onPaste: (() -> Unit)?=null) {
    val spacing=LocalExpressiveSpacing.current ?: ExpressiveSpacing.Comfortable
    val scheme=MaterialTheme.colorScheme
    val spring=MaterialTheme.motionScheme.fastSpatialSpec<androidx.compose.ui.unit.Dp>()
    val width by androidx.compose.animation.core.animateDpAsState(if(typing) 48.dp else spacing.barHeight,spring,label="Keyboard width")
    val height by androidx.compose.animation.core.animateDpAsState(if(typing) 36.dp else spacing.barHeight,spring,label="Keyboard height")
    val top by androidx.compose.animation.core.animateDpAsState(if(typing) 3.dp else spacing.reserved-spacing.bottom-spacing.barHeight-4.dp,spring,label="Keyboard position")
    val fill by androidx.compose.animation.animateColorAsState(if(typing) scheme.surfaceContainer else scheme.primary,
        MaterialTheme.motionScheme.fastEffectsSpec(),label="Keyboard surface")
    ExpressiveIcon(if(typing) ChromeIcon.HIDE_KEYBOARD else ChromeIcon.KEYBOARD,if(typing) "Hide keyboard" else "Show keyboard",
        onClick,modifier.padding(end=if(typing) 8.dp else spacing.margin).offset(y=top).size(width,height).shadow(if(typing) 5.dp else 6.dp,RoundedCornerShape(if(typing) 15.dp else 22.dp),clip=false),
        fill,if(typing) scheme.onSurface else scheme.onPrimary,if(typing) 15 else if(spacing.compact) 18 else 22,enabled=enabled,onHold=onPaste,iconSize=if(typing) 24.dp else 34.dp)
}

@Composable internal fun TypingControls(sources: List<ActivitySource>,wide: Boolean,onActivity: ()->Unit,
    onKeyboard: ()->Unit,ready: Boolean,onPaste: (() -> Unit)?,pill: @Composable ()->Unit) {
    val unread=remember(sources) {
        sources.filter {it.connected}.flatMap {source->source.items.distinctBy {it.key}.filter {it.notifiable && it.key !in source.seen}}
    }
    val needs=unread.count {it.state==ActivityState.BLOCKED || it.state==ActivityState.ERROR}
    BoxWithConstraints(Modifier.fillMaxWidth().height(42.dp).zIndex(1f).background(Color(LocalTerminalPalette.current.background))) {
        val endWidth=if(unread.isEmpty()) 56.dp else 108.dp
        if(!wide) Box(Modifier.align(Alignment.BottomCenter).offset(y=10.dp).widthIn(max=(maxWidth-endWidth*2).coerceAtLeast(0.dp))) {pill()}
        Row(Modifier.align(Alignment.CenterEnd).padding(end=8.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            if(unread.isNotEmpty()) ExpressiveIcon(ChromeIcon.EYE,"New activity",onActivity,Modifier.size(48.dp,36.dp),
                MaterialTheme.colorScheme.surfaceContainer,radius=15,badge=needs,showDot=needs==0)
            if(wide) ExpressiveIcon(ChromeIcon.HIDE_KEYBOARD,"Hide keyboard",onKeyboard,Modifier.size(48.dp,36.dp),
                MaterialTheme.colorScheme.surfaceContainer,radius=15,enabled=ready,onHold=onPaste)
            else Spacer(Modifier.size(48.dp,36.dp))
        }
    }
}
