package com.sorumlulukasistani.app.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sorumlulukasistani.app.domain.model.*
import com.sorumlulukasistani.app.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface PreferencesUiState {
    data object Loading : PreferencesUiState
    data class Ready(val preferences: UserPreferences) : PreferencesUiState
    data object Error : PreferencesUiState
}
@HiltViewModel
class AppViewModel @Inject constructor(
    private val observePreferences: ObservePreferences,
    private val setThemePreference: SetTheme,
    private val getTodayLabel: GetTodayLabel
) : ViewModel() {
    private val mutableState = MutableStateFlow<PreferencesUiState>(PreferencesUiState.Loading)
    val state = mutableState.asStateFlow()
    private var observation: Job? = null
    init { retry() }
    fun retry() {
        observation?.cancel()
        mutableState.value = PreferencesUiState.Loading
        observation = viewModelScope.launch {
            observePreferences().catch { mutableState.value = PreferencesUiState.Error }
                .collect { mutableState.value = PreferencesUiState.Ready(it) }
        }
    }
    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch {
            try { setThemePreference(mode) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) {
                observation?.cancel()
                mutableState.value = PreferencesUiState.Error
            }
        }
    }
    fun todayLabel(): String = getTodayLabel()
}
