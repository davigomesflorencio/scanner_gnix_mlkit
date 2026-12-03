package com.davi.dev.scannermlkit.data.repository

import com.android.billingclient.api.Purchase
import com.davi.dev.scannermlkit.domain.repository.Plan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlayBillingRulesTest {
    // Play's JSON: purchaseState 4 means pending, anything else purchased.
    private fun purchase(
        product: String = PREMIUM_PRODUCT_ID,
        state: Int = 0,
        acknowledged: Boolean = false,
    ) = Purchase("""{"productId":"$product","purchaseState":$state,"acknowledged":$acknowledged,"purchaseToken":"t"}""", "signature")

    @Test
    fun aPaidSubscriptionOfThePlanIsPremium() {
        assertTrue(hasActivePremium(listOf(purchase())))
    }

    @Test
    fun pendingPaymentsAndOtherProductsAreNot() {
        assertFalse(hasActivePremium(emptyList()))
        assertFalse(hasActivePremium(listOf(purchase(state = 4))))
        assertFalse(hasActivePremium(listOf(purchase(product = "something_else"))))
    }

    @Test
    fun onlyPaidAndNotYetAcknowledgedPurchasesAreAcknowledged() {
        val fresh = purchase()
        assertEquals(listOf(fresh), toAcknowledge(listOf(fresh, purchase(acknowledged = true), purchase(state = 4), purchase(product = "other"))))
    }

    private val monthly = Phase(4_990_000, "R$ 4,99", "P1M")
    private val plain = Offer("plain", null, listOf(monthly))
    private val trial = Offer("trial", "oferta-gratuito", listOf(Phase(0, "Free", "P1W"), monthly))

    @Test
    fun theFreeTrialIsChosenAndShownWithTheMonthlyPrice() {
        val chosen = chooseOffer(listOf(plain, trial))
        assertEquals("trial", chosen?.token)
        assertEquals(Plan("R$ 4,99", trialDays = 7), chosen?.toPlan())
    }

    @Test
    fun withoutAnEligibleTrialThePlainPlanIsUsed() {
        val discount = Offer("discount", "promo", listOf(Phase(990_000, "R$ 0,99", "P1M"), monthly))
        val chosen = chooseOffer(listOf(discount, plain))
        assertEquals("plain", chosen?.token)
        assertEquals(Plan("R$ 4,99", trialDays = null), chosen?.toPlan())
        assertNull(chooseOffer(emptyList()))
    }
}
