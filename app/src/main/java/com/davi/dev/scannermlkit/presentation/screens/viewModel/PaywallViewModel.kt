package com.davi.dev.scannermlkit.presentation.screens.viewModel

import android.app.Activity
import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.davi.dev.scannermlkit.R
import com.davi.dev.scannermlkit.data.repository.PlayBillingRepository
import com.davi.dev.scannermlkit.data.repository.SupabaseAuthRepository
import com.davi.dev.scannermlkit.domain.repository.AuthRepository
import com.davi.dev.scannermlkit.domain.repository.BillingEvent
import com.davi.dev.scannermlkit.domain.repository.BillingRepository
import com.davi.dev.scannermlkit.domain.repository.Plan
import com.davi.dev.scannermlkit.domain.repository.isPremiumFor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PaywallViewModel @JvmOverloads constructor(
    application: Application,
    private val billing: BillingRepository = PlayBillingRepository.default(application),
    private val auth: AuthRepository = SupabaseAuthRepository(),
) : AndroidViewModel(application) {
    val isPremium = billing.isPremiumFor(auth).stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _plan = MutableStateFlow<Plan?>(null)
    val plan = _plan.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading = _loading.asStateFlow()

    /** Text shown under the buttons, or null. */
    private val _message = MutableStateFlow<Int?>(null)
    val message = _message.asStateFlow()

    init {
        viewModelScope.launch {
            billing.events.collect {
                when (it) {
                    BillingEvent.PENDING -> show(R.string.purchase_pending)
                    BillingEvent.ERROR -> show(R.string.purchase_failed)
                    BillingEvent.PURCHASED -> _message.value = null
                }
            }
        }
        viewModelScope.launch {
            billing.refresh()
            _plan.value = billing.plan()
            if (_plan.value == null) show(R.string.plan_unavailable)
            _loading.value = false
        }
    }

    private fun show(
        @StringRes text: Int,
    ) {
        _message.value = text
    }

    fun subscribe(
        activity: Activity,
        onLoginRequired: () -> Unit,
    ) {
        viewModelScope.launch {
            val userId = auth.currentGoogleUserId()
            if (userId == null) {
                onLoginRequired()
                return@launch
            }
            _message.value = null
            if (!billing.purchase(activity, userId)) show(R.string.purchase_failed)
        }
    }

    fun restore(onLoginRequired: () -> Unit) {
        viewModelScope.launch {
            if (auth.currentGoogleUserId() == null) {
                onLoginRequired()
                return@launch
            }
            _loading.value = true
            if (billing.refresh()) _message.value = null else show(R.string.no_subscription_found)
            _loading.value = false
        }
    }
}
