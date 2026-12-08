package com.subtkr.collector.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "substyle_settings")

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val textScale: Float = 1.0f,
    val appsScriptUrl: String = "",
    val apiSecret: String = ""
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TEXT_SCALE = floatPreferencesKey("text_scale")
        val APPS_SCRIPT_URL = stringPreferencesKey("apps_script_url")
        val API_SECRET = stringPreferencesKey("api_secret")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_MODE]
        val parsedTheme = runCatching {
            if (rawTheme != null) ThemeMode.valueOf(rawTheme) else ThemeMode.SYSTEM
        }.getOrDefault(ThemeMode.SYSTEM)

        AppSettings(
            themeMode = parsedTheme,
            textScale = prefs[Keys.TEXT_SCALE] ?: 1.0f,
            appsScriptUrl = prefs[Keys.APPS_SCRIPT_URL] ?: "",
            apiSecret = prefs[Keys.API_SECRET] ?: ""
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setTextScale(scale: Float) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.TEXT_SCALE] = scale.coerceIn(0.85f, 1.30f)
        }
    }

    suspend fun setSyncConfig(url: String, secret: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.APPS_SCRIPT_URL] = url.trim()
            prefs[Keys.API_SECRET] = secret.trim()
        }
    }
}
