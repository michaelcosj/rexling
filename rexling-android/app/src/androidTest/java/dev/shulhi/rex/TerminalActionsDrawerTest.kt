package dev.shulhi.rex

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TerminalActionsDrawerTest {
    @get:Rule val ui = createComposeRule()

    private fun expressiveSettings(dark: Boolean) {
        val themeLabel=if(dark) "Light theme" else "Dark theme"
        var theme=dark
        ui.setContent {
            CompositionLocalProvider(LocalMaterial3Expressive provides true) {
                RexTheme(dark,ThemeCatalog.defaults[if(dark) 0 else 1]) {
                    ExpressiveSettingsSheet("Workspace",
                        listOf(TerminalDrawerAction("Settings",ChromeIcon.SETTINGS,opensDrawer=true){},
                            TerminalDrawerAction("Port forwards",ChromeIcon.PORT_FORWARD){},
                            TerminalDrawerAction("Remote hosts",ChromeIcon.SERVER){},
                            TerminalDrawerAction(themeLabel,ChromeIcon.MOON){theme=!dark}),
                        emptyList(),false,null,{})
                }
            }
        }
        ui.onNodeWithText("Settings").assertIsDisplayed()
        captureExpressiveScreen("settings-$dark")
        ui.onNodeWithText("Text size").assertDoesNotExist()
        ui.onNodeWithText("Port forwards").assertHasClickAction()
        ui.onNodeWithText("Remote hosts").assertHasClickAction()
        ui.onNodeWithText(themeLabel).performClick()
        ui.runOnIdle {assertEquals(!dark,theme)}
    }
    @Test fun expressiveLight()=expressiveSettings(false)
    @Test fun expressiveDark()=expressiveSettings(true)

    @Test fun quickActionsFitOnTheFoldCoverScreen() {
        ui.setContent {
            val density = Density(LocalWindowInfo.current.containerSize.width / 554f)
            CompositionLocalProvider(LocalDensity provides density) {
                RexTheme(false, ThemeCatalog.defaults[0]) {
                    QuickActionsDrawer(true, true, null, {}, {}, {}, {}, {})
                }
            }
        }
        ui.onNodeWithText("Quick actions").assertDrawerTitleTypography()
        for (label in listOf("Choose photo", "Compose")) {
            val layouts = mutableListOf<TextLayoutResult>()
            ui.onNodeWithText(label, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val layout = layouts.single()
            assertEquals(13.sp, layout.layoutInput.style.fontSize)
            assertEquals(androidx.compose.ui.text.font.FontWeight.Normal, layout.layoutInput.style.fontWeight)
            assertEquals(label, 1, layout.lineCount)
            assertTrue("$label should fit inside the button", !layout.hasVisualOverflow)
        }
    }

    @Test fun actionsScrollWhileHeaderStaysVisible() {
        val open = mutableStateOf(true)
        val connectedHosts = mutableStateOf(2)
        val events = mutableListOf<String>()
        ui.setContent {
            RexTheme(true, ThemeCatalog.defaults[0]) {
                if (open.value) TerminalActionsDrawer(
                    title = "nvim",
                    subtitle = "Work · Shipyard",
                    buttons = listOf(
                        TerminalDrawerAction("Settings", ChromeIcon.SETTINGS, opensDrawer = true) { events += "settings" },
                        TerminalDrawerAction("Port forwards", ChromeIcon.PORT_FORWARD, opensDrawer = true) {},
                        TerminalDrawerAction("Remote hosts", ChromeIcon.SERVER, opensDrawer = true,
                            onlineHostCount = connectedHosts.value) {},
                        TerminalDrawerAction("Light theme", ChromeIcon.SUN) { events += "theme" },
                    ),
                    sessionActions = listOf(
                        TerminalDrawerAction("New session", ChromeIcon.ADD, opensDrawer = true) {},
                        TerminalDrawerAction("Rename session", ChromeIcon.EDIT) {},
                        TerminalDrawerAction("Refresh sessions", ChromeIcon.REFRESH) {},
                        TerminalDrawerAction("Close session", ChromeIcon.CLOSE, destructive = true) {},
                    ),
                    onDismiss = { open.value = false; events += "dismiss" },
                )
            }
        }

        ui.onNodeWithText("nvim").assertIsDisplayed()
        ui.onNodeWithText("Quick actions").assertDoesNotExist()
        ui.onNodeWithText("Release control").assertDoesNotExist()
        ui.onNodeWithText("Close pane").assertDoesNotExist()
        val buttons = listOf("Settings", "Port forwards", "Remote hosts", "Light theme")
        val bounds = buttons.map { ui.onNodeWithText(it).assertIsDisplayed().assertHasClickAction().fetchSemanticsNode().boundsInRoot }
        val remoteHosts = ui.onNodeWithText("Remote hosts")
        remoteHosts.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "2 online hosts"))
        ui.runOnIdle { connectedHosts.value = 0 }
        remoteHosts.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "0 online hosts"))
        for ((left, right) in bounds.zipWithNext()) {
            assertTrue(left.right <= right.left)
            assertEquals(left.top, right.top, 1f)
        }
        ui.onNodeWithText("Settings").performClick()
        ui.runOnIdle { assertEquals(listOf("settings"), events) }
        ui.onNodeWithText("Close session").performScrollTo().assertIsDisplayed()
        ui.onNodeWithContentDescription("Close terminal menu").assertIsDisplayed()
        val rows = listOf("New session", "Rename session", "Refresh sessions", "Close session")
        for ((upper, lower) in rows.zipWithNext()) {
            val first = ui.onNodeWithText(upper).fetchSemanticsNode().layoutInfo.coordinates.positionInRoot().y
            val second = ui.onNodeWithText(lower).fetchSemanticsNode().layoutInfo.coordinates.positionInRoot().y
            assertTrue("$upper should precede $lower", first < second)
        }
        ui.onNodeWithText("Light theme").performScrollTo().performClick()
        ui.runOnIdle { assertEquals(listOf("settings", "dismiss", "theme"), events) }
    }
}
