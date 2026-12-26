package dev.shulhi.rex

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ExpressiveTypingTest {
    @get:Rule val ui=createComposeRule()
    private fun check(dark: Boolean) {
        val record=ActivityRecord.parse(JSONObject("""{"session":"session","block":"pane","state":"done","title":"Complete"}"""))!!
        val host=ServerProfile.create("Work","https://work.example","work")
        val source=mutableStateOf(ActivitySource(host,true,false,"",false,listOf(record)))
        var last=""
        ui.setContent {
            CompositionLocalProvider(LocalMaterial3Expressive provides true) {
                RexTheme(dark,ThemeCatalog.defaults[if(dark) 0 else 1]) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),contentAlignment=Alignment.BottomCenter) {
                        Column(Modifier.width(360.dp).navigationBarsPadding()) {
                            Box {
                                TypingControls(listOf(source.value),false,{last="activity"},{},true,null) {}
                                ExpressiveKeyboardButton(true,{last="keyboard"},Modifier.align(Alignment.TopEnd))
                            }
                            KeyboardBar(true,true,false,false,false,true,{},{},{},{},{},{last=it},
                                onQuickActions={last="actions"},onKeyboard=null)
                        }
                    }
                }
            }
        }
        ui.onNodeWithContentDescription("New activity").assertIsDisplayed().performClick()
        ui.runOnIdle {assertEquals("activity",last)}
        captureExpressiveScreen("typing-$dark")
        ui.runOnIdle {source.value=source.value.copy(seen=setOf(record.key))}
        ui.onNodeWithContentDescription("New activity").assertDoesNotExist()
        ui.runOnIdle {source.value=source.value.copy(items=listOf(record.copy(state=ActivityState.WORKING)),seen=emptySet())}
        ui.onNodeWithContentDescription("New activity").assertDoesNotExist()
        ui.runOnIdle {source.value=source.value.copy(items=listOf(record.copy(state=ActivityState.BLOCKED)))}
        ui.onNodeWithContentDescription("New activity").assertIsDisplayed()
        ui.onNodeWithContentDescription("Enter").performScrollTo().performClick()
        ui.runOnIdle {assertEquals("enter",last)}
    }
    @Test fun lightTyping()=check(false)
    @Test fun darkTyping()=check(true)
}
