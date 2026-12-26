package dev.shulhi.rex

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable internal fun ExpressiveActivity(sources: List<ActivitySource>,onRefresh: ()->Unit,onSelect: (ActivityTarget)->Unit,
    onClose: ()->Unit,onSeen: (ActivityTarget)->Unit,onMarkAll: ()->Unit) {
    var filter by remember {mutableStateOf(ActivityFilter.ALL)}
    val colors=MaterialTheme.colorScheme
    val groups=remember(sources) {ActivityFilter.entries.associateWith {group->
        sources.flatMap {source->ActivityCatalog.records(source,group).map {source to it}}
    }}
    ExpressivePanel(onClose,bar={
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(2.dp)) {
            ActivityFilter.entries.forEach {group->
                Column(Modifier.height(52.dp).widthIn(min=48.dp).clip(CircleShape)
                    .background(if(filter==group) colors.primaryContainer else colors.surfaceContainerLowest)
                    .clickable {filter=group}.padding(horizontal=8.dp),horizontalAlignment=Alignment.CenterHorizontally,
                    verticalArrangement=Arrangement.Center) {
                    Text(group.label,style=MaterialTheme.typography.labelMedium)
                    Text(groups[group].orEmpty().size.toString(),style=MaterialTheme.typography.labelSmall)
                }
            }
        }
    },end={ExpressiveIcon(ChromeIcon.CHECK,"Mark all seen",onMarkAll,Modifier.size(64.dp),colors.primary,colors.onPrimary,32)}) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("Activity",Modifier.weight(1f).padding(start=8.dp),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
            ChromeButton(ChromeIcon.REFRESH,"Refresh activity",onClick=onRefresh)
        }
        LazyColumn(verticalArrangement=Arrangement.spacedBy(4.dp)) {
            sources.filter {it.error.isNotBlank() || it.partial}.forEach {source->item {
                Text(source.server.label+" · "+source.error.ifBlank {"Some activity could not be refreshed."})
            }}
            val visible=ActivityFilter.entries.drop(1).filter {filter==ActivityFilter.ALL || filter==it}
            if(visible.all {groups[it].isNullOrEmpty()}) item {Text(if(sources.any {it.loading}) "Checking activity…" else "No activity to show")}
            visible.forEach {group->
                val records=groups[group].orEmpty()
                if(records.isNotEmpty()) item {Text(group.label,Modifier.padding(start=8.dp,top=8.dp),style=MaterialTheme.typography.labelLarge)}
                items(records,key={it.first.server.id+":"+it.second.key}) {(source,record)->
                    val target=ActivityTarget(source.server,record)
                    val unread=record.notifiable && record.key !in source.seen
                    Row(Modifier.fillMaxWidth().heightIn(min=if(group==ActivityFilter.ATTENTION) 72.dp else 54.dp)
                        .clip(RoundedCornerShape(22.dp)).background(if(group==ActivityFilter.ATTENTION) colors.tertiaryContainer else colors.surface)
                        .clickable(enabled=source.connected) {onSelect(target)}.semantics {
                            if(unread) customActions=listOf(CustomAccessibilityAction("Mark seen"){onSeen(target);true})
                        }.padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        ProgramIcon(record.program,Modifier.size(36.dp))
                        Column(Modifier.weight(1f)) {
                            Text(record.label,fontWeight=if(unread) FontWeight.Bold else FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)
                            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                                ServerGlyph(source.server.icon,Modifier.size(14.dp),offline=!source.connected)
                                Text(listOf(source.server.label,record.sessionLabel,record.windowLabel.takeUnless {it==record.label}.orEmpty())
                                    .filter {it.isNotBlank()}.joinToString(" · "),style=MaterialTheme.typography.bodySmall,maxLines=1,overflow=TextOverflow.Ellipsis)
                            }
                        }
                        if(group==ActivityFilter.WORKING) LinearWavyProgressIndicator(Modifier.size(32.dp,8.dp))
                        else if(unread) Box(Modifier.size(8.dp).background(colors.primary,CircleShape))
                    }
                }
            }
        }
    }
}
