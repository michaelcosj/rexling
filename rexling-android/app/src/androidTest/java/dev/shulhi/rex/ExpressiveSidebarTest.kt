package dev.shulhi.rex

import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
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
                        SessionTreeActions({},{_,_->action="open"},newSession={action=it.id},newTab={action=it.key},tabActions={listOf(
                            SwitcherRowAction("Rename tab",ChromeIcon.EDIT){action="rename"},
                            SwitcherRowAction("Close tab",ChromeIcon.CLOSE,destructive=true){action="close"})}),
                        androidx.compose.runtime.remember {SidebarNavigationState()},false,0,emptyMap(),{},{},{},{action=it?.id.orEmpty()})

                }
            }
        }
        // A uniform sidebar stays the same color all the way through the blur.
        val image=ui.onRoot().captureToImage().toPixelMap()
        val x=image.width/2
        assertEquals(image[x,image.height/2],image[x,image.height-2])
        if(!dark) assertEquals(androidx.compose.ui.graphics.Color.White,image[x,image.height-2])
        val row=ui.onNodeWithText("Editor")
        row.assertIsDisplayed()
        ui.onNodeWithContentDescription("Back").assertIsDisplayed()
        val heading=ui.onNodeWithText("Workstation",useUnmergedTree=true).getUnclippedBoundsInRoot()
        val sessionName=ui.onNodeWithText("Development",useUnmergedTree=true).getUnclippedBoundsInRoot()
        assertEquals(23f,(heading.left-sessionName.left).value,.5f)
        org.junit.Assert.assertTrue(sessionName.top-heading.bottom in 0.dp..16.dp)
        ui.onNodeWithContentDescription("New session").performClick()
        ui.onNodeWithText("New session on").assertIsDisplayed()
        captureExpressiveScreen("new-session-$dark")
        ui.onNode(hasText("Laptop") and hasAnyAncestor(isPopup())).performClick()
        ui.runOnIdle {assertEquals(second.id,action);action=""}
        ui.onNodeWithText("Laptop").performTouchInput { longClick() }
        ui.onNodeWithText("New session").performClick()
        ui.runOnIdle {assertEquals(second.id,action)}
        ui.onNodeWithText("Development").performTouchInput { longClick() }
        ui.onNodeWithText("New tab").performClick()
        ui.runOnIdle {assertEquals(session.key,action); action=""}
        captureExpressiveScreen("sidebar-$dark")
        ui.onNodeWithContentDescription("Filter").performClick()
        ui.onNode(hasText("Workstation") and isSelectable()).performClick()
        ui.onNode(hasText("Laptop") and isSelectable()).performClick()
        ui.onNode(hasText("Laptop") and isSelectable()).assertIsSelected()
        ui.onNode(hasText("Workstation") and isSelectable()).assertIsSelected()
        captureExpressiveScreen("host-filter-$dark")
        val firstBounds=ui.onNode(hasText("Workstation") and isSelectable()).getUnclippedBoundsInRoot()
        val nextBounds=ui.onNode(hasText("Laptop") and isSelectable()).getUnclippedBoundsInRoot()
        org.junit.Assert.assertTrue(nextBounds.top-firstBounds.bottom >= 3.5.dp)
        ui.onNodeWithContentDescription("Filter by ${tab.program.label}").assertDoesNotExist()
        ui.onNode(hasText("Laptop") and isSelectable()).performClick()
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
        footer.forEach { button ->
            assertEquals((headerButton.right-headerButton.left).value,(button.right-button.left).value,.5f)
            assertEquals(headerButton.height.value,button.height.value,.5f)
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
    @Test fun hostHeadingStaysAboveSessionAtPinnedWidths() {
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
        org.junit.Assert.assertTrue(label.getUnclippedBoundsInRoot().bottom <= title.getUnclippedBoundsInRoot().top)
        ui.runOnIdle {width.value=224.dp}
        org.junit.Assert.assertTrue(label.getUnclippedBoundsInRoot().bottom <= title.getUnclippedBoundsInRoot().top)
        assertEquals(false,hostEllipsized())
        ui.runOnIdle {width.value=118.dp}
        assertEquals(true,hostEllipsized())
    }
    @Test fun lastTabScrollsClearOfWrappedFloatingFooter() {
        val host=ServerProfile.create("Workstation","https://work.example","work")
        val tabs=(1..32).map { SessionTab("tab-$it","Editor $it","pane-$it") }
        val session=SessionTarget(host,SessionItem("project","Development"),tabItems=tabs)
        var opened=""
        ui.setContent {
            androidx.compose.foundation.layout.Box(Modifier.width(224.dp)) {
                ExpressiveSessions(listOf(session),listOf(host),session.key,tabs.first().id,
                    SessionTreeActions({},{_,tab->opened=tab.id}),androidx.compose.runtime.remember {SidebarNavigationState()},
                    false,0,emptyMap(),{},{},{},{},pinned=true,onTogglePin={},onHide={},onKeyboard={})
            }
        }
        val list=ui.onNode(hasScrollToIndexAction())
        val footer=ui.onNodeWithContentDescription("Show keyboard").getUnclippedBoundsInRoot()
        org.junit.Assert.assertTrue(list.getUnclippedBoundsInRoot().bottom > footer.bottom)
        list.performScrollToIndex(6)
        captureExpressiveScreen("sidebar-under-footer")
        list.performScrollToIndex(tabs.size+1)
        val last=ui.onNodeWithText("Editor 32")
        org.junit.Assert.assertTrue(last.getUnclippedBoundsInRoot().bottom <= footer.top-7.dp)
        last.performTouchInput { click() }
        ui.runOnIdle {assertEquals(tabs.last().id,opened)}
    }

    @Test fun listStaysSharpAndFadesBehindFooter() {
        ui.setContent {
            ExpressiveSessions(emptyList(),emptyList(),"","",SessionTreeActions({},{_,_->}),
                androidx.compose.runtime.remember {SidebarNavigationState()},true,0,emptyMap(),{},{},{},{},
                activityList={_,_,_ ->
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(Color.White)
                        for (x in 0 until size.width.toInt() step 6) {
                            drawLine(Color.Black,Offset(x.toFloat(),0f),Offset(x.toFloat(),size.height),3f)
                        }
                    }
                })
        }
        val image=ui.onRoot().captureToImage().toPixelMap()
        fun contrast(y: Int): Float {
            val samples=(image.width/2 until image.width/2+18).map {image[it,y].red}
            return samples.max()-samples.min()
        }
        org.junit.Assert.assertTrue("List details above the footer must stay sharp",contrast(image.height/2)>.95f)
        val footerTop = ui.onNodeWithContentDescription("Mark all seen").getUnclippedBoundsInRoot().top
        val y = with(ui.density) { footerTop.roundToPx() }
        org.junit.Assert.assertTrue("Rows should fade as they reach the buttons",contrast(y) in .35f.. .98f)
        val brightest = (image.width/2 until image.width/2+18).maxOf {image[it,y].red}
        org.junit.Assert.assertTrue("White gaps between strokes must stay white",brightest > .99f)
        org.junit.Assert.assertTrue("Rows should disappear at the bottom edge",contrast(image.height-2)<.05f)
    }

    @Test fun lightRows()=checkRows(false)
    @Test fun darkRows()=checkRows(true)
}
