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
fun isUnknownSongTitle(title: String?): Boolean =
    title
        ?.trim()
        ?.removePrefix(UNKNOWN_SONG_MARKER)
        ?.let { it.isEmpty() || it.startsWith("♪") } == true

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

