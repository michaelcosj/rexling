package dev.shulhi.rex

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
        var paneClicks=0
        var dismissals=0
        ui.setContent {
            RexTheme(false,ThemeCatalog.defaults[1]) {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                    androidx.compose.material3.TextButton({paneClicks++},Modifier.align(Alignment.CenterEnd)) {
                        androidx.compose.material3.Text("Terminal pane")
                    }
                    ExpressiveCatalogPanel(true,{dismissals++},if(pinned.value) 240.dp else 0.dp) {
                        ExpressiveSessions(emptyList(),emptyList(),"","",SessionTreeActions({},{_,_->}),
                            androidx.compose.runtime.remember {SidebarNavigationState()},false,0,emptyMap(),{},{},{},{},
                            pinned=pinned.value,onTogglePin={pinned.value=!pinned.value})
                    }
                }
            }
        }
        ui.onNodeWithContentDescription("Pin sidebar").performClick()
        ui.onNodeWithText("Terminal pane").performTouchInput {click()}
        ui.runOnIdle {assertEquals(1,paneClicks);assertEquals(0,dismissals)}
        ui.onNodeWithContentDescription("Unpin sidebar").performClick()
        ui.onNodeWithContentDescription("Back").assertIsDisplayed()
    }
    @Test fun lightRows()=checkRows(false)
    @Test fun darkRows()=checkRows(true)
}
