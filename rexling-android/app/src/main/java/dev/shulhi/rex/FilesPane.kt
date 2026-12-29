package dev.shulhi.rex

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject

internal data class FilesWorkspace(val server: ServerProfile, val session: String, val browsers: Set<String>, val downloads: FileDownloads, val targets: MutableMap<String,FileDownloadTarget>, val textSize: Float, val eyePane: String?, val openActivity: () -> Unit)
internal val LocalFilesWorkspace = compositionLocalOf<FilesWorkspace?> { null }
private data class FileRow(val name: String, val file: Boolean)
private data class Folder(val path: String, val shell: String, val entries: List<FileRow>, val truncated: Boolean)

@Composable internal fun FilesPane(workspace: FilesWorkspace, id: String, focused: Boolean, topInset: Dp, bottomInset: Dp, activate: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var destination by rememberSaveable(id) { mutableStateOf("") }
    var folder by remember(id) { mutableStateOf<Folder?>(null) }
    var problem by remember { mutableStateOf("") }
    var search by rememberSaveable { mutableStateOf(false) }
    val input = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    var query by rememberSaveable { mutableStateOf("") }
    var hidden by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var selected by rememberSaveable(id) { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    var hostSearch by remember(destination, id) { mutableStateOf(false) }
    val prefix = if (hostSearch && search) query else ""
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(workspace.server.endpoint, workspace.session, id, destination, attempt, prefix) {
        if (prefix.isNotEmpty()) delay(250)
        busy = true
        problem = ""
        try {
            folder = withContext(Dispatchers.IO) {
                val data = JSONObject(NativeBridge.browserFolder(workspace.server.endpoint, workspace.session, id, destination, prefix))
                check(!data.has("error")) { data.optString("error") }
                val entries = data.optJSONArray("entries")
                val rows = List(entries?.length() ?: 0) { index ->
                    val entry = entries!!.getJSONObject(index)
                    FileRow(entry.getString("name"), entry.optBoolean("file"))
                }.sortedWith(compareBy<FileRow> { it.file }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }.thenBy { it.name })
                Folder(data.getString("path"), data.getString("block"), rows, data.optBoolean("truncated"))
            }
            if (folder?.truncated == true) hostSearch = true
        } catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel }
        catch (error: Exception) { problem = error.localizedMessage ?: "Could not open this folder." }
        finally { busy = false }
    }
    var loading by remember { mutableStateOf(false) }
    LaunchedEffect(busy) { loading = false; if (busy) { delay(300); loading = true } }
    val path = folder?.path.orEmpty()
    LaunchedEffect(path) { if(path.isNotEmpty()) listState.scrollToItem(0) }
    val target = selected?.let { name -> folder?.let { FileDownloadTarget(workspace.server,workspace.session,it.shell,path.trimEnd('/')+"/"+name) } }
    DisposableEffect(workspace.targets,id,target) {
        if(target!=null) workspace.targets[id]=target
        onDispose { workspace.targets.remove(id) }
    }
    fun navigate(next: String) { activate(); selected = null; query = ""; search = false; destination = next; attempt++ }
    BackHandler(focused && (selected != null || search || path.length > 1)) {
        if (selected != null) selected = null else if (search) { search = false; query = "" }
        else navigate(path.substringBeforeLast('/').ifEmpty { "/" })
    }
    val headerHeight = topInset + 44.dp
    Box(Modifier.fillMaxSize().background(scheme.surface)) {
        if(target!=null) {
            FilePreview(target,workspace.downloads,workspace.textSize,Modifier.fillMaxSize().padding(top=headerHeight,bottom=bottomInset),
                onClose={selected=null})
        } else if(problem.isNotEmpty()) {
            Column(Modifier.padding(top=headerHeight)) {
            Text(problem,Modifier.padding(14.dp),color=scheme.onSurface)
            TextButton(onClick={attempt++}) {Text("Retry")}
            }
        } else if(loading) Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {WorkingTile(Modifier.size(36.dp),scheme.primary)}
        else if(!busy) {
            val rows=remember(folder,hidden,query) {folder?.entries.orEmpty().filter {(hidden || !it.name.startsWith('.')) && it.name.contains(query,true)}}
            LazyColumn(state=listState,contentPadding=PaddingValues(start=10.dp,end=10.dp,top=headerHeight+4.dp,bottom=bottomInset)) {
                if(folder?.truncated==true) item {Text("Too many files. Type the start of a name to narrow the list.",Modifier.padding(12.dp),fontSize=15.sp)}
                if(rows.isEmpty() && folder?.truncated!=true) item {Text(if(query.isEmpty()) "This folder is empty." else "Nothing matches.",Modifier.padding(12.dp),fontSize=15.sp)}
                items(rows,key={it.name}) { row ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable {
                        activate()
                        if(row.file) { selected=row.name;input?.hide() } else navigate(path.trimEnd('/')+"/"+row.name)
                    }.heightIn(min=46.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically,
                        horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(34.dp),contentAlignment=Alignment.Center) {
                            ChromeSymbol(if(row.file) ChromeIcon.FILE else ChromeIcon.FOLDER,Modifier.size(22.dp),if(row.file) scheme.secondary else scheme.onSurface)
                        }
                        Text(row.name,fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.Medium,maxLines=1,overflow=TextOverflow.MiddleEllipsis,color=scheme.onSurface)
                    }
                }
            }
        }
        Column(Modifier.align(Alignment.TopCenter)) {
            Spacer(Modifier.fillMaxWidth().height(topInset).background(scheme.surface))
        Row(Modifier.fillMaxWidth().background(scheme.surface).padding(start=14.dp,end=12.dp).heightIn(min=44.dp),verticalAlignment=Alignment.CenterVertically) {
            if (search && target==null) BasicTextField(query,{query=it},Modifier.weight(1f).clip(RoundedCornerShape(22.dp))
                .background(scheme.surfaceVariant).padding(12.dp),singleLine=true,
                textStyle=LocalTextStyle.current.copy(color=scheme.onSurface,fontSize=17.sp),
                decorationBox={field -> Box { if(query.isEmpty()) Text("Find a file",color=scheme.secondary); field() }})
            else Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically) {
                val parts=(target?.path ?: path).split('/').filter { it.isNotEmpty() }
                if(parts.isEmpty()) Text("/",color=scheme.secondary)
                for (index in (parts.size-3).coerceAtLeast(0) until parts.size) {
                    val last=index==parts.lastIndex
                    Text(parts[index]+if(last) "" else " / ",Modifier.weight(1f,fill=false).clickable {
                        if(target==null || !last) navigate("/"+parts.take(index+1).joinToString("/"))
                    },fontSize=17.sp,lineHeight=24.sp,fontWeight=if(last) FontWeight(550) else FontWeight(450),
                        color=if(last) scheme.onSurface else scheme.secondary,maxLines=1,overflow=if(last) TextOverflow.MiddleEllipsis else TextOverflow.Ellipsis)
                }
            }
            val showEye = workspace.eyePane == id
            if (showEye) {
                ExpressiveIcon(ChromeIcon.EYE,"Activity",workspace.openActivity,Modifier.size(46.dp,44.dp),
                    fill=scheme.surfaceVariant,iconSize=22.dp,showDot=true,
                    shape=RoundedCornerShape(22.dp,7.dp,7.dp,22.dp))
                Spacer(Modifier.width(2.dp))
            }
            if (target!=null) {
                val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                Box {
                    ExpressiveIcon(ChromeIcon.MORE,"File actions",{menu=true},Modifier.size(46.dp,44.dp),scheme.surfaceVariant,radius=22)
                    DropdownMenu(menu,{menu=false}) {
                        DropdownMenuItem(text={Text("Copy path")},onClick={
                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(target.path))
                            menu=false
                        })
                        DropdownMenuItem(text={Text("Download")},onClick={workspace.downloads.offer(target);menu=false})
                    }
                }
            } else {
            Box {
                ExpressiveIcon(ChromeIcon.FILTER,"View files",{menu=true},Modifier.size(46.dp,44.dp),scheme.surfaceVariant,
                    shape=if(showEye) RoundedCornerShape(7.dp) else RoundedCornerShape(22.dp,7.dp,7.dp,22.dp),iconSize=22.dp)
                DropdownMenu(menu,{menu=false}) {
                    DropdownMenuItem(text={Text(if(hidden) "Hide hidden files" else "Show hidden files")},onClick={hidden=!hidden;menu=false})
                }
            }
            Spacer(Modifier.width(2.dp))
            ExpressiveIcon(ChromeIcon.SEARCH,"Find a file",{search=!search;query="";selected=null},Modifier.size(46.dp,44.dp),scheme.surfaceVariant,
                shape=RoundedCornerShape(7.dp,22.dp,22.dp,7.dp),iconSize=22.dp)
            }
        }
            Spacer(Modifier.fillMaxWidth().height(6.dp).background(
                Brush.verticalGradient(listOf(scheme.surface, scheme.surface.copy(alpha=0f)))))
        }
    }
}
