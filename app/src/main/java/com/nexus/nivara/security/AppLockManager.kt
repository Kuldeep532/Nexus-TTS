package com.nexus.nivara.security

import android.content.Context

/**
 * Stores only whether biometric confirmation is enabled.
 * Legacy app-password data is removed when this manager is first created.
 */
class AppLockManager(context: Context) {
    private val preferences = context.getSharedPreferences("nivara_app_lock", Context.MODE_PRIVATE)

    init {
        preferences.edit().remove("pin_hash").remove("pin_salt").apply()
    }

    fun isEnabled(): Boolean = isBiometricEnabled()

    fun isBiometricEnabled(): Boolean = preferences.getBoolean("biometric_enabled", false)

    fun setBiometricEnabled(enabled: Boolean) {
        preferences.edit().putBoolean("biometric_enabled", enabled).apply()
    }
}
