package com.nexus.nivara.security

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class AppLockManager(context: Context) {
    private val preferences = context.getSharedPreferences("nivara_app_lock", Context.MODE_PRIVATE)

    fun isEnabled(): Boolean = isBiometricEnabled() || hasPin()

    fun isBiometricEnabled(): Boolean = preferences.getBoolean("biometric_enabled", false)

    fun hasPin(): Boolean = preferences.contains("pin_hash") && preferences.contains("pin_salt")

    fun setBiometricEnabled(enabled: Boolean) {
        preferences.edit().putBoolean("biometric_enabled", enabled).apply()
    }

    fun setPin(pin: CharArray) {
        try {
            require(pin.size >= 8 && pin.size <= 64) { "Choose a password with at least eight characters." }
            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val hash = derive(pin, salt)
            preferences.edit()
                .putString("pin_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString("pin_hash", Base64.encodeToString(hash, Base64.NO_WRAP))
                .apply()
        } finally {
            pin.fill('\u0000')
        }
    }

    fun verifyPin(pin: CharArray): Boolean {
        try {
            val saltText = preferences.getString("pin_salt", null) ?: return false
            val hashText = preferences.getString("pin_hash", null) ?: return false
            val salt = Base64.decode(saltText, Base64.NO_WRAP)
            val expected = Base64.decode(hashText, Base64.NO_WRAP)
            val actual = derive(pin, salt)
            return MessageDigest.isEqual(expected, actual)
        } finally {
            pin.fill('\u0000')
        }
    }

    fun clearPin() {
        preferences.edit().remove("pin_salt").remove("pin_hash").apply()
    }

    private fun derive(pin: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin, salt, 210_000, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
