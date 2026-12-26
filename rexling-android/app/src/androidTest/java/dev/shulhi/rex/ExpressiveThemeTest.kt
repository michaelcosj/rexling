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
                        material3Expressive = enabled.value, onMaterial3Expressive = { enabled.value = it })
                }
            }
        }
        val originalPage = ui.runOnIdle { page }
        val originalMotion = ui.runOnIdle { motion }
        val toggle = ui.onNodeWithText("Material 3 Expressive")
        toggle.performClick()
        ui.runOnIdle { assertSame(originalPage, page); assertNotEquals(originalMotion, motion) }
        toggle.performClick()
        ui.runOnIdle { assertSame(originalPage, page); assertEquals(originalMotion, motion) }
    }
}
