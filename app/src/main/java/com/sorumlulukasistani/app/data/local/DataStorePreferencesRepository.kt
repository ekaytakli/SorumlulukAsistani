package com.sorumlulukasistani.app.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import com.sorumlulukasistani.app.domain.model.*
import com.sorumlulukasistani.app.domain.repository.PreferencesRepository
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class DataStorePreferencesRepository @Inject constructor(private val store: DataStore<Preferences>) : PreferencesRepository {
    private object Keys {
        val theme = stringPreferencesKey("theme")
        val onboarding = booleanPreferencesKey("onboarding_completed")
        val guest = stringPreferencesKey("guest_id")
        val notifications = booleanPreferencesKey("notifications_enabled")
        val days = stringSetPreferencesKey("reminder_days")
        val hour = intPreferencesKey("reminder_hour")
        val monday = booleanPreferencesKey("week_starts_monday")
    }
    override val preferences = flow {
        // Atomic edit prevents two observers from assigning different guest identities.
        // Never replace a corrupt/failed file with a new identity silently.
        store.edit { if (it[Keys.guest] == null) it[Keys.guest] = UUID.randomUUID().toString() }
        emitAll(store.data.map { p ->
            UserPreferences(
                theme = p[Keys.theme]?.let(ThemeMode::valueOf) ?: ThemeMode.SYSTEM,
                onboardingCompleted = p[Keys.onboarding] ?: false,
                guestId = UUID.fromString(requireNotNull(p[Keys.guest])),
                notificationsEnabled = p[Keys.notifications] ?: false,
                reminderDays = p[Keys.days]?.map(String::toInt)?.toSet() ?: setOf(30, 7, 1),
                reminderHour = p[Keys.hour] ?: 9,
                weekStartsMonday = p[Keys.monday] ?: true
            )
        })
    }
    override suspend fun setTheme(theme: ThemeMode) { store.edit { it[Keys.theme] = theme.name } }
    override suspend fun setOnboardingCompleted(completed: Boolean) { store.edit { it[Keys.onboarding] = completed } }
    override suspend fun setNotifications(enabled: Boolean, days: Set<Int>, hour: Int) {
        UserPreferences(notificationsEnabled = enabled, reminderDays = days, reminderHour = hour)
        store.edit {
            it[Keys.notifications] = enabled
            it[Keys.days] = days.map(Int::toString).toSet()
            it[Keys.hour] = hour
        }
    }
    override suspend fun setWeekStartsMonday(enabled: Boolean) { store.edit { it[Keys.monday] = enabled } }
}
