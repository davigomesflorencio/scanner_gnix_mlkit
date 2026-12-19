package com.davi.dev.scannermlkit.presentation.screens.viewModel

import com.davi.dev.scannermlkit.FakeBillingRepository
import com.davi.dev.scannermlkit.FakeUsageRepository
import com.davi.dev.scannermlkit.app
import com.davi.dev.scannermlkit.domain.model.Feature
import com.davi.dev.scannermlkit.domain.model.UseCheck
import com.davi.dev.scannermlkit.domain.repository.AuthRepository
import com.davi.dev.scannermlkit.waitUntil
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private class SignedIn(
    private val userId: String?,
) : AuthRepository {
    override val googleUserId = flowOf(userId)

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
class UsageViewModelTest {
    @Test
    fun isPremium_asksPlayOnStart() {
        val vm = UsageViewModel(app(), FakeUsageRepository(), FakeBillingRepository(owned = true), SignedIn("user-1"))
        waitUntil { vm.isPremium.value }
    }

    @Test
    fun isPremium_falseWhenSignedOut() {
        val billing = FakeBillingRepository(owned = true)
        val vm = UsageViewModel(app(), FakeUsageRepository(), billing, SignedIn(null))
        waitUntil { billing.isPremium.value }
        assertFalse(vm.isPremium.value)
    }

    @Test
    fun remainingCheckAndRegisterUse_delegateToUsageRepository() = runBlocking {
        val usage = FakeUsageRepository()
        val vm = UsageViewModel(app(), usage, FakeBillingRepository(owned = false), SignedIn("user-1"))

        assertEquals(Feature.WATERMARK.freeUses, vm.remaining(Feature.WATERMARK).first())
        assertEquals(UseCheck.ALLOWED, vm.check(Feature.WATERMARK))
        vm.registerUse(Feature.WATERMARK)
        assertEquals(listOf(Feature.WATERMARK), usage.registered)
    }
}
