package com.davi.dev.scannermlkit.presentation.screens.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.davi.dev.scannermlkit.data.repository.PlayBillingRepository
import com.davi.dev.scannermlkit.data.repository.SupabaseAuthRepository
import com.davi.dev.scannermlkit.data.repository.UsageRepositoryImpl
import com.davi.dev.scannermlkit.domain.model.Feature
import com.davi.dev.scannermlkit.domain.repository.AuthRepository
import com.davi.dev.scannermlkit.domain.repository.BillingRepository
import com.davi.dev.scannermlkit.domain.repository.UsageRepository
import com.davi.dev.scannermlkit.domain.repository.isPremiumFor
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class UsageViewModel @JvmOverloads constructor(
    application: Application,
    private val usage: UsageRepository = UsageRepositoryImpl.default(application),
    private val billing: BillingRepository = PlayBillingRepository.default(application),
    auth: AuthRepository = SupabaseAuthRepository(),
) : AndroidViewModel(application) {
    val isPremium = billing.isPremiumFor(auth).stateIn(viewModelScope, SharingStarted.Eagerly, false)

    init {
        viewModelScope.launch { usage.refresh() }
        viewModelScope.launch { billing.refresh() }
    }

    fun remaining(feature: Feature) = usage.remaining(feature)

    suspend fun check(feature: Feature) = usage.check(feature)

    suspend fun registerUse(feature: Feature) = usage.registerUse(feature)
}
