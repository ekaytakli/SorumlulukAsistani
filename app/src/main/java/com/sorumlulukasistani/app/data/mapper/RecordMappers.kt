package com.sorumlulukasistani.app.data.mapper

import com.sorumlulukasistani.app.core.database.*
import com.sorumlulukasistani.app.domain.model.*
import kotlinx.serialization.json.Json

object AssetDetailsCodec {
    private val json = Json { classDiscriminator = "kind"; ignoreUnknownKeys = false; encodeDefaults = true }
    fun encode(value: AssetDetails): String = json.encodeToString(AssetDetails.serializer(), value)
    fun decode(value: String): AssetDetails = json.decodeFromString(AssetDetails.serializer(), value)
}
fun Asset.toEntity() = AssetEntity(id, ownerId, name, category, AssetDetailsCodec.encode(details), 1,
    (details as? RentalIncomeDetails)?.propertyId, createdAt, updatedAt, deletedAt)
fun AssetEntity.toDomain(): Asset {
    require(detailsVersion == 1) { "Desteklenmeyen varlık veri sürümü." }
    val details = AssetDetailsCodec.decode(detailsJson)
    require(details.category == category && (details as? RentalIncomeDetails)?.propertyId == linkedPropertyId)
    return Asset(id, ownerId, name, details, createdAt, updatedAt, deletedAt)
}
fun UserProfile.toEntity() = UserEntity(id, displayName, createdAt)
fun UserEntity.toDomain() = UserProfile(id, displayName, createdAt)
fun Responsibility.toEntity() = ResponsibilityEntity(id, ownerId, assetId, occurrenceKey, title, description, reason, category, dateType, dueDate, amount, paymentExpected, status, priority, ruleId, ruleVersion, source, createdAt, completedAt, snoozedUntil)
fun ResponsibilityEntity.toDomain() = Responsibility(id, ownerId, assetId, occurrenceKey, title, description, reason, category, dateType, dueDate, amount, paymentExpected, status, priority, ruleId, ruleVersion, source, createdAt, completedAt, snoozedUntil)
fun Payment.toEntity() = PaymentEntity(id, ownerId, responsibilityId, amount, paidAt)
fun PaymentEntity.toDomain() = Payment(id, ownerId, responsibilityId, amount, paidAt)
fun CompletionEntity.toDomain() = CompletionRecord(id, ownerId, responsibilityId, completedAt)
fun NotificationRecord.toEntity() = NotificationEntity(id, ownerId, responsibilityId, offsetDays, scheduledAt, deliveredAt)
fun NotificationEntity.toDomain() = NotificationRecord(id, ownerId, responsibilityId, offsetDays, scheduledAt, deliveredAt)
fun SyncEntity.toDomain() = SyncMetadata(ownerId, recordId, recordType, localRevision, remoteRevision, updatedAt, deletedAt, state)
fun ResponsibilityRule.toEntity() = RuleEntity(id, version, title, description, category, validYear, requiredFields.sortedBy { it.name }.joinToString(",") { it.name }, dateMethod, startDate, deadline, amount, period, source, active, publication)
fun RuleEntity.toDomain() = ResponsibilityRule(id, version, title, description, category, validYear, requiredFields.split(",").filter { it.isNotEmpty() }.map { RequiredField.valueOf(it) }.toSet(), dateMethod, startDate, deadline, amount, period, source, active, publication)
fun OfficialSchedule.toEntity() = ScheduleEntity(id, ruleId, ruleVersion, year, starts, deadline, source, publication)
fun ScheduleEntity.toDomain() = OfficialSchedule(id, ruleId, ruleVersion, year, starts, deadline, source, publication)
