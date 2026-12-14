package com.nexus.tts

object TextFilter {
    private fun isEmoji(codePoint: Int): Boolean =
        codePoint in 0x1F000..0x1FAFF ||
            codePoint in 0x2600..0x27BF ||
            codePoint in 0x2B00..0x2BFF ||
            codePoint == 0xFE0F ||
            codePoint == 0x200D ||
            codePoint in 0x1F1E6..0x1F1FF ||
            codePoint in 0xE0020..0xE007F

    private fun emojiName(codePoint: Int): String? = when (codePoint) {
        0x1F600, 0x1F603, 0x1F604, 0x1F601 -> "smiling face"
        0x1F602, 0x1F923 -> "laughing face"
        0x1F609 -> "winking face"
        0x1F60D -> "smiling face with hearts"
        0x1F622, 0x1F625 -> "sad face"
        0x1F62D -> "crying face"
        0x1F621, 0x1F620 -> "angry face"
        0x1F44D -> "thumbs up"
        0x1F44E -> "thumbs down"
        0x1F64F -> "folded hands"
        0x2764, 0x1F9E1, 0x1F49B, 0x1F49A, 0x1F499 -> "heart"
        0x1F389 -> "party popper"
        0x1F525 -> "fire"
        0x1F680 -> "rocket"
        0x2705 -> "check mark"
        0x274C -> "cross mark"
        0x26A0 -> "warning"
        0x1F4A1 -> "light bulb"
        0x1F4AF -> "hundred points"
        0x1F440 -> "eyes"
        0x1F4A4 -> "sleeping"
        0x1F31E, 0x2600 -> "sun"
        0x1F319 -> "moon"
        else -> null
    }

    fun apply(text: String, settings: Settings): String {
        var filtered = text
        if (settings.numberProcessingEnabled) {
            filtered = Regex("\\d+").replace(filtered) { match ->
                val value = match.value
                val mode = if (value.length <= 5) settings.shortNumberMode else settings.longNumberMode
                val separator = if (settings.pauseBetweenDigits) ", " else " "
                when {
                    settings.phoneNumbersDigitByDigit && value.length in 10..15 -> value.toList().joinToString(", ")
                    mode == "individual" -> value.toList().joinToString(separator)
                    mode == "pairs" -> value.chunked(2).joinToString(separator)
                    else -> value
                }
            }
        }

        settings.replacements.lines().forEach { line ->
            val separator = line.indexOf('=')
            if (separator > 0) {
                val original = line.substring(0, separator).trim()
                val replacement = line.substring(separator + 1).trim()
                if (original.isNotEmpty()) filtered = filtered.replace(original, replacement)
            }
        }

        val result = StringBuilder()
        var index = 0
        while (index < filtered.length) {
            val codePoint = filtered.codePointAt(index)
            index += Character.charCount(codePoint)
            val emoji = isEmoji(codePoint)
            if (emoji) {
                if (!settings.blockEmojis) {
                    emojiName(codePoint)?.let { result.append(' ').append(it).append(' ') }
                }
                continue
            }

            val type = Character.getType(codePoint)
            val isPunctuation = type in setOf(
                Character.CONNECTOR_PUNCTUATION.toInt(),
                Character.DASH_PUNCTUATION.toInt(),
                Character.START_PUNCTUATION.toInt(),
                Character.END_PUNCTUATION.toInt(),
                Character.INITIAL_QUOTE_PUNCTUATION.toInt(),
                Character.FINAL_QUOTE_PUNCTUATION.toInt(),
                Character.OTHER_PUNCTUATION.toInt()
            )
            val isSymbol = type in setOf(
                Character.MATH_SYMBOL.toInt(),
                Character.CURRENCY_SYMBOL.toInt(),
                Character.MODIFIER_SYMBOL.toInt(),
                Character.OTHER_SYMBOL.toInt()
            )
            val keep = when (settings.symbolMode) {
                "none" -> !isPunctuation && !isSymbol
                "some" -> !(isSymbol || (isPunctuation && codePoint !in listOf(46, 44, 63, 33)))
                "most" -> !(isSymbol && codePoint !in listOf(36, 163, 8377, 8364, 165, 43, 45, 37))
                else -> true
            }
            if (keep) result.appendCodePoint(codePoint) else result.append(' ')
        }
        return result.toString().replace(Regex("\\s+"), " ").trim()
    }
}
