package dev.shulhi.rex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ExpressiveTabsTest {
    @get:Rule val ui=createComposeRule()

    private fun checkTarget(dark: Boolean) {
        val windows=listOf("Plan","Build","Review").map {WindowItem(it,it,listOf(BlockItem(it,it)))}
        val sample=(0..20).flatMap {line->
            ("$ "+if(line%2==0) "git status --short" else "Working tree clean").mapIndexed {x,c->
                TerminalCell(x,line,c.toString(),0xff555555.toInt(),0xffeeeeee.toInt(),0,1)
            }
        }
        val frame=TerminalScreen(32,24,null,null,0xff555555.toInt(),0xffeeeeee.toInt(),sample)
        val frames=windows.associate {it.id to frame}
        var action=""
        ui.setContent {
            CompositionLocalProvider(LocalMaterial3Expressive provides true) {
                RexTheme(dark,ThemeCatalog.defaults[if(dark) 0 else 1]) {
                    val backdrop=androidx.compose.runtime.remember {dev.chrisbanes.haze.HazeState()}
                    Box(Modifier.fillMaxSize()) {
                    Box(Modifier.matchParentSize().captureHaze(backdrop).background(androidx.compose.material3.MaterialTheme.colorScheme.surface))
                    ExpressiveTabs(windows,"Plan",AppState(directories=mapOf("Build" to "/dev/experiment")),
                        frames,kotlinx.coroutines.flow.MutableStateFlow(frame),{0},{action="open $it"},{action="new"},
                        "Workspace","Host",{},{action="dismiss"},{action="rename "+it.id},{action="close "+it.id},barBackdrop=backdrop)
                    }
                }
            }
        }
        ui.onNodeWithContentDescription("Preview Review").assertIsDisplayed()
        ui.onNodeWithContentDescription("Preview Plan").performTouchInput {swipeLeft()}
        ui.waitForIdle()
        ui.onNodeWithText("Build",useUnmergedTree=true).assertIsDisplayed()
        ui.runOnIdle {assertEquals("",action)}
        ui.onAllNodesWithContentDescription("Preview Build").onFirst().performTouchInput {swipeRight()}
        ui.waitForIdle()
        ui.onNodeWithContentDescription("Tab Plan").assertIsDisplayed()
        ui.onNodeWithContentDescription("Tab Plan").assertIsSelected()
        ui.onNodeWithContentDescription("Tab Build").performTouchInput { swipeLeft() }
        ui.waitForIdle()
        ui.onNodeWithContentDescription("Tab Build").assertIsSelected()
        ui.onNodeWithContentDescription("Preview Build").performTouchInput { swipeLeft() }
        ui.waitForIdle()
        ui.onNodeWithContentDescription("Tab Review").assertIsSelected()
        ui.onNodeWithContentDescription("Tab Review").performTouchInput { swipeLeft() }
        ui.waitForIdle()
        ui.onNodeWithContentDescription("Tab Review").assertIsSelected()
        val target=ui.onNodeWithContentDescription("Tab Build")
        target.performTouchInput {longClick()}
        ui.onNodeWithText("experiment · Workspace on Host").assertIsDisplayed()
        captureExpressiveScreen("tabs-$dark")
        ui.onNodeWithContentDescription("Rename tab").performClick()
        ui.runOnIdle {assertEquals("rename Build",action)}
        ui.onNodeWithContentDescription("Close tab").performClick()
        ui.runOnIdle {assertEquals("close Build",action)}
        ui.onNodeWithContentDescription("Tab Plan").performClick()
        ui.onNodeWithText("Workspace on Host").assertIsDisplayed()
        ui.runOnIdle {assertEquals("close Build",action)}

    }
    @Test fun eachTabHasOneCardAndCanBecomeTheLargestInEitherDirection() {
        val tabs=(1..5).map {n->WindowItem("id$n","Workspace $n",listOf(BlockItem("pane$n","shell")))}
        ui.setContent {
            ExpressiveTabs(tabs,tabs.first().id,AppState(),emptyMap(),
                kotlinx.coroutines.flow.MutableStateFlow(null),{0},{},{}, "Workspace","Host",{},{},{},{})
        }
        fun card(n: Int)=ui.onNodeWithContentDescription("Preview Workspace $n")
        fun assertPrimary(n: Int) {
            val primary=card(n).fetchSemanticsNode().boundsInRoot.width
            val nodes=ui.onAllNodes(hasContentDescription("Preview Workspace ",substring=true)).fetchSemanticsNodes()
            assertEquals(3,nodes.size)
            assertEquals(1,nodes.count { it.boundsInRoot.width>=primary })
            ui.onNodeWithContentDescription("Tab Workspace $n").assertIsSelected()
        }
        for(n in 1..5) {
            assertPrimary(n)
            if(n<5) card(n).performTouchInput {swipeLeft()}
        }
        card(5).performTouchInput {swipeLeft()}
        for(n in 5 downTo 1) {
            assertPrimary(n)
            if(n>1) card(n).performTouchInput {swipeRight()}
        }
    }

    @Test fun lightHoldAndCancel()=checkTarget(false)
    @Test fun darkHoldAndCancel()=checkTarget(true)
}
