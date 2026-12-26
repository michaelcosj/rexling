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
                        ExpressiveTopActions(ActivityBadgePolicy.route(listOf(source.value),host,"other session",emptyList()).outsideTab("current")>0,
                            false,{last="activity"},{},Modifier.align(Alignment.TopEnd))
                        Column(Modifier.width(360.dp).navigationBarsPadding()) {
                            Box {
                                TypingControls({last="keyboard"},true,null,tabTitle="Rexling client | rexling",onTabs={last="tabs"},onLatest={last="latest"},onCompose={last="compose"})
                            }
                            KeyboardBar(true,true,false,false,false,true,{},{},{},{},{},{last=it},
                                onQuickActions={last="actions"},onKeyboard=null)
                        }
                    }
                }
            }
        }
        ui.onNodeWithContentDescription("Activity").assertIsDisplayed()
        ui.runOnIdle {source.value=source.value.copy(seen=setOf(record.key))}
        ui.onNodeWithContentDescription("Activity").assertDoesNotExist()
        ui.runOnIdle {source.value=source.value.copy(items=listOf(record.copy(state=ActivityState.WORKING)),seen=emptySet())}
        ui.onNodeWithContentDescription("Activity").assertDoesNotExist()
        ui.runOnIdle {source.value=source.value.copy(items=listOf(record.copy(state=ActivityState.BLOCKED)))}
        ui.onNodeWithText("Rexling client | rexling").assertIsDisplayed().performClick()
        ui.runOnIdle {assertEquals("tabs",last)}
        val latest=ui.onNodeWithContentDescription("Scroll to latest")
        val keyboard=ui.onNodeWithContentDescription("Hide keyboard")
        val gap=keyboard.getUnclippedBoundsInRoot().left-latest.getUnclippedBoundsInRoot().right
        org.junit.Assert.assertTrue(gap in 1.dp..3.dp)
        keyboard.performTouchInput {swipeUp()}
        ui.runOnIdle {assertEquals("compose",last)}
        keyboard.performTouchInput {click()}
        ui.runOnIdle {assertEquals("keyboard",last)}
        latest.performClick()
        ui.runOnIdle {assertEquals("latest",last)}
        captureExpressiveScreen("typing-$dark")
        ui.onNodeWithContentDescription("Activity").assertIsDisplayed().performClick()
        ui.runOnIdle { assertEquals("activity",last) }
        ui.onNodeWithContentDescription("Enter").assertIsDisplayed().performClick()
        ui.runOnIdle {assertEquals("enter",last)}
    }
    @Test fun controlsReverseAnInterruptedKeyboardTransition() {
        var typing by mutableStateOf(false)
        val mounted = mutableSetOf<Boolean>()
        ui.setContent {
            CompositionLocalProvider(LocalMaterial3Expressive provides true) {
                RexTheme(false, ThemeCatalog.defaults[1]) {
                    ExpressiveKeyboardTransition(typing) { keys ->
                        DisposableEffect(keys) { mounted.add(keys); onDispose { mounted.remove(keys) } }
                        androidx.compose.material3.Text(if (keys) "Key row" else "Session bar")
                    }
                }
            }
        }
        ui.mainClock.autoAdvance = false
        ui.runOnIdle { assertEquals(setOf(false), mounted); typing = true }
        ui.mainClock.advanceTimeBy(64)
        ui.runOnIdle {
            assertEquals(if (android.animation.ValueAnimator.areAnimatorsEnabled()) setOf(false, true) else setOf(true), mounted)
            typing = false
        }
        ui.mainClock.advanceTimeBy(1200)
        ui.runOnIdle { assertEquals(setOf(false), mounted); typing = true }
        ui.mainClock.advanceTimeBy(1200)
        ui.runOnIdle { assertEquals(setOf(true), mounted) }
        ui.onNodeWithText("Key row").assertIsDisplayed()
    }

    @Test fun lightTyping()=check(false)
    @Test fun darkTyping()=check(true)
}
