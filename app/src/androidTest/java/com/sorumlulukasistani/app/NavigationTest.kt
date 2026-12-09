package com.sorumlulukasistani.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.sorumlulukasistani.app.domain.model.ThemeMode
import com.sorumlulukasistani.app.navigation.SorumlulukApp
import org.junit.Rule
import org.junit.Test

class NavigationTest {
    @get:Rule val compose = createComposeRule()

    @Test fun tabsNavigateAndThemeSelectionSurvivesTabChange() {
        compose.setContent {
            var theme by remember { mutableStateOf(ThemeMode.SYSTEM) }
            MaterialTheme { SorumlulukApp("09.12.2026", theme) { theme = it } }
        }
        compose.onNodeWithText("Profil").performClick()
        compose.onNodeWithText("Koyu tema").performScrollTo().performClick()
        compose.onNodeWithText("Koyu tema • Seçili").assertExists()
        compose.onNodeWithText("Takvim").performClick()
        compose.onNodeWithText("Takvim ve güne ait sorumluluklar, yerel veri katmanı tamamlandığında burada gösterilecek.").assertExists()
        compose.onNodeWithText("Profil").performClick()
        compose.onNodeWithText("Koyu tema • Seçili").assertExists()
    }
}
