package dev.shulhi.rex

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ExpressiveViewportTest {
    @get:Rule val ui = createComposeRule()

    private fun preview(dark: Boolean) {
        val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val preferences = "v2-viewport-test"
        app.getSharedPreferences(preferences, 0).edit().clear()
            .putString("endpoint", "ws://127.0.0.1:1").commit()
        lateinit var model: RexModel
        lateinit var terminal: TerminalView
        ui.runOnUiThread {
            model = RexModel(app, preferences)
            model.previewServer(model.activeServerId)
        }
        try {
            ui.setContent {
                CompositionLocalProvider(LocalMaterial3Expressive provides true) {
                    RexTheme(dark, model.theme(dark)) {
                        RexApp(model, { if (it != null) terminal = it }, {})
                    }
                }
            }
            ui.waitUntil(10000) { model.activeClient.state.value.phase == "preview" }
            ui.waitForIdle()
            ui.runOnIdle { assertTrue(terminal.height > terminal.resources.displayMetrics.heightPixels / 2) }
            ui.onNodeWithContentDescription("Show keyboard").assertIsDisplayed()
            ui.waitForIdle()
            captureExpressiveScreen("viewport-$dark")
        } finally {
            ui.runOnUiThread { model.activeClient.close() }
            app.getSharedPreferences(preferences, 0).edit().clear().commit()
        }
    }

    @Test fun light() = preview(false)
    @Test fun dark() = preview(true)
}
