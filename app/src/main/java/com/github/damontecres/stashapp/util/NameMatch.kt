package com.github.damontecres.stashapp.util

/**
 * Fuzzy name matching shared by the title splitter ([PerformanceTitleParser]), the music-service tagger
 * ([TaggerEngine]) and the venue/location finder, so a scraped or typed name only has to be spelled
 * *approximately* right before a second studio / tag / performer / place record is created.
 *
 * The comparison itself lives in [PerformanceTitleParser] (`fuzzyTokens`, `closeToken`, `fuzzyNameMatches`) so the TV
 * title splitter, the tagger and the location finder cannot drift apart. This object only adds the lookups the
 * callers need: a canonical pick with an ambiguity guard, a ranking score for online results, and the search word
 * used to pre-filter candidates on the server.
 */
object NameMatch {
    /** Normalised key: lower case, punctuation and diacritics removed (see [PerformanceTitleParser.entityKey]). */
    fun key(name: String): String = PerformanceTitleParser.entityKey(name)

    /** Distinctive words of [name]; filler words, type words (`festival`, `tavern`) and years are removed. */
    fun tokens(name: String): List<String> = PerformanceTitleParser.fuzzyTokens(name)

    /** Exact (case/punctuation-blind) or fuzzy match, identical to the comparison the title splitter uses. */
    fun matches(
        candidate: String,
        knownName: String,
    ): Boolean {
        val a = key(candidate)
        val b = key(knownName)
        if (a.isEmpty() || b.isEmpty()) return false
        return a == b || PerformanceTitleParser.fuzzyNameMatches(candidate, knownName)
    }

    /**
     * Canonical name out of [names] for [candidate]: an exact hit always wins, otherwise the single fuzzy hit is
     * returned. `null` when nothing matches, or when several *different* names match — ambiguous input is never
     * guessed, so the caller keeps its previous behaviour (create the new record / show the raw result).
     */
    fun best(
        candidate: String,
        names: List<String>,
    ): String? {
        if (names.isEmpty()) return null
        val key = key(candidate)
        names.firstOrNull { key(it) == key }?.let { return it }
        val fuzzy =
            names
                .filter { PerformanceTitleParser.fuzzyNameMatches(candidate, it) }
                .distinctBy { key(it) }
        return fuzzy.singleOrNull()
    }

    /**
     * Ranking score in `0..1` for online results (OSM places, Wikipedia / MusicBrainz festivals): how much of the
     * query the result covers, minus a small penalty for every extra word, so `The Two Pigs, Alton` sorts above
     * `The Pig & Whistle, Alton` for the query `Two Pigs Alton`.
     */
    fun similarity(
        query: String,
        text: String,
    ): Double {
        val q = tokens(query)
        val t = tokens(text)
        if (q.isEmpty() || t.isEmpty()) {
            val a = key(query)
            return if (a.isNotEmpty() && a == key(text)) 1.0 else 0.0
        }
        val matched = q.count { token -> t.any { PerformanceTitleParser.closeToken(token, it) } }
        if (matched == 0) return 0.0
        val coverage = matched.toDouble() / q.size
        val extra = (t.size - q.size).coerceAtLeast(0)
        return (coverage - extra * 0.02).coerceIn(0.0, 1.0)
    }

    /**
     * Word used to pre-filter candidates on the server (Stash `INCLUDES` is a substring match): the longest
     * distinctive word cut to 6 characters, so `Rockin Chair` also finds `Rocking Chair …` and the local fuzzy
     * comparison decides the rest. `null` when the name has no distinctive word at all.
     */
    fun searchTerm(name: String): String? {
        val token = tokens(name).filter { it.length >= 4 }.maxByOrNull { it.length } ?: return null
        return token.take(6)
    }
}
