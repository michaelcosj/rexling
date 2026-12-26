package dev.shulhi.rex

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ExpressiveSidebarTest {
    @get:Rule val ui=createComposeRule()
    private fun checkRows(dark: Boolean) {
        val host=ServerProfile.create("Workstation","https://work.example","work")
        val second=ServerProfile.create("Laptop","https://laptop.example","laptop")
        val panes=listOf(BlockItem("editor","nvim"),BlockItem("shell","fish"))
        val window=WindowItem("tab","Editor",panes)
        val tab=SessionTab("tab","Editor","editor",directory="/dev/rexling",blocks=panes.map {it.id})
        val session=SessionTarget(host,SessionItem("project","Development"),tabItems=listOf(tab))
        var action=""
        ui.setContent {
            CompositionLocalProvider(LocalMaterial3Expressive provides true,LocalGlassEffects provides false) {
                RexTheme(dark,ThemeCatalog.defaults[if(dark) 0 else 1]) {
                    ExpressiveSessions(listOf(session),listOf(host,second),session.key,window.id,
                        SessionTreeActions({},{_,_->action="open"},tabActions={listOf(
                            SwitcherRowAction("Rename tab",ChromeIcon.EDIT){action="rename"},
                            SwitcherRowAction("Close tab",ChromeIcon.CLOSE,destructive=true){action="close"})}),
                        androidx.compose.runtime.remember {SidebarNavigationState()},false,0,emptyMap(),{},{},{},{})

                }
            }
        }
        val row=ui.onNodeWithText("Editor")
        row.assertIsDisplayed()
        ui.onNodeWithContentDescription("Back").assertIsDisplayed()
        captureExpressiveScreen("sidebar-$dark")
        ui.onNodeWithContentDescription("Filter").performClick()
        ui.onAllNodesWithText("Workstation").onLast().performClick()
        ui.onNodeWithText("Laptop").performClick()
        ui.onNodeWithText("Laptop").assertIsSelected()
        ui.onAllNodesWithText("Workstation").onLast().assertIsSelected()
        captureExpressiveScreen("host-filter-$dark")
        val firstBounds=ui.onAllNodesWithText("Workstation").onLast().getUnclippedBoundsInRoot()
        val nextBounds=ui.onNodeWithText("Laptop").getUnclippedBoundsInRoot()
        org.junit.Assert.assertTrue(nextBounds.top-firstBounds.bottom >= 3.5.dp)
        ui.onNodeWithContentDescription("Filter by ${tab.program.label}").assertDoesNotExist()
        ui.onNodeWithText("Laptop").performClick()
        ui.onNodeWithText("All sessions").performClick()
        row.swipeForSwitcherActions()
        row.assertIsDisplayed().performTouchInput {click()}
        ui.runOnIdle {assertEquals("",action)}
        row.swipeForSwitcherActions()
        ui.onNodeWithContentDescription("Rename tab").performClick()
        ui.runOnIdle {assertEquals("rename",action)}
    }
    @Test fun pinnedCatalogLeavesAdjacentPaneInteractive() {
        val pinned=androidx.compose.runtime.mutableStateOf(false)
        val savedWidth=androidx.compose.runtime.mutableStateOf(267.dp)
        val preview=androidx.compose.runtime.mutableStateOf<androidx.compose.ui.unit.Dp?>(null)
        val hidden=androidx.compose.runtime.mutableStateOf(false)
        var keyboardClicks=0
        var paneClicks=0
        var dismissals=0
        ui.setContent {
            RexTheme(false,ThemeCatalog.defaults[1]) {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                    androidx.compose.material3.TextButton({paneClicks++},Modifier.align(Alignment.CenterEnd)) {
                        androidx.compose.material3.Text("Terminal pane")
                    }
                    val width=preview.value ?: savedWidth.value
                    if(hidden.value) androidx.compose.foundation.layout.Box(Modifier.align(Alignment.BottomStart)) {
                        ExpressiveDock("Shell","Session",1,false,false,{},{},null,{},wide=true,
                            onRestoreSidebar={hidden.value=false}) {}
                    } else ExpressiveCatalogPanel(true,{dismissals++},if(pinned.value) width else 0.dp,
                        resizeHandle={SidebarResizeHandle(width,ExpressiveSidebarMinWidth,360.dp,true,
                            onPreview={preview.value=it},onCommit={savedWidth.value=it})}) {
                        ExpressiveSessions(emptyList(),emptyList(),"","",SessionTreeActions({},{_,_->}),
                            androidx.compose.runtime.remember {SidebarNavigationState()},false,0,emptyMap(),{},{},{},{},
                            pinned=pinned.value,onTogglePin={pinned.value=!pinned.value},
                            onHide=if(pinned.value) ({hidden.value=true}) else null,
                            onKeyboard=if(pinned.value) ({keyboardClicks++}) else null)
                    }
                }
            }
        }
        ui.onNodeWithContentDescription("Pin sidebar").performClick()
        ui.onNodeWithContentDescription("Resize sidebar").performTouchInput {
            swipe(center,center.copy(x=center.x-100.dp.toPx()))
        }
        ui.runOnIdle {assertEquals(ExpressiveSidebarMinWidth,savedWidth.value);assertEquals(false,hidden.value)}
        val footer=listOf("Hide sidebar","Sessions","Activity","Show keyboard","New session").map {
            ui.onNodeWithContentDescription(it).assertIsDisplayed().getUnclippedBoundsInRoot()
        }
        val headerButton=ui.onNodeWithContentDescription("Filter").getUnclippedBoundsInRoot()
        footer.forEach {button ->
            assertEquals((headerButton.right-headerButton.left).value,(button.right-button.left).value,.5f)
            assertEquals((headerButton.bottom-headerButton.top).value,(button.bottom-button.top).value,.5f)
        }
        org.junit.Assert.assertTrue(footer[3].bottom < footer[0].top)
        for((first,second) in listOf(0 to 1,1 to 2,3 to 4)) {
            assertEquals(footer[first].top,footer[second].top)
            assertEquals(4f,(footer[second].left-footer[first].right).value,.5f)
        }
        ui.onNodeWithContentDescription("Hide sidebar").performTouchInput {click()}
        ui.onNodeWithContentDescription("Unpin sidebar").assertDoesNotExist()
        val restore=ui.onNodeWithContentDescription("Show pinned sidebar").assertIsDisplayed()
        val tabs=ui.onNodeWithContentDescription("Tabs, 1").getUnclippedBoundsInRoot()
        org.junit.Assert.assertTrue(restore.getUnclippedBoundsInRoot().right < tabs.left)
        val restoreBounds=restore.getUnclippedBoundsInRoot()
        val keyboard=ui.onNodeWithContentDescription("Show keyboard").getUnclippedBoundsInRoot()
        assertEquals((keyboard.right-keyboard.left).value,(restoreBounds.right-restoreBounds.left).value,.5f)
        assertEquals((keyboard.bottom-keyboard.top).value,(restoreBounds.bottom-restoreBounds.top).value,.5f)
        restore.performClick()
        ui.runOnIdle {assertEquals(true,pinned.value);assertEquals(ExpressiveSidebarMinWidth,savedWidth.value)}
        val buttons=listOf("Unpin sidebar","Filter","Search","More").map {
            ui.onNodeWithContentDescription(it).assertIsDisplayed().getUnclippedBoundsInRoot()
        }
        buttons.zipWithNext().forEach {(left,right)->
            assertEquals(left.top,right.top)
            org.junit.Assert.assertTrue(right.left-left.right >= 3.5.dp)
        }
        ui.onNodeWithContentDescription("Show keyboard").assertIsDisplayed().performClick()
        ui.runOnIdle {assertEquals(1,keyboardClicks)}
        ui.onNodeWithText("Terminal pane").performTouchInput {click()}
        ui.runOnIdle {assertEquals(1,paneClicks);assertEquals(0,dismissals)}
        ui.onNodeWithContentDescription("Unpin sidebar").performClick()
        ui.onNodeWithContentDescription("Back").assertIsDisplayed()
    }
    @Test fun hostWrapsBeforeItEllipsizes() {
        val width=androidx.compose.runtime.mutableStateOf(360.dp)
        val host=ServerProfile.create("Production workstation","https://work.example","work")
        val session=SessionTarget(host,SessionItem("project","Rexling Development"),tabItems=emptyList())
        ui.setContent {
            RexTheme(false,ThemeCatalog.defaults[1]) {
                androidx.compose.foundation.layout.Box(Modifier.width(width.value)) {
                    ExpressiveSessions(listOf(session),listOf(host),session.key,"",SessionTreeActions({},{_,_->}),
                        androidx.compose.runtime.remember {SidebarNavigationState()},false,0,emptyMap(),{},{},{},{})
                }
            }
        }
        val title=ui.onNodeWithText(session.session.label,useUnmergedTree=true)
        val label=ui.onNodeWithText(host.label,useUnmergedTree=true)
        fun hostEllipsized(): Boolean {
            val layouts=mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            label.performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) {it(layouts)}
            return layouts.single().isLineEllipsized(0)
        }
        org.junit.Assert.assertTrue(label.getUnclippedBoundsInRoot().left > title.getUnclippedBoundsInRoot().right)
        ui.runOnIdle {width.value=224.dp}
        org.junit.Assert.assertTrue(label.getUnclippedBoundsInRoot().top >= title.getUnclippedBoundsInRoot().bottom)
        assertEquals(false,hostEllipsized())
        ui.runOnIdle {width.value=152.dp}
        assertEquals(true,hostEllipsized())
    }
    @Test fun lightRows()=checkRows(false)
    @Test fun darkRows()=checkRows(true)
}
