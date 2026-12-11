package com.sorumlulukasistani.app

import android.content.res.Configuration
import androidx.core.view.WindowCompat
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ThemeStartupTest {
    @get:Rule val compose = createEmptyComposeRule()
    private fun profile(allowSetup: Boolean = true) {
        compose.waitUntil(15000) { compose.onAllNodesWithText("Profil").fetchSemanticsNodes().isNotEmpty() || (allowSetup && compose.onAllNodesWithText("Misafir olarak devam et").fetchSemanticsNodes().isNotEmpty()) }
        if (allowSetup && compose.onAllNodesWithText("Misafir olarak devam et").fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithTag("onboarding_list").performScrollToNode(hasText("Kurulumu atla"))
            compose.onNodeWithText("Kurulumu atla").performClick()
        }
        compose.waitUntil(15000) { compose.onAllNodesWithText("Profil").fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodesWithText("Profil").filter(hasClickAction()).onFirst().performClick()
    }
    private fun choose(label: String) {
        compose.onNodeWithText(label).performScrollTo().performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithText("$label • Seçili").fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
    }
    private fun background() = compose.onRoot().captureToImage().toPixelMap()[5, 5]
    @Test fun startupAllThemesAndPreferenceAfterActivityRelaunch() {
        var scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            profile()
            choose("Açık tema")
            val light = background()
            scenario.onActivity { assertTrue(WindowCompat.getInsetsController(it.window, it.window.decorView).isAppearanceLightStatusBars) }
            choose("Koyu tema")
            val dark = background()
            scenario.onActivity { assertFalse(WindowCompat.getInsetsController(it.window, it.window.decorView).isAppearanceLightStatusBars) }
            assertNotEquals(light, dark)
            choose("Sistem teması")
            val night = InstrumentationRegistry.getInstrumentation().targetContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            assertEquals(if (night == Configuration.UI_MODE_NIGHT_YES) dark else light, background())
            choose("Koyu tema")
            scenario.close()
            scenario = ActivityScenario.launch(MainActivity::class.java)
            profile(allowSetup = false)
            compose.onNodeWithText("Koyu tema • Seçili").assertExists()
            assertEquals(dark, background())
            scenario.onActivity { assertFalse(WindowCompat.getInsetsController(it.window, it.window.decorView).isAppearanceLightStatusBars) }
        } finally { scenario.close() }
    }
    @Test fun editingDraftSurvivesRotationAndRecreation() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            profile()
            compose.onNodeWithText("Yaşam profilini düzenle").performScrollTo().performClick()
            val card = compose.onNodeWithText("Araç sahipliği").performScrollTo()
            val before = card.fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.ToggleableState]
            card.performClick()
            scenario.onActivity { it.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
            compose.waitUntil(15000) {
                val orientation = java.util.concurrent.atomic.AtomicInteger()
                scenario.onActivity { orientation.set(it.resources.configuration.orientation) }
                orientation.get() == Configuration.ORIENTATION_LANDSCAPE
            }
            scenario.recreate()
            compose.waitUntil(15000) { compose.onAllNodesWithText("Yaşamında neler var?").fetchSemanticsNodes().isNotEmpty() }
            val after = compose.onNodeWithText("Araç sahipliği").performScrollTo()
            if(before == androidx.compose.ui.state.ToggleableState.On) after.assertIsOff() else after.assertIsOn()
            compose.onNodeWithTag("onboarding_list").performScrollToNode(hasText("Düzenlemeden vazgeç"))
            compose.onNodeWithText("Düzenlemeden vazgeç").performClick()
            compose.onAllNodesWithText("Profil").filter(hasClickAction()).onFirst().assertExists()
        } finally {
            scenario.onActivity { it.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
            scenario.close()
        }
    }
}
