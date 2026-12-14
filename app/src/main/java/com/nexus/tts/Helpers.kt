package com.nexus.tts
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech

class CheckVoiceData : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setResult(TextToSpeech.Engine.CHECK_VOICE_DATA_PASS,
            Intent().putStringArrayListExtra(TextToSpeech.Engine.EXTRA_AVAILABLE_VOICES, arrayListOf("eng-USA", "hin-IND")))
        finish()
    }
}
class GetSampleText : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setResult(TextToSpeech.Engine.CHECK_VOICE_DATA_PASS,
            Intent().putExtra("sampleText", "Welcome to Nexus TTS."))
        finish()
    }
}
