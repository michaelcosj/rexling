package dev.shulhi.rex

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

class ServerPairTest {
    @get:Rule val ui=createComposeRule()

    @Test fun malformedInvitationCannotSaveAHost() {
        ui.setContent {MaterialTheme {ServerEditor(null,onClose={}) {_,_,_->error("Unexpected save")}}}
        ui.onNodeWithText("Host address").performTextInput("rex://pair?t=invalid")
        ui.onNodeWithText("Pair").performClick()
        ui.waitUntil(5000) {ui.onAllNodesWithText("Invalid Rex pairing invitation").fetchSemanticsNodes().isNotEmpty()}
    }

    // An external disposable Rex server supplies the invite and approves the displayed code.
    @Test fun approvedInvitationConnectsUsingTheSavedIdentity() {
        val cache=InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val invitation=File(cache,"interop-pair-invitation")
        assumeTrue(invitation.exists())
        val raw=invitation.readText().trim()
        invitation.delete()
        var saved:String?=null
        ui.setContent {MaterialTheme {ServerEditor(null,onClose={}) {_,endpoint,_->saved=endpoint;null}}}
        try {
            ui.onNodeWithText("Host address").performTextInput(raw)
            ui.onNodeWithText("Pair").performClick()
            val code=hasTextExactlySixDigits()
            ui.waitUntil(40000) {ui.onAllNodes(code).fetchSemanticsNodes().isNotEmpty()}
            assertNull(saved)
            File(cache,"interop-pair-code").writeText(ui.onNode(code).fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text].single().text)
            ui.waitUntil(90000) {ui.runOnUiThread {saved!=null}}
            val target=requireNotNull(saved)
            assertTrue(runBlocking {NetworkSettings.checkServer(target,ServerNetworkRoute.PHONE,null)} is ServerUrlCheck.Reachable)
        } finally {
            File(cache,"interop-pair-code").delete()
            saved?.let {runBlocking {NetworkSettings.storePair(it,null)}}
        }
    }

    private fun hasTextExactlySixDigits()=SemanticsMatcher("six-digit approval code") {
        it.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsProperties.Text) {null}?.any {text->
            text.text.matches(Regex("[0-9]{6}"))
        }==true
    }
}

// Runs the native exchange even when Android's keyguard covers the editor.
class PairTransportTest {
    @Test fun pendingAndApprovedAccess() {
        val cache=InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val invitation=File(cache,"interop-pair-invitation")
        assumeTrue(invitation.exists())
        runBlocking {
            val request=NetworkSettings.requestPair(invitation.readText().trim())
            invitation.delete()
            assertFalse(request.optString("error"),request.has("error"))
            val credential=request.getJSONObject("credential")
            assertFalse(NetworkSettings.pairApproved(credential))
            val target=request.getString("endpoint")
            val code=File(cache,"interop-pair-code")
            code.writeText(request.getString("code"))
            try {
                kotlinx.coroutines.withTimeout(60000) {
                    while(!NetworkSettings.pairApproved(credential)) kotlinx.coroutines.delay(1000)
                }
                NetworkSettings.storePair(target,credential)
                try {
                    assertTrue(runBlocking {NetworkSettings.checkServer(target,ServerNetworkRoute.PHONE,null)} is ServerUrlCheck.Reachable)
                } finally {NetworkSettings.storePair(target,null)}
            } finally {code.delete()}
        }
    }
}
