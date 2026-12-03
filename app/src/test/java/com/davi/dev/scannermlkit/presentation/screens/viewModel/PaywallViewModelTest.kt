package com.davi.dev.scannermlkit.presentation.screens.viewModel

import android.app.Activity
import com.davi.dev.scannermlkit.FakeBillingRepository
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.app
import com.davi.dev.scannermlkit.domain.repository.AuthRepository
import com.davi.dev.scannermlkit.domain.repository.BillingEvent
import com.davi.dev.scannermlkit.waitUntil
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

private class PaywallAuth(
    userId: String?,
) : AuthRepository {
    override val googleUserId = MutableStateFlow(userId)

    var userId: String?
        get() = googleUserId.value
        set(value) {
            googleUserId.value = value
        }

    override suspend fun currentGoogleUserId() = userId

    override suspend fun hasSession() = userId != null

    override fun avatarUrl(): String? = null

    override suspend fun signOut() = Unit

    override suspend fun signInWithEmail(
        email: String,
        password: String,
    ) = Unit

    override suspend fun signUp(
        name: String,
        email: String,
        password: String,
    ) = Unit

    override suspend fun signInWithGoogleToken(
        idToken: String,
        rawNonce: String,
    ) = Unit
}

@RunWith(RobolectricTestRunner::class)
class PaywallViewModelTest {
    private val billing = FakeBillingRepository()
    private val auth = PaywallAuth("user-1")
    private val activity get() = Robolectric.buildActivity(Activity::class.java).create().get()

    private fun viewModel() = PaywallViewModel(app(), billing, auth).also { vm -> waitUntil { !vm.loading.value } }

    @Test
    fun showsThePlanFromPlay() {
        assertEquals(billing.offered, viewModel().plan.value)
    }

    @Test
    fun saysThePlanIsUnavailableWhenPlayHasNoPrice() {
        billing.offered = null
        assertEquals(R.string.plan_unavailable, viewModel().message.value)
    }

    @Test
    fun subscribeBuysWithTheAccountId() {
        val vm = viewModel()
        vm.subscribe(activity) {}
        waitUntil { billing.purchasedBy.isNotEmpty() }
        assertEquals(listOf("user-1"), billing.purchasedBy.toList())
    }

    @Test
    fun subscribeAsksForLoginFirst() {
        auth.userId = null
        val vm = viewModel()
        var asked = false
        vm.subscribe(activity) { asked = true }
        waitUntil { asked }
        assertTrue(billing.purchasedBy.isEmpty())
    }

    @Test
    fun aPendingPaymentIsExplained() {
        val vm = viewModel()
        billing.billingEvents.tryEmit(BillingEvent.PENDING)
        waitUntil { vm.message.value == R.string.purchase_pending }
    }

    @Test
    fun restoreSaysWhenThereIsNothingAndClearsWhenThereIs() {
        val vm = viewModel()
        vm.restore {}
        waitUntil { vm.message.value == R.string.no_subscription_found }
        billing.owned = true
        vm.restore {}
        waitUntil { vm.message.value == null && vm.isPremium.value }
    }

    @Test
    fun premiumIsHiddenAfterSigningOut() {
        billing.owned = true
        val vm = viewModel()
        waitUntil { vm.isPremium.value }
        auth.userId = null
        waitUntil { !vm.isPremium.value }
    }

    @Test
    fun restoreAsksForLoginFirst() {
        auth.userId = null
        val vm = viewModel()
        var asked = false
        vm.restore { asked = true }
        waitUntil { asked }
    }
}
