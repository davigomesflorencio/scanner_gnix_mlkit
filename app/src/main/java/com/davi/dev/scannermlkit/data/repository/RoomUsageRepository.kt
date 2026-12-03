package com.davi.dev.scannermlkit.data.repository

import com.davi.dev.scannermlkit.data.local.UsageDao
import com.davi.dev.scannermlkit.domain.model.Feature
import com.davi.dev.scannermlkit.domain.repository.UsageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomUsageRepository(
    private val dao: UsageDao,
    private val now: () -> Long = System::currentTimeMillis,
) : UsageRepository {
    override fun remaining(feature: Feature): Flow<Int> = dao.observeUsed(feature.name).map { left(feature, it ?: 0) }

    override suspend fun canUse(feature: Feature) = left(feature, dao.used(feature.name) ?: 0) > 0

    override suspend fun registerUse(feature: Feature) = dao.increment(feature.name, now())

    private fun left(
        feature: Feature,
        used: Int,
    ) = (feature.freeUses - used).coerceAtLeast(0)
}
