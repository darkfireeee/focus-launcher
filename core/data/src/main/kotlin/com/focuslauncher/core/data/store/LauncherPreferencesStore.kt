package com.focuslauncher.core.data.store

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.focuslauncher.core.domain.model.AiProviderConfig
import com.focuslauncher.core.domain.model.FocusPriority
import com.focuslauncher.core.domain.model.UiPresetId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.focusLauncherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "focus_launcher_prefs"
)

data class LauncherPreferences(
    val onboardingCompleted: Boolean = false,
    val freeTimePreset: UiPresetId = UiPresetId.PIXEL_M3E,
    val deepFocusPreset: UiPresetId = UiPresetId.PAPER_EINK,
    val activePriority: FocusPriority = FocusPriority.P4_FREE_TIME,
    val autoContextSwitchEnabled: Boolean = true,
    val aiProviderConfig: AiProviderConfig = AiProviderConfig()
)

class LauncherPreferencesStore(context: Context) {
    private val dataStore = context.applicationContext.focusLauncherDataStore
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val preferences: Flow<LauncherPreferences> = dataStore.data.map { prefs ->
        val aiRaw = prefs[KEY_AI_CONFIG_JSON]
        val aiConfig = aiRaw?.let {
            runCatching { json.decodeFromString<AiProviderConfig>(it) }.getOrNull()
        } ?: AiProviderConfig()

        LauncherPreferences(
            onboardingCompleted = prefs[KEY_ONBOARDING_DONE] ?: false,
            freeTimePreset = prefs[KEY_FREE_PRESET]?.let { runCatching { UiPresetId.valueOf(it) }.getOrNull() }
                ?: UiPresetId.PIXEL_M3E,
            deepFocusPreset = prefs[KEY_FOCUS_PRESET]?.let { runCatching { UiPresetId.valueOf(it) }.getOrNull() }
                ?: UiPresetId.PAPER_EINK,
            activePriority = prefs[KEY_ACTIVE_PRIORITY]?.let { runCatching { FocusPriority.valueOf(it) }.getOrNull() }
                ?: FocusPriority.P4_FREE_TIME,
            autoContextSwitchEnabled = prefs[KEY_AUTO_SWITCH] ?: true,
            aiProviderConfig = aiConfig
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING_DONE] = completed }
    }

    suspend fun setActivePriority(priority: FocusPriority) {
        dataStore.edit { it[KEY_ACTIVE_PRIORITY] = priority.name }
    }

    suspend fun setFreeTimePreset(preset: UiPresetId) {
        dataStore.edit { it[KEY_FREE_PRESET] = preset.name }
    }

    suspend fun setDeepFocusPreset(preset: UiPresetId) {
        dataStore.edit { it[KEY_FOCUS_PRESET] = preset.name }
    }

    suspend fun setAutoContextSwitch(enabled: Boolean) {
        dataStore.edit { it[KEY_AUTO_SWITCH] = enabled }
    }

    suspend fun saveAiProviderConfig(config: AiProviderConfig) {
        dataStore.edit { it[KEY_AI_CONFIG_JSON] = json.encodeToString(config) }
    }

    private companion object {
        val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
        val KEY_FREE_PRESET = stringPreferencesKey("free_time_preset")
        val KEY_FOCUS_PRESET = stringPreferencesKey("deep_focus_preset")
        val KEY_ACTIVE_PRIORITY = stringPreferencesKey("active_focus_priority")
        val KEY_AUTO_SWITCH = booleanPreferencesKey("auto_context_switch")
        val KEY_AI_CONFIG_JSON = stringPreferencesKey("ai_provider_config_json")
    }
}
