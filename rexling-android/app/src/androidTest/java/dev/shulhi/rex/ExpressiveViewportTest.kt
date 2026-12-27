package dev.shulhi.rex

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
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

    @Test fun pinnedKeysReachAcrossBothColumns() {
        val app=InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        org.junit.Assume.assumeTrue(app.resources.configuration.smallestScreenWidthDp>=600)
        val prefs=app.getSharedPreferences("expressive-pinned-keys",0)
        prefs.edit().clear().putString("endpoint","ws://127.0.0.1:1").putBoolean("expressive_sidebar_pinned",true).commit()
        lateinit var model:RexModel
        lateinit var terminal:TerminalView
        ui.runOnUiThread {model=RexModel(app,"expressive-pinned-keys");model.previewServer(model.activeServerId)}
        try {
            ui.setContent {CompositionLocalProvider(LocalMaterial3Expressive provides true) {
                RexTheme(true,model.theme(true)) {RexApp(model,{if(it!=null) terminal=it},{})}
            }}
            val sidebar=ui.onNodeWithContentDescription("Resize sidebar").assertIsDisplayed()
            ui.onNodeWithContentDescription("Search").performClick()
            ui.waitUntil(10000) {ui.onAllNodes(androidx.compose.ui.test.hasContentDescription("Quick actions")).fetchSemanticsNodes().isNotEmpty()}
            val first=ui.onNodeWithContentDescription("Quick actions").assertIsDisplayed().getUnclippedBoundsInRoot()
            val footer=ui.onNodeWithContentDescription("Hide sidebar").getUnclippedBoundsInRoot()
            val enter=ui.onNode(hasContentDescription("Enter") or hasContentDescription("Send prompt") or
                hasContentDescription("Insert newline")).assertIsDisplayed().getUnclippedBoundsInRoot()
            val last=ui.onNodeWithContentDescription("Hide keyboard").assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue(last.left>=enter.right && last.top<enter.bottom && enter.top<last.bottom)
            val window=ui.onRoot().getUnclippedBoundsInRoot()
            assertTrue(first.left<sidebar.getUnclippedBoundsInRoot().right)
            assertTrue("First key at ${first.left}, window starts at ${window.left}", first.left-window.left in 0.dp..24.dp)
            assertTrue("Last key at ${last.right}, window ends at ${window.right}", window.right-last.right in 0.dp..24.dp)
            assertTrue(footer.bottom<=first.top)
            ui.runOnIdle {
                val inset=with(ui.density) {terminal.scrollbackBottomExtension.toDp()}
                assertTrue("Single-row toolbar reserved $inset", inset in 43.dp..45.dp)
            }
            captureExpressiveScreen("pinned-wide-key-row")
        } finally {ui.runOnUiThread {model.activeClient.close()};prefs.edit().clear().commit()}
    }

    private fun loading(dark: Boolean) {
        val app=InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val preferences="expressive-loading-test"
        okhttp3.mockwebserver.MockWebServer().use { server ->
            server.enqueue(okhttp3.mockwebserver.MockResponse().setSocketPolicy(okhttp3.mockwebserver.SocketPolicy.NO_RESPONSE))
            server.start(java.net.InetAddress.getByName("127.0.0.1"),0)
            val host=ServerProfile.create("Loading fixture","http://127.0.0.1:${server.port}","loading")
            val prefs=app.getSharedPreferences(preferences,0)
            prefs.edit().clear().putString("servers",SavedServers.encode(listOf(host)))
                .putString("active_server",host.id).putStringSet("connected_servers",setOf(host.id))
                .putBoolean("experimental_material3_expressive",true).commit()
            lateinit var model: RexModel
            ui.runOnUiThread {model=RexModel(app,preferences)}
            try {
                ui.setContent {
                    CompositionLocalProvider(LocalMaterial3Expressive provides model.material3Expressive) {
                        RexTheme(dark,model.theme(dark)) {RexApp(model,{},{})}
                    }
                }
                ui.onNodeWithText("Loading fixture").assertIsDisplayed()
                ui.onNodeWithContentDescription("Session strip",useUnmergedTree=true).assertDoesNotExist()
                ui.onNodeWithTag("Compact session header",useUnmergedTree=true).assertDoesNotExist()
                ui.onNodeWithContentDescription("Show keyboard").assertDoesNotExist()
                ui.onNodeWithContentDescription("Terminal menu").assertIsDisplayed()
                captureExpressiveScreen("loading-$dark")
                ui.runOnIdle {model.previewServer(host.id)}
                ui.onNodeWithContentDescription("Show keyboard").assertIsDisplayed()
            } finally {
                ui.runOnUiThread {model.activeClient.close()}
                prefs.edit().clear().commit()
            }
        }
    }
    @Test fun lightLoadingUsesExpressiveChrome()=loading(false)
    @Test fun darkLoadingUsesExpressiveChrome()=loading(true)

    @Test fun light() = preview(false)
    @Test fun dark() = preview(true)
}
