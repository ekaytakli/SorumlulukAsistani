package com.sorumlulukasistani.app

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.sorumlulukasistani.app.core.database.AssistantDatabase
import com.sorumlulukasistani.app.data.repository.LocalRecordsRepository
import com.sorumlulukasistani.app.domain.model.*
import java.time.Clock
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/** A new synthetic database only; never opens or deletes the user's assistant.db. */
class AssetPersistenceTest {
    @Test fun assetsAndOwnershipSurviveDatabaseReopen(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = "asset-persistence-${UUID.randomUUID()}.db"
        val owner = UUID.randomUUID()
        var db = Room.databaseBuilder(context, AssistantDatabase::class.java, file).build()
        try {
            var repository = LocalRecordsRepository(db, Clock.systemUTC())
            repository.saveGuestLifeProfile(owner, emptySet())
            val asset = Asset(ownerId=owner, name="Test kaydi", details=OfficialObligationDetails("Sentetik aciklama"))
            repository.addAsset(asset)
            db.close()
            db = Room.databaseBuilder(context, AssistantDatabase::class.java, file).build()
            repository = LocalRecordsRepository(db, Clock.systemUTC())
            assertEquals(listOf(asset), repository.observeAssets(owner).first())
            assertEquals(setOf(AssetCategory.OFFICIAL), repository.observeLifeProfile(owner).first().categories)
            assertTrue(repository.observeAssets(UUID.randomUUID()).first().isEmpty())
        } finally {
            db.close()
            context.deleteDatabase(file) // Only this test's random fixture.
        }
    }
}
