package com.davi.dev.scannermlkit.domain.repository

import android.app.Activity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine

enum class BillingEvent {
    PURCHASED,

    /** The payment is still being processed (boleto, slow card): no Premium until it clears. */
    PENDING,
    ERROR,
}

/** What the user is offered: [price] per month, after [trialDays] free days when Play says the user is eligible. */
data class Plan(
    val price: String,
    val trialDays: Int? = null,
)

interface BillingRepository {
    val isPremium: StateFlow<Boolean>

    val events: Flow<BillingEvent>

    /** Asks Play for the active subscriptions and returns whether Premium is active. Keeps the last answer if Play is unavailable. */
    suspend fun refresh(): Boolean

    /** The monthly plan with the price as Play formats it, or null when it cannot be loaded. */
    suspend fun plan(): Plan?

    /** Opens the Play purchase sheet; false when it could not be opened. The result arrives in [events]. */
    suspend fun purchase(
        activity: Activity,
        userId: String,
    ): Boolean
}

/** The subscription belongs to the Play account, so the app only shows it while someone is signed in with Google. */
fun BillingRepository.isPremiumFor(auth: AuthRepository): Flow<Boolean> = combine(auth.googleUserId, isPremium) { userId, owned -> userId != null && owned }
