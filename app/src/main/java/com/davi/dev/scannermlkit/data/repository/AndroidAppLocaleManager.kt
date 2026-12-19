package com.davi.dev.scannermlkit.data.repository

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import com.davi.dev.scannermlkit.domain.repository.AppLanguage
import com.davi.dev.scannermlkit.domain.repository.AppLocaleManager

class AndroidAppLocaleManager(
    context: Context,
) : AppLocaleManager {
    private val localeManager = context.getSystemService(LocaleManager::class.java)

    override fun getCurrentLanguage(): AppLanguage {
        val locales = localeManager?.applicationLocales
        if (locales == null || locales.isEmpty) {
            return AppLanguage.SYSTEM
        }
        return AppLanguage.fromTag(locales[0]?.toLanguageTag())
    }

    override fun setLanguage(language: AppLanguage) {
        val locales =
            if (language == AppLanguage.SYSTEM) {
                LocaleList.getEmptyLocaleList()
            } else {
                LocaleList.forLanguageTags(language.tag)
            }
        localeManager?.applicationLocales = locales
    }
}
