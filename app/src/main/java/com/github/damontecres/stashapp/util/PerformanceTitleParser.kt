package com.github.damontecres.stashapp.util

/**
 * Title splitting for the gig / festival naming convention used by the GigVault library.
 *
 * Raw titles carry the metadata jammed into one string, e.g.
 *  - `Clip 261 - Love that burns - The Great British Rhythm & Blues Festival`
 *  - `Backwater Roll Blues Band - The Platform Tavern - 2016-05-01`
 *  - `Clip 004 - Backwater Roll Blues Band - Rock & Blues Festival - Butlins Skegness - January 2017`
 *  - `Clip 001 - Various Artists - Acoustic Movement - September 2016`
 *  - `The Running Man`
 *  - `Festie Man @ The Great British Blues Festival - Backwater Roll Blues Band`
 *
 * [PerformanceTitleParser.derive] turns them into [DerivedPerformanceInfo] so the scene can be written as
 * song title + artist (performer) + venue (studio) + festival (group) + date.
 *
 * The parser is pure Kotlin (no Android APIs) so it is unit tested against `src/test/resources/title-cases.json`;
 * `tools/TitleSplit/Invoke-TitleSplit.ps1` reads the same fixture to keep the PowerShell mirror honest.
 */

/** Tag applied to performances whose song is not known yet. */
const val NEEDS_SONG_TAG: String = "needs:song"

/** Title written when the song is unknown. `♪` sorts after A–Z, so unknown songs trail a title sort. */
const val UNKNOWN_SONG_MARKER: String = "♪ Unknown"

/** Custom field holding the title before splitting, so a split can always be undone. */
const val ORIGINAL_TITLE_FIELD: String = "original_title"

/** Custom field recording how much of the date is real: `day`, `month` or `year`. */
const val DATE_PRECISION_FIELD: String = "date_precision"

/** Custom field recording what the split decided, for auditing from the scene details page. */
const val TITLE_STATUS_FIELD: String = "title_status"

/** Custom field recording why a title needs a human look. */
const val TITLE_NOTES_FIELD: String = "title_notes"

/** True when [title] is the unknown-song marker (or starts with its music note). */
fun isUnknownSongTitle(title: String?): Boolean = title?.trim()?.startsWith("♪") == true

/** Server entity a name from a title maps onto. */
enum class EntityType { ARTIST, VENUE, FESTIVAL }

/** How much of the date is actually known. */
enum class DatePrecision { NONE, YEAR, MONTH, DAY }

/** What the split decided to do with a title. Only [READY] rows are safe to write automatically. */
enum class TitleStatus {
    /** Everything needed was derived; the row can be applied. */
    READY,

    /** Something ambiguous was found (unclassified repeated segment, text after the date, several song candidates). */
    REVIEW,

    /** Not a performance (vlog, interview, presenter clip) – leave the title alone. */
    NON_PERFORMANCE,

    /** Nothing at all could be derived – leave the title alone. */
    UNPARSEABLE,
}

enum class TitleConfidence { HIGH, MEDIUM, LOW }

/** An entity that does not exist on the server yet but is referenced by the title. */
data class ProposedEntity(val type: EntityType, val name: String)

/** A date found inside a title, always normalised to `yyyy-MM-dd` (missing parts filled with `01`). */
data class ParsedDate(val iso: String, val precision: DatePrecision, val note: String? = null)

/** Result of matching a title segment against the server's entities (or a promoted repeated segment). */
data class ResolvedEntity(val type: EntityType, val name: String, val known: Boolean)

/** Names already present on the server, used to recognise artists, venues and festivals inside a title. */
data class KnownEntities(
    val artists: List<String> = emptyList(),
    val venues: List<String> = emptyList(),
    val festivals: List<String> = emptyList(),
)

/**
 * One title split into structured metadata.
 *
 * [titleToApply] is null unless [status] is [TitleStatus.READY]; [needsSong] then says the song is still unknown and
 * [UNKNOWN_SONG_MARKER] is written instead of a real title.
 */
data class DerivedPerformanceInfo(
    val rawTitle: String,
    val song: String?,
    val artists: List<String>,
    val venue: String?,
    val festival: String?,
    val date: String?,
    val precision: DatePrecision,
    val leftovers: List<String>,
    val ignored: List<String>,
    val proposedEntities: List<ProposedEntity>,
    val status: TitleStatus,
    val confidence: TitleConfidence,
    val notes: List<String>,
) {
    val needsSong: Boolean get() = song == null && status == TitleStatus.READY

    val titleToApply: String? get() = if (status == TitleStatus.READY) song ?: UNKNOWN_SONG_MARKER else null

    /** True when the row has something worth writing at all */
    val hasChanges: Boolean
        get() =
            status == TitleStatus.READY &&
                (titleToApply != null || date != null || venue != null || festival != null || artists.isNotEmpty())
}

object PerformanceTitleParser {
    /** A title segment must occur at least this often before it is treated as an entity instead of a song. */
    const val DEFAULT_MIN_REPEATS: Int = 3

    // ---- normalisation ------------------------------------------------------

    private val ZERO_WIDTH = Regex("[\\u200B-\\u200D\\uFEFF\\u00AD]")
    private val WHITESPACE = Regex("\\s+")
    private val EXTENSION = Regex("\\.(?:mp4|mkv|mov|m4v|webm|avi|wmv|ts|mpg|mpeg)$", RegexOption.IGNORE_CASE)

    /** Leading `Clip 001 -`, `Clip 001.` etc. that Stash inherited from the file name */
    private val CLIP_NUMBER = Regex("^clip\\s*#?\\s*\\d{1,4}\\s*(?:[-–—:.]|$)\\s*", RegexOption.IGNORE_CASE)

    /** `1080x1920P`, `1920x1080`, `1080p`, `4K` – artefacts of the export settings */
    private val RESOLUTION = Regex(
        "\\b\\d{3,4}\\s*[xX×]\\s*\\d{3,4}\\s*[pPiI]?\\b|\\b(?:2160|1440|1080|720|480|360)\\s*[pPiI]\\b|\\b[248]\\s*[kK]\\b",
    )

    /** Camera operator / presenter, not a performing band */
    private val PRESENTER = Regex("\\bfestie\\s*man\\b", RegexOption.IGNORE_CASE)
    private val PRESENTER_IN_BRACKETS = Regex("\\(\\s*festie\\s*man\\s*\\)", RegexOption.IGNORE_CASE)

    /** `(1)`, `(2)` duplicate markers that some exports append */
    private val DUPLICATE_MARKER = Regex("\\s*\\(\\s*\\d{1,2}\\s*\\)\\s*$")

    /** ` - `, ` – `, ` — ` and ` | ` separate parts; unspaced dashes break words like `T-Bone` so they are ignored */
    private val SEPARATOR = Regex("\\s+(?:-{1,2}|~)\\s+|\\s*(?:—|–)\\s*|\\s*\\|\\s*")

    private val BLACKLIST_NAMES = setOf(
        "various artists",
        "various artist",
        "va",
        "v a",
        "tbc",
        "tba",
        "unknown",
        "guests",
        "guest",
        "festie man",
    )

    /** `Band A & Band B`, `Band A and Band B`, `Band A feat. Band B` – one segment, several performers */
    private val ARTIST_JOINERS = Regex("\\s+(?:&|and|/|\\+|feat\\.?|featuring|with)\\s+", RegexOption.IGNORE_CASE)

    private const val MONTH_ALTERNATION =
        "september|sept|sep|january|jan|february|feb|march|mar|april|apr|may|june|jun|july|jul|" +
            "august|aug|october|oct|november|nov|december|dec"

    private val MONTHS: Map<String, Int> =
        mapOf(
            "january" to 1, "jan" to 1,
            "february" to 2, "feb" to 2,
            "march" to 3, "mar" to 3,
            "april" to 4, "apr" to 4,
            "may" to 5,
            "june" to 6, "jun" to 6,
            "july" to 7, "jul" to 7,
            "august" to 8, "aug" to 8,
            "september" to 9, "sept" to 9, "sep" to 9,
            "october" to 10, "oct" to 10,
            "november" to 11, "nov" to 11,
            "december" to 12, "dec" to 12,
        )

    private val ISO_DATE = Regex("(?<!\\d)(\\d{4})-(\\d{1,2})-(\\d{1,2})(?!\\d)")
    private val ISO_MONTH = Regex("(?<!\\d)(\\d{4})-(\\d{1,2})(?![-\\d])")
    private val DAY_MONTH_YEAR =
        Regex("(?<!\\d)(\\d{1,2})\\s*[/.\\-\\u2044\\u2215]\\s*(\\d{1,2})\\s*[/.\\-\\u2044\\u2215]\\s*(\\d{2,4})(?!\\d)")
    private val MONTH_YEAR = Regex("\\b($MONTH_ALTERNATION)\\.?\\s*,?\\s*'?(\\d{4}|\\d{2})\\b", RegexOption.IGNORE_CASE)
    private val BARE_YEAR = Regex("^\\s*(\\d{4})\\s*$")

    /** Flattens whitespace / zero-width characters and normalises the slash variants used in dates. */
    fun normalize(raw: String?): String =
        (raw ?: "")
            .replace('\u00A0', ' ')
            .replace("\u2044", "/")
            .replace("\u2215", "/")
            .let { ZERO_WIDTH.replace(it, "") }
            .let { WHITESPACE.replace(it, " ") }
            .trim()
            .trim(',', ';', '-', ':')
            .trim()

    /** Removes the file-name artefacts ([EXTENSION], `Clip 001`, `1080x1920P`, `(Festie Man)`, `(1)`) from a title. */
    fun cleanTitle(raw: String?): String {
        var value = normalize(raw)
        value = EXTENSION.replace(value, "")
        value = CLIP_NUMBER.replace(value, "")
        value = PRESENTER_IN_BRACKETS.replace(value, " ")
        value = RESOLUTION.replace(value, " ")
        value = DUPLICATE_MARKER.replace(value, " ")
        return normalize(value)
    }

    /** True when the raw title looks like a presenter / vlog clip rather than a performance. */
    fun isPresentedClip(raw: String?): Boolean {
        val value = normalize(raw)
        val match = PRESENTER.find(value) ?: return false
        // `Festie Man` as the opening act of the title is the presenter; later on it can be a credited band member
        return match.range.first <= 24
    }

    /** Splits on the title separators, dropping empty parts. */
    fun splitSegments(text: String): List<String> =
        SEPARATOR
            .split(text)
            .map { normalize(it) }
            .filter { it.isNotEmpty() }

    // ---- dates --------------------------------------------------------------

    /**
     * Finds the first valid date in [segment] and returns it together with the text left over, so
     * `The Platform Tavern 2016-05-01` yields both the date and the venue.
     */
    fun extractDate(segment: String): Pair<ParsedDate, String>? {
        for (match in ISO_DATE.findAll(segment)) {
            val iso = toIso(match.groupValues[1].toInt(), match.groupValues[2].toInt(), match.groupValues[3].toInt())
            if (iso != null) return ParsedDate(iso, DatePrecision.DAY) to residual(segment, match)
        }
        for (match in ISO_MONTH.findAll(segment)) {
            val iso = toIso(match.groupValues[1].toInt(), match.groupValues[2].toInt(), 1)
            if (iso != null) return ParsedDate(iso, DatePrecision.MONTH) to residual(segment, match)
        }
        for (match in DAY_MONTH_YEAR.findAll(segment)) {
            val first = match.groupValues[1].toInt()
            val second = match.groupValues[2].toInt()
            val year = expandYear(match.groupValues[3].toInt()) ?: continue
            // UK gigs are day/month; swap only when the first number cannot be a day
            val swap = second > 12 && first <= 12
            val day = if (swap) second else first
            val month = if (swap) first else second
            val note = if (day <= 12 && month <= 12) "date_ambiguous" else null
            val iso = toIso(year, month, day)
            if (iso != null) return ParsedDate(iso, DatePrecision.DAY, note) to residual(segment, match)
        }
        val monthYear = MONTH_YEAR.find(segment)
        if (monthYear != null) {
            val month = MONTHS[monthYear.groupValues[1].lowercase()]
            val year = expandYear(monthYear.groupValues[2].toInt())
            val iso = if (month != null && year != null) toIso(year, month, 1) else null
            if (iso != null) return ParsedDate(iso, DatePrecision.MONTH) to residual(segment, monthYear)
        }
        val bareYear = BARE_YEAR.find(segment)
        if (bareYear != null) {
            val iso = toIso(bareYear.groupValues[1].toInt(), 1, 1)
            if (iso != null) return ParsedDate(iso, DatePrecision.YEAR) to residual(segment, bareYear)
        }
        return null
    }

    private fun residual(
        segment: String,
        match: MatchResult,
    ): String =
        normalize(
            segment.substring(0, match.range.first) + " " + segment.substring(match.range.last + 1),
        )

    private fun toIso(
        year: Int,
        month: Int,
        day: Int,
    ): String? {
        if (year !in 1900..2100 || month !in 1..12 || day < 1) return null
        val monthLength =
            when (month) {
                2 -> if (isLeapYear(year)) 29 else 28
                4, 6, 9, 11 -> 30
                else -> 31
            }
        if (day > monthLength) return null
        return "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"
    }

    private fun isLeapYear(year: Int): Boolean = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0

    private fun expandYear(value: Int): Int? =
        when {
            value in 1900..2100 -> value
            value in 0..99 -> 2000 + value
            else -> null
        }

    // ---- entity matching ----------------------------------------------------

    /** Lower-cased punctuation-free key used to compare names (`Rock & Blues` == `Rock and Blues`, `The X` == `X`). */
    fun entityKey(name: String): String =
        normalize(name)
            .lowercase()
            .replace('&', ' ')
            .let { AND_WORD.replace(it, " ") }
            .let { NON_ALPHANUMERIC.replace(it, " ") }
            .let { WHITESPACE.replace(it, " ") }
            .trim()
            .removePrefix("the ")
            .trim()

    private val AND_WORD = Regex("\\band\\b")
    private val NON_ALPHANUMERIC = Regex("[^a-z0-9]+")

    private val BLACKLIST_KEYS = BLACKLIST_NAMES.map { entityKey(it) }.toSet()

    private val FESTIVAL_WORDS =
        listOf("festival", "fest", "weekender", "fringe", "carnival", "gathering", "jamboree")

    private val VENUE_WORDS =
        listOf(
            "tavern", "hotel", "inn", "pub", "bar", "club", "hall", "rooms", "room", "arms", "pavilion",
            "theatre", "theater", "arena", "stadium", "park", "centre", "center", "venue", "brewery", "mill",
            "farm", "church", "stage", "marquee", "academy", "ballroom", "casino", "cellar", "cellars",
            "tap", "brewhouse", "barns", "skittle", "alehouse",
        )

    private val NON_SONG_WORDS =
        listOf(
            "festival", "fest", "weekender", "presents", "compilation", "highlights", "trailer", "interview",
            "vlog", "official video", "live at", "soundcheck", "backstage", "awards",
        )

    /** A repeated title segment that was resolved to an entity ([type] null = repeated but unrecognisable). */
    private data class Promotion(val type: EntityType?, val name: String, val repeats: Int)

    private fun nameMatches(
        candidate: String,
        knownName: String,
    ): Boolean {
        val a = entityKey(candidate)
        val b = entityKey(knownName)
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true
        // Containment only for reasonably long names, so `The 1865` cannot swallow unrelated text
        val shorter = if (a.length <= b.length) a else b
        val longer = if (a.length <= b.length) b else a
        return shorter.length >= 8 && longer.contains(shorter)
    }

    private fun bestMatch(
        candidate: String,
        names: List<String>,
    ): String? = names.filter { nameMatches(candidate, it) }.maxByOrNull { entityKey(it).length }

    // ---- fuzzy entity matching ----------------------------------------------
    // Only used as a second pass when an exact pass leaves several song candidates, so a title such as
    // `Rockin Chair 2016 - Big Boss Man - Band - Band @ Rocking Chair Festival (August 2016)` can still be split.

    /** Filler words that carry no identity, so they never block a match on their own. */
    private val FUZZY_STOPWORDS =
        setOf("the", "a", "an", "and", "of", "at", "in", "on", "to", "for", "with", "live", "presents")

    /** Tokens of a name that only say *what kind* of place it is (`… Festival`, `… Tavern`). */
    private val FUZZY_GENERIC_WORDS: Set<String> = (FESTIVAL_WORDS + VENUE_WORDS).map { entityKey(it) }.toSet()

    private val NUMBER_TOKEN = Regex("^\\d{1,4}$")

    /** A fuzzy name must keep at least this share of the longer name's words (`Rockin Chair` vs `Rocking Chair`). */
    private const val FUZZY_MIN_SIZE_RATIO = 0.6

    /**
     * Words of a name, compared case/punctuation-blind with filler words, type words (`festival`, `tavern`) and
     * numbers removed: `Rockin Chair 2016` -> `[rockin, chair]`, `Rocking Chair Festival` -> `[rocking, chair]`.
     */
    fun fuzzyTokens(name: String): List<String> =
        entityKey(name)
            .split(' ')
            .filter { it.isNotEmpty() }
            .filterNot { it in FUZZY_STOPWORDS }
            .filterNot { it in FUZZY_GENERIC_WORDS }
            .filterNot { NUMBER_TOKEN.matches(it) }
            .distinct()

    /**
     * True when two single words are close enough to be the same word (`rockin` / `rocking`, `tavrn` / `tavern`).
     * Public so [NameMatch] can rank online results with exactly the same tolerance the splitter uses.
     */
    fun closeToken(
        a: String,
        b: String,
    ): Boolean {
        if (a == b) return true
        if (a.length >= 4 && b.length >= 4 && kotlin.math.abs(a.length - b.length) <= 2) {
            if (a.startsWith(b) || b.startsWith(a)) return true
        }
        return a.length >= 5 && b.length >= 5 && editDistanceAtMost(a, b, 1)
    }

    /** Bounded Levenshtein check: true when the edit distance is at most [max]. */
    private fun editDistanceAtMost(
        a: String,
        b: String,
        max: Int,
    ): Boolean {
        if (kotlin.math.abs(a.length - b.length) > max) return false
        var previous = IntArray(b.length + 1) { it }
        var current = IntArray(b.length + 1)
        for (i in 1..a.length) {
            current[0] = i
            var rowMin = current[0]
            for (j in 1..b.length) {
                val substitution = previous[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1
                val value = minOf(current[j - 1] + 1, previous[j] + 1, substitution)
                current[j] = value
                if (value < rowMin) rowMin = value
            }
            if (rowMin > max) return false
            val swap = previous
            previous = current
            current = swap
        }
        return previous[b.length] <= max
    }

    /**
     * Lenient name comparison used only to break ties: every word of the shorter name must appear (allowing a typo,
     * a plural or a suffix such as `Rocking` for `Rockin`) in the longer one, and their sizes must be comparable.
     */
    fun fuzzyNameMatches(
        candidate: String,
        knownName: String,
    ): Boolean {
        val a = fuzzyTokens(candidate)
        val b = fuzzyTokens(knownName)
        if (a.size < 2 || b.size < 2) return false
        val (shorter, longer) = if (a.size <= b.size) a to b else b to a
        if (shorter.size < longer.size * FUZZY_MIN_SIZE_RATIO) return false
        if (shorter.none { it.length >= 4 }) return false
        return shorter.all { token -> longer.any { closeToken(token, it) } }
    }

    private fun bestFuzzyMatch(
        candidate: String,
        names: List<String>,
    ): String? = names.filter { fuzzyNameMatches(candidate, it) }.maxByOrNull { entityKey(it).length }

    /**
     * Matches [candidate] against the known entities. [fuzzy] adds the lenient comparison as a fallback; the exact
     * comparison always wins so canonical names that really are on the server stay preferred.
     */
    private fun resolveKnown(
        candidate: String,
        known: KnownEntities,
        fuzzy: Boolean = false,
    ): ResolvedEntity? {
        bestMatch(candidate, known.festivals)?.let { return ResolvedEntity(EntityType.FESTIVAL, it, true) }
        bestMatch(candidate, known.venues)?.let { return ResolvedEntity(EntityType.VENUE, it, true) }
        bestMatch(candidate, known.artists)?.let { return ResolvedEntity(EntityType.ARTIST, it, true) }
        if (!fuzzy) return null
        bestFuzzyMatch(candidate, known.festivals)?.let { return ResolvedEntity(EntityType.FESTIVAL, it, true) }
        bestFuzzyMatch(candidate, known.venues)?.let { return ResolvedEntity(EntityType.VENUE, it, true) }
        bestFuzzyMatch(candidate, known.artists)?.let { return ResolvedEntity(EntityType.ARTIST, it, true) }
        return null
    }

    private fun promoteType(name: String): EntityType? {
        val key = entityKey(name)
        if (FESTIVAL_WORDS.any { containsWord(key, it) }) return EntityType.FESTIVAL
        if (VENUE_WORDS.any { containsWord(key, it) }) return EntityType.VENUE
        return null
    }

    private fun containsWord(
        key: String,
        word: String,
    ): Boolean = Regex("(^| )${Regex.escape(word)}( |$)").containsMatchIn(key)

    private fun looksLikeSong(text: String): Boolean {
        val value = normalize(text)
        if (value.length !in 2..80) return false
        if (value.none { it.isLetter() }) return false
        val key = entityKey(value)
        if (key.isEmpty() || key in BLACKLIST_KEYS) return false
        return NON_SONG_WORDS.none { containsWord(key, entityKey(it)) }
    }

    // ---- engine -------------------------------------------------------------

    /**
     * Splits every title. Two passes: the first finds segments that repeat across the corpus, the second treats a
     * segment repeated at least [minRepeats] times as an entity instead of a song title (a band with 40 clips must
     * not become 40 songs named after the band).
     */
    fun derive(
        titles: List<String>,
        known: KnownEntities = KnownEntities(),
        minRepeats: Int = DEFAULT_MIN_REPEATS,
    ): List<DerivedPerformanceInfo> {
        if (titles.isEmpty()) return emptyList()
        val promotions = promoteRepeatedSegments(titles, known, minRepeats)
        return titles.map { parseTitle(it, known, promotions) }
    }

    /**
     * Splits one title. The exact pass is always tried first; only when it ends up ambiguous because several
     * segments could be the song does a second, fuzzy pass run, and even then its result is used only if it finds
     * the song. That keeps a venue/festival written a little differently (`Rockin Chair 2016` for
     * `Rocking Chair Festival`) from blocking the split, without letting fuzzy names win over a clean parse or
     * swallow the song entirely.
     */
    private fun parseTitle(
        raw: String,
        known: KnownEntities,
        promotions: Map<String, Promotion>,
    ): DerivedPerformanceInfo {
        val exact = parse(raw, known, promotions)
        if (exact.status != TitleStatus.REVIEW || "multiple_song_candidates" !in exact.notes) return exact
        val lenient = parse(raw, known, promotions, fuzzy = true)
        return if (lenient.status == TitleStatus.READY && lenient.song != null) lenient else exact
    }

    private fun promoteRepeatedSegments(
        titles: List<String>,
        known: KnownEntities,
        minRepeats: Int,
    ): Map<String, Promotion> {
        val seen = LinkedHashMap<String, MutableList<String>>()
        titles.forEach { title ->
            parse(title, known, emptyMap()).leftovers.forEach { segment ->
                val key = entityKey(segment)
                if (key.isNotEmpty() && key !in BLACKLIST_KEYS) {
                    seen.getOrPut(key) { mutableListOf() }.add(segment)
                }
            }
        }
        return seen.entries
            .filter { it.value.size >= minRepeats }
            .mapNotNull { entry ->
                val canonical = entry.value.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
                canonical?.let { entry.key to Promotion(promoteType(it), it, entry.value.size) }
            }.toMap()
    }

    private fun parse(
        raw: String,
        known: KnownEntities,
        promotions: Map<String, Promotion>,
        fuzzy: Boolean = false,
    ): DerivedPerformanceInfo {
        val cleaned = cleanTitle(raw)
        if (isPresentedClip(raw)) {
            return blank(raw, cleaned, TitleStatus.NON_PERFORMANCE, "presenter_clip")
        }
        if (cleaned.isEmpty()) return blank(raw, cleaned, TitleStatus.UNPARSEABLE, "empty_title")
        if (isUnknownSongTitle(cleaned)) return blank(raw, cleaned, TitleStatus.UNPARSEABLE, "already_processed")

        val notes = mutableListOf<String>()
        val atIndex = cleaned.indexOf('@')
        val hasAt = atIndex > 0 && atIndex < cleaned.length - 1
        val leftSegments = splitSegments(if (hasAt) cleaned.substring(0, atIndex) else cleaned)
        val rightSegments = if (hasAt) splitSegments(cleaned.substring(atIndex + 1)) else emptyList()

        var date: ParsedDate? = null
        var venue: String? = null
        var festival: String? = null
        var suspicious = false
        val artists = mutableListOf<String>()
        val leftoversLeft = mutableListOf<String>()
        val leftoversRight = mutableListOf<String>()
        val unresolved = mutableListOf<String>()
        val ignored = mutableListOf<String>()
        val proposed = mutableListOf<ProposedEntity>()

        for ((rawSegment, isLeft) in leftSegments.map { it to true } + rightSegments.map { it to false }) {
            var segment = rawSegment
            val dateResult = extractDate(segment)
            if (dateResult != null) {
                val (found, rest) = dateResult
                if (date == null) {
                    date = found
                    found.note?.let { notes += it }
                } else {
                    notes += "second_date_ignored:${found.iso}"
                }
                segment = rest
                if (segment.isEmpty()) continue
            }
            val key = entityKey(segment)
            if (key in BLACKLIST_KEYS) {
                ignored += segment
                notes += "blacklisted:$key"
                continue
            }
            // `Band A & Band B` in one segment
            val joined = ARTIST_JOINERS.split(segment).map { it.trim() }.filter { it.isNotEmpty() }
            if (joined.size > 1) {
                val resolvedParts = joined.map { it to resolveKnown(it, known, fuzzy) }
                if (resolvedParts.all { it.second?.type == EntityType.ARTIST }) {
                    resolvedParts.forEach { (_, entity) ->
                        val name = entity?.name ?: return@forEach
                        if (artists.none { entityKey(it) == entityKey(name) }) artists += name
                    }
                    continue
                }
            }
            val resolved = resolveKnown(segment, known, fuzzy)
            if (resolved != null) {
                if (fuzzy && !nameMatches(segment, resolved.name)) {
                    // Only visible so the operator can see which name the fuzzy pass picked
                    notes += "fuzzy_${resolved.type.name.lowercase()}:${resolved.name}"
                }
                when (resolved.type) {
                    EntityType.ARTIST ->
                        if (artists.none { entityKey(it) == entityKey(resolved.name) }) artists += resolved.name
                    EntityType.VENUE -> if (venue == null) venue = resolved.name else notes += "second_venue:$key"
                    EntityType.FESTIVAL ->
                        if (festival == null) festival = resolved.name else notes += "second_festival:$key"
                }
                continue
            }
            val promotion = promotions[key]
            if (promotion != null) {
                val target = promotion.type
                if (target == null) {
                    // Repeated everywhere, but not shaped like a venue/festival: a human must decide
                    notes += "unclassified_repeats:${promotion.repeats}"
                    unresolved += segment
                } else {
                    when (target) {
                        EntityType.ARTIST ->
                            if (artists.none { entityKey(it) == entityKey(promotion.name) }) artists += promotion.name
                        EntityType.VENUE ->
                            if (venue == null) venue = promotion.name else notes += "second_venue:$key"
                        EntityType.FESTIVAL ->
                            if (festival == null) festival = promotion.name else notes += "second_festival:$key"
                    }
                    if (proposed.none { it.type == target && entityKey(it.name) == key }) {
                        proposed += ProposedEntity(target, promotion.name)
                    }
                }
                continue
            }
            if (segment.none { it.isLetter() }) {
                // Looks like a mangled date such as `22.0-7.-17`; never guess
                suspicious = true
                notes += "unparsed_date_like"
            }
            if (isLeft) leftoversLeft += segment else leftoversRight += segment
        }

        val candidates = leftoversLeft.filter { looksLikeSong(it) }
        leftoversLeft.filterNot { looksLikeSong(it) }.forEach { notes += "not_a_song:$it" }
        val song = if (candidates.size == 1) candidates.first() else null
        if (candidates.size > 1) notes += "multiple_song_candidates"
        if (song != null && artists.isEmpty()) notes += "artist_missing"

        val status =
            when {
                leftoversRight.isNotEmpty() -> TitleStatus.REVIEW
                unresolved.isNotEmpty() -> TitleStatus.REVIEW
                suspicious -> TitleStatus.REVIEW
                candidates.size > 1 -> TitleStatus.REVIEW
                date == null && venue == null && festival == null && artists.isEmpty() && song == null ->
                    TitleStatus.UNPARSEABLE
                else -> TitleStatus.READY
            }
        if (status == TitleStatus.READY && song == null) notes += "song_unknown"

        val facts =
            (if (artists.isNotEmpty()) 1 else 0) +
                (if (venue != null || festival != null) 1 else 0) +
                (if (date != null) 1 else 0) +
                (if (song != null) 1 else 0)
        val confidence =
            when {
                status != TitleStatus.READY -> TitleConfidence.LOW
                artists.isNotEmpty() && (venue != null || festival != null) && date != null -> TitleConfidence.HIGH
                facts >= 2 -> TitleConfidence.MEDIUM
                else -> TitleConfidence.LOW
            }

        return DerivedPerformanceInfo(
            rawTitle = raw,
            song = song,
            artists = artists,
            venue = venue,
            festival = festival,
            date = date?.iso,
            precision = date?.precision ?: DatePrecision.NONE,
            leftovers = leftoversLeft + leftoversRight + unresolved,
            ignored = ignored,
            proposedEntities = proposed,
            status = status,
            confidence = confidence,
            notes = notes,
        )
    }

    private fun blank(
        raw: String,
        cleaned: String,
        status: TitleStatus,
        note: String,
    ): DerivedPerformanceInfo =
        DerivedPerformanceInfo(
            rawTitle = raw,
            song = null,
            artists = emptyList(),
            venue = null,
            festival = null,
            date = null,
            precision = DatePrecision.NONE,
            leftovers = emptyList(),
            ignored = if (cleaned.isEmpty()) emptyList() else listOf(cleaned),
            proposedEntities = emptyList(),
            status = status,
            confidence = TitleConfidence.LOW,
            notes = listOf(note),
        )

    /**
     * Maps a machine-readable parser note to a concise TV-friendly label.
     */
    fun humanReadableNote(note: String): String =
        when {
            note.startsWith("fuzzy_festival:") -> "Matched festival: ${note.substringAfter(":")}"
            note.startsWith("fuzzy_venue:") -> "Matched venue: ${note.substringAfter(":")}"
            note.startsWith("fuzzy_artist:") -> "Matched artist: ${note.substringAfter(":")}"
            note.startsWith("second_date_ignored:") -> "Extra date ignored (${note.substringAfter(":")})"
            note.startsWith("second_venue:") -> "Extra venue ignored"
            note.startsWith("second_festival:") -> "Extra festival ignored"
            note.startsWith("not_a_song:") -> "Not a song: ${note.substringAfter(":")}"
            note == "artist_missing" -> "Artist missing"
            note == "song_unknown" -> "Song unknown"
            note == "presenter_clip" -> "Presenter / non-performance clip"
            note == "empty_title" -> "Empty title"
            note == "already_processed" -> "Already marked"
            note.startsWith("blacklisted:") -> "Ignored: ${note.substringAfter(":")}"
            note == "unparsed_date_like" -> "Unparsed date-like text"
            note.startsWith("unclassified_repeats:") -> "Repeated unknown (${note.substringAfter(":")}x)"
            note == "multiple_song_candidates" -> "Multiple song candidates"
            else -> note
        }

    fun humanReadableNotes(notes: List<String>): String = notes.joinToString(" • ") { humanReadableNote(it) }
}

