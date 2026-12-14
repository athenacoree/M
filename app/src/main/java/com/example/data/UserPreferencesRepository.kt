package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.MoodTag
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mDataStore: DataStore<Preferences> by preferencesDataStore(name = "m_app_prefs")

data class UserPreferences(
    val deviceName: String = "Mi Teléfono",
    val autoShareEnabled: Boolean = true,
    val renameSystemBluetoothAdapter: Boolean = true,
    val autoWifiDirectEnabled: Boolean = true,
    val showOnlyActiveDetails: Boolean = true,
    val wigglesEnabled: Boolean = true,
    val isLightTheme: Boolean = true,
    val mood: MoodTag = MoodTag.AVAILABLE,
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val DEVICE_NAME = stringPreferencesKey("device_name")
        val AUTO_SHARE_ENABLED = booleanPreferencesKey("auto_share_enabled")
        val RENAME_BT_ADAPTER = booleanPreferencesKey("rename_bt_adapter")
        val AUTO_WIFI_DIRECT = booleanPreferencesKey("auto_wifi_direct")
        val ONLY_ACTIVE_DETAILS = booleanPreferencesKey("only_active_details")
        val WIGGLES_ENABLED = booleanPreferencesKey("wiggles_enabled")
        val IS_LIGHT_THEME = booleanPreferencesKey("is_light_theme")
        val MOOD_CODE = intPreferencesKey("mood_code")
    }

    val preferencesFlow: Flow<UserPreferences> =
        context.mDataStore.data.map { prefs ->
            UserPreferences(
                deviceName = prefs[Keys.DEVICE_NAME]?.ifBlank { "Mi Teléfono" } ?: "Mi Teléfono",
                autoShareEnabled = prefs[Keys.AUTO_SHARE_ENABLED] ?: true,
                renameSystemBluetoothAdapter = prefs[Keys.RENAME_BT_ADAPTER] ?: true,
                autoWifiDirectEnabled = prefs[Keys.AUTO_WIFI_DIRECT] ?: true,
                showOnlyActiveDetails = prefs[Keys.ONLY_ACTIVE_DETAILS] ?: true,
                wigglesEnabled = prefs[Keys.WIGGLES_ENABLED] ?: true,
                isLightTheme = prefs[Keys.IS_LIGHT_THEME] ?: true,
                mood = MoodTag.fromCode(prefs[Keys.MOOD_CODE] ?: MoodTag.AVAILABLE.code),
            )
        }

    suspend fun setDeviceName(name: String) {
        val sanitized = name.replace(Regex("[\\r\\n]"), "").take(18)
        context.mDataStore.edit { prefs -> prefs[Keys.DEVICE_NAME] = sanitized }
    }

    suspend fun setAutoShareEnabled(enabled: Boolean) {
        context.mDataStore.edit { prefs -> prefs[Keys.AUTO_SHARE_ENABLED] = enabled }
    }

    suspend fun setRenameBluetoothAdapter(enabled: Boolean) {
        context.mDataStore.edit { prefs -> prefs[Keys.RENAME_BT_ADAPTER] = enabled }
    }

    suspend fun setAutoWifiDirectEnabled(enabled: Boolean) {
        context.mDataStore.edit { prefs -> prefs[Keys.AUTO_WIFI_DIRECT] = enabled }
    }

    suspend fun setShowOnlyActiveDetails(enabled: Boolean) {
        context.mDataStore.edit { prefs -> prefs[Keys.ONLY_ACTIVE_DETAILS] = enabled }
    }

    suspend fun setWigglesEnabled(enabled: Boolean) {
        context.mDataStore.edit { prefs -> prefs[Keys.WIGGLES_ENABLED] = enabled }
    }

    suspend fun setLightTheme(isLight: Boolean) {
        context.mDataStore.edit { prefs -> prefs[Keys.IS_LIGHT_THEME] = isLight }
    }

    suspend fun setMood(mood: MoodTag) {
        context.mDataStore.edit { prefs -> prefs[Keys.MOOD_CODE] = mood.code }
    }
}
