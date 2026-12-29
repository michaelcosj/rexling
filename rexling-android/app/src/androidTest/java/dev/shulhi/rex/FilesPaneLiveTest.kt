package dev.shulhi.rex

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeNotNull
import org.junit.Rule
import org.junit.Test

/** Run against a disposable Rex session containing README.md and diagram.png. */
class FilesPaneLiveTest {
    @get:Rule val ui = createComposeRule()

    @Test fun browseAndPreview() {
        val args = InstrumentationRegistry.getArguments()
        val endpoint = args.getString("filesEndpoint")
        val session = args.getString("filesSession")
        val browser = args.getString("filesBlock")
        assumeNotNull(endpoint,session,browser)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        var dark by mutableStateOf(false)
        ui.setContent {
            RexTheme(dark,ThemeCatalog.defaults[if(dark) 0 else 1]) {
                val scope = rememberCoroutineScope()
                val downloads = remember { FileDownloads(context,scope) }
                val workspace = remember { FilesWorkspace(ServerProfile("local","Test",endpoint!!),session!!,
                    setOf(browser!!),downloads,mutableStateMapOf(),14f,null,{}) }
                Column {
                    Box(Modifier.weight(1f)) { FilesPane(workspace,browser!!,true,0.dp,8.dp) {} }
                    ExpressiveDock("Files","Test",1,false,false,{},{},null,{},filesFocused=true,
                        onDownload=workspace.targets[browser]?.let { {downloads.offer(it)} }) {}
                }
            }
        }
        fun waitText(text: String) {
            ui.waitUntil(15000) {ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()}
        }
        fun back() {InstrumentationRegistry.getInstrumentation().uiAutomation.performGlobalAction(
            android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)}
        waitText("README.md")
        ui.onNodeWithContentDescription("Show keyboard").assertDoesNotExist()
        captureExpressiveScreen("files-list-light")
        ui.runOnIdle {dark=true}
        captureExpressiveScreen("files-list-dark")
        ui.onNodeWithText("README.md").performClick()
        waitText("Rexling preview test")
        ui.onNodeWithContentDescription("Download file").assertExists()
        captureExpressiveScreen("files-text-dark")
        back()
        ui.onNodeWithText("diagram.png").performClick()
        ui.waitUntil(15000) {ui.onAllNodesWithText(" × ",substring=true).fetchSemanticsNodes().isNotEmpty()}
        captureExpressiveScreen("files-image-dark")
        back()
        waitText("README.md")
        ui.onNodeWithContentDescription("Download file").assertDoesNotExist()
    }
}
