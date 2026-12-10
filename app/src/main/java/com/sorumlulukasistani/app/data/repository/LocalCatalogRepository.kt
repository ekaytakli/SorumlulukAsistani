package com.sorumlulukasistani.app.data.repository

import com.sorumlulukasistani.app.core.database.AssistantDatabase
import com.sorumlulukasistani.app.core.database.RuleEntity
import com.sorumlulukasistani.app.core.database.ScheduleEntity
import com.sorumlulukasistani.app.data.mapper.*
import com.sorumlulukasistani.app.domain.model.*
import com.sorumlulukasistani.app.domain.repository.CatalogRepository
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Local storage only; no fetch, publishing UI or rule execution. */
class LocalCatalogRepository @Inject constructor(private val db: AssistantDatabase) : CatalogRepository {
    override suspend fun storeRule(rule: ResponsibilityRule) = withContext(Dispatchers.IO) { db.records().insertRule(rule.toEntity()) }
    override suspend fun storeSchedule(schedule: OfficialSchedule) = withContext(Dispatchers.IO) { db.records().insertSchedule(schedule.toEntity()) }
    override fun observeRules(year: Int) = db.records().publishedRules(year).map { it.map(RuleEntity::toDomain) }.flowOn(Dispatchers.IO)
    override fun observeSchedules(year: Int) = db.records().publishedSchedules(year).map { it.map(ScheduleEntity::toDomain) }.flowOn(Dispatchers.IO)
}
