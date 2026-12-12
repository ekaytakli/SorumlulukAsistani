package com.sorumlulukasistani.app

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.sorumlulukasistani.app.core.database.*
import com.sorumlulukasistani.app.data.mapper.*
import com.sorumlulukasistani.app.data.repository.LocalRecordsRepository
import com.sorumlulukasistani.app.domain.model.*
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

/** Synthetic local fixtures only. No real users, official dates, or network. */
class RoomRepositoryTest {
    private lateinit var db: AssistantDatabase
    private lateinit var repository: LocalRecordsRepository
    private val now = Instant.parse("2028-01-01T09:00:00Z")
    private val owner = UUID.randomUUID()
    private val other = UUID.randomUUID()
    private fun asset(ownerId: UUID = owner, id: UUID = UUID.randomUUID()) =
        Asset(id, ownerId, "Test aracı", VehicleDetails(VehicleType.CAR,2020), now,now)
    private fun responsibility(asset: Asset, key: String = UUID.randomUUID().toString(), due: LocalDate = LocalDate.of(2028,2,1)) =
        Responsibility(ownerId=asset.ownerId,assetId=asset.id,occurrenceKey=key,title="Test işlemi",description="Test",reason="Test",
            category=asset.category,dateType=DateType.USER_SPECIFIC_DATE,dueDate=due,amount=Money(100),paymentExpected=true,createdAt=now)

    @Before fun setup(): Unit = runBlocking {
        db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, AssistantDatabase::class.java).build()
        repository = LocalRecordsRepository(db,Clock.fixed(now,ZoneId.of("Europe/Istanbul")))
        repository.saveProfile(UserProfile(owner, createdAt=now))
        repository.saveProfile(UserProfile(other, createdAt=now))
    }
    @After fun close() { db.close() }

    @Test fun scopedQueriesAndCompositeForeignKeysPreventCrossOwnerLinks(): Unit = runBlocking {
        val first = asset(); repository.addAsset(first)
        repository.addAsset(asset(other, first.id))
        assertEquals(1, repository.observeAssets(owner).first().size)
        assertEquals(1, repository.observeAssets(other).first().size)
        val onlyFirst = asset(); repository.addAsset(onlyFirst)
        try {
            db.records().insertResponsibility(responsibility(onlyFirst).copy(ownerId=other).toEntity())
            fail("Cross-owner reference accepted")
        } catch (_: SQLiteConstraintException) { }
        assertTrue(repository.observeResponsibilities(other).first().isEmpty())
    }
    @Test fun uniqueOccurrenceSurvivesDifferentIdsAndRuleVersions(): Unit = runBlocking {
        val asset = asset(); repository.addAsset(asset)
        val rule = UUID.randomUUID()
        val first = responsibility(asset, "period-2028").copy(ruleId=rule,ruleVersion=1)
        repository.addResponsibility(first)
        try {
            repository.addResponsibility(first.copy(id=UUID.randomUUID(),ruleVersion=2))
            fail("Duplicate occurrence accepted")
        } catch (_: SQLiteConstraintException) { }
        assertEquals(listOf(first), repository.observeResponsibilities(owner).first())
    }
    @Test fun deletionPreservesPaymentCompletionAndOverdueHistory(): Unit = runBlocking {
        val asset = asset(); repository.addAsset(asset)
        val completed = responsibility(asset)
        val future = responsibility(asset)
        val overdue = responsibility(asset,due=LocalDate.of(2027,12,31))
        listOf(completed,future,overdue).forEach { repository.addResponsibility(it) }
        val payment = Payment(ownerId=owner,responsibilityId=completed.id,amount=Money(100),paidAt=now)
        repository.recordPayment(payment)
        repository.complete(owner,completed.id)
        repository.complete(owner,completed.id) // idempotent completion
        repository.saveNotification(NotificationRecord(ownerId=owner,responsibilityId=future.id,offsetDays=7,scheduledAt=now))
        repository.deleteAsset(owner,asset.id)
        assertTrue(repository.observeAssets(owner).first().isEmpty())
        assertEquals(listOf(payment),repository.observePayments(owner).first())
        assertEquals(1,repository.observeCompletions(owner).first().size)
        val statuses=repository.observeResponsibilities(owner).first().associate { it.id to it.status }
        assertEquals(ResponsibilityStatus.COMPLETED,statuses[completed.id])
        assertEquals(ResponsibilityStatus.CANCELLED,statuses[future.id])
        assertEquals(ResponsibilityStatus.UPCOMING,statuses[overdue.id])
        assertTrue(repository.observeNotifications(owner).first().isEmpty())
        assertNotNull(repository.observeSyncMetadata(owner).first().first { it.recordId==asset.id }.deletedAt)
    }
    @Test fun snoozeDoesNotChangeDeadlineAndCompletionDoesNotInventPayment(): Unit = runBlocking {
        val asset=asset(); repository.addAsset(asset)
        val responsibility=responsibility(asset); repository.addResponsibility(responsibility)
        repository.snooze(owner,responsibility.id,now.plusSeconds(3600))
        assertEquals(responsibility.dueDate,repository.observeResponsibilities(owner).first().single().dueDate)
        assertEquals(now.plusSeconds(3600),repository.observeResponsibilities(owner).first().single().snoozedUntil)
        repository.complete(owner,responsibility.id)
        assertTrue(repository.observePayments(owner).first().isEmpty())
        assertEquals(1,repository.observeCompletions(owner).first().size)
    }
    @Test fun failedInsertRollsBackAndAssetUpdatesRejectStaleWrites(): Unit = runBlocking {
        val asset=asset(); repository.addAsset(asset)
        repository.updateAsset(asset.copy(name="Test güncelleme"))
        try { repository.updateAsset(asset.copy(name="Eski kopya")); fail("Stale update accepted") }
        catch (_: IllegalArgumentException) { }
        val current=repository.observeAssets(owner).first().single()
        assertEquals("Test güncelleme",current.name)
        val responsibility=responsibility(current); repository.addResponsibility(responsibility)
        val payment=Payment(ownerId=owner,responsibilityId=responsibility.id,amount=Money(100),paidAt=now)
        repository.recordPayment(payment)
        val before=repository.observeSyncMetadata(owner).first()
        try { repository.recordPayment(payment); fail("Duplicate payment accepted") }
        catch (_: SQLiteConstraintException) { }
        assertEquals(before,repository.observeSyncMetadata(owner).first())
        assertEquals(1,repository.observePayments(owner).first().size)
    }
    @Test fun linkedRentalRequiresSameOwnerPropertyAndBlocksParentDeletion(): Unit = runBlocking {
        val property=Asset(ownerId=owner,name="Test gayrimenkul",details=PropertyDetails(PropertyType.HOME,"Test","Test","Test",false),createdAt=now)
        repository.addAsset(property)
        val rental=Asset(ownerId=owner,name="Test kira",details=RentalIncomeDetails(property.id,RentalType.RESIDENTIAL,2028,null,null),createdAt=now)
        repository.addAsset(rental)
        try { repository.deleteAsset(owner,property.id); fail("Linked parent deleted") }
        catch (_: IllegalArgumentException) { }
        repository.deleteAsset(owner,rental.id); repository.deleteAsset(owner,property.id)
        assertTrue(repository.observeAssets(owner).first().isEmpty())
    }
    @Test fun lifeProfileReplacementIsScopedAndRequiresOwner(): Unit = runBlocking {
        repository.saveLifeProfile(LifeProfile(owner,setOf(AssetCategory.VEHICLE,AssetCategory.DOCUMENT)))
        repository.saveLifeProfile(LifeProfile(owner,setOf(AssetCategory.EDUCATION)))
        assertEquals(setOf(AssetCategory.EDUCATION),repository.observeLifeProfile(owner).first().categories)
        assertTrue(repository.observeLifeProfile(other).first().categories.isEmpty())
        try { repository.saveLifeProfile(LifeProfile(UUID.randomUUID(),setOf(AssetCategory.VEHICLE))); fail("Missing owner accepted") }
        catch (_: IllegalArgumentException) { }
    }
    @Test fun assetCreationIsAtomicWithCategoryAndIdenticalRetryDoesNotDuplicate(): Unit = runBlocking {
        val first=asset()
        repository.addAsset(first)
        val metadata=repository.observeSyncMetadata(owner).first()
        repository.addAsset(first)
        repository.addAsset(first.copy(id=UUID.randomUUID()))
        assertEquals(2,repository.observeAssets(owner).first().size) // Same name is allowed.
        assertEquals(setOf(AssetCategory.VEHICLE),repository.observeLifeProfile(owner).first().categories)
        assertTrue(repository.observeLifeProfile(other).first().categories.isEmpty())
        assertEquals(metadata.first { it.recordId==first.id },repository.observeSyncMetadata(owner).first().first { it.recordId==first.id })
        try { repository.updateAsset(first.copy(ownerId=other)); fail("Cross-owner update accepted") }
        catch(_:IllegalArgumentException) {}
        try { repository.deleteAsset(other,first.id); fail("Cross-owner delete accepted") }
        catch(_:IllegalArgumentException) {}
        val invalid=Asset(ownerId=owner,name="Test",details=RentalIncomeDetails(UUID.randomUUID(),RentalType.RESIDENTIAL,2028,null,null),createdAt=now)
        try { repository.addAsset(invalid); fail("Missing link accepted") } catch(_:IllegalArgumentException) {}
        assertEquals(setOf(AssetCategory.VEHICLE),repository.observeLifeProfile(owner).first().categories)
        assertEquals(2,repository.observeAssets(owner).first().size)
    }
    @Test fun guestSetupIsIdempotentAndCategoryRemovalKeepsAssets(): Unit = runBlocking {
        val original = repository.getProfile(owner)
        val asset = asset(); repository.addAsset(asset)
        repeat(3) { repository.saveGuestLifeProfile(owner, setOf(AssetCategory.VEHICLE)) }
        assertEquals(original, repository.getProfile(owner))
        repository.saveGuestLifeProfile(owner, emptySet())
        assertEquals(listOf(asset), repository.observeAssets(owner).first())
        assertTrue(repository.observeLifeProfile(owner).first().categories.isEmpty())
        repository.saveGuestLifeProfile(owner, null)
        assertEquals(original, repository.getProfile(owner))
    }
}
