package com.davi.dev.scannermlkit.data.repository

import com.android.billingclient.api.Purchase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
