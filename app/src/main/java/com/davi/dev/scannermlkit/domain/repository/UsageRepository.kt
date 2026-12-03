package com.davi.dev.scannermlkit.domain.repository

import com.davi.dev.scannermlkit.domain.model.Feature
import com.davi.dev.scannermlkit.domain.model.UseCheck
import kotlinx.coroutines.flow.Flow

/** [UsageRepository.remaining] value for a Premium user. */
const val UNLIMITED_USES = Int.MAX_VALUE

interface UsageRepository {
    /** Free uses still available (never below zero), or null when nobody is signed in with Google. */
    fun remaining(feature: Feature): Flow<Int?>

    /** Syncs with the server first, so a reinstall cannot bring the free uses back. */
    suspend fun check(feature: Feature): UseCheck

    /** Call only after the PDF was actually generated. No-op when nobody is signed in with Google. */
    suspend fun registerUse(feature: Feature)

    /** Best-effort sync of the counters; never throws. */
    suspend fun refresh()
}

/** Server side of the counter (Supabase). */
interface UsageRemote {
    /** Total uses per feature for the signed-in user. */
    suspend fun fetchAll(): Map<Feature, Int>

    /** Adds [amount] uses on the server and returns the new total. The server can only add, never reset. */
    suspend fun register(
        feature: Feature,
        amount: Int,
    ): Int
}
