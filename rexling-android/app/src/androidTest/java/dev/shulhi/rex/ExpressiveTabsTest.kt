package dev.shulhi.rex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ExpressiveTabsTest {
    @get:Rule val ui=createComposeRule()

    private fun checkTarget(dark: Boolean) {
        val windows=listOf("Plan","Build","Review").map {WindowItem(it,it,listOf(BlockItem(it,it)))}
        var action=""
        ui.setContent {
            CompositionLocalProvider(LocalMaterial3Expressive provides true) {
                RexTheme(dark,ThemeCatalog.defaults[if(dark) 0 else 1]) {
                    ExpressiveTabs(windows,"Review",AppState(),{0},{action="open $it"},{action="new"},
                        {},{},{action="rename "+it.id},{action="close "+it.id})
                }
            }
        }
        val selected = ui.onNodeWithText("Review").assertIsSelected().getUnclippedBoundsInRoot()
        for (label in listOf("New tab", "All sessions")) {
            val button = ui.onNodeWithContentDescription(label).getUnclippedBoundsInRoot()
            assertTrue("Selected tab should clear $label", button.top - selected.bottom >= 3.5.dp)
        }
        ui.onNodeWithText("Build").assertIsDisplayed()
        captureExpressiveScreen("tabs-$dark")
        ui.onNodeWithText("Build").performTouchInput { swipeLeft() }
        ui.onNodeWithContentDescription("Rename tab").performClick()
        ui.runOnIdle {assertEquals("rename Build",action)}
        ui.onNodeWithText("Review").performClick()
        ui.runOnIdle {assertEquals("open Review",action)}
    }
    @Test fun lightHoldAndCancel()=checkTarget(false)
    @Test fun darkHoldAndCancel()=checkTarget(true)
}
