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
    private fun profile() {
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
            profile()
            compose.onNodeWithText("Koyu tema • Seçili").assertExists()
            assertEquals(dark, background())
            scenario.onActivity { assertFalse(WindowCompat.getInsetsController(it.window, it.window.decorView).isAppearanceLightStatusBars) }
        } finally { scenario.close() }
    }
}
