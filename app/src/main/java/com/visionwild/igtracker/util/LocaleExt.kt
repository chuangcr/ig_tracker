package com.visionwild.igtracker.util

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * 回傳一個套用了指定語言的 Context。tag 為空字串時直接回傳原 Context（跟隨系統）。
 * MainActivity.attachBaseContext 用它在 Activity 建立前切換 string resource 語言。
 */
fun Context.withAppLanguage(language: AppLanguage): Context {
    if (language == AppLanguage.SYSTEM || language.tag.isEmpty()) return this
    val locale = Locale.forLanguageTag(language.tag)
    Locale.setDefault(locale)
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    return createConfigurationContext(config)
}
