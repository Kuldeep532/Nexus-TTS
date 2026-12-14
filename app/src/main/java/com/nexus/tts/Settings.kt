package com.nexus.tts
import android.content.Context

class Settings(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("nexus", Context.MODE_PRIVATE)
    var provider: String get() = sp.getString("provider", "system")!!; set(v) = sp.edit().putString("provider", v).apply()
    var edgeVoice: String get() = sp.getString("edgeVoice", "en-US-AriaNeural")!!; set(v) = sp.edit().putString("edgeVoice", v).apply()
    var piperVoiceId: String get() = sp.getString("piperVoiceId", "")!!; set(v) = sp.edit().putString("piperVoiceId", v).apply()
    var systemEngine: String get() = sp.getString("systemEngine", "com.google.android.tts")!!; set(v) = sp.edit().putString("systemEngine", v).apply()
    var systemVoiceName: String get() = sp.getString("systemVoiceName", "")!!; set(v) = sp.edit().putString("systemVoiceName", v).apply()
    var systemLanguage: String get() = sp.getString("systemLanguage", "en-US")!!; set(v) = sp.edit().putString("systemLanguage", v).apply()
    var rate: Float get() = sp.getFloat("rate", 1f); set(v) = sp.edit().putFloat("rate", v).apply()
    var pitch: Float get() = sp.getFloat("pitch", 1f); set(v) = sp.edit().putFloat("pitch", v).apply()
    var volume: Float get() = sp.getFloat("volume", 1f); set(v) = sp.edit().putFloat("volume", v).apply()
    var blockEmojis: Boolean get() = sp.getBoolean("emoji", true); set(v) = sp.edit().putBoolean("emoji", v).apply()
    var blockSymbols: Boolean get() = sp.getBoolean("symbols", false); set(v) = sp.edit().putBoolean("symbols", v).apply()
    var replacements: String get() = sp.getString("repl", "")!!; set(v) = sp.edit().putString("repl", v).apply() // lines: from=to
}
