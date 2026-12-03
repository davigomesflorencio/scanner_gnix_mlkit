package com.davi.dev.scannermlkit.presentation.screens.viewModel

import com.davi.dev.scannermlkit.FakeBillingRepository
import com.davi.dev.scannermlkit.FakeUsageRepository
import com.davi.dev.scannermlkit.app
import com.davi.dev.scannermlkit.waitUntil
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UsageViewModelTest {
    @Test
    fun isPremium_asksPlayOnStart() {
        val vm = UsageViewModel(app(), FakeUsageRepository(), FakeBillingRepository(owned = true))
        waitUntil { vm.isPremium.value }
    }
}
