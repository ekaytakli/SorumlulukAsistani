package com.sorumlulukasistani.app

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.sorumlulukasistani.app.data.local.DataStorePreferencesRepository
import com.sorumlulukasistani.app.domain.model.ThemeMode
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PreferencesRepositoryTest {
    @get:Rule val temporary = TemporaryFolder()
    private fun open(file: File, job: Job) = DataStorePreferencesRepository(
        PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + job), produceFile = { file })
    )
    @Test(timeout=15000) fun themeAndGuestIdentitySurviveStoreRecreation(): Unit = runBlocking {
        val file = File(temporary.root, "settings.preferences_pb")
        val firstJob = SupervisorJob()
        val first = open(file, firstJob)
        val original = first.preferences.first()
        assertNotNull(original.guestId)
        first.setTheme(ThemeMode.DARK)
        first.setOnboardingCompleted(true)
        first.setNotifications(true, setOf(30,7,1), 10)
        first.setWeekStartsMonday(false)
        firstJob.cancelAndJoin()
        val secondJob = SupervisorJob()
        try {
            val actual = open(file, secondJob).preferences.first()
            assertEquals(original.guestId, actual.guestId)
            assertEquals(ThemeMode.DARK, actual.theme)
            assertTrue(actual.onboardingCompleted)
            assertTrue(actual.notificationsEnabled)
            assertEquals(setOf(30,7,1), actual.reminderDays)
            assertEquals(10, actual.reminderHour)
            assertFalse(actual.weekStartsMonday)
        } finally { secondJob.cancelAndJoin() }
    }
    @Test(timeout=15000) fun concurrentObserversShareOneGuestIdentity(): Unit = runBlocking {
        val job = SupervisorJob()
        try {
            val repo = open(File(temporary.root, "concurrent.preferences_pb"), job)
            val identities = (1..12).map { async { repo.preferences.first().guestId } }.awaitAll()
            assertEquals(1, identities.toSet().size)
            assertNotNull(identities.first())
        } finally { job.cancelAndJoin() }
    }
    @Test(timeout=15000) fun invalidPreferenceWriteLeavesPreviousPreferencesIntact(): Unit = runBlocking {
        val job = SupervisorJob()
        try {
            val repo = open(File(temporary.root, "invalid.preferences_pb"), job)
            val before = repo.preferences.first()
            try { repo.setNotifications(true, setOf(-1), 9); fail("Invalid reminder accepted") }
            catch (_: IllegalArgumentException) { }
            assertEquals(before, repo.preferences.first())
        } finally { job.cancelAndJoin() }
    }
    @Test(timeout=15000) fun corruptStoreIsNotSilentlyReplacedOrAssignedNewIdentity(): Unit = runBlocking {
        val file = File(temporary.root, "corrupt.preferences_pb")
        val bytes = byteArrayOf(0x0F, 0xFF.toByte(), 0xFF.toByte())
        file.writeBytes(bytes)
        val job = SupervisorJob()
        try {
            var failed = false
            try { open(file, job).preferences.first() } catch (_: java.io.IOException) { failed = true }
            assertTrue(failed)
            assertArrayEquals(bytes, file.readBytes())
        } finally { job.cancelAndJoin() }
    }
}
