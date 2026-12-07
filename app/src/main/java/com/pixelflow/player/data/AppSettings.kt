package com.pixelflow.player.data

import android.content.Context

/** Small app-wide preferences. */
object AppSettings {
    private const val PREFS_NAME = "pixelflow_settings"
    private const val KEY_VOLUME_BUTTON_ACTIONS = "volume_button_actions"

    /** In the player, volume up toggles Best and volume down saves the current frame. On by default. */
    fun volumeButtonActions(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_VOLUME_BUTTON_ACTIONS, true)

    fun setVolumeButtonActions(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_VOLUME_BUTTON_ACTIONS, enabled).apply()
    }
}
