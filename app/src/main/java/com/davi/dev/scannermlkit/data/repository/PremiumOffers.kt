package com.davi.dev.scannermlkit.data.repository

import com.davi.dev.scannermlkit.domain.repository.Plan
import java.time.Period

internal data class Phase(
    val priceMicros: Long,
    val formattedPrice: String,
    /** ISO 8601, such as P1W or P1M. */
    val period: String,
)

/** One way of buying the base plan: the plan itself ([offerId] null) or an offer on top of it. */
internal data class Offer(
    val token: String,
    val offerId: String?,
    val phases: List<Phase>,
) {
    val hasFreeTrial get() = phases.firstOrNull()?.priceMicros == 0L
}

/** The free trial when Play returns one (it only returns offers the user is eligible for), otherwise the plain plan. */
internal fun chooseOffer(offers: List<Offer>): Offer? = offers.firstOrNull { it.hasFreeTrial } ?: offers.firstOrNull { it.offerId == null }

internal fun Offer.toPlan(): Plan? {
    val recurring = phases.lastOrNull() ?: return null
    val trial = phases.first().takeIf { hasFreeTrial }?.let { Period.parse(it.period) }
    // shortcut: a trial set in months is counted as 30 days each; the Console offer is 1 week.
    return Plan(recurring.formattedPrice, trial?.let { (it.toTotalMonths() * 30 + it.days).toInt() })
}
