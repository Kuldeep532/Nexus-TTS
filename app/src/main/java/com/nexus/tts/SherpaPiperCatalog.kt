package com.nexus.tts

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Discovers Piper models in the official sherpa-onnx TTS model release.
 *
 * These are sherpa-onnx-ready model bundles. The raw Piper .onnx/.json files
 * from the Piper voice repository are not interchangeable with these bundles:
 * sherpa-onnx also needs its token/phoneme resources.
 */
data class SherpaPiperVoice(
    val id: String,
    val name: String,
    val locale: String,
    val languageName: String,
    val quality: String,
    val quantization: String,
    val archiveUrl: String,
    val archiveSizeBytes: Long
) {
    val sizeLabel: String
        get() = String.format(Locale.ROOT, "%.1f MB", archiveSizeBytes / 1048576.0)
}

class SherpaPiperCatalog(context: Context) {
    private val appContext = context.applicationContext
    private val cacheFile = java.io.File(appContext.cacheDir, "sherpa-piper-catalog.json")
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    /** Fetches the current official model list. Run on a background thread. */
    fun load(refresh: Boolean = false): List<SherpaPiperVoice> {
        if (!refresh && cacheFile.isFile) {
            runCatching { parse(cacheFile.readText()) }.getOrNull()?.let { return it }
        }

        val request = Request.Builder()
            .url(RELEASE_API)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Nexus-TTS-Android")
            .build()

        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) {
                "The offline voice list is temporarily unavailable."
            }
            val json = response.body?.string()
                ?: throw IllegalStateException("The offline voice list is empty.")
            val parsed = parse(json)
            check(parsed.isNotEmpty()) { "No compatible offline voices were found." }
            cacheFile.parentFile?.mkdirs()
            cacheFile.writeText(json)
            return parsed
        }
    }

    private fun parse(source: String): List<SherpaPiperVoice> {
        val assets = JSONObject(source).optJSONArray("assets")
            ?: throw IllegalStateException("The offline voice list has an unexpected format.")
        val result = ArrayList<SherpaPiperVoice>(assets.length())

        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val fileName = asset.optString("name")
            if (!fileName.startsWith("vits-piper-") || !fileName.endsWith(".tar.bz2")) continue

            val stem = fileName.removePrefix("vits-piper-").removeSuffix(".tar.bz2")
            val localeMatch = Regex("^([a-z]{2,3}(?:_[A-Z]{2})?)-(.+)$").find(stem) ?: continue
            val locale = localeMatch.groupValues[1].replace('_', '-')
            val voiceAndQuality = localeMatch.groupValues[2]
            val qualityMatch = Regex("^(.+?)-(x_low|low|medium|high)(?:-(int8|fp16))?$")
                .find(voiceAndQuality) ?: continue

            val voiceId = qualityMatch.groupValues[1]
            val quality = qualityMatch.groupValues[2]
            val quantization = qualityMatch.groupValues[3].ifBlank { "standard" }
            val languageName = Locale.forLanguageTag(locale).getDisplayLanguage(Locale.ENGLISH)
                .ifBlank { locale }

            result += SherpaPiperVoice(
                id = stem,
                name = voiceId.replace('_', ' ').replace('-', ' '),
                locale = locale,
                languageName = languageName,
                quality = quality,
                quantization = quantization,
                archiveUrl = asset.optString("browser_download_url"),
                archiveSizeBytes = asset.optLong("size", 0L)
            )
        }

        return result.distinctBy { it.id }
            .sortedWith(
                compareBy<SherpaPiperVoice> { it.languageName.lowercase(Locale.ROOT) }
                    .thenBy { it.locale }
                    .thenBy { it.name.lowercase(Locale.ROOT) }
                    .thenBy { qualityRank(it.quality) }
                    .thenBy { it.quantization }
            )
    }

    private fun qualityRank(value: String): Int = when (value) {
        "high" -> 0
        "medium" -> 1
        "low" -> 2
        else -> 3
    }

    companion object {
        private const val RELEASE_API =
            "https://api.github.com/repos/k2-fsa/sherpa-onnx/releases/tags/tts-models"
    }
}
