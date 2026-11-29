package xyz.draumaz.wearosexpandnotif

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/** User settings, shared between the settings screen and [AutoExpandService]. */
class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Pause switch, so the service can stay on in accessibility settings. */
    var enabled: Boolean
        get() = sp.getBoolean(KEY_ENABLED, true)
        set(v) = sp.edit { putBoolean(KEY_ENABLED, v) }

    private companion object {
        const val KEY_ENABLED = "enabled"
    }
}
