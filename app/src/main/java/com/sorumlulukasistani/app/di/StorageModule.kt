package com.sorumlulukasistani.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.sorumlulukasistani.app.core.database.AssistantDatabase
import com.sorumlulukasistani.app.data.local.DataStorePreferencesRepository
import com.sorumlulukasistani.app.data.repository.LocalCatalogRepository
import com.sorumlulukasistani.app.data.repository.LocalRecordsRepository
import com.sorumlulukasistani.app.domain.repository.*
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.userPreferences by preferencesDataStore(name = "user_preferences")
@Module
@InstallIn(SingletonComponent::class)
object StorageModule {
    @Provides @Singleton fun database(@ApplicationContext context: Context): AssistantDatabase =
        Room.databaseBuilder(context, AssistantDatabase::class.java, "assistant.db").build()
    @Provides @Singleton fun preferences(@ApplicationContext context: Context): DataStore<Preferences> = context.userPreferences
}
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun records(impl: LocalRecordsRepository): RecordsRepository
    @Binds @Singleton abstract fun catalog(impl: LocalCatalogRepository): CatalogRepository
    @Binds @Singleton abstract fun preferences(impl: DataStorePreferencesRepository): PreferencesRepository
}
