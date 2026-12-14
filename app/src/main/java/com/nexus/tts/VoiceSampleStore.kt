package com.nexus.tts

import android.content.ContentResolver
import android.net.Uri
import com.k2fsa.sherpa.onnx.WaveReader
import java.io.File
import java.io.FileOutputStream

class VoiceSampleStore(context: android.content.Context) {
    private val root = File(context.applicationContext.filesDir, "voice-samples")
    val sampleFile = File(root, "my-voice-reference.wav")

    fun importWave(resolver: ContentResolver, uri: Uri): File {
        root.mkdirs()
        val temporary = File(root, "reference-upload.part")
        temporary.delete()
        try {
            resolver.openInputStream(uri).use { input ->
                requireNotNull(input) { "The selected audio file could not be opened." }
                FileOutputStream(temporary).use { output ->
                    val buffer = ByteArray(32 * 1024)
                    var total = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= MAX_SAMPLE_BYTES) {
                            "Please choose a voice sample smaller than 20 MB."
                        }
                        output.write(buffer, 0, count)
                    }
                    output.fd.sync()
                }
            }
            require(temporary.length() > 44L) { "The selected audio file is empty." }
            val wave = WaveReader.readWave(temporary.absolutePath)
            val duration = wave.samples.size.toDouble() / wave.sampleRate
            require(wave.sampleRate in 8000..48000) { "The audio sample has an unsupported sample rate." }
            require(duration in 3.0..30.0) {
                "Please choose a clear voice sample between 3 and 30 seconds long."
            }
            sampleFile.delete()
            check(temporary.renameTo(sampleFile)) { "The voice sample could not be saved on this phone." }
            return sampleFile
        } finally {
            temporary.delete()
        }
    }

    fun hasSample(): Boolean = sampleFile.isFile && sampleFile.length() > 44L
    fun deleteSample(): Boolean = sampleFile.delete()

    companion object {
        private const val MAX_SAMPLE_BYTES = 20L * 1024L * 1024L
    }
}
