package dev.shulhi.rex

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.compose.ui.unit.height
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
                                TypingControls({last="keyboard"},true,null,tabTitle="Rexling client | rexling",onTabs={last="tabs"},onSessions={last="sessions"},onLatest={last="latest"},onCompose={last="compose"})
                            }
                            KeyboardBar(true,true,false,false,false,true,{},{},{},{},{},{last=it},
                                onQuickActions={last="actions"},onKeyboard=null,onSettings={last="settings"})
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
        ui.onNodeWithText("Rexling client | rexling").performTouchInput {longClick()}
        ui.runOnIdle {assertEquals("sessions",last)}
        val quick=ui.onNodeWithContentDescription("Quick actions")
        quick.performTouchInput {longClick()}
        ui.runOnIdle {assertEquals("settings",last)}
        quick.performTouchInput {click()}
        ui.runOnIdle {assertEquals("actions",last)}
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
    @Test fun wideTitlePillFillsTheGapEvenWithAShortName() {
        ui.setContent {
            CompositionLocalProvider(LocalMaterial3Expressive provides true) {
                KeyboardBar(true,true,false,false,false,true,{},{},{},{},{},{},
                    onQuickActions={},onKeyboard=null,
                    inlineTitle={TypingTabTitle("sh",ProgramIdentity.Terminal,{},{})})
            }
        }
        val quick=ui.onNodeWithContentDescription("Quick actions").getUnclippedBoundsInRoot()
        val title=ui.onNodeWithText("sh").getUnclippedBoundsInRoot()
        val escape=ui.onNodeWithContentDescription(ToolbarKey.ESCAPE.label).getUnclippedBoundsInRoot()
        org.junit.Assert.assertEquals(quick.height,title.height)
        val config=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext.resources.configuration
        if(config.screenWidthDp>=800 && config.screenWidthDp>config.screenHeightDp) {
            org.junit.Assert.assertTrue(quick.width in 47.dp..49.dp)
            org.junit.Assert.assertTrue(title.width>quick.width*6)
        }
        org.junit.Assert.assertTrue(title.left-quick.right in 7.dp..9.dp)
        org.junit.Assert.assertTrue(escape.left-title.right in 7.dp..9.dp)
    }

    @Test fun wideTitleAndPaneIconsHaveSeparateTargetsOnTheKeyRow() {
        var action=""
        ui.setContent {
            CompositionLocalProvider(LocalMaterial3Expressive provides true) {
                KeyboardBar(true,true,false,false,false,true,{},{},{},{},{},{},
                    onQuickActions={},onKeyboard=null,onShowSidebar={action="sidebar"},inlineTitle={
                        TypingTabTitle("Work",ProgramIdentity.Terminal,{action="tabs"},{action="sessions"}) {
                            ExpressivePanePill(listOf(BlockItem("a","Shell"),BlockItem("b","Editor")),"a",
                                emptyMap(),emptySet(),{action=it},{action="panes"})
                        }
                    })
            }
        }
        val sidebar=ui.onNodeWithContentDescription("Show sidebar").assertIsDisplayed()
        val bounds=sidebar.getUnclippedBoundsInRoot()
        val quick=ui.onNodeWithContentDescription("Quick actions").getUnclippedBoundsInRoot()
        org.junit.Assert.assertTrue(bounds.right<=quick.left && bounds.top==quick.top)
        sidebar.performClick()
        ui.runOnIdle {assertEquals("sidebar",action)}
        val title=ui.onNodeWithText("Work")
        val pane=ui.onNodeWithContentDescription("Editor").performScrollTo().assertIsDisplayed()
        val titleBounds=title.getUnclippedBoundsInRoot()
        val paneBounds=pane.getUnclippedBoundsInRoot()
        org.junit.Assert.assertTrue(paneBounds.left>=titleBounds.right && paneBounds.top<titleBounds.bottom)
        pane.performTouchInput {click()}
        ui.runOnIdle {assertEquals("b",action)}
        pane.performTouchInput {longClick()}
        ui.runOnIdle {assertEquals("panes",action)}
        title.performTouchInput {longClick()}
        ui.runOnIdle {assertEquals("sessions",action)}
    }

    @Test fun titleSurfacePassesThroughIntermediateWidths() {
        org.junit.Assume.assumeTrue(android.animation.ValueAnimator.areAnimatorsEnabled())
        var typing by mutableStateOf(false)
        val widths = mutableListOf<Int>()
        ui.setContent {
            DockMotionHost(true) {
                ExpressiveKeyboardTransition(typing) { keys ->
                    Box(Modifier.dockMorph(DockPart.Title)
                        .onSizeChanged { widths.add(it.width) }
                        .size(if (keys) 100.dp else 260.dp, if (keys) 28.dp else 52.dp))
                }
            }
        }
        ui.mainClock.autoAdvance = false
        ui.runOnIdle { typing = true }
        repeat(40) { ui.mainClock.advanceTimeByFrame(); ui.waitForIdle() }
        ui.runOnIdle {
            val distinct = widths.distinct()
            org.junit.Assert.assertTrue("Measured title widths: $distinct", distinct.size >= 5)
            org.junit.Assert.assertTrue(distinct.first() > widths.last())
        }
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
