package dev.shulhi.rex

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
        val panes=listOf(BlockItem("editor","nvim"),BlockItem("shell","fish"))
        val window=WindowItem("tab","Editor",panes)
        val tab=SessionTab("tab","Editor","editor",directory="/dev/rexling",blocks=panes.map {it.id})
        val session=SessionTarget(host,SessionItem("project","Development"),tabItems=listOf(tab))
        var action=""
        ui.setContent {
            CompositionLocalProvider(LocalMaterial3Expressive provides true,LocalGlassEffects provides false) {
                RexTheme(dark,ThemeCatalog.defaults[if(dark) 0 else 1]) {
                    TerminalTabRail(listOf(window),window.id,true,{action="open"},{panes.map {ProgramIdentity.resolve(listOf(it.label))}},
                        {0},TabBarPosition.LEFT,TabRailStyle.TITLES,onStyle={},drawerWidth=340.dp,windowWidthDp=400,
                        sessions=TabRailSessions(listOf(session),session.key,{},SessionTreeActions({},{_,_->},
                            tabActions={listOf(SwitcherRowAction("Rename tab",ChromeIcon.EDIT){action="rename"},
                                SwitcherRowAction("Close tab",ChromeIcon.CLOSE,destructive=true){action="close"})}))) {}
                }
            }
        }
        val row=ui.onNodeWithContentDescription("Tab Editor,",substring=true)
        row.assertIsDisplayed()
        ui.onNodeWithContentDescription("Close sidebar").assertIsDisplayed()
        captureExpressiveScreen("sidebar-$dark")
        row.swipeForSwitcherActions()
        row.assertIsDisplayed().performTouchInput {click()}
        ui.runOnIdle {assertEquals("",action)}
        row.swipeForSwitcherActions()
        ui.onNodeWithContentDescription("Rename tab").performClick()
        ui.runOnIdle {assertEquals("rename",action)}
    }
    @Test fun lightRows()=checkRows(false)
    @Test fun darkRows()=checkRows(true)
}
