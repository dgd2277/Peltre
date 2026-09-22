package com.example.restomp

import android.content.Context
import android.content.SharedPreferences
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("restomp_prefs", Context.MODE_PRIVATE)

    var imageUris: List<String>
        get() {
            val json = prefs.getString("image_uris", null)
            return if (json != null) {
                try {
                    Json.decodeFromString(json)
                } catch (e: Exception) {
                    emptyList()
                }
            } else {
                emptyList()
            }
        }
        set(value) {
            prefs.edit().putString("image_uris", Json.encodeToString(value)).apply()
        }

    // Interval in minutes (default 15)
    var intervalMinutes: Int
        get() = prefs.getInt("interval_minutes", 15)
        set(value) {
            prefs.edit().putInt("interval_minutes", value).apply()
        }

    // Is Random? If false, then sequential.
    var isRandom: Boolean
        get() = prefs.getBoolean("is_random", false)
        set(value) {
            prefs.edit().putBoolean("is_random", value).apply()
        }

    var currentIndex: Int
        get() = prefs.getInt("current_index", 0)
        set(value) {
            prefs.edit().putInt("current_index", value).apply()
        }

    var isEnabled: Boolean
        get() = prefs.getBoolean("is_enabled", false)
        set(value) {
            prefs.edit().putBoolean("is_enabled", value).apply()
        }

    var lastChangeTimeMillis: Long
        get() = prefs.getLong("last_change_time", 0L)
        set(value) {
            prefs.edit().putLong("last_change_time", value).apply()
        }
}
