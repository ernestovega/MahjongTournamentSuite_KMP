package com.etologic.mahjongtournamentsuite.presentation.util

/**
 * Team names of a registration, which each person writes on its own (no captain since 2026-12-23, Ernesto). The server
 * puts two names with the same [teamNameKey] in the same team; [teamNameSuggestions] and [areSimilarTeamNames] catch the
 * other ways of writing it: an article more or less, and a typo or two.
 */
object TeamNames {
    /** Words that do not tell teams apart, in the languages of the app. */
    private val Articles = setOf(
        "the", "a", "an", "of", "el", "la", "los", "las", "lo", "un", "una", "de", "del", "le", "les", "l", "il", "gli", "i",
        "der", "die", "das", "den", "des", "o", "os", "as", "da", "do", "dos", "das", "het", "een", "van",
    )

    /** The form in which two names are the same team: lower case, without accents, spaces nor signs (as the server). */
    fun teamNameKey(name: String): String = normalizeSearchText(name)

    /** The key without its articles: «Los Dragones Rojos» and «Dragones rojos» have the same core. */
    private fun core(name: String): String {
        val words = name.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
        val kept = words.filter { normalizeSearchText(it) !in Articles }.ifEmpty { words }
        return normalizeSearchText(kept.joinToString(" "))
    }

    /** The typos that a name of this length can have and still be the same: one in 4 letters. */
    private fun typos(length: Int): Int = if (length < 4) 0 else maxOf(1, length / 4)

    /** True when [a] and [b] are probably the same team written in other ways. */
    fun areSimilarTeamNames(a: String, b: String): Boolean {
        val coreA = core(a)
        val coreB = core(b)
        if (coreA.isEmpty() || coreB.isEmpty()) return false
        if (coreA == coreB) return true
        return distance(coreA, coreB) <= typos(minOf(coreA.length, coreB.length))
    }

    /**
     * The names of [teams] that look like what the person is writing ([text]): the same start, the text inside the
     * name, or the same name with articles or a few typos. The closest first.
     */
    fun teamNameSuggestions(text: String, teams: List<String>): List<String> {
        val typed = core(text)
        if (typed.isEmpty()) return emptyList()
        return teams.mapNotNull { name ->
            val team = core(name)
            val rank = when {
                team == typed -> 0
                team.startsWith(typed) -> 1
                typed.length >= 2 && team.contains(typed) -> 2
                areSimilarTeamNames(text, name) -> 3
                typed.length >= 4 && distance(typed, team.take(typed.length)) <= typos(typed.length) -> 4
                else -> null
            }
            rank?.let { it to name }
        }.sortedWith(compareBy({ it.first }, { it.second.lowercase() })).map { it.second }
    }

    /** The edits (a letter added, taken out or changed) from [a] to [b]. */
    private fun distance(a: String, b: String): Int {
        var previous = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val current = IntArray(b.length + 1)
            current[0] = i
            for (j in 1..b.length) {
                val change = if (a[i - 1] == b[j - 1]) 0 else 1
                current[j] = minOf(previous[j] + 1, current[j - 1] + 1, previous[j - 1] + change)
            }
            previous = current
        }
        return previous[b.length]
    }
}
