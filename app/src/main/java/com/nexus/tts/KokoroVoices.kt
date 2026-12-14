package com.nexus.tts

data class KokoroVoice(val id: String, val locale: String, val label: String)

object KokoroVoices {
    private val definitions = listOf(
        "af_alloy" to "en-US", "af_aoede" to "en-US", "af_bella" to "en-US", "af_heart" to "en-US",
        "af_jessica" to "en-US", "af_kore" to "en-US", "af_nicole" to "en-US", "af_nova" to "en-US",
        "af_river" to "en-US", "af_sarah" to "en-US", "af_sky" to "en-US",
        "am_adam" to "en-US", "am_echo" to "en-US", "am_eric" to "en-US", "am_fenrir" to "en-US",
        "am_liam" to "en-US", "am_michael" to "en-US", "am_onyx" to "en-US", "am_puck" to "en-US", "am_santa" to "en-US",
        "bf_alice" to "en-GB", "bf_emma" to "en-GB", "bf_isabella" to "en-GB", "bf_lily" to "en-GB",
        "bm_daniel" to "en-GB", "bm_fable" to "en-GB", "bm_george" to "en-GB", "bm_lewis" to "en-GB",
        "ef_dora" to "es", "em_alex" to "es", "em_santa" to "es", "ff_siwis" to "fr-FR",
        "hf_alpha" to "hi", "hf_beta" to "hi", "hm_omega" to "hi", "hm_psi" to "hi",
        "if_sara" to "it", "im_nicola" to "it", "pf_dora" to "pt-BR", "pm_alex" to "pt-BR", "pm_santa" to "pt-BR",
        "zf_xiaobei" to "zh-CN", "zf_xiaoni" to "zh-CN", "zf_xiaoxiao" to "zh-CN", "zf_xiaoyi" to "zh-CN",
        "zm_yunjian" to "zh-CN", "zm_yunxi" to "zh-CN", "zm_yunxia" to "zh-CN", "zm_yunyang" to "zh-CN",
        "jf_alpha" to "ja", "jf_gongitsune" to "ja", "jf_nezumi" to "ja", "jf_tebukuro" to "ja", "jm_kumo" to "ja"
    )
    private fun displayName(id: String): String {
        val voiceName = id.substringAfter('_').replaceFirstChar { it.uppercase() }
        val style = when (id.substringBefore('_')) {
            "af" -> "American female"
            "am" -> "American male"
            "bf" -> "British female"
            "bm" -> "British male"
            "ef" -> "Spanish female"
            "em" -> "Spanish male"
            "ff" -> "French female"
            "hf" -> "Hindi female"
            "hm" -> "Hindi male"
            "if" -> "Italian female"
            "im" -> "Italian male"
            "pf" -> "Portuguese female"
            "pm" -> "Portuguese male"
            "zf" -> "Chinese female"
            "zm" -> "Chinese male"
            "jf" -> "Japanese female"
            "jm" -> "Japanese male"
            else -> "Kokoro voice"
        }
        return "$voiceName — $style"
    }

    val all = definitions.map { (id, locale) ->
        KokoroVoice(id, locale, displayName(id))
    }
}
