package com.example.myapplication.legal

import java.text.Normalizer

/** Basic client-side check for public nicknames shown in the leaderboard. */
object Nickname {
    private val allowed = Regex("^[\\p{L}\\p{N} ._-]{3,20}$")
    private val blocked = listOf(
        "kurw", "chuj", "huj", "pierdol", "jeb", "pizd", "cipa", "cipk", "kutas", "fiut", "szmat", "dziwk", "spierd", "zjeb",
        "pedal", "cwel", "debil", "idiot", "fuck", "shit", "bitch", "cunt", "dick", "nigg", "fag", "whore", "nazi", "hitler",
        "admin", "moderator",
    )

    private fun normalized(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace('ł', 'l')
        .replace('0', 'o').replace('1', 'i').replace('3', 'e').replace('4', 'a').replace('5', 's').replace('@', 'a')
        .replace(Regex("[^a-z]"), "")

    /** Returns an error message, or null when the nickname is acceptable. */
    fun validate(raw: String): String? {
        val s = raw.trim()
        return when {
            s.length < 3 -> "Pseudonim musi mieć co najmniej 3 znaki."
            !allowed.matches(s) -> "Dozwolone są litery, cyfry, spacja oraz . _ -"
            blocked.any { it in normalized(s) } -> "Ten pseudonim jest niedozwolony. Wybierz inny."
            else -> null
        }
    }
}
