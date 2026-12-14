package com.nexus.tts
import android.content.Context

class Settings(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("nexus", Context.MODE_PRIVATE)
    var provider: String get() = sp.getString("provider", "system")!!; set(v) = sp.edit().putString("provider", v).apply()
    var kokoroVoiceId: String get() = sp.getString("kokoroVoiceId", "af_heart")!!; set(v) = sp.edit().putString("kokoroVoiceId", v).apply()
    var pocketVoiceName: String get() = sp.getString("pocketVoiceName", "My Voice")!!; set(v) = sp.edit().putString("pocketVoiceName", v).apply()
    var piperVoiceId: String get() = sp.getString("piperVoiceId", "")!!; set(v) = sp.edit().putString("piperVoiceId", v).apply()
    var supertonicVoiceSid: Int get() = sp.getInt("supertonicVoiceSid", 0); set(v) = sp.edit().putInt("supertonicVoiceSid", v.coerceIn(0, 9)).apply()
    var kittenVoiceSid: Int get() = sp.getInt("kittenVoiceSid", 1); set(v) = sp.edit().putInt("kittenVoiceSid", v.coerceIn(0, 7)).apply()
    var supertonicLanguage: String get() = sp.getString("supertonicLanguage", java.util.Locale.getDefault().language)!!; set(v) = sp.edit().putString("supertonicLanguage", v).apply()
    var systemEngine: String get() = sp.getString("systemEngine", "com.google.android.tts")!!; set(v) = sp.edit().putString("systemEngine", v).apply()
    var systemVoiceName: String get() = sp.getString("systemVoiceName", "")!!; set(v) = sp.edit().putString("systemVoiceName", v).apply()
    var systemLanguage: String get() = sp.getString("systemLanguage", java.util.Locale.getDefault().toLanguageTag())!!; set(v) = sp.edit().putString("systemLanguage", v).apply()
    var rate: Float get() = sp.getFloat("rate", 1f); set(v) = sp.edit().putFloat("rate", v).apply()
    var pitch: Float get() = sp.getFloat("pitch", 1f); set(v) = sp.edit().putFloat("pitch", v).apply()
    var volume: Float get() = sp.getFloat("volume", 1f); set(v) = sp.edit().putFloat("volume", v).apply()
    var blockEmojis: Boolean get() = sp.getBoolean("emoji", true); set(v) = sp.edit().putBoolean("emoji", v).apply()
    var blockSymbols: Boolean get() = sp.getBoolean("symbols", false); set(v) = sp.edit().putBoolean("symbols", v).apply()
    var symbolMode: String
        get() = when (sp.getString("symbolMode", if (blockSymbols) "some" else "all")) { "basic" -> "some"; "standard" -> "most"; else -> sp.getString("symbolMode", "all") ?: "all" }
        set(v) { sp.edit().putString("symbolMode", v).putBoolean("symbols", v != "all").apply() }
    var replacements: String get() = sp.getString("repl", "")!!; set(v) = sp.edit().putString("repl", v).apply() // lines: from=to
    var numberMode: String get() = sp.getString("numberMode", "automatic")!!; set(v) = sp.edit().putString("numberMode", v).apply()
    var speechRateMode: String get() = sp.getString("speechRateMode", "talkback")!!; set(v) = sp.edit().putString("speechRateMode", v).apply()
    var customRateEnabled: Boolean get() = sp.getBoolean("customRateEnabled", false); set(v) = sp.edit().putBoolean("customRateEnabled", v).apply()
    var customPitchEnabled: Boolean get() = sp.getBoolean("customPitchEnabled", true); set(v) = sp.edit().putBoolean("customPitchEnabled", v).apply()
    var performanceMode: String get() = sp.getString("performanceMode", "auto")!!; set(v) = sp.edit().putString("performanceMode", v).apply()
    var otherLanguageBehavior: String get() = sp.getString("otherLanguageBehavior", "primary")!!; set(v) = sp.edit().putString("otherLanguageBehavior", v).apply()
    var samplingRate: Int get() = sp.getInt("samplingRate", 24000); set(v) = sp.edit().putInt("samplingRate", v.coerceIn(16000, 48000)).apply()
    var languageDetectionEnabled: Boolean get() = sp.getBoolean("languageDetectionEnabled", true); set(v) = sp.edit().putBoolean("languageDetectionEnabled", v).apply()
    var languageMode: String
        get() = if (sp.getString("languageMode", "mixed") == "auto") "auto" else "mixed"
        set(v) = sp.edit().putString("languageMode", v).apply()
    var preferredLanguage: String get() = sp.getString("preferredLanguage", "en")!!; set(v) = sp.edit().putString("preferredLanguage", v).apply()
    var numberProcessingEnabled: Boolean get() = sp.getBoolean("numberProcessingEnabled", true); set(v) = sp.edit().putBoolean("numberProcessingEnabled", v).apply()
    var shortNumberMode: String get() = sp.getString("shortNumberMode", "full")!!; set(v) = sp.edit().putString("shortNumberMode", v).apply()
    var longNumberMode: String get() = sp.getString("longNumberMode", "individual")!!; set(v) = sp.edit().putString("longNumberMode", v).apply()
    var pauseBetweenDigits: Boolean get() = sp.getBoolean("pauseBetweenDigits", false); set(v) = sp.edit().putBoolean("pauseBetweenDigits", v).apply()
    var phoneNumbersDigitByDigit: Boolean get() = sp.getBoolean("phoneNumbersDigitByDigit", false); set(v) = sp.edit().putBoolean("phoneNumbersDigitByDigit", v).apply()

    var downloadedVoiceRate: Float
        get() = sp.getFloat("voiceRate:${piperVoiceId}", 1f)
        set(v) = sp.edit().putFloat("voiceRate:${piperVoiceId}", v).apply()
    var downloadedVoicePitch: Float
        get() = sp.getFloat("voicePitch:${piperVoiceId}", 1f)
        set(v) = sp.edit().putFloat("voicePitch:${piperVoiceId}", v).apply()
    fun rateForVoice(voiceId: String): Float = sp.getFloat("voiceRate:$voiceId", 1f)
    fun pitchForVoice(voiceId: String): Float = sp.getFloat("voicePitch:$voiceId", 1f)
    fun setRateForVoice(voiceId: String, value: Float) = sp.edit().putFloat("voiceRate:$voiceId", value).apply()
    fun setPitchForVoice(voiceId: String, value: Float) = sp.edit().putFloat("voicePitch:$voiceId", value).apply()
    private fun languageKey(language: String): String =
        java.util.Locale.forLanguageTag(language.replace('_', '-')).language.ifBlank { language.lowercase() }
    fun voiceForLanguage(engine: String, language: String): String =
        sp.getString("voice:$engine:${languageKey(language)}", "").orEmpty()
    fun setVoiceForLanguage(engine: String, language: String, voiceId: String) {
        sp.edit().putString("voice:$engine:${languageKey(language)}", voiceId).apply()
    }
    fun isVoiceSelected(engine: String, voiceId: String): Boolean =
        sp.all.any { (key, value) ->
            key.startsWith("voice:$engine:") && value == voiceId
        }
    fun clearVoiceSelection(engine: String, voiceId: String) {
        val editor = sp.edit()
        sp.all.filter { (key, value) -> key.startsWith("voice:$engine:") && value == voiceId }
            .keys.forEach { editor.remove(it) }
        editor.apply()
    }
    fun clearVoiceSelections(engine: String) {
        val editor = sp.edit()
        sp.all.keys.filter { it.startsWith("voice:$engine:") }.forEach { editor.remove(it) }
        editor.apply()
    }
}
