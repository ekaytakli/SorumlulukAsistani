package com.sorumlulukasistani.app.domain.usecase

import com.sorumlulukasistani.app.domain.model.*
import com.sorumlulukasistani.app.domain.repository.PreferencesRepository
import com.sorumlulukasistani.app.domain.repository.RecordsRepository
import java.util.UUID
import javax.inject.Inject

class ObservePreferences @Inject constructor(private val repository: PreferencesRepository) {
    operator fun invoke() = repository.preferences
}
class SetTheme @Inject constructor(private val repository: PreferencesRepository) {
    suspend operator fun invoke(theme: ThemeMode) = repository.setTheme(theme)
}
class AddAsset @Inject constructor(private val repository: RecordsRepository) {
    suspend operator fun invoke(asset: Asset) = repository.addAsset(asset)
}
class UpdateAsset @Inject constructor(private val repository: RecordsRepository) {
    suspend operator fun invoke(asset: Asset) = repository.updateAsset(asset)
}
class DeleteAsset @Inject constructor(private val repository: RecordsRepository) {
    suspend operator fun invoke(owner: UUID, id: UUID) = repository.deleteAsset(owner, id)
}
class ObserveAssets @Inject constructor(private val repository: RecordsRepository) {
    operator fun invoke(owner: UUID) = repository.observeAssets(owner)
}
