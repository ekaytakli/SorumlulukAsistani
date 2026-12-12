package com.sorumlulukasistani.app.feature.onboarding

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sorumlulukasistani.app.domain.model.AssetCategory
import com.sorumlulukasistani.app.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OnboardingState(val session: LifeSession? = null, val loading: Boolean = true, val saving: Boolean = false, val error: Boolean = false)
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val manager: ManageLifeProfile, private val saved: SavedStateHandle
) : ViewModel() {
    private val mutable = MutableStateFlow(OnboardingState())
    val state = mutable.asStateFlow()
    private var initializedDraft = saved.contains("categories")
    var lastSkip = false
        private set
    val step = saved.getStateFlow("step", 0)
    val draft = saved.getStateFlow("categories", arrayListOf<String>())
    val editing = saved.getStateFlow("editing", false)
    init { reload() }
    fun reload() {
        viewModelScope.launch {
            mutable.value = mutable.value.copy(loading = true, error = false)
            try {
                val session = manager.load()
                if (!initializedDraft) {
                    saved["categories"] = ArrayList(session.categories.map { it.name })
                    initializedDraft = true
                }
                mutable.value = OnboardingState(session, loading = false)
            } catch (c: CancellationException) { throw c }
            catch (_: Exception) { mutable.value = mutable.value.copy(loading = false, error = true) }
        }
    }
    fun move(value: Int) { if (!mutable.value.saving) saved["step"] = value.coerceIn(0,2) }
    fun toggle(category: AssetCategory) {
        if (mutable.value.saving) return
        val values = draft.value.toMutableSet()
        if (!values.add(category.name)) values.remove(category.name)
        saved["categories"] = ArrayList(values)
        mutable.value = mutable.value.copy(error = false)
    }
    fun edit() {
        mutable.value = mutable.value.copy(error = false)
        saved["categories"] = ArrayList(mutable.value.session?.categories.orEmpty().map { it.name })
        saved["editing"] = true
        saved["step"] = 1
    }
    fun editCategories(categories: Set<AssetCategory>) {
        edit()
        saved["categories"] = ArrayList(categories.map { it.name })
    }
    fun cancelEdit() { if (!mutable.value.saving) { saved["editing"] = false; saved["step"] = 0 } }
    fun save(skip: Boolean = false) {
        if (mutable.value.saving || mutable.value.session == null) return
        lastSkip = skip
        mutable.value = mutable.value.copy(saving = true, error = false)
        viewModelScope.launch {
            try {
                val session = manager.save(if (skip) null else draft.value.map(AssetCategory::valueOf).toSet())
                saved["editing"] = false
                saved["step"] = 0
                mutable.value = OnboardingState(session, loading = false)
            } catch (c: CancellationException) { throw c }
            catch (_: Exception) { mutable.value = mutable.value.copy(saving = false, error = true) }
        }
    }
}
