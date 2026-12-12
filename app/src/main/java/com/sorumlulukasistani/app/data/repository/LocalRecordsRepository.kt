package com.sorumlulukasistani.app.data.repository

import androidx.room.withTransaction
import com.sorumlulukasistani.app.core.database.*
import com.sorumlulukasistani.app.data.mapper.*
import com.sorumlulukasistani.app.domain.model.*
import com.sorumlulukasistani.app.domain.repository.RecordsRepository
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class LocalRecordsRepository @Inject constructor(
    private val db: AssistantDatabase, private val clock: Clock
) : RecordsRepository {
    private val dao get() = db.records()
    private suspend fun <T> transaction(block: suspend () -> T): T =
        withContext(Dispatchers.IO) { db.withTransaction { block() } }

    private suspend fun changed(owner: UUID, id: UUID, type: SyncRecordType, deletedAt: Instant? = null) {
        val old = dao.metadata(owner, id, type)
        dao.putMetadata(SyncEntity(owner, id, type, Math.addExact(old?.localRevision ?: 0L, 1L),
            old?.remoteRevision, clock.instant(), deletedAt, SyncState.PENDING))
    }
    private suspend fun cancelNotifications(owner: UUID, id: UUID) {
        for (row in dao.pendingNotifications(owner, id)) changed(owner, row.id, SyncRecordType.NOTIFICATION, clock.instant())
        dao.clearPendingNotifications(owner, id)
    }
    override suspend fun getProfile(owner: UUID) = withContext(Dispatchers.IO) { dao.user(owner)?.toDomain() }
    override suspend fun saveGuestLifeProfile(owner: UUID, categories: Set<AssetCategory>?) = transaction {
        var modified = false
        if (dao.user(owner) == null) {
            dao.insertUser(UserProfile(id = owner, createdAt = clock.instant()).toEntity())
            modified = true
        }
        val existing = dao.categorySnapshot(owner).map { it.category }.toSet()
        if (categories != null && existing != categories) {
            dao.clearCategories(owner)
            dao.insertCategories(categories.map { LifeCategoryEntity(owner, it) })
            modified = true
        }
        if (modified) changed(owner, owner, SyncRecordType.PROFILE)
    }
    override suspend fun saveProfile(profile: UserProfile) = transaction {
        val old = dao.user(profile.id)
        if (old == null) dao.insertUser(profile.toEntity())
        else {
            require(old.createdAt == profile.createdAt)
            check(dao.updateUser(profile.toEntity()) == 1)
        }
        changed(profile.id, profile.id, SyncRecordType.PROFILE)
    }
    override suspend fun saveLifeProfile(profile: LifeProfile) = transaction {
        requireNotNull(dao.user(profile.ownerId))
        dao.clearCategories(profile.ownerId)
        dao.insertCategories(profile.categories.map { LifeCategoryEntity(profile.ownerId, it) })
        changed(profile.ownerId, profile.ownerId, SyncRecordType.PROFILE)
    }
    override fun observeLifeProfile(owner: UUID) = dao.categories(owner).map { LifeProfile(owner, it.map { row -> row.category }.toSet()) }.flowOn(Dispatchers.IO)
    private suspend fun validateLink(asset: Asset) {
        val link = asset.details as? RentalIncomeDetails ?: return
        require(link.propertyId != asset.id)
        val property = requireNotNull(dao.asset(asset.ownerId, link.propertyId))
        require(property.category == AssetCategory.PROPERTY && property.deletedAt == null)
    }
    override suspend fun addAsset(asset: Asset) = transaction {
        require(asset.deletedAt == null)
        validateLink(asset)
        val existing = dao.asset(asset.ownerId, asset.id)
        if (existing == asset.toEntity()) return@transaction // Safe retry of the same create request.
        dao.insertAsset(asset.toEntity())
        if (dao.categorySnapshot(asset.ownerId).none { it.category == asset.category }) {
            dao.insertCategories(listOf(LifeCategoryEntity(asset.ownerId, asset.category)))
            changed(asset.ownerId, asset.ownerId, SyncRecordType.PROFILE)
        }
        changed(asset.ownerId, asset.id, SyncRecordType.ASSET)
    }
    override suspend fun updateAsset(asset: Asset) = transaction {
        val old = requireNotNull(dao.asset(asset.ownerId, asset.id))
        require(old.deletedAt == null && asset.deletedAt == null)
        require(old.category == asset.category) { "Varlık kategorisi değiştirilemez." }
        require(old.createdAt == asset.createdAt && old.updatedAt == asset.updatedAt) { "Varlık başka bir işlemde değiştirildi." }
        validateLink(asset)
        val updated = asset.copy(updatedAt = maxOf(clock.instant(), old.updatedAt.plusNanos(1)))
        check(dao.updateAsset(updated.toEntity()) == 1)
        changed(asset.ownerId, asset.id, SyncRecordType.ASSET)
    }
    override suspend fun deleteAsset(owner: UUID, id: UUID) = transaction {
        val old = requireNotNull(dao.asset(owner, id))
        if (old.deletedAt != null) return@transaction
        require(dao.activeDependents(owner, id) == 0) { "Önce ilişkili kira geliri varlığını kaldırın." }
        val at = maxOf(clock.instant(), old.updatedAt.plusNanos(1))
        check(dao.updateAsset(old.copy(deletedAt = at, updatedAt = at)) == 1)
        dao.cancelFuture(owner, id, LocalDate.now(clock))
        for (row in dao.cancelled(owner, id)) {
            cancelNotifications(owner, row.id)
            changed(owner, row.id, SyncRecordType.RESPONSIBILITY)
        }
        changed(owner, id, SyncRecordType.ASSET, at)
    }
    override fun observeAssets(owner: UUID) = dao.assets(owner).map { it.map(AssetEntity::toDomain) }.flowOn(Dispatchers.IO)
    override suspend fun addResponsibility(responsibility: Responsibility) = transaction {
        val asset = requireNotNull(dao.asset(responsibility.ownerId, responsibility.assetId))
        require(asset.deletedAt == null && asset.category == responsibility.category)
        require(responsibility.status != ResponsibilityStatus.COMPLETED)
        dao.insertResponsibility(responsibility.toEntity())
        changed(responsibility.ownerId, responsibility.id, SyncRecordType.RESPONSIBILITY)
    }
    override fun observeResponsibilities(owner: UUID) = dao.responsibilities(owner).map { it.map(ResponsibilityEntity::toDomain) }.flowOn(Dispatchers.IO)
    override suspend fun complete(owner: UUID, id: UUID) = transaction {
        val row = requireNotNull(dao.responsibility(owner, id))
        if (row.status == ResponsibilityStatus.COMPLETED) return@transaction
        require(row.status != ResponsibilityStatus.CANCELLED && row.dueDate != null)
        val at = clock.instant()
        check(dao.markCompleted(owner, id, at) == 1)
        val record = CompletionEntity(UUID.randomUUID(), owner, id, at)
        dao.insertCompletion(record)
        cancelNotifications(owner, id)
        changed(owner, id, SyncRecordType.RESPONSIBILITY)
        changed(owner, record.id, SyncRecordType.COMPLETION)
    }
    override suspend fun snooze(owner: UUID, id: UUID, until: Instant) = transaction {
        require(until > clock.instant())
        check(dao.snooze(owner, id, until) == 1)
        cancelNotifications(owner, id)
        changed(owner, id, SyncRecordType.RESPONSIBILITY)
    }
    override suspend fun recordPayment(payment: Payment) = transaction {
        val row = requireNotNull(dao.responsibility(payment.ownerId, payment.responsibilityId))
        require(row.paymentExpected && row.status != ResponsibilityStatus.CANCELLED)
        require(row.amount == null || row.amount.currency == payment.amount.currency)
        dao.insertPayment(payment.toEntity())
        changed(payment.ownerId, payment.id, SyncRecordType.PAYMENT)
    }
    override fun observePayments(owner: UUID) = dao.payments(owner).map { it.map(PaymentEntity::toDomain) }.flowOn(Dispatchers.IO)
    override fun observeCompletions(owner: UUID) = dao.completions(owner).map { it.map(CompletionEntity::toDomain) }.flowOn(Dispatchers.IO)
    override suspend fun saveNotification(record: NotificationRecord) = transaction {
        val row = requireNotNull(dao.responsibility(record.ownerId, record.responsibilityId))
        require(row.dueDate != null && row.dateType != DateType.UNCONFIRMED_DATE)
        require(row.status !in setOf(ResponsibilityStatus.COMPLETED, ResponsibilityStatus.CANCELLED, ResponsibilityStatus.UNCONFIRMED, ResponsibilityStatus.NEEDS_INFORMATION))
        dao.insertNotification(record.toEntity())
        changed(record.ownerId, record.id, SyncRecordType.NOTIFICATION)
    }
    override fun observeNotifications(owner: UUID) = dao.notifications(owner).map { it.map(NotificationEntity::toDomain) }.flowOn(Dispatchers.IO)
    override fun observeSyncMetadata(owner: UUID) = dao.syncMetadata(owner).map { it.map(SyncEntity::toDomain) }.flowOn(Dispatchers.IO)
}
