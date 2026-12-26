package dev.shulhi.rex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

internal fun captureExpressiveScreen(name: String) {
    val instrumentation=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
    instrumentation.waitForIdleSync()
    val image=instrumentation.uiAutomation.takeScreenshot()
    java.io.File(instrumentation.targetContext.cacheDir,"m3e-$name.png").outputStream().use {
        image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)
    }
    image.recycle()
}

class ExpressiveDockTest {
    @get:Rule val ui=createComposeRule()
    private fun checkDock(dark: Boolean,spacing: ExpressiveSpacing=ExpressiveSpacing.Comfortable) {
        var event=""
        ui.setContent {
            androidx.compose.runtime.CompositionLocalProvider(LocalMaterial3Expressive provides true,LocalExpressiveSpacing provides spacing) { RexTheme(dark,ThemeCatalog.defaults[if(dark) 0 else 1]) {
                androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(LocalTerminalPalette.current.background)),contentAlignment=androidx.compose.ui.Alignment.BottomCenter) { ExpressiveDock("Build","Session · rexling",2,1,{event="tabs"},{event="sidebar"},{event="previous"},
                    {event="pane"},{event="activity"},{event="settings"},{event="keyboard"}) {
                    ExpressivePanePill(listOf(BlockItem("a","fish"),BlockItem("b","nvim")),"a",mapOf("a" to ProgramIdentity.Terminal,"b" to ProgramIdentity.resolve(listOf("nvim"))),emptySet(),{},{})
                }}
            } }
        }
        val tabs=ui.onNodeWithContentDescription("Tabs, 2")
        ui.waitForIdle()
        tabs.assertIsDisplayed()
        for (label in listOf("Build","Session · rexling")) {
            val layouts=mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            ui.onNodeWithText(label,useUnmergedTree=true).performSemanticsAction(
                androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult
            ) { it(layouts) }
            val layout=layouts.single()
            org.junit.Assert.assertTrue("$label at $spacing: box="+layout.size+" line="+layout.getLineBottom(0)+" right="+layout.getLineRight(0),layout.getLineBottom(0)<=layout.size.height+1 && !layout.isLineEllipsized(0))
        }
        ui.onRoot().captureToImage()
        captureExpressiveScreen("dock-$dark-"+spacing.name)
        tabs.performClick()
        ui.runOnIdle {assertEquals("tabs",event)}
        tabs.performTouchInput {longClick()}
        ui.runOnIdle {assertEquals("sidebar",event)}
        tabs.performTouchInput {swipeUp()}
        ui.runOnIdle {assertEquals("previous",event)}
        ui.onNodeWithContentDescription("Show keyboard").performClick()
        ui.runOnIdle {assertEquals("keyboard",event)}
    }
    @Test fun lightDock()=checkDock(false)
    @Test fun compactDock()=checkDock(false,ExpressiveSpacing.Compact)
    @Test fun darkDock()=checkDock(true)
}
