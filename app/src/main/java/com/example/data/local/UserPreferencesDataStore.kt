package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "matlab_prefs")

data class AthleteProfilePrefs(
    val displayName: String = "Fighter",
    val stance: String = "Orthodox",
    val heightCm: Int = 176,
    val reachCm: Int = 180,
    val gymVisitCount: Int = 0,
    val totalXp: Int = 0,
    val soreAreas: Set<String> = emptySet(),
    val lowPowerCamera: Boolean = false,
    val dynamicMaterialYou: Boolean = true,
    val lastSyncedMs: Long = 0L,
    val customGeminiApiKey: String = ""
)

class UserPreferencesDataStore(context: Context) {
    private val appContext = context.applicationContext

    private object Keys {
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val STANCE = stringPreferencesKey("stance")
        val HEIGHT_CM = intPreferencesKey("height_cm")
        val REACH_CM = intPreferencesKey("reach_cm")
        val GYM_VISIT_COUNT = intPreferencesKey("gym_visit_count")
        val TOTAL_XP = intPreferencesKey("total_xp")
        val SORE_AREAS = stringSetPreferencesKey("sore_areas")
        val LOW_POWER_CAMERA = booleanPreferencesKey("low_power_camera")
        val DYNAMIC_MATERIAL_YOU = booleanPreferencesKey("dynamic_material_you")
        val LAST_SYNCED_MS = longPreferencesKey("last_synced_ms")
        val CUSTOM_GEMINI_API_KEY = stringPreferencesKey("custom_gemini_api_key")
    }

    val profileFlow: Flow<AthleteProfilePrefs> = appContext.dataStore.data.map { prefs ->
        AthleteProfilePrefs(
            displayName = prefs[Keys.DISPLAY_NAME] ?: "Fighter",
            stance = prefs[Keys.STANCE] ?: "Orthodox",
            heightCm = prefs[Keys.HEIGHT_CM] ?: 176,
            reachCm = prefs[Keys.REACH_CM] ?: 180,
            gymVisitCount = prefs[Keys.GYM_VISIT_COUNT] ?: 0,
            totalXp = prefs[Keys.TOTAL_XP] ?: 0,
            soreAreas = prefs[Keys.SORE_AREAS] ?: emptySet(),
            lowPowerCamera = prefs[Keys.LOW_POWER_CAMERA] ?: false,
            dynamicMaterialYou = prefs[Keys.DYNAMIC_MATERIAL_YOU] ?: true,
            lastSyncedMs = prefs[Keys.LAST_SYNCED_MS] ?: 0L,
            customGeminiApiKey = prefs[Keys.CUSTOM_GEMINI_API_KEY] ?: ""
        )
    }

    suspend fun incrementGymVisit(xpGain: Int = 50): Int {
        var newCount = 0
        appContext.dataStore.edit { prefs ->
            newCount = (prefs[Keys.GYM_VISIT_COUNT] ?: 0) + 1
            prefs[Keys.GYM_VISIT_COUNT] = newCount
            prefs[Keys.TOTAL_XP] = (prefs[Keys.TOTAL_XP] ?: 0) + xpGain
        }
        return newCount
    }

    suspend fun addXp(xpGain: Int) {
        appContext.dataStore.edit { prefs ->
            prefs[Keys.TOTAL_XP] = (prefs[Keys.TOTAL_XP] ?: 0) + xpGain
        }
    }

    suspend fun toggleSoreArea(area: String) {
        appContext.dataStore.edit { prefs ->
            val current = prefs[Keys.SORE_AREAS] ?: emptySet()
            prefs[Keys.SORE_AREAS] = if (area in current) current - area else current + area
        }
    }

    suspend fun updateProfile(
        displayName: String,
        stance: String,
        heightCm: Int,
        reachCm: Int
    ) {
        appContext.dataStore.edit { prefs ->
            prefs[Keys.DISPLAY_NAME] = displayName.trim().ifBlank { "Fighter" }.take(80)
            prefs[Keys.STANCE] = stance
            prefs[Keys.HEIGHT_CM] = heightCm.coerceIn(120, 240)
            prefs[Keys.REACH_CM] = reachCm.coerceIn(120, 250)
        }
    }

    suspend fun setLowPowerCamera(enabled: Boolean) {
        appContext.dataStore.edit { prefs -> prefs[Keys.LOW_POWER_CAMERA] = enabled }
    }

    suspend fun setDynamicMaterialYou(enabled: Boolean) {
        appContext.dataStore.edit { prefs -> prefs[Keys.DYNAMIC_MATERIAL_YOU] = enabled }
    }

    suspend fun setCustomGeminiApiKey(apiKey: String) {
        appContext.dataStore.edit { prefs -> prefs[Keys.CUSTOM_GEMINI_API_KEY] = apiKey.trim() }
    }

    suspend fun setLastSyncedMs(epochMs: Long) {
        appContext.dataStore.edit { prefs -> prefs[Keys.LAST_SYNCED_MS] = epochMs }
    }

    suspend fun mergeRemoteProfile(
        displayName: String,
        stance: String,
        heightCm: Int,
        reachCm: Int,
        remoteGymVisits: Int,
        remoteXp: Int,
        remoteSoreAreas: Set<String>
    ) {
        appContext.dataStore.edit { prefs ->
            val localVisits = prefs[Keys.GYM_VISIT_COUNT] ?: 0
            val localXp = prefs[Keys.TOTAL_XP] ?: 0
            if (displayName.isNotBlank()) prefs[Keys.DISPLAY_NAME] = displayName
            if (stance in listOf("Orthodox", "Southpaw", "Switch")) prefs[Keys.STANCE] = stance
            if (heightCm in 120..240) prefs[Keys.HEIGHT_CM] = heightCm
            if (reachCm in 120..250) prefs[Keys.REACH_CM] = reachCm
            prefs[Keys.GYM_VISIT_COUNT] = maxOf(localVisits, remoteGymVisits)
            prefs[Keys.TOTAL_XP] = maxOf(localXp, remoteXp)
            if (remoteSoreAreas.isNotEmpty() && (prefs[Keys.SORE_AREAS]?.isEmpty() != false)) {
                prefs[Keys.SORE_AREAS] = remoteSoreAreas
            }
        }
    }
}
