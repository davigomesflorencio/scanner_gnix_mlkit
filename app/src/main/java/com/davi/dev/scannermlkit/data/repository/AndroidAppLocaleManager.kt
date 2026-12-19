package com.davi.dev.scannermlkit.data.repository

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import com.davi.dev.scannermlkit.domain.repository.AppLanguage
import com.davi.dev.scannermlkit.domain.repository.AppLocaleManager

class AndroidAppLocaleManager(
    context: Context,
) : AppLocaleManager {
    private val appContext = context.applicationContext

    override fun getCurrentLanguage(): AppLanguage {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return AppLanguage.SYSTEM
        }
        val localeManager = appContext.getSystemService(LocaleManager::class.java)
        val locales = localeManager?.applicationLocales
        if (locales == null || locales.isEmpty) {
            return AppLanguage.SYSTEM
        }
        return AppLanguage.fromTag(locales[0]?.toLanguageTag())
    }

    override fun setLanguage(language: AppLanguage) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return
        }
        val localeManager = appContext.getSystemService(LocaleManager::class.java)
        val locales =
            if (language == AppLanguage.SYSTEM) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(language.tag)
            }
        localeManager?.applicationLocales = locales
    }
}
