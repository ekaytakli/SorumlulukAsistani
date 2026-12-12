package com.sorumlulukasistani.app

import android.os.Bundle
import android.os.Build
import androidx.activity.SystemBarStyle
import androidx.compose.runtime.SideEffect
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sorumlulukasistani.app.domain.model.ThemeMode
import com.sorumlulukasistani.app.feature.profile.AppViewModel
import com.sorumlulukasistani.app.feature.profile.PreferencesUiState
import com.sorumlulukasistani.app.navigation.SorumlulukApp
import com.sorumlulukasistani.app.ui.theme.SorumlulukAsistaniTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels()
    private val assets: com.sorumlulukasistani.app.feature.assets.AssetsViewModel by viewModels()
    private val onboarding: com.sorumlulukasistani.app.feature.onboarding.OnboardingViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val ready = state as? PreferencesUiState.Ready
            val theme = ready?.preferences?.theme ?: ThemeMode.SYSTEM
            val darkTheme = when (theme) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            SideEffect {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(0, 0) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(0xE6FFFFFF.toInt(), 0x801B1B1B.toInt()) { darkTheme }
                )
                if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
            }
            SorumlulukAsistaniTheme(darkTheme = darkTheme) {
                when (state) {
                    is PreferencesUiState.Ready -> com.sorumlulukasistani.app.feature.onboarding.OnboardingHost(onboarding) { categories, edit ->
                        val assetState by assets.state.collectAsStateWithLifecycle()
                        SorumlulukApp(today = viewModel.todayLabel(), theme = theme, onThemeChange = viewModel::setTheme,
                            categories = categories, assetsViewModel = assets,
                            onEditProfile = { assetState.workspace?.let { onboarding.editCategories(it.categories) } ?: edit() })
                    }
                    else -> Scaffold { padding ->
                        Column(
                            Modifier.fillMaxSize().padding(padding).padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                        ) {
                            if (state == PreferencesUiState.Loading) {
                                CircularProgressIndicator()
                                Text("Tercihler yükleniyor…")
                            } else {
                                Text("Tercihler okunamadı veya kaydedilemedi. Verileriniz sıfırlanmadı.")
                                Button(onClick = viewModel::retry) { Text("Yeniden dene") }
                            }
                        }
                    }
                }
            }
        }
    }
}
