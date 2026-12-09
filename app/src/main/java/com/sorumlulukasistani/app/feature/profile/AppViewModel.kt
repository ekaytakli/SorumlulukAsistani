package com.sorumlulukasistani.app.feature.profile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.sorumlulukasistani.app.domain.model.ThemeMode
import com.sorumlulukasistani.app.domain.usecase.GetTodayLabel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val getTodayLabel: GetTodayLabel
) : ViewModel() {
    val theme: StateFlow<String> = savedState.getStateFlow("theme", ThemeMode.SYSTEM.name)
    fun setTheme(mode: ThemeMode) { savedState["theme"] = mode.name }
    fun todayLabel(): String = getTodayLabel()
}
