package com.sorumlulukasistani.app.domain.repository

import com.sorumlulukasistani.app.domain.model.*
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

interface RecordsRepository {
    suspend fun getProfile(owner: UUID): UserProfile?
    suspend fun saveGuestLifeProfile(owner: UUID, categories: Set<AssetCategory>?)
    suspend fun saveProfile(profile: UserProfile)
    suspend fun saveLifeProfile(profile: LifeProfile)
    fun observeLifeProfile(owner: UUID): Flow<LifeProfile>
    suspend fun addAsset(asset: Asset)
    suspend fun updateAsset(asset: Asset)
    suspend fun deleteAsset(owner: UUID, id: UUID)
    fun observeAssets(owner: UUID): Flow<List<Asset>>
    suspend fun addResponsibility(responsibility: Responsibility)
    fun observeResponsibilities(owner: UUID): Flow<List<Responsibility>>
    suspend fun complete(owner: UUID, id: UUID)
    suspend fun snooze(owner: UUID, id: UUID, until: Instant)
    suspend fun recordPayment(payment: Payment)
    fun observePayments(owner: UUID): Flow<List<Payment>>
    fun observeCompletions(owner: UUID): Flow<List<CompletionRecord>>
    suspend fun saveNotification(record: NotificationRecord)
    fun observeNotifications(owner: UUID): Flow<List<NotificationRecord>>
    fun observeSyncMetadata(owner: UUID): Flow<List<SyncMetadata>>
}
interface CatalogRepository {
    suspend fun storeRule(rule: ResponsibilityRule)
    suspend fun storeSchedule(schedule: OfficialSchedule)
    fun observeRules(year: Int): Flow<List<ResponsibilityRule>>
    fun observeSchedules(year: Int): Flow<List<OfficialSchedule>>
}
interface PreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun setTheme(theme: ThemeMode)
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setNotifications(enabled: Boolean, days: Set<Int>, hour: Int)
    suspend fun setWeekStartsMonday(enabled: Boolean)
}
