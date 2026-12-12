package com.sorumlulukasistani.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.sorumlulukasistani.app.core.database.AssistantDatabase
import com.sorumlulukasistani.app.data.repository.LocalRecordsRepository
import com.sorumlulukasistani.app.domain.model.*
import com.sorumlulukasistani.app.domain.repository.*
import com.sorumlulukasistani.app.domain.usecase.*
import com.sorumlulukasistani.app.feature.assets.*
import java.time.Clock
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.*
import org.junit.Assert.*

class AssetsScreenTest {
    @get:Rule val compose=createComposeRule()
    private lateinit var db:AssistantDatabase
    private lateinit var records:LocalRecordsRepository
    private lateinit var vm:AssetsViewModel
    private lateinit var preferences:PreferencesRepository
    private lateinit var wrapped:RecordsRepository
    private val saved=SavedStateHandle()
    private val owner=UUID.randomUUID()
    private val clock=Clock.system(ZoneId.of("Europe/Istanbul"))
    @Volatile private var failWrite=false
    private var displayed by mutableStateOf<AssetsViewModel?>(null)
    @Before fun setup() {
        db=Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext,AssistantDatabase::class.java).build()
        records=LocalRecordsRepository(db,clock)
        runBlocking { records.saveGuestLifeProfile(owner,emptySet()) }
        preferences=object:PreferencesRepository {
            override val preferences=flowOf(UserPreferences(guestId=owner,onboardingCompleted=true))
            override suspend fun setTheme(theme:ThemeMode)=Unit
            override suspend fun setOnboardingCompleted(completed:Boolean)=Unit
            override suspend fun setNotifications(enabled:Boolean,days:Set<Int>,hour:Int)=Unit
            override suspend fun setWeekStartsMonday(enabled:Boolean)=Unit
        }
        wrapped=object:RecordsRepository by records {
            override suspend fun addAsset(asset:Asset) {
                if(failWrite) throw java.io.IOException("Sentetik hata")
                records.addAsset(asset)
            }
        }
        vm=newVm();displayed=vm
        compose.setContent { MaterialTheme { displayed?.let { AssetsScreen(it) } } }
        ready()
    }
    private fun newVm()=AssetsViewModel(ObserveAssetWorkspace(preferences,wrapped),AddAsset(wrapped),UpdateAsset(wrapped),DeleteAsset(wrapped),clock,saved)
    private fun ready() { compose.waitUntil(15000) { !vm.state.value.loading } }
    @After fun close() { vm.viewModelScope.cancel(); db.close() }
    private fun click(text:String) { compose.onNodeWithTag("assets_list").performScrollToNode(hasText(text));compose.onNodeWithText(text).performClick() }
    private fun input(key:String,value:String) { compose.onNodeWithTag("assets_list").performScrollToNode(hasTestTag("field_$key"));compose.onNodeWithTag("field_$key").performTextReplacement(value) }
    private fun createVehicle() {
        click("Yeni varlık ekle");click("Araç sahipliği")
        input("name","Test varlığı")
        compose.onNodeWithTag("field_type").performClick();compose.onNodeWithText("Otomobil").performClick()
        input("modelYear","2020");click("Kaydet")
        compose.waitUntil(15000) { vm.page.value=="list" && !vm.state.value.saving }
    }
    @Test fun createMultipleSearchFilterEditAndSoftDelete() {
        createVehicle();createVehicle()
        assertEquals(2,runBlocking { records.observeAssets(owner).first().size })
        assertEquals(setOf(AssetCategory.VEHICLE),runBlocking { records.observeLifeProfile(owner).first().categories })
        compose.onNodeWithTag("assets_list").performScrollToNode(hasTestTag("asset_search"))
        compose.onNodeWithTag("asset_search").performTextInput("bulunamaz")
        compose.onNodeWithText("Aramana veya kategorine uygun varlık bulunamadı.").assertExists()
        compose.onNodeWithTag("asset_search").performTextClearance()
        compose.runOnIdle { vm.filter(AssetCategory.PROPERTY.name) }
        compose.onNodeWithText("Aramana veya kategorine uygun varlık bulunamadı.").assertExists()
        compose.runOnIdle { vm.filter("") }
        compose.onAllNodesWithText("Test varlığı").onFirst().performClick()
        val id=vm.selected.value
        click("Varlığı düzenle");input("name","Test düzenlendi");click("Kaydet")
        compose.waitUntil(15000) { vm.page.value=="list" }
        val edited=runBlocking { records.observeAssets(owner).first().find { it.id.toString()==id } }
        assertEquals("Test düzenlendi",edited?.name)
        click("Test düzenlendi");click("Varlığı kaldır")
        compose.onNodeWithText("Varlık kaldırılsın mı?").assertExists()
        compose.onAllNodesWithText("Varlığı kaldır").onLast().performClick()
        compose.waitUntil(15000) { vm.page.value=="list" && !vm.state.value.saving }
        assertEquals(1,runBlocking { records.observeAssets(owner).first().size })
        assertNotNull(runBlocking { db.records().asset(owner,UUID.fromString(id)) }?.deletedAt)
    }
    @Test fun writeFailureRetryAndRepeatedSaveKeepOneIdentity() {
        failWrite=true
        compose.runOnIdle {
            vm.begin(AssetCategory.VEHICLE);vm.field("name","Test");vm.field("type","CAR");vm.field("modelYear","2020");vm.save();vm.save()
        }
        compose.waitUntil(15000) { !vm.state.value.saving && vm.state.value.error!=null }
        val id=vm.draft.value["_id"]
        assertTrue(runBlocking { records.observeAssets(owner).first().isEmpty() })
        assertEquals("Test",vm.draft.value["name"])
        failWrite=false
        compose.runOnIdle { vm.save();vm.save() }
        compose.waitUntil(15000) { vm.page.value=="list" }
        assertEquals(id,runBlocking { records.observeAssets(owner).first().single().id.toString() })
    }
    @Test fun restoredDraftKeepsExpectedVersionAndRejectsStaleEdit() {
        createVehicle()
        val asset=runBlocking { records.observeAssets(owner).first().single() }
        compose.runOnIdle { vm.edit(asset);vm.field("name","Test taslağı") }
        val id=vm.draft.value["_id"]
        compose.runOnIdle { vm.viewModelScope.cancel();vm=newVm();displayed=vm }
        ready()
        assertEquals(id,vm.draft.value["_id"]);assertEquals("Test taslağı",vm.draft.value["name"])
        runBlocking { records.updateAsset(asset.copy(name="Test dış güncelleme")) }
        compose.runOnIdle { vm.save() }
        compose.waitUntil(15000) { !vm.state.value.saving && vm.state.value.error!=null }
        assertEquals("Test taslağı",vm.draft.value["name"])
        assertEquals("Test dış güncelleme",runBlocking { records.observeAssets(owner).first().single().name })
        compose.runOnIdle { vm.requestExit() }
        compose.onNodeWithText("Değişiklikler kaydedilmedi").assertExists()
        compose.onNodeWithText("Düzenlemeye devam et").performClick()
        assertEquals("form",vm.page.value)
    }
}
