package com.sorumlulukasistani.app

import androidx.compose.material3.*
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.sorumlulukasistani.app.core.database.AssistantDatabase
import com.sorumlulukasistani.app.data.local.DataStorePreferencesRepository
import com.sorumlulukasistani.app.data.repository.LocalRecordsRepository
import com.sorumlulukasistani.app.domain.model.*
import com.sorumlulukasistani.app.domain.usecase.ManageLifeProfile
import com.sorumlulukasistani.app.feature.onboarding.*
import java.io.File
import java.time.Clock
import java.time.ZoneId
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.*

class OnboardingTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var db: AssistantDatabase
    private lateinit var preferences: DataStorePreferencesRepository
    private lateinit var manager: ManageLifeProfile
    private lateinit var vm: OnboardingViewModel
    @Volatile private var failPreferenceWrite = false
    private val job = SupervisorJob()
    private lateinit var file: File
    @Before fun setup() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        db=Room.inMemoryDatabaseBuilder(context,AssistantDatabase::class.java).build()
        file=File.createTempFile("onboarding-test-", ".preferences_pb", context.cacheDir)
        file.delete()
        preferences=DataStorePreferencesRepository(PreferenceDataStoreFactory.create(scope=CoroutineScope(Dispatchers.IO+job),produceFile={file}))
        manager=ManageLifeProfile(LocalRecordsRepository(db,Clock.system(ZoneId.of("Europe/Istanbul"))),
            object : com.sorumlulukasistani.app.domain.repository.PreferencesRepository by preferences {
                override suspend fun setOnboardingCompleted(completed: Boolean) {
                    if(failPreferenceWrite) throw java.io.IOException("Sentetik yazma hatası")
                    this@OnboardingTest.preferences.setOnboardingCompleted(completed)
                }
            })
        vm=OnboardingViewModel(manager,SavedStateHandle())
        compose.setContent { MaterialTheme { OnboardingHost(vm) { categories,edit ->
            Column { Text("Test ana sayfa"); Text("Kategori sayısı: ${categories.size}"); Button(onClick=edit) { Text("Düzenle") } }
        } } }
        compose.waitUntil(15000) { compose.onAllNodesWithText("Misafir olarak devam et").fetchSemanticsNodes().isNotEmpty() }
    }
    @After fun cleanup() { vm.viewModelScope.cancel(); runBlocking { job.cancelAndJoin() }; db.close(); file.delete() }
    private fun click(text:String) {
        if(compose.onAllNodesWithTag("onboarding_list").fetchSemanticsNodes().isNotEmpty()) compose.onNodeWithTag("onboarding_list").performScrollToNode(hasText(text))
        compose.onNodeWithText(text).performClick()
    }
    private fun home() { compose.waitUntil(15000) { compose.onAllNodesWithText("Test ana sayfa").fetchSemanticsNodes().isNotEmpty() } }
    @Test fun multipleSelectionConditionalSummaryEditAndReopen() {
        click("Misafir olarak devam et")
        AssetCategory.entries.forEach { compose.onNodeWithTag("onboarding_list").performScrollToNode(hasText(it.presentation().title)); compose.onNodeWithText(it.presentation().title).assertExists() }
        click("Araç sahipliği"); click("Eğitim")
        click("Seçimleri gözden geçir")
        compose.onNodeWithText("Gayrimenkul sahipliği").assertDoesNotExist()
        compose.onNodeWithText("Araç sahipliği").performScrollTo().assertExists()
        click("Yaşam profilini kaydet"); home()
        val first=runBlocking { manager.load() }
        assertEquals(setOf(AssetCategory.VEHICLE,AssetCategory.EDUCATION),first.categories)
        click("Düzenle"); click("Araç sahipliği"); click("Seçimleri gözden geçir"); click("Yaşam profilini kaydet"); home()
        val reopened=runBlocking { ManageLifeProfile(LocalRecordsRepository(db,Clock.systemUTC()),preferences).load() }
        assertTrue(reopened.completed); assertEquals(first.owner,reopened.owner)
        assertEquals(setOf(AssetCategory.EDUCATION),reopened.categories)
    }
    @Test fun skipCreatesProfileAndEmptyLifeWithoutChangingIdentity() {
        val before=runBlocking { preferences.preferences.first().guestId }
        click("Kurulumu atla"); home()
        val state=runBlocking { manager.load() }
        assertEquals(before,state.owner); assertTrue(state.completed); assertTrue(state.categories.isEmpty())
        assertNotNull(runBlocking { db.records().user(state.owner) })
    }
    @Test fun noSelectionCanContinueAndGoBack() {
        click("Misafir olarak devam et"); click("Seçimleri gözden geçir")
        compose.onNodeWithText("Henüz kategori seçmedin. Dilediğinde Profil ekranından ekleyebilirsin.").assertExists()
        click("Geri"); click("Seçimleri gözden geçir"); click("Yaşam profilini kaydet"); home()
        assertTrue(runBlocking { manager.load().categories.isEmpty() })
    }
    @Test fun failedPreferenceCommitShowsRetryAndKeepsCommittedSelection() {
        failPreferenceWrite=true
        click("Misafir olarak devam et"); click("Araç sahipliği"); click("Seçimleri gözden geçir")
        click("Yaşam profilini kaydet")
        compose.waitUntil(10000) { compose.onAllNodesWithText("Profil kaydedilemedi. Seçimlerin korunuyor; yeniden deneyebilirsin.").fetchSemanticsNodes().isNotEmpty() }
        val pending=runBlocking { manager.load() }
        assertFalse(pending.completed)
        assertEquals(setOf(AssetCategory.VEHICLE),pending.categories)
        failPreferenceWrite=false
        click("Yeniden dene"); home()
        val complete=runBlocking { manager.load() }
        assertTrue(complete.completed); assertEquals(pending.owner,complete.owner)
        assertEquals(pending.categories,complete.categories)
    }
}
