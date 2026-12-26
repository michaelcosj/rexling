package dev.shulhi.rex

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun ExpressiveSettingsSheet(
    fontSize: Float,onFontSize: (Float)->Unit,dark: Boolean,onTheme: (Boolean)->Unit,
    buttons: List<TerminalDrawerAction>,sessionActions: List<TerminalDrawerAction>,
    showResume: Boolean,resume: ProgramResumeStatus?,onDismiss: ()->Unit,
) {
    val colors=MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest=onDismiss,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),
        sheetMaxWidth=560.dp,shape=RoundedCornerShape(topStart=32.dp,topEnd=32.dp),containerColor=colors.surface,
        contentColor=colors.onSurface,scrimColor=Color.Black.copy(alpha=.5f),dragHandle=null) {
        Column(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=12.dp),horizontalAlignment=Alignment.CenterHorizontally) {
            Spacer(Modifier.size(36.dp,4.dp).background(colors.outline,CircleShape))
            Text("Settings",Modifier.padding(top=14.dp,bottom=18.dp),style=ExpressiveType.settings)
            Row(Modifier.fillMaxWidth().padding(start=4.dp,end=4.dp,bottom=8.dp)) {
                Text("Text size",Modifier.weight(1f),style=ExpressiveType.row)
                Text(fontSize.toString().removeSuffix(".0"),style=ExpressiveType.selected)
            }
            SizeSlider(fontSize,onFontSize)
            Row(Modifier.fillMaxWidth().padding(vertical=18.dp),horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                for(isDark in listOf(false,true)) {
                    val active=isDark==dark
                    val shape=if(active) CircleShape else if(isDark) RoundedCornerShape(7.dp,26.dp,26.dp,7.dp)
                        else RoundedCornerShape(26.dp,7.dp,7.dp,26.dp)
                    Box(Modifier.weight(1f).height(52.dp).clip(shape).background(if(active) colors.primary else colors.surfaceVariant)
                        .clickable(role=Role.RadioButton){onTheme(isDark)}.semantics {selected=active},contentAlignment=Alignment.Center) {
                        Text(if(isDark) "Dark" else "Light",style=ExpressiveType.selected,color=if(active) colors.onPrimary else colors.onSurface)
                    }
                }
            }
            Column(Modifier.fillMaxWidth().heightIn(max=280.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                val rows=buttons.filter {it.icon!=ChromeIcon.MOON && it.icon!=ChromeIcon.SUN}+sessionActions
                rows.forEachIndexed {i,action->
                    if(i==rows.size-sessionActions.size && showResume) ProgramResumeRow(resume)
                    val top=if(i==0) 22.dp else 7.dp
                    val bottom=if(i==rows.lastIndex) 22.dp else 7.dp
                    Row(Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(top,top,bottom,bottom)).background(colors.surfaceVariant)
                        .clickable(enabled=action.enabled){if(!action.opensDrawer) onDismiss();action.run()}
                        .padding(horizontal=20.dp),verticalAlignment=Alignment.CenterVertically) {
                        Text(action.label,Modifier.weight(1f),style=ExpressiveType.row,color=if(action.enabled) colors.onSurface else colors.secondary)
                        action.onlineHostCount?.let { Text(it.toString(),style=ExpressiveType.count,color=colors.onSurfaceVariant) }
                        if(action.opensDrawer || action.destructive) ChromeSymbol(if(action.destructive) ChromeIcon.CLOSE else ChromeIcon.RIGHT,
                            Modifier.size(20.dp),if(action.destructive) colors.error else colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable private fun SizeSlider(value: Float,onChange: (Float)->Unit) {
    val colors=MaterialTheme.colorScheme
    val steps=((TerminalFontSizes.endInclusive-TerminalFontSizes.start)/TerminalFontSizeStep).roundToInt()
    val fraction=(value-TerminalFontSizes.start)/(TerminalFontSizes.endInclusive-TerminalFontSizes.start)
    Box(Modifier.fillMaxWidth().height(60.dp).clip(CircleShape).background(colors.surfaceVariant)) {
        Canvas(Modifier.fillMaxSize()) {
            val margin=4.dp.toPx()
            val knob=size.height-2*margin
            val width=knob+(size.width-2*margin-knob).coerceAtLeast(0f)*fraction
            drawRoundRect(colors.primary,Offset(margin,margin),Size(width,knob),CornerRadius(knob/2))
            for(i in 0..steps) {
                val x=knob/2+margin+(size.width-knob-2*margin)*i/steps
                drawCircle(if(x<width) colors.onPrimary else colors.outline,1.5.dp.toPx(),Offset(x,center.y))
            }
            drawRoundRect(colors.onPrimary,Offset(width-9.dp.toPx(),center.y-10.dp.toPx()),Size(3.dp.toPx(),20.dp.toPx()),CornerRadius(2.dp.toPx()))
        }
        Slider(value,{onChange((it/TerminalFontSizeStep).roundToInt()*TerminalFontSizeStep)},Modifier.fillMaxSize().padding(horizontal=20.dp).alpha(0f)
            .semantics {contentDescription="Text size"},valueRange=TerminalFontSizes,steps=steps-1)
    }
}
