package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.reportKitDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "reportkit_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val SPLASH_ANIMATION_ENABLED = booleanPreferencesKey("splash_animation_enabled")
        val STATIC_SPLASH_STYLE = stringPreferencesKey("static_splash_style")
        val FIRST_LAUNCH_WARNING_ACK = booleanPreferencesKey("first_launch_warning_ack")
        val DEFAULT_TIMER_HOURS = intPreferencesKey("default_timer_hours")
        val DEFAULT_REPORTER_ID = stringPreferencesKey("default_reporter_id")
        val DELETE_SOURCE_AFTER_EXPORT = booleanPreferencesKey("delete_source_after_export")
        val SAVE_DESTINATION_MODE = stringPreferencesKey("save_destination_mode")
    }

    val settingsFlow: Flow<UserSettings> = context.reportKitDataStore.data.map { prefs ->
        val styleRaw = prefs[Keys.STATIC_SPLASH_STYLE] ?: StaticSplashStyle.MONKEY_LOGO.name
        val style = runCatching { StaticSplashStyle.valueOf(styleRaw) }
            .getOrDefault(StaticSplashStyle.MONKEY_LOGO)
        val saveModeRaw = prefs[Keys.SAVE_DESTINATION_MODE] ?: SaveDestinationMode.ASK.name
        val saveMode = runCatching { SaveDestinationMode.valueOf(saveModeRaw) }
            .getOrDefault(SaveDestinationMode.ASK)
        val hours = (prefs[Keys.DEFAULT_TIMER_HOURS] ?: 24).coerceIn(1, 72)

        UserSettings(
            splashAnimationEnabled = prefs[Keys.SPLASH_ANIMATION_ENABLED] ?: true,
            staticSplashStyle = style,
            firstLaunchWarningAcknowledged = prefs[Keys.FIRST_LAUNCH_WARNING_ACK] ?: false,
            defaultTimerHours = hours,
            defaultReporterId = prefs[Keys.DEFAULT_REPORTER_ID] ?: "",
            deleteSourceAfterExport = prefs[Keys.DELETE_SOURCE_AFTER_EXPORT] ?: false,
            saveDestinationMode = saveMode
        )
    }

    suspend fun setSplashAnimationEnabled(enabled: Boolean) {
        context.reportKitDataStore.edit { it[Keys.SPLASH_ANIMATION_ENABLED] = enabled }
    }

    suspend fun setStaticSplashStyle(style: StaticSplashStyle) {
        context.reportKitDataStore.edit { it[Keys.STATIC_SPLASH_STYLE] = style.name }
    }

    suspend fun acknowledgeFirstLaunchWarning() {
        context.reportKitDataStore.edit { it[Keys.FIRST_LAUNCH_WARNING_ACK] = true }
    }

    suspend fun setDefaultTimerHours(hours: Int) {
        context.reportKitDataStore.edit { it[Keys.DEFAULT_TIMER_HOURS] = hours.coerceIn(1, 72) }
    }

    suspend fun setDefaultReporterId(reporterId: String) {
        context.reportKitDataStore.edit { it[Keys.DEFAULT_REPORTER_ID] = reporterId }
    }

    suspend fun setDeleteSourceAfterExport(enabled: Boolean) {
        context.reportKitDataStore.edit { it[Keys.DELETE_SOURCE_AFTER_EXPORT] = enabled }
    }

    suspend fun setSaveDestinationMode(mode: SaveDestinationMode) {
        context.reportKitDataStore.edit { it[Keys.SAVE_DESTINATION_MODE] = mode.name }
    }
}
