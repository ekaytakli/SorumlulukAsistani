package com.sorumlulukasistani.app

import com.sorumlulukasistani.app.domain.model.*
import com.sorumlulukasistani.app.domain.repository.PreferencesRepository
import com.sorumlulukasistani.app.domain.usecase.*
import com.sorumlulukasistani.app.feature.profile.*
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelPreferencesTest {
    private class PreferencesFake : PreferencesRepository {
        val values = MutableStateFlow(UserPreferences(theme=ThemeMode.DARK))
        var readFails = false
        var writeFails = false
        override val preferences: Flow<UserPreferences> get() = flow {
            if (readFails) throw java.io.IOException("Synthetic read failure")
            emitAll(values)
        }
        override suspend fun setTheme(theme: ThemeMode) {
            if (writeFails) throw java.io.IOException("Synthetic write failure")
            values.value = values.value.copy(theme=theme)
        }
        override suspend fun setOnboardingCompleted(completed: Boolean) = Unit
        override suspend fun setNotifications(enabled: Boolean, days: Set<Int>, hour: Int) = Unit
        override suspend fun setWeekStartsMonday(enabled: Boolean) = Unit
    }
    @Test fun savedThemeLoadsBeforeReadyAndWriteFailuresCanBeRetried(): Unit = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repo = PreferencesFake()
            val vm = AppViewModel(ObservePreferences(repo),SetTheme(repo),
                GetTodayLabel(Clock.fixed(Instant.EPOCH,ZoneId.of("Europe/Istanbul"))))
            assertEquals(PreferencesUiState.Loading, vm.state.value)
            runCurrent()
            assertEquals(ThemeMode.DARK,(vm.state.value as PreferencesUiState.Ready).preferences.theme)
            vm.setTheme(ThemeMode.LIGHT); runCurrent()
            assertEquals(ThemeMode.LIGHT,repo.values.value.theme)
            repo.writeFails=true
            vm.setTheme(ThemeMode.DARK); runCurrent()
            assertEquals(PreferencesUiState.Error,vm.state.value)
            assertEquals(ThemeMode.LIGHT,repo.values.value.theme)
            repo.writeFails=false
            vm.retry(); runCurrent()
            assertEquals(ThemeMode.LIGHT,(vm.state.value as PreferencesUiState.Ready).preferences.theme)
            // Stop the long-lived collector without changing production lifecycle behavior.
            repo.readFails=true; vm.retry(); runCurrent()
            assertEquals(PreferencesUiState.Error,vm.state.value)
        } finally { Dispatchers.resetMain() }
    }
}
