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
        when (settings.numberMode) {
            "digits" -> filtered = Regex("\\d+").replace(filtered) { match ->
                match.value.toList().joinToString(" ")
            }
            "groups" -> filtered = Regex("\\d{4,}").replace(filtered) { match ->
                match.value.chunked(2).joinToString(" ")
            }
            "whole" -> filtered = Regex("(?<=\\d),(?=\\d)").replace(filtered, "")
            // Automatic mode preserves formatting for the selected language voice.
        }
        settings.replacements.lines().forEach { line ->
            val separator = line.indexOf('=')
            if (separator > 0) {
                val original = line.substring(0, separator).trim()
                val replacement = line.substring(separator + 1).trim()
                if (original.isNotEmpty()) filtered = filtered.replace(original, replacement)
            }
        }

        val skippedSymbols = setOf(42, 35, 95, 126, 94, 124, 92, 60, 62, 91, 93, 123, 125)
        val result = StringBuilder()
        var index = 0
        while (index < filtered.length) {
            val codePoint = filtered.codePointAt(index)
            index += Character.charCount(codePoint)

            if (settings.blockEmojis && isEmoji(codePoint)) continue

            val type = Character.getType(codePoint)
            if (settings.blockSymbols &&
                (type == Character.MATH_SYMBOL.toInt() ||
                    type == Character.OTHER_SYMBOL.toInt() ||
                    codePoint in skippedSymbols)
            ) {
                result.append(' ')
                continue
            }
            result.appendCodePoint(codePoint)
        }
        return result.toString().replace(Regex("\\s+"), " ").trim()
    }
}
