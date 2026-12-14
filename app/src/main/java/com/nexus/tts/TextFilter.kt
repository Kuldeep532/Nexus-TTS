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

    fun apply(text: String, settings: Settings): String {
        var filtered = text
        if (settings.numberProcessingEnabled) {
            filtered = Regex("\\d+").replace(filtered) { match ->
                val value = match.value
                val mode = if (value.length <= 5) settings.shortNumberMode else settings.longNumberMode
                when (mode) {
                    "individual" -> value.toList().joinToString(" ")
                    "pairs" -> value.chunked(2).joinToString(" ")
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
            if (emoji && settings.blockEmojis) continue
            if (emoji && !settings.blockEmojis) {
                result.appendCodePoint(codePoint)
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
