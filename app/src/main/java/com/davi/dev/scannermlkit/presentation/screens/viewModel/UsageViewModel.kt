package com.davi.dev.scannermlkit.presentation.screens.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.davi.dev.scannermlkit.data.repository.UsageRepositoryImpl
import com.davi.dev.scannermlkit.domain.model.Feature
import com.davi.dev.scannermlkit.domain.repository.UsageRepository
import kotlinx.coroutines.launch

class UsageViewModel @JvmOverloads constructor(
    application: Application,
    private val usage: UsageRepository = UsageRepositoryImpl.default(application),
) : AndroidViewModel(application) {
    init {
        viewModelScope.launch { usage.refresh() }
    }

    fun remaining(feature: Feature) = usage.remaining(feature)

    suspend fun check(feature: Feature) = usage.check(feature)

    suspend fun registerUse(feature: Feature) = usage.registerUse(feature)
}
