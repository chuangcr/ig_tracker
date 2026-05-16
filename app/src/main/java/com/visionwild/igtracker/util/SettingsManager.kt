package com.visionwild.igtracker.util

import android.content.Context

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** tag 為空字串代表跟隨系統語言 */
enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    CHINESE("zh"),
    ENGLISH("en")
}

/**
 * 主題 / 語言偏好。刻意用同步的 SharedPreferences（而非 DataStore），
 * 因為 MainActivity.attachBaseContext 需要在 Activity 建立前同步讀到語言設定。
 */
class SettingsManager(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME, null) ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)
        set(value) = prefs.edit().putString(KEY_THEME, value.name).apply()

    var appLanguage: AppLanguage
        get() = runCatching {
            AppLanguage.valueOf(prefs.getString(KEY_LANGUAGE, null) ?: AppLanguage.SYSTEM.name)
        }.getOrDefault(AppLanguage.SYSTEM)
        set(value) = prefs.edit().putString(KEY_LANGUAGE, value.name).apply()

    var hasShownDisclaimer: Boolean
        get() = prefs.getBoolean(KEY_DISCLAIMER, false)
        set(value) = prefs.edit().putBoolean(KEY_DISCLAIMER, value).apply()

    companion object {
        private const val PREFS_NAME = "ig_tracker_settings"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_DISCLAIMER = "has_shown_disclaimer"
    }
}
