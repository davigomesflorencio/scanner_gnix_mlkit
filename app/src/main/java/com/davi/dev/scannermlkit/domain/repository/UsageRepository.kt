package com.davi.dev.scannermlkit.domain.repository

import com.davi.dev.scannermlkit.domain.model.Feature
import kotlinx.coroutines.flow.Flow

interface UsageRepository {
    /** Free uses still available, never below zero. */
    fun remaining(feature: Feature): Flow<Int>

    suspend fun canUse(feature: Feature): Boolean

    /** Call only after the PDF was actually generated. */
    suspend fun registerUse(feature: Feature)
}
