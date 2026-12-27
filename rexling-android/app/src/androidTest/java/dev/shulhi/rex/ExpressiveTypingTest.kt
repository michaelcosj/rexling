package dev.shulhi.rex

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.Color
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
    @Test fun disabledIconUsesMutedInkInBothThemes() {
        var dark by mutableStateOf(false)
        var enabled by mutableStateOf(true)
        ui.setContent {
            CompositionLocalProvider(LocalMaterial3Expressive provides true) {
                RexTheme(dark,ThemeCatalog.defaults[if(dark) 0 else 1]) {
                    ExpressiveIcon(ChromeIcon.ADD,"New tab",{},enabled=enabled)
                }
            }
        }
        val button=ui.onNodeWithContentDescription("New tab")
        fun centerInk(): Float {
            val image=button.captureToImage().toPixelMap()
            return image[image.width/2,image.height/2].red
        }
        for(night in listOf(false,true)) {
            ui.runOnIdle {dark=night;enabled=true}
            button.assertIsEnabled()
            val active=centerInk()
            ui.runOnIdle {enabled=false}
            button.assertIsNotEnabled()
            val muted=centerInk()
            org.junit.Assert.assertTrue("Enabled $active, disabled $muted in dark=$night",
                if(night) active-muted>.15f else muted-active>.15f)
        }
    }

    @Test fun minimapKeepsFourByThreeAcrossDockSizes() {
        var slot by mutableStateOf(58.dp to 36.dp)
        ui.setContent {
            CompositionLocalProvider(LocalMaterial3Expressive provides true) {
                PanePositionMap(listOf(PanePlacement("one",0f,0f,1f,1f)),"one",
                    Modifier.size(slot.first,slot.second).background(Color.White),showOutline=false,ink=Color.Black)
            }
        }
        for(dimensions in listOf(58.dp to 36.dp,48.dp to 22.dp,24.dp to 22.dp)) {
            ui.runOnIdle {slot=dimensions}
            val image=ui.onRoot().captureToImage().toPixelMap()
            val width=with(ui.density){dimensions.first.roundToPx()}
            val height=with(ui.density){dimensions.second.roundToPx()}
            val paintedWidth=(0 until width).count {image[it,height/2].red<.5f}
            val paintedHeight=(0 until height).count {image[width/2,it].red<.5f}
            // The pane fill leaves a 2 dp inset and half a 1 dp gutter per edge.
            val inset=with(ui.density){5.dp.toPx()}
            assertEquals(4f/3f,(paintedWidth+inset)/(paintedHeight+inset),.055f)
        }
    }

    @Test fun keyboardDockUsesIconsUntilTheyNoLongerFit() {
        val blocks=(1..8).map {BlockItem("p$it","Pane $it")}
        var count by mutableIntStateOf(2)
        var chosen by mutableStateOf("p1")
        var openedList=false
        ui.setContent {
            Box(Modifier.width(390.dp)) {
                TypingControls({},true,null,tabTitle="Editor") {
                    ExpressivePanePill(blocks.take(count),chosen,emptyMap(),emptySet(),
                        {chosen=it},{openedList=true},compactWhenNeeded=true,miniDock=true)
                }
            }
        }
        val title=ui.onNode(hasClickAction() and hasText("Editor")).getUnclippedBoundsInRoot()
        val first=ui.onNodeWithContentDescription("Pane 1").getUnclippedBoundsInRoot()
        assertEquals(34f,title.height.value,.5f)
        assertEquals(44f,ui.onNodeWithContentDescription("Hide keyboard").getUnclippedBoundsInRoot().height.value,.5f)
        assertEquals(28f,first.height.value,.5f)
        org.junit.Assert.assertTrue(title.width<96.dp)
        org.junit.Assert.assertTrue(first.left-title.right in 3.dp..5.dp)
        ui.onNodeWithContentDescription("Pane 2").assertIsDisplayed().performClick().assertIsSelected()
        ui.runOnIdle {count=8}
        ui.onNodeWithContentDescription("Pane position indicator").assertIsDisplayed()
            .assert(hasStateDescription("Pane 2 of 8")).performClick()
        ui.runOnIdle {org.junit.Assert.assertTrue(openedList)}
    }

    @Test fun floatingPanesShareKeyboardGroupAndOpenUpward() {
        var typing by mutableStateOf(false)
        var panes by mutableStateOf(listOf(BlockItem("a","Build log"),BlockItem("b","Logs")))
        var chosen=""
        var active by mutableStateOf<String?>(null)
        ui.setContent {
            val button: @Composable (Modifier)->Unit={modifier->
                ExpressiveFloatingPaneButton(panes,active,emptyMap(),emptyMap(),emptyMap(),emptyMap(),true,{chosen=it},{},modifier)
            }
            Box(Modifier.fillMaxSize(),contentAlignment=Alignment.BottomCenter) {
                if(typing) TypingControls({},true,null,floatingButton=button)
                else ExpressiveDock("Tab","Session",1,false,false,{},{},null,{},floatingButton=button) {}
            }
        }
        for(open in listOf(false,true)) {
            ui.runOnIdle {typing=open;active=if(open) "b" else null}
            val anchor=ui.onNodeWithContentDescription("Floating panes")
            if(open) anchor.assertIsSelected() else anchor.assertIsNotSelected()
            val bounds=anchor.getUnclippedBoundsInRoot()
            val keyboard=ui.onNodeWithContentDescription(if(open) "Hide keyboard" else "Show keyboard").getUnclippedBoundsInRoot()
            assertEquals(2f,(keyboard.left-bounds.right).value,.5f)
            assertEquals(keyboard.bottom.value,bounds.bottom.value,.5f)
            anchor.performClick()
            val logs=ui.onNodeWithText("Logs").assertIsDisplayed()
            if(open) logs.assertIsSelected() else logs.assertIsNotSelected()
            logs.performClick()
            ui.runOnIdle {assertEquals("b",chosen);chosen=""}
        }
        ui.runOnIdle {panes=panes.take(1);active=null}
        ui.onNodeWithContentDescription("Open floating pane: Build log").performClick()
        ui.runOnIdle {assertEquals("a",chosen)}
    }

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
                                TypingControls({last="keyboard"},true,null,tabTitle="Rexling client | rexling",onTabs={last="tabs"},onSessions={last="sessions"},onLatest={last="latest"},onCompose={last="compose"},onPrevious={last="previous"})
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
        ui.onNodeWithText("Rexling client | rexling").performTouchInput {swipe(center,center.copy(y=center.y-32.dp.toPx()))}
        ui.runOnIdle {assertEquals("previous",last)}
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
    @Test fun dockedTitleKeepsWhiteWorkspaceSurfaceOnTintedKeyboard() {
        ui.setContent {
            CompositionLocalProvider(LocalMaterial3Expressive provides true) {
                MaterialTheme(colorScheme=expressiveLight.copy(surface=Color.LightGray)) {
                    KeyboardBar(true,true,false,false,false,true,{},{},{},{},{},{},
                        onQuickActions={},onKeyboard=null,dockColors=expressiveLight,
                        inlineTitle={TypingTabTitle("sh",ProgramIdentity.Terminal,{},{},docked=true)})
                }
            }
        }
        val pixels=ui.onNodeWithText("sh").captureToImage().toPixelMap()
        assertEquals(Color.White,pixels[pixels.width/2,pixels.height/4])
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
            val previousTitle=(ui.onRoot().getUnclippedBoundsInRoot().width-20.dp-34.dp-48.dp*8)
            org.junit.Assert.assertEquals((previousTitle*.70f).value,title.width.value,4f)
            org.junit.Assert.assertTrue(quick.width>48.dp)
        } else if(config.screenHeightDp>config.screenWidthDp) {
            org.junit.Assert.assertEquals((quick.width*5.9f-8.dp).value,title.width.value,3f)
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
                        TypingTabTitle("Work",ProgramIdentity.Terminal,{action="tabs"},{action="sessions"},docked=true,onPrevious={action="previous"}) {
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
        assertEquals(3f,(paneBounds.top-titleBounds.top).value,.5f)
        assertEquals(3f,(titleBounds.bottom-paneBounds.bottom).value,.5f)
        org.junit.Assert.assertTrue(paneBounds.left>=titleBounds.right && paneBounds.top<titleBounds.bottom)
        pane.performTouchInput {click()}
        ui.runOnIdle {assertEquals("b",action)}
        pane.performTouchInput {longClick()}
        ui.runOnIdle {assertEquals("panes",action)}
        title.performTouchInput {longClick()}
        ui.runOnIdle {assertEquals("sessions",action)}
        title.performTouchInput {swipe(center,center.copy(y=center.y-32.dp.toPx()))}
        ui.runOnIdle {assertEquals("previous",action)}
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
