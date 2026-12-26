package dev.shulhi.rex

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ExpressiveDockTest {
    @get:Rule val ui=createComposeRule()
    private fun checkDock(dark: Boolean) {
        var event=""
        ui.setContent {
            MaterialTheme(colorScheme=if(dark) expressiveDark else expressiveLight) {
                ExpressiveDock("Build","Session · rexling",2,1,{event="tabs"},{event="sidebar"},{event="previous"},
                    {event="pane"},{event="activity"},{event="settings"},{event="keyboard"}) {}
            }
        }
        val tabs=ui.onNodeWithContentDescription("Tabs, 2")
        tabs.performClick()
        ui.runOnIdle {assertEquals("tabs",event)}
        tabs.performTouchInput {longClick()}
        ui.runOnIdle {assertEquals("sidebar",event)}
        ui.onNodeWithContentDescription("Show keyboard").performClick()
        ui.runOnIdle {assertEquals("keyboard",event)}
    }
    @Test fun lightDock()=checkDock(false)
    @Test fun darkDock()=checkDock(true)
}
