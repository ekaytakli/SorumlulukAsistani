package com.sorumlulukasistani.app.core.database

import androidx.room.*
import com.sorumlulukasistani.app.domain.model.*
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity(tableName = "users", primaryKeys = ["id"])
data class UserEntity(
    val id: UUID, val displayName: String?, val createdAt: Instant
)

@Entity(tableName = "life_categories", primaryKeys = ["ownerId", "category"], foreignKeys = [ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["ownerId"], onDelete = ForeignKey.RESTRICT)])
data class LifeCategoryEntity(
    val ownerId: UUID, val category: AssetCategory
)

@Entity(tableName = "assets", primaryKeys = ["ownerId", "id"],
    foreignKeys = [
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["ownerId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = AssetEntity::class, parentColumns = ["ownerId", "id"], childColumns = ["ownerId", "linkedPropertyId"], onDelete = ForeignKey.RESTRICT)
    ], indices = [Index(value = ["ownerId", "category", "deletedAt"]), Index(value = ["ownerId", "linkedPropertyId"])])
data class AssetEntity(
    val id: UUID, val ownerId: UUID, val name: String, val category: AssetCategory,
    val detailsJson: String, val detailsVersion: Int = 1, val linkedPropertyId: UUID? = null,
    val createdAt: Instant, val updatedAt: Instant, val deletedAt: Instant? = null
)

@Entity(tableName = "responsibilities", primaryKeys = ["ownerId", "id"],
    foreignKeys = [ForeignKey(entity = AssetEntity::class, parentColumns = ["ownerId", "id"], childColumns = ["ownerId", "assetId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index(value = ["ownerId", "occurrenceKey"], unique = true), Index(value = ["ownerId", "assetId"]), Index(value = ["ownerId", "status", "dueDate"])])
data class ResponsibilityEntity(
    val id: UUID, val ownerId: UUID, val assetId: UUID,
    val occurrenceKey: String, val title: String, val description: String, val reason: String,
    val category: AssetCategory, val dateType: DateType, val dueDate: LocalDate?,
    @Embedded(prefix = "amount_") val amount: Money?, val paymentExpected: Boolean,
    val status: ResponsibilityStatus, val priority: Priority, val ruleId: UUID?, val ruleVersion: Int?,
    @Embedded(prefix = "source_") val source: OfficialSource?,
    val createdAt: Instant, val completedAt: Instant?, val snoozedUntil: Instant?
)

@Entity(tableName = "payments", primaryKeys = ["ownerId", "id"], foreignKeys = [ForeignKey(entity = ResponsibilityEntity::class, parentColumns = ["ownerId", "id"], childColumns = ["ownerId", "responsibilityId"], onDelete = ForeignKey.RESTRICT)], indices = [Index(value = ["ownerId", "responsibilityId"]), Index(value = ["ownerId", "paidAt"])])
data class PaymentEntity(
    val id: UUID, val ownerId: UUID, val responsibilityId: UUID, @Embedded(prefix = "amount_") val amount: Money, val paidAt: Instant
)

@Entity(tableName = "completions", primaryKeys = ["ownerId", "id"], foreignKeys = [ForeignKey(entity = ResponsibilityEntity::class, parentColumns = ["ownerId", "id"], childColumns = ["ownerId", "responsibilityId"], onDelete = ForeignKey.RESTRICT)], indices = [Index(value = ["ownerId", "responsibilityId"], unique = true)])
data class CompletionEntity(
    val id: UUID, val ownerId: UUID, val responsibilityId: UUID, val completedAt: Instant
)

@Entity(tableName = "notifications", primaryKeys = ["ownerId", "id"], foreignKeys = [ForeignKey(entity = ResponsibilityEntity::class, parentColumns = ["ownerId", "id"], childColumns = ["ownerId", "responsibilityId"], onDelete = ForeignKey.RESTRICT)], indices = [Index(value = ["ownerId", "responsibilityId", "offsetDays"], unique = true)])
data class NotificationEntity(
    val id: UUID, val ownerId: UUID, val responsibilityId: UUID, val offsetDays: Int, val scheduledAt: Instant, val deliveredAt: Instant?
)

@Entity(tableName = "rules", primaryKeys = ["id", "version"])
data class RuleEntity(
    val id: UUID, val version: Int, val title: String, val description: String,
    val category: AssetCategory, val validYear: Int, val requiredFields: String, val dateMethod: DateMethod,
    val startDate: LocalDate?, val deadline: LocalDate?, @Embedded(prefix = "amount_") val amount: Money?,
    val period: Period?, @Embedded(prefix = "source_") val source: OfficialSource?,
    val active: Boolean, val publication: PublicationStatus
)

@Entity(tableName = "official_schedules", primaryKeys = ["id"], foreignKeys = [ForeignKey(entity = RuleEntity::class, parentColumns = ["id", "version"], childColumns = ["ruleId", "ruleVersion"], onDelete = ForeignKey.RESTRICT)], indices = [Index(value = ["ruleId", "ruleVersion"])])
data class ScheduleEntity(
    val id: UUID, val ruleId: UUID, val ruleVersion: Int, val year: Int,
    val starts: LocalDate?, val deadline: LocalDate?, @Embedded(prefix = "source_") val source: OfficialSource?, val publication: PublicationStatus
)

@Entity(tableName = "sync_metadata", primaryKeys = ["ownerId", "recordType", "recordId"], foreignKeys = [ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["ownerId"], onDelete = ForeignKey.RESTRICT)], indices = [Index(value = ["ownerId", "state"])])
data class SyncEntity(
    val ownerId: UUID, val recordId: UUID, val recordType: SyncRecordType, val localRevision: Long, val remoteRevision: String?, val updatedAt: Instant, val deletedAt: Instant?, val state: SyncState
)
