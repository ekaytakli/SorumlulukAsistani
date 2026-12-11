package com.sorumlulukasistani.app.core.database

import androidx.room.*
import com.sorumlulukasistani.app.domain.model.ResponsibilityStatus
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordsDao {
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertUser(row: UserEntity)
    @Query("SELECT * FROM users WHERE id = :owner") suspend fun user(owner: UUID): UserEntity?
    @Update suspend fun updateUser(row: UserEntity): Int

    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertCategories(rows: List<LifeCategoryEntity>)
    @Query("SELECT * FROM life_categories WHERE ownerId = :owner") suspend fun categorySnapshot(owner: UUID): List<LifeCategoryEntity>
    @Query("DELETE FROM life_categories WHERE ownerId = :owner") suspend fun clearCategories(owner: UUID)
    @Query("SELECT * FROM life_categories WHERE ownerId = :owner") fun categories(owner: UUID): Flow<List<LifeCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertAsset(row: AssetEntity)
    @Update suspend fun updateAsset(row: AssetEntity): Int
    @Query("SELECT * FROM assets WHERE ownerId = :owner AND id = :id") suspend fun asset(owner: UUID, id: UUID): AssetEntity?
    @Query("SELECT * FROM assets WHERE ownerId = :owner AND deletedAt IS NULL ORDER BY name, id")
    fun assets(owner: UUID): Flow<List<AssetEntity>>
    @Query("SELECT COUNT(*) FROM assets WHERE ownerId = :owner AND linkedPropertyId = :id AND deletedAt IS NULL")
    suspend fun activeDependents(owner: UUID, id: UUID): Int

    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertResponsibility(row: ResponsibilityEntity)
    @Query("SELECT * FROM responsibilities WHERE ownerId = :owner AND id = :id") suspend fun responsibility(owner: UUID, id: UUID): ResponsibilityEntity?
    @Query("SELECT * FROM responsibilities WHERE ownerId = :owner ORDER BY dueDate, id")
    fun responsibilities(owner: UUID): Flow<List<ResponsibilityEntity>>
    @Query("UPDATE responsibilities SET status = 'CANCELLED', snoozedUntil = NULL WHERE ownerId = :owner AND assetId = :asset AND status NOT IN ('COMPLETED', 'CANCELLED') AND (dueDate IS NULL OR dueDate >= :today)")
    suspend fun cancelFuture(owner: UUID, asset: UUID, today: LocalDate)
    @Query("SELECT * FROM responsibilities WHERE ownerId = :owner AND assetId = :asset AND status = 'CANCELLED'")
    suspend fun cancelled(owner: UUID, asset: UUID): List<ResponsibilityEntity>
    @Query("UPDATE responsibilities SET status = :status, completedAt = :at, snoozedUntil = NULL WHERE ownerId = :owner AND id = :id AND status != 'COMPLETED' AND status != 'CANCELLED'")
    suspend fun markCompleted(owner: UUID, id: UUID, at: Instant, status: ResponsibilityStatus = ResponsibilityStatus.COMPLETED): Int
    @Query("UPDATE responsibilities SET status = 'SNOOZED', snoozedUntil = :until WHERE ownerId = :owner AND id = :id AND status NOT IN ('COMPLETED', 'CANCELLED') AND dueDate IS NOT NULL")
    suspend fun snooze(owner: UUID, id: UUID, until: Instant): Int

    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertPayment(row: PaymentEntity)
    @Query("SELECT * FROM payments WHERE ownerId = :owner ORDER BY paidAt, id") fun payments(owner: UUID): Flow<List<PaymentEntity>>
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertCompletion(row: CompletionEntity)
    @Query("SELECT * FROM completions WHERE ownerId = :owner ORDER BY completedAt") fun completions(owner: UUID): Flow<List<CompletionEntity>>
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertNotification(row: NotificationEntity)
    @Query("SELECT * FROM notifications WHERE ownerId = :owner") fun notifications(owner: UUID): Flow<List<NotificationEntity>>
    @Query("SELECT * FROM notifications WHERE ownerId = :owner AND responsibilityId = :id AND deliveredAt IS NULL")
    suspend fun pendingNotifications(owner: UUID, id: UUID): List<NotificationEntity>
    @Query("DELETE FROM notifications WHERE ownerId = :owner AND responsibilityId = :id AND deliveredAt IS NULL")
    suspend fun clearPendingNotifications(owner: UUID, id: UUID)

    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertRule(row: RuleEntity)
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insertSchedule(row: ScheduleEntity)
    @Query("SELECT * FROM rules WHERE validYear = :year AND active = 1 AND publication = 'PUBLISHED'")
    fun publishedRules(year: Int): Flow<List<RuleEntity>>
    @Query("SELECT * FROM official_schedules WHERE year = :year AND publication = 'PUBLISHED'")
    fun publishedSchedules(year: Int): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM sync_metadata WHERE ownerId = :owner AND recordId = :id AND recordType = :type")
    suspend fun metadata(owner: UUID, id: UUID, type: com.sorumlulukasistani.app.domain.model.SyncRecordType): SyncEntity?
    @Upsert suspend fun putMetadata(row: SyncEntity)
    @Query("SELECT * FROM sync_metadata WHERE ownerId = :owner") fun syncMetadata(owner: UUID): Flow<List<SyncEntity>>
}
