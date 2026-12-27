package dev.shulhi.rex

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test

class ExpressiveThemeTest {
    @get:Rule val ui = createComposeRule()

    @Test fun existingClassicUserSeesTheNoticeUntilDismissedAndCanKeepClassic() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("interface-migration-test", 0)
        prefs.edit().clear().putBoolean("experimental_material3_expressive", false).commit()
        val first = InterfacePreference(prefs, wasUpdated = true)
        assertEquals(false, first.classic)
        assertEquals(true, first.noticePending)
        val restored = InterfacePreference(prefs, wasUpdated = true)
        ui.setContent {
            if (restored.noticePending) InterfaceUpdateNotice(restored::dismissNotice)
        }
        ui.onNodeWithText("Use classic UI", substring = true).assertExists()
        ui.onNodeWithText("Got it").performClick()
        ui.onNodeWithText("Got it").assertDoesNotExist()
        restored.setClassicInterface(true)
        val next = InterfacePreference(prefs, wasUpdated = true)
        assertEquals(true, next.classic)
        assertEquals(false, next.noticePending)
    }

    @Test fun freshInstallAndPreviousExpressiveUsersSkipTheUpgradeNotice() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("interface-default-test", 0)
        prefs.edit().clear().commit()
        val fresh = InterfacePreference(prefs, wasUpdated = false)
        assertEquals(false, fresh.classic)
        assertEquals(false, fresh.noticePending)
        assertEquals(false, InterfacePreference(prefs, wasUpdated = true).noticePending)
        prefs.edit().clear().putBoolean("experimental_material3_expressive", true).commit()
        val previous = InterfacePreference(prefs, wasUpdated = true)
        assertEquals(false, previous.classic)
        assertEquals(false, previous.noticePending)
        prefs.edit().clear().commit()
        assertEquals(true, InterfacePreference(prefs, wasUpdated = true).noticePending)
    }

    @Test fun changingTheExperimentPreservesTheOpenPage() {
        val enabled = mutableStateOf(false)
        var page: Any? = null
        var motion: Any? = null
        ui.setContent {
            CompositionLocalProvider(LocalMaterial3Expressive provides enabled.value) {
                RexTheme(false, ThemeCatalog.defaults[0]) {
                    val identity = remember { Any() }
                    val scheme = MaterialTheme.motionScheme
                    SideEffect { page = identity; motion = scheme }
                    PreferencesPage(SettingsCategory.ADVANCED, onClose = {},
                        classicInterface = !enabled.value, onClassicInterface = { enabled.value = !it })
                }
            }
        }
        val originalPage = ui.runOnIdle { page }
        val originalMotion = ui.runOnIdle { motion }
        val toggle = ui.onNodeWithText("Use classic UI")
        toggle.performClick()
        ui.runOnIdle { assertSame(originalPage, page); assertNotEquals(originalMotion, motion) }
        toggle.performClick()
        ui.runOnIdle { assertSame(originalPage, page); assertEquals(originalMotion, motion) }
    }
}
