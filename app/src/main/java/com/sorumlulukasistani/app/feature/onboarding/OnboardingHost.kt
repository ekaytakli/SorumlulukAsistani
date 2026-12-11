package com.sorumlulukasistani.app.feature.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sorumlulukasistani.app.domain.model.AssetCategory

@Composable
fun OnboardingHost(viewModel: OnboardingViewModel, content: @Composable (Set<AssetCategory>, () -> Unit) -> Unit) {
    val mainState = rememberSaveableStateHolder()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val step by viewModel.step.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val editing by viewModel.editing.collectAsStateWithLifecycle()
    val session = state.session
    when {
        state.loading -> Scaffold { padding -> Column(Modifier.padding(padding).padding(24.dp)) { CircularProgressIndicator(); Text("Yaşam profili yükleniyor…") } }
        session == null -> Scaffold { padding -> Column(Modifier.padding(padding).padding(24.dp)) { Text("Yaşam profili okunamadı. Verilerin sıfırlanmadı."); Button(onClick=viewModel::reload) { Text("Yeniden dene") } } }
        !session.completed || editing -> OnboardingScreen(step, draft.map(AssetCategory::valueOf).toSet(), editing,
            state.saving, state.error, viewModel::move, viewModel::toggle, { viewModel.save(skip = state.error && viewModel.lastSkip) },
            { viewModel.save(skip=true) }, viewModel::cancelEdit)
        else -> mainState.SaveableStateProvider("main") { content(session.categories, viewModel::edit) }
    }
}
