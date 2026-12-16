package com.nexus.nivara.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Optional, gentle sounds for short interface and reminder feedback. */
object NivaraSoundEffects {
    private const val PREFS = "nivara_preferences"
    private const val SOUND_ENABLED = "sound_effects_enabled"

    @Volatile private var enabled = true
    @Volatile private var pool: SoundPool? = null
    @Volatile private var appContext: Context? = null
    @Volatile private var clickId = 0
    @Volatile private var reminderId = 0
    private val loaded = java.util.Collections.synchronizedSet(mutableSetOf<Int>())

    fun initialize(context: Context) {
        if (pool != null) return
        synchronized(this) {
            if (pool != null) return
            appContext = context.applicationContext
            enabled = isEnabled(context)
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val soundPool = SoundPool.Builder().setMaxStreams(3)
                .setAudioAttributes(attributes).build()
            soundPool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) loaded.add(sampleId)
            }
            pool = soundPool
            val clickResource = context.resources.getIdentifier("secure_click", "raw", context.packageName)
            val reminderResource = context.resources.getIdentifier("gentle_reminder", "raw", context.packageName)
            if (clickResource != 0) clickId = soundPool.load(context, clickResource, 1)
            if (reminderResource != 0) reminderId = soundPool.load(context, reminderResource, 1)
        }
    }

    fun isEnabled(): Boolean = enabled

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(SOUND_ENABLED, true)

    fun setEnabled(context: Context, value: Boolean) {
        enabled = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(SOUND_ENABLED, value).apply()
    }

    /** Click audio stays off; use a short vibration for tactile feedback instead. */
    fun playClick() {
        val context = appContext ?: return
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        if (!vibrator.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(12L, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(12L)
        }
    }
    fun playReminderPreview() = play(reminderId, 0.72f)

    private fun play(sampleId: Int, volume: Float) {
        if (!enabled || sampleId == 0 || !loaded.contains(sampleId)) return
        pool?.play(sampleId, volume, volume, 1, 0, 1f)
    }
}
