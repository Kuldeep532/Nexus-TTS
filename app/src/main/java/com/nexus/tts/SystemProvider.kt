package com.nexus.tts

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Forwards to any installed engine (Samsung, Google, eSpeak...) and re-streams its audio. */
class SystemProvider(private val ctx: Context, private val enginePkg: () -> String, private val voiceName: () -> String) : VoiceProvider {
    override fun synthesize(text: String, lang: String, rate: Float, pitch: Float, volume: Float,
                            sink: PcmSink, isCancelled: () -> Boolean): Boolean {
        val pkg = enginePkg()
        if (pkg == ctx.packageName) return false // never call ourselves
        val ready = CountDownLatch(1); var initOk = false
        val tts = TextToSpeech(ctx, { initOk = it == TextToSpeech.SUCCESS; ready.countDown() }, pkg)
        try {
            if (!ready.await(5, TimeUnit.SECONDS) || !initOk) return false
            val requestedLocale = Locale.forLanguageTag(lang.ifBlank { "en-US" })
            val requestedVoice = voiceName()
            val matchingVoice = tts.voices?.firstOrNull { it.name == requestedVoice }
                ?: tts.voices?.firstOrNull { it.locale == requestedLocale }
            if (matchingVoice != null) tts.voice = matchingVoice
            else tts.language = requestedLocale
            tts.setSpeechRate(rate); tts.setPitch(pitch)
            val f = File(ctx.cacheDir, "nx_${UUID.randomUUID()}.wav")
            val id = UUID.randomUUID().toString()
            val fin = CountDownLatch(1); var good = false
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(u: String?) {}
                override fun onDone(u: String?) { good = true; fin.countDown() }
                @Deprecated("") override fun onError(u: String?) { fin.countDown() }
            })
            val p = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume) }
            if (tts.synthesizeToFile(text, p, f, id) != TextToSpeech.SUCCESS) return false
            while (!fin.await(100, TimeUnit.MILLISECONDS)) if (isCancelled()) return false
            if (!good || f.length() <= 44) return false
            val d = f.readBytes(); f.delete()
            val sr = (d[24].toInt() and 0xFF) or ((d[25].toInt() and 0xFF) shl 8) or
                ((d[26].toInt() and 0xFF) shl 16) or ((d[27].toInt() and 0xFF) shl 24)
            val ch = (d[22].toInt() and 0xFF)
            sink.start(sr, ch); sink.write(d, 44, d.size - 44)
            return true
        } finally { tts.shutdown() }
    }
}
