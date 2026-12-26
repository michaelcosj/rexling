package dev.shulhi.rex

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable internal fun ExpressiveIcon(icon: ChromeIcon, label: String, onClick: ()->Unit,
    modifier: Modifier=Modifier.size(52.dp), fill: Color=MaterialTheme.colorScheme.surfaceContainerLowest,
    ink: Color=MaterialTheme.colorScheme.onSurface, radius: Int=20, badge: Int=0) {
    Box(modifier.clip(RoundedCornerShape(radius.dp)).background(fill).clickable(role=Role.Button,onClick=onClick)
        .semantics {contentDescription=label},contentAlignment=Alignment.Center) {
        ChromeSymbol(icon,Modifier.size(24.dp),ink)
        if(badge>0) Badge(Modifier.align(Alignment.TopEnd),containerColor=MaterialTheme.colorScheme.onTertiaryContainer) {
            Text(badge.toString(),color=MaterialTheme.colorScheme.tertiaryContainer)
        }
    }
}

@Composable internal fun ExpressivePanePill(blocks: List<BlockItem>, selected: String,
    programs: Map<String,ProgramIdentity>, working: Set<String>, onPane: (String)->Unit,onList: ()->Unit) {
    if(blocks.size<2) return
    val colors=MaterialTheme.colorScheme
    Row(Modifier.widthIn(max=260.dp).clip(CircleShape).background(colors.surfaceContainer)
        .horizontalScroll(rememberScrollState()).padding(3.dp),verticalAlignment=Alignment.CenterVertically) {
        blocks.forEach {block->
            val active=block.id==selected
            Box(Modifier.size(if(active) 46.dp else 34.dp,28.dp).clip(CircleShape)
                .background(if(active) colors.surfaceVariant else Color.Transparent)
                .combinedClickable(onLongClickLabel="Pane list",onLongClick=onList,onClick={onPane(block.id)})
                .semantics {contentDescription=block.label.ifBlank {"Pane"};this.selected=active},contentAlignment=Alignment.Center) {
                ProgramIcon(programs[block.id] ?: ProgramIdentity.Loading,Modifier.size(20.dp),colors.onSurface)
                if(block.id in working) LinearWavyProgressIndicator(Modifier.align(Alignment.BottomCenter).size(18.dp,4.dp))
            }
        }
    }
}

@Composable internal fun ExpressiveDock(title: String,context: String,tabs: Int,attention: Int,
    onTabs: ()->Unit,onSidebar: ()->Unit,onPrevious: (()->Unit)?,onNext: ()->Unit,onActivity: ()->Unit,
    onSettings: ()->Unit,onKeyboard: ()->Unit,pill: @Composable ()->Unit) {
    val colors=MaterialTheme.colorScheme
    val spacing=ExpressiveSpacing.Comfortable
    Box(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
        .height(spacing.reserved-spacing.bottom).padding(horizontal=spacing.margin)) {
        Row(Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(bottom=4.dp),
            horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
            Row(Modifier.weight(1f).height(spacing.barHeight).clip(CircleShape).background(colors.surfaceContainer)
                .padding(spacing.padding),verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.size(spacing.button).clip(CircleShape).background(colors.surfaceContainerLowest)
                    .then(if(onPrevious!=null) Modifier.upwardFlick("tabs","Previous tab",onPrevious) else Modifier)
                    .combinedClickable(onLongClickLabel="Open sidebar",onLongClick=onSidebar,onClick=onTabs)
                    .semantics {contentDescription="Tabs, $tabs"},contentAlignment=Alignment.Center) {
                    Text(tabs.toString(),Modifier.border(2.dp,colors.onSurface,RoundedCornerShape(6.dp)).padding(horizontal=5.dp))
                }
                Column(Modifier.weight(1f).clickable(onClickLabel="Next pane",onClick=onNext).padding(horizontal=8.dp)) {
                    Text(title,fontWeight=FontWeight.Bold,fontSize=17.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                    Text(context,fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis,color=colors.onSurfaceVariant)
                }
                ExpressiveIcon(ChromeIcon.EYE,"Activity",onActivity,badge=attention)
                ExpressiveIcon(ChromeIcon.MORE,"Settings",onSettings)
            }
            ExpressiveIcon(ChromeIcon.KEYBOARD,"Show keyboard",onKeyboard,Modifier.size(spacing.barHeight),colors.primary,colors.onPrimary,22)
        }
        Box(Modifier.align(Alignment.TopCenter).padding(top=4.dp)) {pill()}
    }
}
