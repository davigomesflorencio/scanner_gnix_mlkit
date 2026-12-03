package com.davi.dev.scannermlkit.presentation.screens.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.davi.dev.scannermlkit.data.local.AppDatabase
import com.davi.dev.scannermlkit.data.repository.RoomUsageRepository
import com.davi.dev.scannermlkit.domain.model.Feature
import com.davi.dev.scannermlkit.domain.repository.UsageRepository

class UsageViewModel @JvmOverloads constructor(
    application: Application,
    private val usage: UsageRepository = RoomUsageRepository(AppDatabase.get(application).usageDao()),
) : AndroidViewModel(application) {
    fun remaining(feature: Feature) = usage.remaining(feature)

    suspend fun canUse(feature: Feature) = usage.canUse(feature)

    suspend fun registerUse(feature: Feature) = usage.registerUse(feature)
}
