package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.firebase.UserRole
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smart_coaching_prefs")

data class AutomationSettings(
    val autoSmsEnabled: Boolean = true,
    val autoFeeReminderEnabled: Boolean = true,
    val autoAttendanceAlertEnabled: Boolean = true,
    val autoResultNotifyEnabled: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val PREFERRED_PORTAL = stringPreferencesKey("preferred_portal")
        val AUTO_SMS = booleanPreferencesKey("auto_sms_enabled")
        val AUTO_FEE = booleanPreferencesKey("auto_fee_reminder_enabled")
        val AUTO_ATTENDANCE = booleanPreferencesKey("auto_attendance_alert_enabled")
        val AUTO_RESULT = booleanPreferencesKey("auto_result_notify_enabled")
    }

    val selectedLanguage: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.LANGUAGE_CODE])
    }

    val preferredPortal: Flow<UserRole> = context.dataStore.data.map { prefs ->
        UserRole.entries.firstOrNull { it.name == prefs[Keys.PREFERRED_PORTAL] } ?: UserRole.ADMIN
    }

    val automationSettings: Flow<AutomationSettings> = context.dataStore.data.map { prefs ->
        AutomationSettings(
            autoSmsEnabled = prefs[Keys.AUTO_SMS] ?: true,
            autoFeeReminderEnabled = prefs[Keys.AUTO_FEE] ?: true,
            autoAttendanceAlertEnabled = prefs[Keys.AUTO_ATTENDANCE] ?: true,
            autoResultNotifyEnabled = prefs[Keys.AUTO_RESULT] ?: true
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = language.code
        }
    }

    suspend fun setPreferredPortal(role: UserRole) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PREFERRED_PORTAL] = role.name
        }
    }

    suspend fun updateAutomationSettings(settings: AutomationSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_SMS] = settings.autoSmsEnabled
            prefs[Keys.AUTO_FEE] = settings.autoFeeReminderEnabled
            prefs[Keys.AUTO_ATTENDANCE] = settings.autoAttendanceAlertEnabled
            prefs[Keys.AUTO_RESULT] = settings.autoResultNotifyEnabled
        }
    }
}
