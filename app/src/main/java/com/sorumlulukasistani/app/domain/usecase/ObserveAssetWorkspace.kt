package com.sorumlulukasistani.app.domain.usecase

import com.sorumlulukasistani.app.domain.model.*
import com.sorumlulukasistani.app.domain.repository.*
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*

data class AssetWorkspace(val owner: UUID, val assets: List<Asset>, val categories: Set<AssetCategory>)

class ObserveAssetWorkspace @Inject constructor(
    private val preferences: PreferencesRepository, private val records: RecordsRepository
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<AssetWorkspace> = preferences.preferences
        .map { requireNotNull(it.guestId) }.distinctUntilChanged()
        .flatMapLatest { owner ->
            combine(records.observeAssets(owner), records.observeLifeProfile(owner)) { assets, profile ->
                AssetWorkspace(owner, assets, profile.categories)
            }
        }
}
