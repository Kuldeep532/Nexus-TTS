package com.nexus.tts

object TextFilter {
    private fun isEmoji(cp: Int): Boolean =
        cp in 0x1F000..0x1FAFF || cp in 0x2600..0x27BF || cp in 0x2B00..0x2BFF ||
        cp == 0xFE0F || cp == 0x200D || cp in 0x1F1E6..0x1F1FF || cp in 0xE0020..0xE007F

    fun apply(text: String, s: Settings): String {
        var t = text
        s.replacements.lines().forEach { line ->
            val i = line.indexOf('=')
            if (i > 0) t = t.replace(line.substring(0, i).trim(), line.substring(i + 1).trim())
        }
        val sb = StringBuilder()
        var i = 0
        while (i < t.length) {
            val cp = t.codePointAt(i); i += Character.charCount(cp)
            if (s.blockEmoji && isEmoji(cp)) continue
            if (s.blockSymbols && (Character.getType(cp) == Character.MATH_SYMBOL.toInt() ||
                    Character.getType(cp) == Character.OTHER_SYMBOL.toInt() || cp in "*#_~^\|<>[]{}".map { it.code })) { sb.append(' '); continue }
            sb.appendCodePoint(cp)
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }
}
