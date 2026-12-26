package dev.shulhi.rex

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ExpressiveWideDockTest {
    @get:Rule val ui=createComposeRule()
    private fun checkMenu(dark: Boolean) {
        val tabs=listOf("First","Second").map {WindowItem(it,it,listOf(BlockItem(it,it)))}
        var action=""
        ui.setContent {
            CompositionLocalProvider(LocalMaterial3Expressive provides true) {
                MaterialTheme(colorScheme=if(dark) expressiveDark else expressiveLight) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),contentAlignment=Alignment.BottomCenter) {
                        ExpressiveWideDock(tabs,"First","First",{it.label},{listOf(ProgramIdentity.Terminal)},{0},
                            {action="open $it"},{action="rename "+it.id},{action="close "+it.id},{},{},{},0,{},{},true,{})
                    }
                }
            }
        }
        ui.onNodeWithText("Second").performScrollTo().performTouchInput {longClick()}
        ui.runOnIdle {assertEquals("",action)}
        ui.onNodeWithText("Rename").assertIsDisplayed()
        captureExpressiveScreen("wide-menu-$dark")
        ui.onNodeWithText("Rename").performClick()
        ui.runOnIdle {assertEquals("rename Second",action)}
        ui.onNodeWithText("Second").performTouchInput {longClick()}
        ui.onNodeWithText("Close").performClick()
        ui.runOnIdle {assertEquals("close Second",action)}
    }
    @Test fun lightTabMenu()=checkMenu(false)
    @Test fun darkTabMenu()=checkMenu(true)
}
