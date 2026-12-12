package com.ute.co_study.ui.moderator

import android.content.Context

object ModeratorSettings {
    private const val PREF_NAME = "moderator_settings"
    private const val KEY_CONFIRM_ACTION = "confirm_before_action"
    private const val KEY_DEFAULT_OPEN = "default_filter_open"

    fun isConfirmActionEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_CONFIRM_ACTION, true)
    }

    fun setConfirmActionEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CONFIRM_ACTION, enabled)
            .apply()
    }

    fun isDefaultOpenFilterEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_DEFAULT_OPEN, false)
    }

    fun setDefaultOpenFilterEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DEFAULT_OPEN, enabled)
            .apply()
    }
}
