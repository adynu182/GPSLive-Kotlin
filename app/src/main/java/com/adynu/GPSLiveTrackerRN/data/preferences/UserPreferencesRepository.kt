package com.adynu.GPSLiveTrackerRN.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.adynu.GPSLiveTrackerRN.core.constants.AppConstants
import com.adynu.GPSLiveTrackerRN.core.util.RoomCodeUtil
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

data class SavedUserProfile(
    val name: String = "",
    val emoji: String = AppConstants.DEFAULT_EMOJI,
    val color: String? = null,
    val roomCode: String = "",
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private object Keys {
        val NAME = stringPreferencesKey("lokasi_name")
        val EMOJI = stringPreferencesKey("lokasi_emoji")
        val COLOR = stringPreferencesKey("lokasi_color")
        val ROOM = stringPreferencesKey("lokasi_room")
        val DEVICE_ID = stringPreferencesKey("lokasi_device_id")
        val THEME = stringPreferencesKey("lokasi_theme")
    }

    suspend fun getSavedTheme(): String? = dataStore.data.first()[Keys.THEME]

    suspend fun saveTheme(theme: String) {
        dataStore.edit { it[Keys.THEME] = theme }
    }

    suspend fun getOrCreateDeviceId(): String {
        val current = dataStore.data.first()[Keys.DEVICE_ID]
        if (!current.isNullOrBlank()) return current
        val created = RoomCodeUtil.genId() + RoomCodeUtil.genId()
        dataStore.edit { it[Keys.DEVICE_ID] = created }
        return created
    }

    suspend fun getUserProfile(): SavedUserProfile {
        val prefs = dataStore.data.first()
        return SavedUserProfile(
            name = prefs[Keys.NAME].orEmpty(),
            emoji = prefs[Keys.EMOJI] ?: AppConstants.DEFAULT_EMOJI,
            color = prefs[Keys.COLOR]?.let { RoomCodeUtil.safeColor(it) },
            roomCode = prefs[Keys.ROOM].orEmpty(),
        )
    }

    suspend fun saveUserOnJoin(
        name: String,
        emoji: String,
        color: String,
        roomCode: String,
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.NAME] = name
            prefs[Keys.EMOJI] = emoji
            prefs[Keys.COLOR] = RoomCodeUtil.safeColor(color)
            prefs[Keys.ROOM] = roomCode
        }
    }

    suspend fun clearSavedRoom() {
        dataStore.edit { it.remove(Keys.ROOM) }
    }
}
