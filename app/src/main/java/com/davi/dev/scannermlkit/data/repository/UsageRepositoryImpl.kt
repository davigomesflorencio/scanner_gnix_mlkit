package com.davi.dev.scannermlkit.data.repository

import android.content.Context
import com.davi.dev.scannermlkit.data.local.AppDatabase
import com.davi.dev.scannermlkit.data.local.UsageDao
import com.davi.dev.scannermlkit.data.local.UsageEntity
import com.davi.dev.scannermlkit.domain.model.Feature
import com.davi.dev.scannermlkit.domain.model.UseCheck
import com.davi.dev.scannermlkit.domain.repository.AuthRepository
import com.davi.dev.scannermlkit.domain.repository.BillingRepository
import com.davi.dev.scannermlkit.domain.repository.UNLIMITED_USES
import com.davi.dev.scannermlkit.domain.repository.UsageRemote
import com.davi.dev.scannermlkit.domain.repository.UsageRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The server is the source of truth, so a reinstall cannot bring the free uses back. Room only caches it
 * (for the badges and for short offline spells) and holds the uses the server has not acknowledged yet.
 */
class UsageRepositoryImpl(
    private val dao: UsageDao,
    private val remote: UsageRemote,
    private val auth: AuthRepository,
    private val billing: BillingRepository,
    private val now: () -> Long = System::currentTimeMillis,
) : UsageRepository {
    private val mutex = Mutex()
    private val lastSync = mutableMapOf<String, Long>()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun remaining(feature: Feature): Flow<Int?> = auth.googleUserId.flatMapLatest { userId ->
        if (userId == null) {
            flowOf(null)
        } else {
            combine(dao.observe(userId, feature.name), billing.isPremium) { entity, premium ->
                if (premium) UNLIMITED_USES else left(feature, entity)
            }.onStart { sync(userId, force = false) }
        }
    }

    override suspend fun check(feature: Feature): UseCheck {
        val userId = auth.currentGoogleUserId() ?: return UseCheck.LOGIN_REQUIRED
        if (billing.refresh()) return UseCheck.ALLOWED
        sync(userId, force = true)
        val entity = dao.get(userId, feature.name)
        return when {
            entity == null || !entity.synced -> UseCheck.OFFLINE
            left(feature, entity) > 0 -> UseCheck.ALLOWED
            else -> UseCheck.LIMIT_REACHED
        }
    }

    override suspend fun registerUse(feature: Feature) {
        val userId = auth.currentGoogleUserId() ?: return
        if (billing.isPremium.value) return // Premium does not spend the free uses
        dao.addPending(userId, feature.name)
        sync(userId, force = true)
    }

    override suspend fun refresh() {
        val userId = auth.currentGoogleUserId() ?: return
        billing.refresh()
        sync(userId, force = false)
    }

    /** Sends the pending uses, then reads the server totals. Offline or failing, it keeps the cache as it is. */
    private suspend fun sync(
        userId: String,
        force: Boolean,
    ) {
        mutex.withLock {
            val last = lastSync[userId]
            if (!force && last != null && now() - last < THROTTLE_MS) return
            try {
                dao.withPending(userId).forEach { row ->
                    val total = remote.register(Feature.valueOf(row.feature), row.pending)
                    dao.flushed(userId, row.feature, total, flushed = row.pending)
                }
                // The server only has rows for features already used, so a missing one means 0 used.
                val totals = remote.fetchAll()
                Feature.entries.forEach { dao.saveServerTotal(userId, it.name, totals[it] ?: 0) }
                lastSync[userId] = now()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Offline or server error: the cache keeps working and the next sync retries.
            }
        }
    }

    private fun left(
        feature: Feature,
        entity: UsageEntity?,
    ) = (feature.freeUses - ((entity?.used ?: 0) + (entity?.pending ?: 0))).coerceAtLeast(0)

    companion object {
        private const val THROTTLE_MS = 10_000L

        @Volatile private var instance: UsageRepository? = null

        /** One shared instance, so every screen goes through the same sync lock. */
        fun default(context: Context): UsageRepository = instance ?: synchronized(this) {
            instance ?: UsageRepositoryImpl(
                AppDatabase.get(context).usageDao(),
                SupabaseUsageRemote(),
                SupabaseAuthRepository(),
                PlayBillingRepository.default(context),
            ).also { instance = it }
        }
    }
}
