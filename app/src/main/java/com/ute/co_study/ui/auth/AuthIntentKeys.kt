package com.ute.co_study.ui.auth

import android.content.Context
import android.content.Intent

object AuthIntentKeys {
    const val EXTRA_USER_ID = "EXTRA_USER_ID"
    const val EXTRA_REGISTERED_EMAIL = "EXTRA_REGISTERED_EMAIL"
    const val EXTRA_ACCOUNT_LOCKED = "EXTRA_ACCOUNT_LOCKED"

    fun createLogoutIntent(context: Context): Intent {
        return Intent(context, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
    }
}
