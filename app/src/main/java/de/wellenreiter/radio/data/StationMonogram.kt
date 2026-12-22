package de.wellenreiter.radio.data

/** Deterministic monogram text and background color for stations without a logo image. */
internal object StationMonogram {
    private val palette = intArrayOf(
        0xFF00796B.toInt(),
        0xFF1976D2.toInt(),
        0xFF7B1FA2.toInt(),
        0xFFC2185B.toInt(),
        0xFFD84315.toInt(),
        0xFF00695C.toInt(),
        0xFF4527A0.toInt(),
        0xFF2E7D32.toInt(),
        0xFFAD1457.toInt(),
        0xFF00838F.toInt(),
    )

    fun text(name: String): String {
        val words = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return "?"
        val first = words.first().firstOrNull { it.isLetterOrDigit() } ?: return "?"
        return if (words.size >= 2) {
            val second = words[1].firstOrNull { it.isLetterOrDigit() }
            if (second != null) "$first$second".uppercase() else name.trim().take(2).uppercase()
        } else {
            name.trim().take(2).uppercase()
        }
    }

    fun colorArgb(name: String): Int {
        val hash = name.hashCode().let { it xor (it ushr 16) } and 0x7fffffff
        return palette[hash % palette.size]
    }
}
