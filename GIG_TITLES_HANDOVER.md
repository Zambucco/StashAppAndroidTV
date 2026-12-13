# Handover — GigVault "Gig titles" (performance title splitting & renaming)

Last updated: 2026-12-13 (state verified green; music APK `versionCode=150` installed on both TVs).

## 1. What this feature is

In **Music & Events mode**, titles on Stash 2 look like free text:

```
Rockin Chair 2016 - Big Boss Man - Backwater Roll Blues Band - Backwater Roll Blues Band @ Rocking Chair Festival (August 2016)
Shake Your Money Maker - Backwater Roll Blues Band - The Two Pigs - 2019-06-15
```

The feature splits a title into **song / artists / venue / festival / date** and then lets the user write the
**song** back as the scene title (`Utilities → Gig titles`). Everything else (artists, venue, festival, date) is
*derived and displayed only* — no performer/studio/group mutation yet (see §7).

The whole thing is:
- a pure Kotlin engine: `app/src/main/java/com/github/damontecres/stashapp/util/PerformanceTitleParser.kt`
- a TV UI on top: `app/src/main/java/com/github/damontecres/stashapp/ui/components/GigTitlesDialog.kt`
- a launcher button in `UtilitiesPage.kt` (Music & Events mode only)
- a shared test fixture + a PowerShell mirror so rules can be tested without a Gradle build.

## 2. Files

| File | State | Purpose |
| --- | --- | --- |
| `app/src/main/java/com/github/damontecres/stashapp/util/PerformanceTitleParser.kt` | modified (+506/−5) | The parser engine, statuses, confidence, notes, two-pass promotion, fuzzy fallback |
| `app/src/main/java/com/github/damontecres/stashapp/ui/components/GigTitlesDialog.kt` | new | TV dialog: sample scenes, derive, filter chips (All/Ready/Review/Unparsed/Skipped), per-row apply, "Apply all ready", open scene |
| `app/src/main/java/com/github/damontecres/stashapp/ui/pages/UtilitiesPage.kt` | modified (+31) | `showGigTitlesDialog` state, "Gig titles" button gated by `uiConfig.musicEventsMode`, `onOpenScene` navigation |
| `app/src/main/res/values/strings.xml` | modified | `gig_titles`, `gig_titles_subtitle` |
| `app/src/test/java/com/github/damontecres/stashapp/util/PerformanceTitleParserTest.kt` | new | 14 JUnit tests; reads the JSON fixture and also has hand-written assertions |
| `app/src/test/resources/title-cases.json` | new | 28 shared fixture cases (single source of truth for Kotlin **and** PowerShell) |
| `tools/TitleSplit/Invoke-TitleSplit.ps1` | new | PowerShell mirror of the parser (`#Requires -Version 7.0`), fixture verifier + ad-hoc CLI |

Nothing else in the repo references the parser (`GigTitlesDialog.kt:165` is the only `PerformanceTitleParser.derive(...)` caller).

## 3. Parser pipeline (Kotlin)

`PerformanceTitleParser.derive(titles, known, minRepeats = 3)` is the only public entry point.

1. **Promotion pass** — `promoteRepeatedSegments()`: parses every title strictly; any leftover segment that appears
   `>= minRepeats` times (and is not blacklisted) is promoted to an `Artist/Venue/Festival` "to create"
   (type guessed from word lists: `FESTIVAL_WORDS`, `VENUE_WORDS`). This is how unknown-but-recurring places/bands
   are recognised.
2. **Per-title pass** — `parseTitle()`:
   - run exact `parse(raw, known, promotions, fuzzy = false)`;
   - **only if** the result is `REVIEW` **and** notes contain `multiple_song_candidates`, run
     `parse(raw, known, promotions, fuzzy = true)`;
   - keep the fuzzy result only if `status == READY && song != null`, otherwise keep the exact result.
     → exact matching always wins, fuzzy can never swallow the song, fuzzy can never downgrade a clean parse.

Inside `parse()` per segment: strip leading `Clip NNN`/export suffixes → extract date (`extractDate`) → blacklist
check → `Band A & Band B` split (`ARTIST_JOINERS`) → `resolveKnown()` (festival → venue → artist) → proposed
entities → leftovers → song-candidate selection → confidence/status.

### Public types

```kotlin
enum class EntityType { ARTIST, VENUE, FESTIVAL }
enum class DatePrecision { NONE, YEAR, MONTH, DAY }
enum class TitleStatus { READY, REVIEW, NON_PERFORMANCE, UNPARSEABLE }
enum class TitleConfidence { HIGH, MEDIUM, LOW }
data class ProposedEntity(type, name)
data class ParsedDate(iso, precision, note)
data class ResolvedEntity(type, name, known)
data class KnownEntities(artists, venues, festivals)
data class DerivedPerformanceInfo(
    rawTitle, song, artists, venue, festival, date, precision,
    leftovers, ignored, proposedEntities, status, confidence, notes,
) {
    val needsSong get() = song == null && status == READY
    val titleToApply get() = if (status == READY) song ?: UNKNOWN_SONG_MARKER else null
    val hasChanges get() = status == READY && (titleToApply != null || date != null || venue != null || festival != null || artists.isNotEmpty())
}
```

Constants: `NEEDS_SONG_TAG = "needs:song"`, `UNKNOWN_SONG_MARKER = "♪ Unknown"`, `ORIGINAL_TITLE_FIELD = "original_title"`,
`DATE_PRECISION_FIELD`, `TITLE_STATUS_FIELD`, `TITLE_NOTES_FIELD`, `DEFAULT_MIN_REPEATS = 3`.

Only `READY` rows produce a `titleToApply`; `REVIEW` / `UNPARSEABLE` / `NON_PERFORMANCE` are never written.

### Notes vocabulary (machine-readable, shown raw in the dialog, joined by ` • `)

```
presenter_clip, empty_title, already_processed, blacklisted:<key>,
second_date_ignored:<iso>, unparsed_date_like,
second_venue:<key>, second_festival:<key>, unclassified_repeats:<n>,
not_a_song:<segment>, multiple_song_candidates, artist_missing, song_unknown,
fuzzy_festival:<Name>, fuzzy_venue:<Name>, fuzzy_artist:<Name>
```

`fuzzy_*` is new: it marks a segment that was only resolved by the lenient second pass (worth showing, and the
reason a previously `REVIEW` row became `READY`).

## 4. The fuzzy layer (the newest work)

Motivation: the same venue/festival is written differently in one title, e.g.
`Rockin Chair 2016` (first mention, unknown) vs `Rocking Chair Festival` (known group on the server). The exact pass
then has two "song candidates", so it returns `REVIEW / multiple_song_candidates` and the row is never applied.

Kotlin implementation (all `private` except the two helpers marked public for tests):

| Member | Purpose |
| --- | --- |
| `FUZZY_STOPWORDS` | `the a an and of at in on to for with live presents` — never identify anything |
| `FUZZY_GENERIC_WORDS` | `entityKey(FESTIVAL_WORDS + VENUE_WORDS)` → `festival`, `tavern`, `theatre`, … say only *what kind* of place |
| `NUMBER_TOKEN` | `^\d{1,4}$` — years/numbers never identify anything |
| `FUZZY_MIN_SIZE_RATIO = 0.6` | shorter name must keep ≥60 % of the longer name's token count |
| `fun fuzzyTokens(name)` (public) | `entityKey(name)` → split → drop stopwords, generic words, numbers → `distinct()` |
| `closeToken(a, b)` | equal, or (both ≥4 chars, length diff ≤2) prefix match, or (both ≥5 chars) Levenshtein ≤1 |
| `editDistanceAtMost(a, b, max)` | bounded Levenshtein DP with per-row early exit |
| `fun fuzzyNameMatches(candidate, knownName)` (public) | both sides ≥2 tokens, size ratio ≥0.6, one token ≥4 chars, every token of the shorter side matches some token of the longer side |
| `bestFuzzyMatch(candidate, names)` | first fuzzy match, longest `entityKey` wins (same tie-break as exact `bestMatch`) |
| `resolveKnown(candidate, known, fuzzy)` | exact festival → venue → artist first; **only when `fuzzy = true`** the same order with `bestFuzzyMatch` |
| `parse(..., fuzzy)` | threads the flag; emits `fuzzy_<type>:<Name>` note when a fuzzy match is used |
| `parseTitle(...)` | the exact-then-fuzzy wrapper described in §3 |

Examples that now pass:
- `Rockin Chair 2016 - Big Boss Man - Two Pigs Alton @ Rocking Chair Festival (August 2016)` → the first segment
  fuzzy-resolves to the known **Rocking Chair Festival**, `Big Boss Man` stays the song, `Two Pigs Alton` stays a
  leftover/venue proposal.
- `Shake Your Money Maker - Backwater Roll Blues Band - The Two Pigs - 2019-06-15` → clean exact split, no fuzzy needed.

Guard cases that must **not** change (covered by tests):
- `Big Boss Man - The Two Pigs` stays `READY` with the same result (no second pass runs).
- `Rockin Chair 2019 - Rocking Chair 2021 - Backwater Roll Blues Band` stays `REVIEW` + `multiple_song_candidates`
  with `song == null` (fuzzy would have produced a READY row with no song → rejected).

The PowerShell mirror has exact equivalents: `Get-FuzzyTokens`, `Test-LevenshteinAtMost`, `Test-CloseToken`,
`Test-FuzzyNameMatch`, `Find-BestFuzzyMatch`, fuzzy-aware `Resolve-KnownEntity`, `Convert-TitleInfo -Fuzzy`, and
`Convert-TitleInfoSafe` (the exact-then-fuzzy wrapper used by the fixture/corpus pass).
`$script:FuzzyGenericWords` must stay defined **below** `$script:BlacklistKeys` / `$script:FestivalWords` /
`$script:VenueWords` (line ~530) or the script fails at parse time.

Also fixed while doing this: artist de-duplication compared the segment key instead of `entityKey(name)`
(`if (artists.none { entityKey(it) == entityKey(name) })`), which duplicated
`Backwater Roll Blues Band - Backwater Roll Blues Band`. Fixed in both Kotlin and PowerShell.


## 5. UI: `GigTitlesDialog`

- `GIG_TITLE_SAMPLE_LIMIT = 500` scenes, `FindFilterType(sort = "date", direction = DESC)`.
- `KnownEntities` is built from the sampled scenes themselves: performers → artists, studios → venues, groups → festivals.
- `PerformanceTitleParser.derive(titled, known)` runs once per reload on `Dispatchers.IO`.
- Rows: `GigTitleRow(sceneId, info, applied)`; filter enum `ALL/READY/REVIEW/UNPARSEABLE/SKIPPED` with live counts.
- `applyRow()` → `MutationEngine(server).updateSceneTitle(sceneId, info.titleToApply)`; only the title is written today.
- `applyAllReady()` loops `readyRows`, reports `Applied n / failed m` via Toast + error text.
- Each card shows: raw title, derived summary (`summaryLine()`: song • artists & artists • venue • festival • date),
  the notes line, and apply / open-scene buttons. `onOpenScene` closes the dialog, then navigates to
  `Destination.Item(SCENE, id)`.
- Read-only servers: `canEdit = uiConfig.readOnlyModeDisabled` disables apply buttons.
- Launcher: `UtilitiesPage.kt` — a `Button` with `Icons.Default.PlayArrow` + `stringResource(R.string.gig_titles)`,
  rendered only `if (uiConfig.musicEventsMode)`.

## 6. Tests & verification (all green as of this handover)

```powershell
# PowerShell mirror against the shared fixture — must print "All 28 fixture cases match PerformanceTitleParser."
pwsh -NoProfile -File 'tools\TitleSplit\Invoke-TitleSplit.ps1'

# Kotlin parser tests (14 tests)
.\gradlew.bat :app:testStashDebugUnitTest --tests '*PerformanceTitleParserTest*' --console=plain -q

# Whole unit suite (required by AGENTS.md before/after changes)
.\gradlew.bat :app:testStashDebugUnitTest --console=plain -q
```

Observed: PS prints `All 28 fixture cases match PerformanceTitleParser.`; the test XML shows
`tests="14" skipped="0" failures="0" errors="0"`; the whole `testStashDebugUnitTest` exits `0`.
Check the XML directly if in doubt:
`app\build\test-results\testStashDebugUnitTest\TEST-*PerformanceTitleParserTest.xml`.

### Fixture format (`app/src/test/resources/title-cases.json`)

```json
{
  "_comment": "…keep both mirrors passing…",
  "known": { "artists": ["…"], "venues": ["…"], "festivals": ["…"] },
  "cases": [
    { "name": "…", "title": "…",
      "expect": { "status": "READY", "song": null, "artists": [], "venue": null, "festival": null,
                  "date": "2016-09-01", "precision": "MONTH", "confidence": "MEDIUM",
                  "needsSong": true, "leftovers": [], "notesContain": ["artist_missing"] } }
  ]
}
```

`expect` keys are optional; `leftovers` and `notesContain` are the strict ones (a stray leftover breaks the case).
`notesContain: []` asserts that no listed note substring is present.

The 28 cases include repeat families (`repeated … 1 of 4`, `… 2 of 4`, …) that must be verified together, because
promotion is corpus-wide: a segment only becomes a venue/festival proposal when it repeats ≥`MinRepeats` times.
`Invoke-TitleSplit.ps1` runs the whole `cases[]` array through `Invoke-TitleSplitCorpus` for exactly that reason.

Ad-hoc use of the mirror (no Gradle needed):

```powershell
pwsh -NoProfile -File 'tools\TitleSplit\Invoke-TitleSplit.ps1' `
  -TitlesFile titles.txt -Artists 'Backwater Roll Blues Band' -Venues 'The Two Pigs' -Festivals 'Rocking Chair Festival'

pwsh -NoProfile -File 'tools\TitleSplit\Invoke-TitleSplit.ps1' -Titles 'Big Boss Man - The Two Pigs' -MinRepeats 3
```


## 7. Known limitations / deliberately not done

1. **Only the song title is written back.** `artists`, `venue`, `festival`, `date` are derived and shown but never
   applied to performers/studio/groups/date. `proposedEntities` is surfaced but not created on the server.
2. The date is displayed as the normalised ISO string; precision is carried in `DerivedPerformanceInfo.precision`
   (missing parts are filled with `01`) — writing it must respect `DATE_PRECISION_FIELD`.
3. Notes are rendered raw (`fuzzy_festival:Rocking Chair Festival`). A prettifier was considered, not written — the
   note keys are stable, so `notes.filter { it.startsWith("fuzzy_") }` can be mapped to human text in the dialog.
4. In the `Band A & Band B` branch (`ARTIST_JOINERS`) a fuzzy hit does not add a `fuzzy_artist` note (only the
   single-segment path does). Cosmetic inconsistency.
5. `GIG_TITLE_SAMPLE_LIMIT = 500` (newest by date). Older performances are invisible to the dialog; there is no
   pagination, no per-server cache and no "rescan".
6. Fuzzy thresholds are global constants tuned on the Stash 2 corpus (`Rockin`/`Rocking`, `Two Pigs`).
   "≥2 tokens per side" + `FUZZY_MIN_SIZE_RATIO = 0.6` means single-word names can never fuzzy-match — by design
   (too risky), but it also means `Tavern` vs `Tavrn` will not resolve.
7. `needsSong` rows apply `UNKNOWN_SONG_MARKER` (`♪ Unknown`) instead of leaving the title untouched — intended,
   paired with the `needs:song` tag, but confirm with the user before mass-applying.
8. **The `stash` (adult) flavor was not rebuilt/deployed** with this change; only the `music` flavor APK was built and
   pushed. The parser is shared code, so `:app:assembleStashSideBySide` needs a run before that APK is current.

## 8. Build & deploy status

```powershell
.\gradlew.bat :app:compileStashDebugKotlin :app:assembleMusicSideBySide --console=plain    # ✔ BUILD OK
powershell -NoProfile -File .\scripts\deploy-tv.ps1 -Flavor music                        # ✔ both devices
```

- Artifact: `app\build\outputs\apk\music\sideBySide\GigVault-sideBySide-1.0.2-25-g347c28c7-150-armeabi-v7a.apk`
  (push the `armeabi-v7a` variant: the Homatics box reports `armeabi-v7a,armeabi` only).
- Verified installed: **`com.github.damontecres.stashapp.music.debug` versionCode=150** on
  `192.168.1.134:5555` (Homatics R 4K Plus) and `adb-08151HFDD06SWM-kqouEp._adb-tls-connect._tcp` (Chromecast 4K).
- The adult package `com.github.damontecres.stashapp.debug` is still `versionCode=149` — expected, not rebuilt.
- Build timing: `assembleMusicSideBySide` takes ~10 min here (R8 `minifyMusicSideBySideWithR8`,
  `lintVitalMusicSideBySide`, Compose mapping). Launch it and tail its log; do **not** queue `Start-Sleep` polls in the
  same terminal — they run behind the build and look like a hang.

## 9. Suggested next steps (for Antigravity)

1. Add a fixture case for the `Two Pigs Alton` variant (fuzzy venue + an extra unknown token) and decide whether the
   extra token becomes a venue proposal or a `REVIEW` note.
2. Render a human-readable note line in `GigTitlesDialog` (map `fuzzy_*`, `second_*`, `not_a_song`, `artist_missing`).
3. Apply the derived metadata: performers, studio (venue), groups (festival), date with
   `DATE_PRECISION_FIELD`/`ORIGINAL_TITLE_FIELD` — behind an explicit "apply metadata" toggle, never automatic.
4. Surface `proposedEntities` with a "create" action (venue/festival/artist) for Stash 2.
5. Scan beyond 500 scenes (date cursor / pagination) with progress + cancel.
6. Keep the PowerShell mirror in lock-step: every rule change lands in `Invoke-TitleSplit.ps1` **and** the fixture in
   the same commit; run both verifiers (§6) before deploying.
7. Commit: `PerformanceTitleParser.kt`, `GigTitlesDialog.kt`, `UtilitiesPage.kt`, `strings.xml`, the test, the fixture,
   `tools/TitleSplit/` and this file (`GIG_TITLES_HANDOVER.md`) belong in one commit — all are currently
   uncommitted / untracked. Note `docs/` is in `.gitignore`, which is why this handover lives at the repo root.

## 10. Gotchas

- **Never uninstall / clear app data** to install an APK — `install -r` only (AGENTS.md). On a signature clash, stop.
- The music package is `com.github.damontecres.stashapp.music.debug`, **not** `…stashapp.debug` (adult flavor).
  Dumping the wrong package shows the stale 149 install and looks like a failed deploy.
- The parser is pure JVM code: iterate with the PowerShell mirror / unit tests, not APK builds (mirror ≈1 s, APK ≈10 min).
- The `editor` tool rejects single writes >6000 characters — insert in chunks.
- `search_codebase` timed out repeatedly on this repo; use
  `Get-ChildItem -Recurse -Include *.kt | Select-String -Pattern …` instead.
## 11. Reuse outside the parser: music-service tagging + location finder

The fuzzy comparison is no longer only the splitter's tie-breaker. It now backs two other flows that used to match
names with `equals(ignoreCase = true)` only, which is what produced duplicate studios/tags/performers whenever a
MusicBrainz/Setlist.fm/Discogs release spelled a venue differently.

**New: `app/src/main/java/com/github/damontecres/stashapp/util/NameMatch.kt`**

| Function | Purpose |
|---|---|
| `key(name)` / `tokens(name)` | Thin delegates to `PerformanceTitleParser.entityKey` / `fuzzyTokens` — one source of truth. |
| `matches(candidate, known)` | Exact key **or** `PerformanceTitleParser.fuzzyNameMatches` (same tolerance as the splitter). |
| `best(candidate, names)` | Exact wins; otherwise the **single** fuzzy hit; several different hits ⇒ `null` (ambiguous is never guessed). |
| `similarity(query, text)` | `0..1` coverage score used to sort online results, with a small penalty per extra word. |
| `searchTerm(name)` | Longest distinctive word cut to 6 chars (`rockin`), used as the server-side `INCLUDES` pre-filter so both spellings are returned. |

`PerformanceTitleParser.closeToken` was made public (Kdoc updated) so `NameMatch` ranks results with the identical
`rockin`/`rocking` tolerance — no behaviour change inside the parser.

**Tagging via the music services — `util/TaggerEngine.kt`**

- `findOrCreateStudio` and `findOrCreateTag` no longer inline an `EQUALS` lookup; they call the new
  `existingStudioId(name)` / `existingTagId(name)`: exact first, then `INCLUDES(searchTerm)` + `NameMatch.best`.
- `createPerformerFromScraped` now calls `existingPerformerId(name, aliases)`: exact matches for the scraped name **and
  its aliases** first, then one fuzzy pass. So `Rockin Chair 2016` + `Rocking Chair Festival` resolve to one studio and
  `Backwater Roll Blues Band` + `the backwater roll blues bands` to one performer instead of two.
- Ambiguity guard: if two different existing names fuzzy-match, the engine keeps the old behaviour (create the new
  record) rather than merging two real venues/bands into one.
- Cost: at most two extra queries per scraped studio/tag/performer, and only on the create path (`createMissing`),
  i.e. only for names that missed the exact lookup.

**Location finder — `ui/components/LongClicker.kt`**

- `locationLookupEdit`: OSM Nominatim results are now sorted by `NameMatch.similarity(query, displayName)`, so typing
  `Two Pigs Alton` offers `The Two Pigs, Alton, Hampshire` above `The Pig & Whistle, Alton`. The raw result count in
  `location_pick_address` follows the sorted list.
- `lookupFestivalOnline`: Wikipedia + MusicBrainz festival candidates are sorted the same way against the group name,
  so a festival stored as `Rockin Chair` still surfaces `Rocking Chair Festival` first.

**Verification**

```powershell
.\gradlew.bat :app:testStashDebugUnitTest --console=plain        # ✔ 434 tests, 0 failures (incl. NameMatchTest, 6 tests)
.\gradlew.bat :app:compileMusicSideBySideKotlin --console=plain  # ✔ BUILD OK
& .\tools\TitleSplit\Invoke-TitleSplit.ps1                       # ✔ "All 29 fixture cases match"
```

`NameMatchTest` pins the rules the two callers depend on: exact beats fuzzy, a misspelt venue resolves, ambiguous
names are refused, single words never fuzzy-match (`Tavrn` ≠ `Tavern`), `similarity` ordering, and `searchTerm`
returning the same `rockin` for both spellings.

## 12. Unraid container side — done: `entityDedupe` plugin on Stash 2

**Correction to every earlier note in this file:** the box *is* reachable. `ssh unraid` works from this workstation
(key auth; `~/.ssh/config` → `Host unraid`, `192.168.1.172`, user `root`, `id_ed25519`), and `docker ps` shows every
container. Only SMB (`\\192.168.1.172\appdata`) is access-denied for the Windows user — SSH is the path in. `scp`
hangs (silently, no error); upload with `(Get-Content -Raw .\local.py) | ssh unraid "cat > '/mnt/user/appdata/...'"`.

What the container actually is:

- `stash2` = `stashapp/stash` **v0.31.1**; `/root/.stash` ⇄ `/mnt/user/appdata/stash2`; host port 10000 → 9999.
- `custom.js` = GigVault branding + nav order; `fill_titles.py` = fills empty titles from filenames.
- `plugins/` = `bulkImportPerformers`, `folderSort`, `community/{qxSceneCard, renamefile, stashAppAndroidTvCompanion}`.
- **No title/venue parsing code exists server-side**, so there was never a `searchTerm`/`best` to patch there. Stash's
  core is Go, and a plugin cannot intercept "studio created" from the web UI — the equivalent lever is *report + repair*.

### `tools/stash-plugins/entityDedupe/` (new, in this repo)

- `entityDedupe.py` — 1:1 port of `entityKey` / `fuzzyTokens` / `closeToken` / `fuzzyNameMatches` (ratio `0.6`,
  2-char prefix tolerance, edit distance ≤1 for 5+ letter words, filler/type words and numbers dropped), plus the
  deliberate whole-library additions:
  - two **single-word** names of 6+ letters that are a plural/typo apart are duplicates (`Wonkydonk`/`Wonkydonks`) —
    the splitter's "two tokens or nothing" rule can never catch those;
  - **conflicting** numbers block a merge (`…2016` vs `…2015`); a year on only one side does not
    (`Rockin Chair 2016` ↔ `Rocking Chair Festival`).
- Two tasks: `Report duplicate names` (read-only) and `Merge duplicate names` (refuses unless `confirm=yes`).
- Merge policy: keep the entry with most scenes, tie → lowest id. Performers → `performerMerge`, tags → `tagsMerge`.
  **v0.31.1 has no `studioMerge`**, so a studio drop is: scenes/galleries/groups re-pointed with
  `bulkSceneUpdate`/`bulkGalleryUpdate`/`bulkGroupUpdate`, then `studioDestroy`.
- `test_entityDedupe.py` — 13 unit tests mirroring `NameMatchTest.kt` plus the merge plumbing (fake client).

### Installed & verified (2026-12-13)

- Copied to `/mnt/user/appdata/stash2/plugins/entityDedupe` (`chown -R 99:users`), then `mutation{reloadPlugins}` →
  Settings → Tasks lists **Entity Dedupe** with both tasks, `enabled: true`.
- `python -m unittest test_entityDedupe` → **13/13 OK** on the workstation (3.14) *and* inside the container (3.11).
- Live report through Stash's own runner: studios 38 / performers 38 / tags 12 → **0 duplicate groups** (library is
  clean today); the merge task logs `mode=merge but confirm is not 'yes': reported only, nothing changed`.
- `findScenes(scene_filter:{studios:{value:["49"], modifier:EQUALS}})` → 6 = studio 49's `scene_count`, so the
  reassignment filters used by the studio merge are correct.

### Operating notes

- Run it from Settings → Tasks, or `runPluginTask(plugin_id:"entityDedupe", task_name:"Report duplicate names")`.
- Read output with `ssh unraid "docker logs stash2 --tail 40 | grep 'Entity Dedupe'"`.
- `stashapi.log.info()` takes **one** string — the plugin wraps it in `_info`/`_error`; printf-style args kill the task.
- Run `Report` after any big import/scan; `Merge` only when the report looks right, since it is not reversible.
- Division of labour: the app stops duplicates at creation (`NameMatch` in `TaggerEngine`/`LongClicker`); the plugin
  catches everything created outside the app (web UI Scrape, Tagger, `bulkImportPerformers`, folder watchers).


