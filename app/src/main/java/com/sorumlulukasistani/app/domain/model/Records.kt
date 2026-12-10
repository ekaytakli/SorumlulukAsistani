package com.sorumlulukasistani.app.domain.model

import java.net.URI
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class UserProfile(val id: UUID = UUID.randomUUID(), val displayName: String? = null, val createdAt: Instant = Instant.now()) {
    init { require(displayName == null || displayName.isNotBlank() && displayName.length <= 100) }
}
data class LifeProfile(val ownerId: UUID, val categories: Set<AssetCategory>)
data class Asset(
    val id: UUID = UUID.randomUUID(), val ownerId: UUID, val name: String, val details: AssetDetails,
    val createdAt: Instant = Instant.now(), val updatedAt: Instant = createdAt, val deletedAt: Instant? = null
) {
    val category get() = details.category
    init { require(name.isNotBlank() && name.length <= 120); require(updatedAt >= createdAt) }
}
enum class ResponsibilityStatus { UPCOMING, OVERDUE, COMPLETED, SNOOZED, NEEDS_INFORMATION, UNCONFIRMED, CANCELLED }
enum class DateType { FIXED_OFFICIAL_DATE, USER_SPECIFIC_DATE, RECURRING_DATE, CONDITIONAL_DATE, UNCONFIRMED_DATE }
enum class Priority { LOW, NORMAL, HIGH }
enum class PublicationStatus { DRAFT, PUBLISHED, INACTIVE }
enum class DateMethod { USER_DATE, FIXED, RECURRING, CONDITIONAL, UNKNOWN }
enum class RequiredField { USER_DATE, INCOME, TAX_YEAR, EXEMPTION_STATUS, ASSET_TYPE }
data class OfficialSource(val url: String, val verifiedAt: Instant, val validFrom: LocalDate, val validUntil: LocalDate) {
    init {
        val uri = URI(url)
        require(uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.userInfo == null)
        require(validUntil >= validFrom)
    }
}
data class ResponsibilityRule(
    val id: UUID, val version: Int, val title: String, val description: String,
    val category: AssetCategory, val validYear: Int, val requiredFields: Set<RequiredField>,
    val dateMethod: DateMethod, val startDate: LocalDate?, val deadline: LocalDate?,
    val amount: Money?, val period: Period?, val source: OfficialSource?,
    val active: Boolean, val publication: PublicationStatus
) {
    init {
        require(version > 0 && title.isNotBlank() && validYear in 1900..9999)
        require(startDate == null || startDate.year == validYear)
        require(deadline == null || deadline.year == validYear)
        require(startDate == null || deadline == null || deadline >= startDate)
        if (publication == PublicationStatus.PUBLISHED) {
            require(source != null)
            require(deadline == null || deadline in source.validFrom..source.validUntil)
            require(dateMethod != DateMethod.UNKNOWN)
        }
    }
}
data class OfficialSchedule(val id: UUID, val ruleId: UUID, val ruleVersion: Int, val year: Int, val starts: LocalDate?, val deadline: LocalDate?, val source: OfficialSource?, val publication: PublicationStatus) {
    init {
        require(ruleVersion > 0 && year in 1900..9999)
        require(starts == null || starts.year == year)
        require(deadline == null || deadline.year == year)
        require(starts == null || deadline == null || starts <= deadline)
        if (publication == PublicationStatus.PUBLISHED) {
            require(source != null && deadline != null && deadline in source.validFrom..source.validUntil)
        }
    }
}
data class Responsibility(
    val id: UUID = UUID.randomUUID(), val ownerId: UUID, val assetId: UUID,
    val occurrenceKey: String, val title: String, val description: String, val reason: String,
    val category: AssetCategory, val dateType: DateType, val dueDate: LocalDate?,
    val amount: Money? = null, val paymentExpected: Boolean = false,
    val status: ResponsibilityStatus = ResponsibilityStatus.UPCOMING, val priority: Priority = Priority.NORMAL,
    val ruleId: UUID? = null, val ruleVersion: Int? = null, val source: OfficialSource? = null,
    val createdAt: Instant = Instant.now(), val completedAt: Instant? = null, val snoozedUntil: Instant? = null
) {
    init {
        require(title.isNotBlank() && occurrenceKey.isNotBlank() && occurrenceKey.length <= 300)
        require((ruleId == null) == (ruleVersion == null)); require(ruleVersion == null || ruleVersion > 0)
        require((status == ResponsibilityStatus.COMPLETED) == (completedAt != null))
        require(status != ResponsibilityStatus.SNOOZED || snoozedUntil != null)
        require(dueDate != null || status in setOf(ResponsibilityStatus.NEEDS_INFORMATION, ResponsibilityStatus.UNCONFIRMED, ResponsibilityStatus.CANCELLED))
        require(dateType != DateType.UNCONFIRMED_DATE || dueDate == null)
        require(dateType != DateType.FIXED_OFFICIAL_DATE || dueDate != null && source != null && dueDate in source.validFrom..source.validUntil)
    }
}
data class Payment(val id: UUID = UUID.randomUUID(), val ownerId: UUID, val responsibilityId: UUID, val amount: Money, val paidAt: Instant) {
    init { require(amount.minor > 0) }
}
data class CompletionRecord(val id: UUID = UUID.randomUUID(), val ownerId: UUID, val responsibilityId: UUID, val completedAt: Instant)
data class NotificationRecord(val id: UUID = UUID.randomUUID(), val ownerId: UUID, val responsibilityId: UUID, val offsetDays: Int, val scheduledAt: Instant, val deliveredAt: Instant? = null) {
    init { require(offsetDays in 0..365) }
}
enum class SyncState { PENDING, SYNCED, CONFLICT }
enum class SyncRecordType { PROFILE, ASSET, RESPONSIBILITY, PAYMENT, COMPLETION, NOTIFICATION, PREFERENCES }
data class SyncMetadata(val ownerId: UUID, val recordId: UUID, val recordType: SyncRecordType, val localRevision: Long, val remoteRevision: String?, val updatedAt: Instant, val deletedAt: Instant?, val state: SyncState) {
    init { require(localRevision > 0) }
}
data class UserPreferences(
    val theme: ThemeMode = ThemeMode.SYSTEM, val onboardingCompleted: Boolean = false,
    val guestId: UUID? = null, val notificationsEnabled: Boolean = false,
    val reminderDays: Set<Int> = setOf(30, 7, 1), val reminderHour: Int = 9,
    val weekStartsMonday: Boolean = true
) {
    init { require(reminderHour in 0..23); require(reminderDays.all { it in 0..365 }) }
}
