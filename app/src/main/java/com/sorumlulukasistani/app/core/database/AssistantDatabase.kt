package com.sorumlulukasistani.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [UserEntity::class, LifeCategoryEntity::class, AssetEntity::class, ResponsibilityEntity::class, PaymentEntity::class, CompletionEntity::class, NotificationEntity::class, RuleEntity::class, ScheduleEntity::class, SyncEntity::class],
    version = 1, exportSchema = true
)
@TypeConverters(DateConverters::class)
abstract class AssistantDatabase : RoomDatabase() {
    abstract fun records(): RecordsDao
}
