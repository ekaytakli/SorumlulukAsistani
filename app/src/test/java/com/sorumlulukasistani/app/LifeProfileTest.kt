package com.sorumlulukasistani.app

import com.sorumlulukasistani.app.domain.model.*
import com.sorumlulukasistani.app.domain.repository.*
import com.sorumlulukasistani.app.domain.usecase.*
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

class LifeProfileTest {
    private class Records : RecordsRepository {
        var exists=false
        var count=0
        var fails=false
        var categories=setOf<AssetCategory>()
        override suspend fun getProfile(owner: UUID) = if(exists) UserProfile(owner,createdAt=Instant.EPOCH) else null
        override suspend fun saveGuestLifeProfile(owner: UUID, categories: Set<AssetCategory>?) {
            if(fails) throw java.io.IOException("Sentetik hata")
            if(!exists) { exists=true; count++ }
            if(categories!=null) this.categories=categories
        }
        override fun observeLifeProfile(owner: UUID) = flowOf(LifeProfile(owner,categories))
        override suspend fun saveProfile(profile: UserProfile): Unit = error("Bu testte kullanılmaz")
        override suspend fun saveLifeProfile(profile: LifeProfile): Unit = error("Bu testte kullanılmaz")
        override suspend fun addAsset(asset: Asset): Unit = error("Bu testte kullanılmaz")
        override suspend fun updateAsset(asset: Asset): Unit = error("Bu testte kullanılmaz")
        override suspend fun deleteAsset(owner: UUID, id: UUID): Unit = error("Bu testte kullanılmaz")
        override fun observeAssets(owner: UUID): Flow<List<Asset>> = error("Bu testte kullanılmaz")
        override suspend fun addResponsibility(responsibility: Responsibility): Unit = error("Bu testte kullanılmaz")
        override fun observeResponsibilities(owner: UUID): Flow<List<Responsibility>> = error("Bu testte kullanılmaz")
        override suspend fun complete(owner: UUID, id: UUID): Unit = error("Bu testte kullanılmaz")
        override suspend fun snooze(owner: UUID, id: UUID, until: Instant): Unit = error("Bu testte kullanılmaz")
        override suspend fun recordPayment(payment: Payment): Unit = error("Bu testte kullanılmaz")
        override fun observePayments(owner: UUID): Flow<List<Payment>> = error("Bu testte kullanılmaz")
        override fun observeCompletions(owner: UUID): Flow<List<CompletionRecord>> = error("Bu testte kullanılmaz")
        override suspend fun saveNotification(record: NotificationRecord): Unit = error("Bu testte kullanılmaz")
        override fun observeNotifications(owner: UUID): Flow<List<NotificationRecord>> = error("Bu testte kullanılmaz")
        override fun observeSyncMetadata(owner: UUID): Flow<List<SyncMetadata>> = error("Bu testte kullanılmaz")
    }
    private class Preferences : PreferencesRepository {
        val id=UUID.randomUUID()
        var completed=false
        var fails=false
        override val preferences get()=flowOf(UserPreferences(guestId=id,onboardingCompleted=completed))
        override suspend fun setOnboardingCompleted(completed: Boolean) { delay(1); if(fails) throw java.io.IOException("Sentetik hata"); this.completed=completed }
        override suspend fun setTheme(theme: ThemeMode) = Unit
        override suspend fun setNotifications(enabled: Boolean, days:Set<Int>, hour:Int) = Unit
        override suspend fun setWeekStartsMonday(enabled:Boolean) = Unit
    }
    @Test fun firstLaunchAndEmptyCompletionReuseGuest(): Unit = runTest {
        val r=Records(); val p=Preferences(); val m=ManageLifeProfile(r,p)
        assertFalse(m.load().completed)
        assertEquals(p.id,m.save(emptySet()).owner)
        assertTrue(p.completed); assertEquals(1,r.count)
        assertTrue(m.load().completed)
    }
    @Test fun roomFailureNeverMarksCompletedAndRetrySucceeds(): Unit = runTest {
        val r=Records(); val p=Preferences(); val m=ManageLifeProfile(r,p); r.fails=true
        try { m.save(setOf(AssetCategory.VEHICLE)); fail() } catch(_:java.io.IOException) {}
        assertFalse(p.completed); assertFalse(r.exists)
        r.fails=false
        assertEquals(setOf(AssetCategory.VEHICLE),m.save(setOf(AssetCategory.VEHICLE)).categories)
    }
    @Test fun preferenceFailureKeepsCommittedRoomAndRetriesWithoutDuplicate(): Unit = runTest {
        val r=Records(); val p=Preferences(); val m=ManageLifeProfile(r,p); p.fails=true
        try { m.save(setOf(AssetCategory.EDUCATION)); fail() } catch(_:java.io.IOException) {}
        assertFalse(p.completed); assertTrue(r.exists)
        assertEquals(setOf(AssetCategory.EDUCATION),m.load().categories)
        p.fails=false; m.save(setOf(AssetCategory.EDUCATION))
        assertEquals(1,r.count)
    }
    @Test fun skipPreservesExistingCategoriesAndRecoveryKeepsIdentity(): Unit = runTest {
        val r=Records(); val p=Preferences(); val m=ManageLifeProfile(r,p)
        r.categories=setOf(AssetCategory.DOCUMENT)
        assertEquals(r.categories,m.save(null).categories)
        r.exists=false
        assertEquals(p.id,m.load().owner); assertTrue(r.exists)
        assertEquals(setOf(AssetCategory.DOCUMENT),r.categories)
    }
    @Test fun simultaneousCompletionCreatesOneProfile(): Unit = runTest {
        val r=Records(); val p=Preferences(); val m=ManageLifeProfile(r,p)
        (1..20).map { async { m.save(setOf(AssetCategory.VEHICLE)) } }.awaitAll()
        assertEquals(1,r.count); assertTrue(p.completed)
        assertEquals(setOf(AssetCategory.VEHICLE),r.categories)
    }
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test fun draftSurvivesViewModelRecreationAndExistingSelectionsSeedDraft(): Unit = runTest {
        kotlinx.coroutines.Dispatchers.setMain(kotlinx.coroutines.test.StandardTestDispatcher(testScheduler))
        try {
            val r=Records(); val p=Preferences()
            r.categories=setOf(AssetCategory.EDUCATION)
            val manager=ManageLifeProfile(r,p)
            val saved=androidx.lifecycle.SavedStateHandle()
            val first=com.sorumlulukasistani.app.feature.onboarding.OnboardingViewModel(manager,saved)
            runCurrent()
            assertEquals(listOf("EDUCATION"),first.draft.value)
            first.toggle(AssetCategory.VEHICLE); first.move(2)
            val second=com.sorumlulukasistani.app.feature.onboarding.OnboardingViewModel(manager,saved)
            runCurrent()
            assertEquals(setOf("EDUCATION","VEHICLE"),second.draft.value.toSet())
            assertEquals(2,second.step.value)
        } finally { kotlinx.coroutines.Dispatchers.resetMain() }
    }
}
