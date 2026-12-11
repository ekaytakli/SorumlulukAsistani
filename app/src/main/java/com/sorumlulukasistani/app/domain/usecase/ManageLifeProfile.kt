package com.sorumlulukasistani.app.domain.usecase

import com.sorumlulukasistani.app.domain.model.*
import com.sorumlulukasistani.app.domain.repository.*
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class LifeSession(val owner: UUID, val completed: Boolean, val categories: Set<AssetCategory>)

/** Room commits first. A failed preference write is safe to retry without changing identity. */
@Singleton
class ManageLifeProfile @Inject constructor(
    private val records: RecordsRepository, private val preferences: PreferencesRepository
) {
    private val mutex = Mutex()
    suspend fun load(): LifeSession = mutex.withLock {
        val pref = preferences.preferences.first()
        val owner = requireNotNull(pref.guestId)
        if (pref.onboardingCompleted) records.saveGuestLifeProfile(owner, null)
        LifeSession(owner, pref.onboardingCompleted, records.observeLifeProfile(owner).first().categories)
    }
    suspend fun save(categories: Set<AssetCategory>?): LifeSession = mutex.withLock {
        val owner = requireNotNull(preferences.preferences.first().guestId)
        records.saveGuestLifeProfile(owner, categories)
        preferences.setOnboardingCompleted(true)
        LifeSession(owner, true, records.observeLifeProfile(owner).first().categories)
    }
}
