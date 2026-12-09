package com.sorumlulukasistani.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sorumlulukasistani.app.domain.model.ThemeMode
import com.sorumlulukasistani.app.feature.profile.AppViewModel
import com.sorumlulukasistani.app.navigation.SorumlulukApp
import com.sorumlulukasistani.app.ui.theme.SorumlulukAsistaniTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val theme by viewModel.theme.collectAsStateWithLifecycle()
            SorumlulukAsistaniTheme(
                darkTheme = when (ThemeMode.valueOf(theme)) {
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }
            ) {
                SorumlulukApp(
                    today = viewModel.todayLabel(),
                    theme = ThemeMode.valueOf(theme),
                    onThemeChange = viewModel::setTheme
                )
            }
        }
    }
}
