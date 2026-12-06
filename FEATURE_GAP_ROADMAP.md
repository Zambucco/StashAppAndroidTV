# Feature Gap Roadmap: Android TV Stash Client vs. Stash v0.32.0 + StashUI

> **Status:** Planning document. No app code was changed to produce it.
> **Date:** 2026-12-06
> **Baseline:** app `UseNewUI = true` (Compose TV) with a Leanback fallback. The `stash-server` submodule is at `v0.32.0` (`9e9ad9726`, DB schema 86).
> **Path shorthand:** `PKG/` = `app/src/main/java/com/github/damontecres/stashapp/`, `GQL/` = `app/src/main/graphql/`.
> **How this was built:** three research reports (local code inventory, server schema catalog, StashUI UX survey) were turned into a gap list. DeepSeek wrote a first draft from that list. Every claim was then checked against the code, and the draft was corrected. DeepSeek's errors fixed here include made-up file paths, features that already exist (image tag/performer editing, studio parent editing, rating precision), key mappings that clash with `PlaybackKeyHandler`, and putting filter criteria in the wrong phase.

---

## 1. Executive Summary

The client already covers most of what a viewer does day to day. It has customisable home rows, typed filters with saved filters, global search, tabbed detail pages, and a mature Media3 player. The player handles codec gating, transcode fallback, resume tracking, markers, sprite scrubbing, speed, audio/subtitle tracks and GL video effects. O-counter and rating controls exist, and long-press menus already handle most single-item edits.

The remaining gaps fall into four groups:

1. **Visual signals that are fetched but never shown:** marker ticks on the seek bar, interactive heatmaps, organized badges, `custom_fields`, `production_date`, and the group back cover.
2. **Remote-key coverage:** `Menu` and `Info` keys and digit keys are unused during playback, and there is no voice search. There is also no rating, A-B loop, marker skip or stream switcher inside the player.
3. **Browsing depth:** you can't delete or rename saved filters, there are no Continue Watching or Recently Played rows, many v0.31–0.32 criteria and sorts are missing, sub-studio/sub-group toggles are stubbed out with TODOs, and gallery chapters are not supported at all.
4. **Light curation for power users:** organized toggles, gallery chapters, sub-group ordering, gallery membership, tag parents, and setting a scene cover from the player.

The plan delivers these in **4 phases**, and each phase can ship on its own. Server admin work (scan/generate/identify/clean, the tagger, bulk edits, merges, file operations, plugins/scrapers, migrations, SQL) is **excluded**. That work belongs in the web UI, not at 10 feet.

---

## 2. Current-State Snapshot (already implemented, so not proposed again)

| Area | What exists | Key files |
|---|---|---|
| Navigation shell | 25 `Destination`s. Compose `NavDrawer` (Navigation Reimagined, not Jetpack `NavHost`) plus Leanback fallback. Pin, SettingsPin, ReleaseChangelog and LicenseInfo are still Leanback `Fragment`s. | `PKG/navigation/Destination.kt`, `PKG/ui/nav/DestinationContent.kt`, `PKG/navigation/NavigationManagerCompose.kt` |
| Home | Server `frontPageContent` rows (recently added/released `CustomFilter` + `SavedFilter`), `CustomiseHomePage` (reorder/add/remove/reset), `ServerStatsRow` | `PKG/ui/pages/MainPage.kt`, `PKG/util/FrontPageParser.kt`, `PKG/ui/pages/CustomiseHomePage.kt` |
| Grids & filters | Paginated grids. 8–29 sort options and 4–33 criteria per type. A–Z jump (Tag/Group/Performer/Studio). Scene quick filter (All/Unwatched/Watched/Favourites tag/Markers). `CreateFilterScreen` with live count. `SaveFilter` incl. overwrite. Seeded random sort. | `PKG/ui/pages/FilterPage.kt`, `PKG/ui/components/StashGrid.kt`, `PKG/filter/FilterOption.kt`, `PKG/data/SortOption.kt`, `PKG/ui/components/filter/CreateObjectFilter.kt`, `PKG/ui/components/SavedFiltersButton.kt` |
| Search | Parallel, debounced search over 8 types with category chips. `SearchForDialog` with Room recent searches and inline create. | `PKG/ui/pages/SearchPage.kt`, `PKG/ui/components/EditTextBox.kt` |
| Detail pages | Scene, plus `TabPage` for Performer (incl. Appears With) / Studio (Subsidiary) / Tag (parent/sub rows) / Group (containing/sub-groups) / Gallery / Marker. Scene suggestions row. | `PKG/ui/pages/*Page.kt`, `PKG/ui/components/TabPage.kt` |
| Cards | Scene: resume progress bar, studio logo/text, rating label, duration/resolution, `scene_index` badge, video preview on focus. Gallery: image cycling. | `PKG/ui/cards/*.kt` |
| Playback | ExoPlayer, `CodecSupport` direct-play gating, runtime transcode fallback, external players with result-based resume, `sceneSaveActivity` every 10 s, finish behaviour, **speed menu**, **audio and subtitle track selection**, subtitle-gen plugin, VTT sprite scrubbing (Compose), marker row (focuses next marker), create marker, marker/scene playlists, GL effects, 1–4× zoom/pan, O-counter in the player | `PKG/ui/components/playback/PlaybackPageContent.kt`, `PlaybackControls.kt`, `PlaybackOverlay.kt`, `PKG/playback/*` |
| Remote keys | Play/Pause/FF/RW/Next/Prev (`seekToNext/Previous`), Channel/Page up/down (grid paging), long-hold Up/Down for playlist prev/next. `Menu` is handled **only** in `ImagePage`. | `PKG/ui/components/playback/KeyIdentifier.kt`, `PlaybackPageContent.kt#PlaybackKeyHandler` |
| Quick actions | O-counter +1 / long-press inc/dec/reset (scene, image). Ratings via `Rating100` honour server `ratingSystemOptions` (`ComposeUiConfig.starPrecision`). Long-press menus: play/resume/restart, watched/unwatched, clear resume, favourite (tag-based), tag scene, set studio, add performer/gallery/group, edit title, delete, set gallery cover, set performer image, auto-tag, upscale queue. | `PKG/ui/components/LongClicker.kt`, `PKG/ui/components/Rating.kt`, `PKG/ui/pages/SceneDetailsPage.kt` |
| Curation already present | Scene tags/performers/groups/galleries/studio. Image tags/performers/studio/galleries/rating (`MutationEngine.updateImage`, `ImageOverlay`). Studio parent (`StudioPage.kt:201`). Marker create/delete/timestamp/tags (`MarkerTimestampPage`). Gallery cover. | `PKG/util/MutationEngine.kt` |
| Images | Slideshow with zoom/pan/rotate/filters, O-counter, screensaver (`StashDreamService`) | `PKG/ui/pages/ImagePage.kt` |
| Admin features already shipped (out of scope here) | Utilities page (scan/generate/plugin tasks/folder browser), job queue + `JobProgress` subscription, Scene/Performer tagger dialogs, Discover hub (Stash-Box + Whisparr), companion plugin install. Read-only PIN mode gates mutations. | `PKG/ui/pages/UtilitiesPage.kt`, `PKG/ui/components/TaggerDialogs.kt` |

**Known debt (scheduled in Phase 1):** `GalleryDataSupplier.kt:20` and `ImageDataSupplier.kt:21` return `DataType.TAG`. `StashDreamService` hardcodes `60.seconds`. Legacy `StashPreviewLoader` assumes a 9×9 sprite grid. `StudioPage.kt:464` has `subToggleLabel = null // TODO`, and `GroupPage.kt:335` is missing `onSubToggleCheck`. `VideoFilter.kt` image matrices lack hue and blur. `AlphabetSearchUtils` MARKER calls `TODO()` (guarded). Choosing the MPV backend crashes in default builds (stub). `SystemStatusQuery` is unused.

---

## 3. Gap Matrix

Decision key: **Include** = port as-is. **Adapt** = port with a TV-specific redesign. **Exclude** = not for TV (rationale in §5).

| ID | Feature (missing / partial) | Server support | StashUI reference | TV decision | Phase |
|---|---|---|---|---|---|
| G1 | Marker ticks + range bars on the player seek bar (partial: there is only a separate marker row) | `Scene.scene_markers{seconds,end_seconds,primary_tag}` (already in `FullSceneData`); `/scene/{id}/vtt/chapter` | `ScenePlayer/markers.ts` (dots, MWIS range bars, SHA-256 tag colours) | Include | 2 |
| G2 | Interactive heatmap strip (cards + seek bar), fetched but unused | `Scene.interactive`, `interactive_speed`, `paths.interactive_heatmap` → `/scene/{id}/interactive_heatmap` (PNG 1280×60) | `GridCard.tsx` heatmap; `ScenePlayerScrubber .scrubber-heatmap` | Include (only when `interactive_speed != null`) | 1 (card) / 2 (seek bar) |
| G3 | Organized badge + consistent favourite/rating overlays on all 8 card types | `organized` (Scene/Image/Gallery/Studio), `favorite`, `rating100` | `RatingBanner.tsx`, `FavoriteIcon`, `faBox` popover | Adapt (corner glyphs, no diagonal ribbon) | 1 |
| G4 | Universal quick-action drawer on `Menu` key (only `ImagePage` handles `Menu` today) | Existing mutations | Right-click / `...` operations menus | Adapt | 1 |
| G5 | Voice search | `FindFilterType.q` (AND, `OR`/`\|`, `-term`, `"phrase"`) | `/` focus search bar | Adapt (`RecognizerIntent.ACTION_RECOGNIZE_SPEECH`) | 3 |
| G6 | Group front/back cover toggle | `Group.back_image_path`, `/group/{id}/backimage` | `Group.tsx` `faRefresh` toggle | Include | 1 |
| G7 | Overscan-safe layout + focus-restoration audit (incl. the 4 Leanback fragments) | n/a | n/a | Include | 1 |
| G8 | Full Stats screen (partial: `ServerStatsRow`) | `stats { total_play_duration, total_o_count, scenes_played, total_play_count, sizes… }` | `Stats.tsx` | Adapt (read-only page) | 3 |
| G9 | Show `custom_fields` + `production_date` on detail pages | `custom_fields: Map!` on 7 entities (v0.31); `Scene.production_date` (v0.32) | `SceneDetailPanel.tsx` custom fields | Include (read-only) | 1 |
| G10 | Rate from inside the player (the overlay has no rating control today) | `sceneUpdate(rating100)` | `r`+digits hotkey; inline rating popup (`stash-player-extras`) | Adapt (drawer action + digit keys on Scene details) | 2 |
| G11 | Next/previous marker skip | `scene_markers` (already fetched) | Community `[` / `]` | Include | 2 |
| G12 | A-B loop, "loop this marker", auto-loop short videos | Client-side; `configuration.interface.maximumLoopDuration` | `l` / `Shift+L`, `onLoopMarker` | Adapt | 2 |
| G13 | Digit keys 0–9 jump to 0–90 % | Client-side | Player `0`–`9` | Include (no-op on remotes without digits) | 2 |
| G14 | Switch stream/quality mid-playback (partial: only pre-play Direct/Transcode buttons + auto fallback) | `sceneStreams` (already fetched in `FindScenes.graphql`), `/scene/{id}/stream[.mp4\|.m3u8\|.mpd]?resolution=` | `source-selector.ts` | Adapt | 2 |
| G15 | Play/O history timestamps (partial: counts + reset only) | `Scene.o_history`, `play_history`; `sceneDeleteO/sceneDeletePlay(times)`, `sceneAddPlay` | `SceneHistoryPanel.tsx` | Adapt: view = Phase 2, delete single entry = Phase 4 | 2 / 4 |
| G16 | Gallery chapters in the slideshow (missing entirely) | `Gallery.chapters{id,title,image_index}` (**1-based**) vs `Gallery.image(index)` / `/gallery/{id}/preview/{i}` (**0-based**) | `GalleryChaptersPanel.tsx`, Lightbox chapter menu | Include | 2 |
| G17 | Play random item from the current filter | `find*(filter:{sort:"random_<seed>", per_page:1})` | `p r` | Adapt | 3 |
| G18 | "Starts At" intro skip via a custom field | `custom_fields` convention only (not an official field) | Enhanced Stash Player plugin | Exclude for now (open question) | — |
| G19 | Image hue/blur parity | Client-side | `SceneVideoFilterPanel.tsx` | Include (bug fix) | 1 |
| G20 | Delete/rename saved filters; set default filter per view (app only reads `ui.defaultFilters`) | `destroySavedFilter`, `saveFilter(id,name)`, `configureUISetting("defaultFilters.<view>")` | `SavedFilterList.tsx` | Adapt | 3 |
| G21 | Missing or uneditable filter criteria | `SceneFilterType`: `interactive`, `captions`, `resume_time`, `last_played_at`, `play_duration`, `has_markers`, `orientation`, `framerate`, `production_date`, `code`, `created_at`, `galleries`; Performer: `marker_count`, `groups`, `performers` (co-appearance); Studio/Gallery/Image: `organized`; Gallery: `has_chapters`. Parsed but uneditable: `custom_fields`, `TimestampCriterionInput` | `EditFilterDialog.tsx`, `CriterionEditor.tsx` | Adapt (viewer-relevant subset) | 3 |
| G22 | More premade home rows: Continue Watching, Recently Played, Most O, Top Rated, Shuffle | `findScenes(resume_time > 0, sort last_played_at DESC)`, `play_count > 0`, `sort o_counter`, `sort rating`, `sort random_<seed>` | `FrontPage` premade filters (10 types) | Adapt | 3 |
| G23 | Include sub-studio / sub-group content toggles (TODO stubs) + `*_all` sorts | `HierarchicalMultiCriterionInput.depth = -1`; studio sorts `o_counter_all`, `performer_count_all` | `showChildStudioContent`, `showChildTagContent` | Include | 3 |
| G24 | Markers grouped by primary tag on Scene details; browse by marker title | `sceneMarkerTags(scene_id)`, `markerStrings(q, sort)` | `SceneMarkersPanel.tsx` `PrimaryTags` | Adapt | 3 |
| G25 | Active-filter chips on the grid header with one-press removal (summary exists only in CreateFilter) | Local filter state | `FilterTags.tsx` | Adapt | 3 |
| G26 | Search syntax hints | `q` parser | `Browsing.md` manual | Adapt (inline hint) | 3 |
| G27 | v0.31–0.32 sort keys missing from `SortOption.kt` | Scene `production_date`, `resolution`; Performer `latest_scene`, `career_start/end`, `scenes_size`; Studio `latest_scene`, `o_counter_all`, `performer_count`, `performer_count_all`, `scene_markers_count`, `scenes_size`; Tag `groups_count`, `studios_count`, `scenes_size`; Group `tag_count`, `sub_group_order`; Image/Gallery `performer_age` (+ Image `resolution`) | `SortBySelect.tsx` | Include (version-gated) | 3 |
| G28 | Organized toggle (display-only today) | `sceneUpdate/imageUpdate/galleryUpdate/studioUpdate(organized)` | `OrganizedButton.tsx` | Include | 4 |
| G29 | Create/rename/delete gallery chapters | `galleryChapterCreate/Update/Destroy` | `GalleryChapterForm` | Adapt | 4 |
| G30 | Add/remove/reorder sub-groups | `addGroupSubGroups`, `removeGroupSubGroups`, `reorderSubGroups(insert_at_id, insert_after)` | `GroupSubGroupsPanel.tsx` drag handle | Adapt (Move up/down instead of drag) | 4 |
| G31 | Gallery membership: remove image, add current image to a gallery, reset cover | `removeGalleryImages`, `addGalleryImages`, `resetGalleryCover` | Gallery `Add` tab, cover actions | Adapt (single-item only) | 4 |
| G32 | Marker title edit + delete from the Marker page (partial) | `sceneMarkerUpdate(title)`, `sceneMarkerDestroy` | `SceneMarkerForm.tsx` | Include | 4 |
| G33 | Set scene cover from the current frame | `sceneGenerateScreenshot(id, at)` (returns job ID) | `c c` hotkey | Adapt | 4 |
| G34 | Tag parent assignment (studio parent already exists) | `tagUpdate(parent_ids)` (DAG, server rejects cycles) | Tag edit panel | Adapt | 4 |
| G35 | Fix the stale cross-mode bugs listed in §2 | n/a | n/a | Include | 1 |
| X1 | Wall / masonry views, zoom slider, list/table view | `sceneWall`, `markerWall` | `SceneWallPanel`, `ZoomSlider` | Exclude (card-size pref already exists) | — |
| X2 | Hover popovers (tag/performer cards on hover) | n/a | `HoverPopover.tsx` | Exclude (no hover on TV; detail pages and `Info` cover it) | — |
| X3 | Filmstrip scrubber strip | `/vtt/thumbs` | `ScenePlayerScrubber.tsx` | Exclude (the existing sprite seek preview is the TV equivalent) | — |
| X4 | Funscript / Handy sync, VR modes, Chromecast/AirPlay | `/funscript`, `/interactive_csv` | `InteractiveContext`, `vrmode.ts` | Exclude | — |

---

## 4. 10-Foot / D-pad Translation of Included Features

### 4.1 Global remote-key contract (applies to every phase)

| Remote input | Grid / Row / Detail context | Player (controls hidden) | Player (controls visible) | Slideshow |
|---|---|---|---|---|
| DPAD-center short | Open item | Show controls (existing) | Activate focused button | Toggle overlay (existing) |
| DPAD-center long (≥ 500 ms) | Quick-action drawer for the focused item (existing `LongClicker`, unchanged) | — | Long-press on a button = secondary action (e.g. O-counter dec/reset, existing) | Context dialog (existing) |
| **Menu** (`KEYCODE_MENU`) | **Same drawer as long-press** (G4) | **Player quick-action drawer** (G10/G12/G14/G33) | Same drawer | Existing context dialog + chapter list (G16) |
| **Info** (`KEYCODE_INFO` / `Key.Info`) | Focus-dwell info sheet (title, studio, tags, rating; read-only) | Toggle the details panel | Same | Image info |
| Media Next / Previous | — | Playlist: next/prev item (existing). **Single scene with markers: next/prev marker** (G11) | same | Next/prev chapter (G16) |
| Channel / Page Up/Down | Page grid (existing) | **Next/prev marker** (G11), never playlist (avoids clashing with `useUpDownPreviousNext`) | — | Next/prev chapter |
| Digits 0–9 | Scene/Image details (not playing): quick rate (G10) | % seek (G13) | % seek | — |
| Back | Pop drawer → pop dialog → `scrollTopOnBack` → navigate up | Hide controls (existing) → exit | Hide controls | Close overlay → exit |
| Voice / mic key (`KEYCODE_SEARCH`, `VOICE_ASSIST` where delivered to the app) | Open Search with the mic active (G5) | — | — | — |

**Focus-restoration rules (G7):**

- **R1:** Closing any drawer, dialog or overlay returns focus to the element that opened it. Use `FocusRequester` captured at open time with `requestFocusWithRetry`.
- **R2:** Returning from a destination restores the last focused `RowColumn` / grid index (existing for Main/Filter/SceneDetails; extend to TabPage tabs and Discover).
- **R3:** After a mutation (rate, organized, O-count), focus stays on the control that triggered it. Optimistic UI, no recomposition jump.
- **R4:** When an item is removed (delete, remove-from-gallery), focus moves to the next sibling, otherwise the previous one, otherwise the container header.
- **R5:** New overlays never auto-steal focus during playback unless the user opened them.

**Overscan-safe layout (G7):** keep all interactive and text content inside a 48 dp horizontal / 27 dp vertical safe area (5 % of 960×540 dp). Full-bleed backgrounds and hero art may extend past it. Toasts and drawer anchors are clamped to the safe area. Drawers open toward screen centre when the focused card is in the outer 25 %.

### 4.2 Per-feature translations

| ID | Mouse/keyboard original | 10-foot / D-pad translation |
|---|---|---|
| G1 | Hover dots, click to seek | Ticks drawn on the existing `SeekBar` (`PlaybackControls.kt`) under the sprite preview, coloured by a stable hash of `primary_tag.id`. Range markers become a 3 dp band. The bar itself never takes extra focus stops. Scrubbing L/R snaps to a tick within ±1.5 s and shows the marker title in the preview. Jumping uses G11. |
| G2 | Passive strip | Card: 4 dp strip under the thumbnail, visible only when the card is focused (reduces clutter). Player: translucent band behind the seek track. Hidden when `interactive_speed == null`. Setting: "Show interactive heatmaps". |
| G3 | Ribbon, heart, `faBox` | Top-right corner glyph row: ♥ favourite, ✓ organized. Rating moves to the existing footer label. Glyphs stay ≥ 20 dp, sit inside the card bounds, and are hidden while the preview video plays (StashUI's hover-fade equivalent). |
| G4 | Right-click menu | `Menu` opens the same `LongClicker` action list as DPAD-center long-press. Up/Down to move, Center to select, Back/Left to close (R1). Actions are grouped Playback / Details / Navigation (existing `action_group_*` strings). |
| G5 | `/` focus search | Mic button as the first focus stop to the left of `SearchEditTextBox`. Center launches `ACTION_RECOGNIZE_SPEECH`, and the result fills `q` and runs the existing debounced search. The button is hidden when `resolveActivity` is null (some Fire TV/AOSP builds). |
| G6 | `faRefresh` button | On Group details, Center on the focused cover image toggles front/back with a crossfade. Focus stays put. A "Back cover" hint chip appears only when `back_image_path != null`. |
| G8 | Stats page | Read-only `Destination.Stats` from Browse. KPI tiles in a 4-column focusable grid (focus is only for scrolling). Center on "Scenes played" / "O-count" opens the matching pre-filtered grid. |
| G9 | Details panel | "More info" section at the bottom of the Details tab: key/value rows, ≤ 2 lines per value, scrolled by Up/Down with no editors. `production_date` sits beside `date` in the metadata bar. |
| G10 | `r 1-5`, inline popup | Player: drawer → "Rate…" opens a horizontal `StarRating`/`DecimalRating` (existing `Rating.kt`, already honours server precision). L/R steps, Center saves, Back cancels. Scene/Image details (not playing): digits 1–5 set stars (Decimal mode: 1–9 → 1.0–9.0, 0 → 10.0). A long-press on 0 clears. A toast confirms. |
| G11 | `[` / `]` | Channel Up/Down (always) and Media Next/Prev (single-scene playback only) jump to the next/prev marker start and show a 2 s OSD "▶ Marker title (3/12)". With no markers, Media Next/Prev keep current behaviour. |
| G12 | `l` cycle, loop link | Drawer → "Loop: Set A / Set B / Off" cycles in 3 states. A pill on the seek bar shows A–B. Marker row card long-press → "Loop this marker" (needs `end_seconds`, otherwise uses `defaultMarkerPreviewDuration`). Auto-loop when `duration < maximumLoopDuration` and not in a playlist. Back while looping does **not** cancel the loop. Only the drawer or leaving the player does. |
| G13 | `0`–`9` | Digit N seeks to N × 10 % and shows the skip indicator (existing `updateSkipIndicator`). Disabled during zoom-pan mode (`VideoZoomState`). |
| G14 | Source dropdown | Drawer → "Quality / Source" lists `sceneStreams` labels (Direct, 1080p HLS, …), with the current one checked. Center rebuilds the `MediaItem` at the current position (reuses the existing transcode-fallback path in `PlaybackPageContent`). |
| G15 | History tab | Scene details → "History" row: two `LazyRow`s (Plays, O's) of date chips, read-only in Phase 2. Phase 4: long-press a chip → "Remove this entry" (confirmation dialog, R4). |
| G16 | Chapter dropdown | Slideshow: `Menu` → "Chapters" list (title + #index). Center jumps to `image_index - 1`. Channel/Media Next/Prev jump between chapters with a 2 s OSD. Gallery details shows a "Chapters" row of cards. |
| G17 | `p r` | Grid toolbar "Shuffle-play" button next to "Play All", and drawer action on the grid. For scenes: playlist with `random_<seed>`. For other types: open a random item's detail page. The `Play` key on a focused grid header triggers it. |
| G19 | Sliders | No new controls. The existing `ImageFilterDialog` hue/blur sliders start affecting images. |
| G20 | Load/rename/delete/default | `SavedFiltersButton` list: long-press or `Menu` on a filter → Rename (on-screen keyboard with the name pre-filled), Delete (confirmation), Set as default for this view. The default writes `ui.defaultFilters` only after the user confirms it is shared with the web UI (see Q3). |
| G21 | Accordion editors | Reuse the existing `CreateObjectFilter` picker columns. Booleans become a 3-state chip (Any/Yes/No). Durations and timestamps use the existing `DurationPicker`. Relative timestamps get presets ("< 24 h", "< 7 d", "< 30 d"). |
| G22 | Carousel rows | Added via `CustomiseHomePage` → "Add premade row". Stored as server saved filters (so the web UI understands them) or as client-only rows (Q4). Continue Watching shows a progress bar and Center resumes playback directly. |
| G23 | Switch | A focusable `Switch` chip "Include sub-studios / sub-groups" in the TabPage header, persisted per entity type. Toggling refetches the grid, and focus stays on the chip (R3). |
| G24 | Grouped cards | Scene details markers row is replaced by one row per primary tag (row title = tag name + count). Marker grid gets a "By title" mode using `markerStrings` chips. |
| G25 | Removable badges | A chip row above the grid, reached with Up from the first grid row. Center on a chip removes that criterion. The last chip, "Edit filter…", opens `CreateFilterScreen`. Focus returns to grid index 0 after refetch. |
| G26 | Manual text | A one-line hint under the search box ("Use OR, -word, \"exact phrase\""), not focusable. |
| G27 | Dropdown | The existing sort dialog gets the new keys, gated on server version (≥ 0.31 / 0.32), like the existing `≥0.27.0` gating in `SortOption.kt`. |

Phase 4 features use the same drawer and long-press patterns (detailed in §6 Phase 4).

---

## 5. Explicitly EXCLUDED (with rationale)

| Excluded capability | Server ops | Why it stays out of the TV client |
|---|---|---|
| Bulk scraping / identify / fingerprint batch | `metadataIdentify`, `scrapeMulti*`, `stashBoxBatch*Tag`, `submitStashBox*` | Long-running, needs review screens, and depends on free text and side-by-side comparison. The app already ships single-item tagger dialogs; these will not grow. |
| Scan / generate / clean / auto-tag expansion | `metadataScan/Generate/Clean/CleanGenerated/AutoTag` | Server housekeeping. The existing `UtilitiesPage` is frozen as-is (see Q1 about hiding it behind PIN). |
| Tagger views (`?disp=3`) | `scrapeSingle*`, `listScrapers` | Dense multi-column comparison UI that does not work at 10 feet. |
| Migrations, DB maintenance | `migrate*`, `migrateBlobs`, `migrateHashNaming`, `backupDatabase`, `anonymiseDatabase`, `optimiseDatabase`, `setup`, `systemStatus` | One-time admin tasks that can be destructive. `SystemStatusQuery` stays unused (or is removed as dead code). |
| Bulk edits and multi-select | `bulk*Update`, `scenesUpdate`, `imagesUpdate`, `*sDestroy`, `bulkSceneMarkerUpdate` | Multi-select with D-pad is slow and easy to get wrong, and destructive at scale. Single-item edits cover TV needs. |
| Merges | `sceneMerge`, `performerMerge`, `tagsMerge` | Irreversible, and needs a field-by-field resolution UI. |
| File operations | `moveFiles`, `deleteFiles`, `destroyFiles`, `sceneAssignFile`, `fileSetFingerprints`, `reveal*InFileManager` | Filesystem administration. `reveal*` is localhost-only anyway. |
| Duplicate checker, filename parser | `findDuplicateScenes`, `parseSceneFilenames` | Comparison-heavy admin workflows. |
| Plugin / scraper / package management | `installPackages/updatePackages/uninstallPackages`, `setPluginsEnabled`, `reloadPlugins/Scrapers`, `configurePlugin` (beyond the existing subtitleGen toggle) | Server config. The companion-plugin install already in the app is the only exception. |
| Server configuration | `configureGeneral/Interface/DLNA/Scraping/Defaults`, `generateAPIKey` (beyond the existing server-setup flow) | Admin settings. `configuration.general` exposes `apiKey`/password hash and must never be shown. |
| Import / export, SQL, logs | `metadataImport/Export`, `importObjects/exportObjects`, `querySQL`, `execSQL`, `logs`, `loggingSubscribe` | Dangerous or unusable without a keyboard. |
| DLNA control | `enableDLNA`, `disableDLNA`, `*TempDLNAIP` | Network admin. |
| Free-text-heavy editing | Details, URLs, aliases, measurements, director, code, `custom_fields` writes | On-screen keyboard entry of long text is a poor experience. Title edit (existing) stays the only free-text field, plus chapter/marker titles (short). |
| Creating entities from scratch | `sceneCreate`, `galleryCreate`, `groupCreate` (outside the existing inline create in `SearchForDialog`) | Rarely needed on TV. |
| Image uploads, custom CSS/JS, themes from server | `*_image` uploads, `configureInterface(css/js)` | Not a TV workflow. The app has its own theme system. |
| Drag reorder / drag-select | n/a | Replaced by Move up/down (G30). Drag has no D-pad analogue. |
| Funscript/Handy, VR projection, Chromecast/AirPlay | `/funscript`, `/interactive_csv`, `ui.vrTag` | Hardware/ecosystem-specific. Only the heatmap visual (G2) is kept. |
| Walls, zoom slider, list/table views, hover popovers, filmstrip | `sceneWall`, `markerWall` | Already covered by existing card-size prefs and sprite preview. Hover has no TV equivalent. |
| Intro skip via custom field (G18) | `custom_fields` convention | Not an official field; revisit if the user standardises a key (Q6). |

---

## 6. Implementation Phases

Sizes assume one developer familiar with the codebase: **S** ≤ 3 days, **M** 4–8 days, **L** 9–15 days.

### Phase 1: Core Visuals & Navigation (size **M**, ~7–9 dev-days)

**Scope:** G3, G4, G6, G7, G9, G19, G35, G2 (card strip only).

**GraphQL ops / endpoints**

- Extend fragments: `organized` on `GalleryData`/`ImageData`/`StudioData` (scene already has it); `custom_fields` on `FullSceneData`, `GalleryData`, `ImageData`, `GroupData`, `StudioData`, `TagData` (performer already has it); `production_date` on `FullSceneData`; `back_image_path` on `GroupData` (verify); `interactive_speed` + `paths.interactive_heatmap` on `SlimSceneData`.
- Endpoints: `/group/{id}/backimage`, `/scene/{id}/interactive_heatmap`. Image loaders must send the `ApiKey` header, because GraphQL image paths carry no `apikey`.

**Files likely touched**

- `GQL/FindScenes.graphql`, `FindGalleries.graphql`, `FindImages.graphql`, `FindStudios.graphql`, `FindGroups.graphql`, `Fragments.graphql`
- `PKG/ui/cards/SceneCard.kt`, `GalleryCard.kt`, `ImageCard.kt`, `StudioCard.kt`, `PerformerCard.kt`, `TagCard.kt`, `GroupCard.kt`, `MarkerCard.kt`, `Cards.kt`
- `PKG/ui/components/LongClicker.kt`, `PKG/ui/components/StashGrid.kt`, `PKG/ui/pages/MainPage.kt` (Menu key → drawer)
- `PKG/ui/pages/GroupPage.kt` (cover toggle, sub-group toggle fix), `PKG/ui/pages/StudioPage.kt` (subToggleLabel), `PKG/ui/components/scene/SceneDetailsBody.kt`, `SceneDetailsHeader.kt` (custom fields, production date)
- `PKG/data/VideoFilter.kt`, `PKG/suppliers/GalleryDataSupplier.kt`, `PKG/suppliers/ImageDataSupplier.kt`, `PKG/util/StashDreamService.kt`, `PKG/util/StashPreviewLoader.kt`
- `PKG/ui/components/TabPage.kt`, the Leanback `PinFragment`/`LicenseFragment` (focus audit only)

**D-pad focus test checklist**

- [ ] `Menu` on a focused card in Home, Filter grid, Search results, and TabPage grids opens the drawer. Back closes it and focus returns to the same card (R1).
- [ ] Long-press DPAD-center and `Menu` give identical action lists.
- [ ] Drawers opened from the right-most column open leftward and stay inside the safe area.
- [ ] Group cover toggle: Center flips the image, and focus stays on the cover.
- [ ] Details "More info" scrolls with Up/Down. Up from the first row returns to the tab strip.
- [ ] Card glyphs never overlap the focus border at any `CardSize` 2–8.
- [ ] Back from Scene details → Filter grid restores the same index after paging past 2 pages.
- [ ] Pin, License and Changelog fragments: initial focus is set, and Back returns to the caller.

**Acceptance criteria**

- All 8 card types show favourite/organized glyphs consistently, and the rating label wherever `showCardRating` is on.
- `Menu` works everywhere long-press works. No regression to existing `LongClicker` actions or read-only gating.
- Gallery/Image grids report the correct `DataType` (filters and saved filters land on the right mode). The screensaver honours the configured interval. Legacy scrubbing uses VTT cues.
- Studio and Group "include sub" toggles actually change results.
- Image hue/blur visibly apply.
- No interactive element sits within 5 % of the screen edge (verified with a 1080p and 4K overscan test pattern).

**Risks:** some remotes (Fire TV) don't send `KEYCODE_MENU`, so long-press must stay primary. Adding fragment fields raises payload size; keep `custom_fields` out of `SlimSceneData`. `custom_fields` is `Map!` and needs an Apollo scalar adapter check.

---

### Phase 2: Playback & Quick Actions (size **L**, ~10–13 dev-days)

**Scope:** G1, G2 (seek bar), G10, G11, G12, G13, G14, G15 (view), G16 (navigation).

**GraphQL ops / endpoints**

- Already fetched: `scene_markers`, `sceneStreams`.
- Add `o_history`, `play_history` to `FullSceneData` (or a lazy `SceneHistory` query to keep playback payload small).
- `sceneUpdate(input:{id, rating100})` (existing `SceneUpdate` mutation).
- `configuration.interface.maximumLoopDuration`, `defaultMarkerPreviewDuration` → extend `Configuration.graphql` + `ServerPreferences.kt`.
- `GetGallery` + `chapters { id title image_index }`. Remember chapters are 1-based and the image index is 0-based.
- Endpoints: `/scene/{id}/interactive_heatmap`. Stream URLs from `sceneStreams` (signed `cid/expires/signature` when credentials are set; 4 h expiry, so refetch the scene before a switch if older than ~3.5 h).

**Files likely touched**

- `PKG/ui/components/playback/PlaybackPageContent.kt` (`PlaybackKeyHandler`: Menu/Info/Channel/digits; loop; source switch)
- `PKG/ui/components/playback/PlaybackControls.kt` (seek-bar ticks, heatmap band, A–B pill)
- `PKG/ui/components/playback/PlaybackOverlay.kt` (player quick-action drawer, marker row long-press, history)
- `PKG/ui/components/playback/KeyIdentifier.kt`, `PKG/ui/components/Rating.kt` (reuse), `PKG/ui/pages/SceneDetailsPage.kt` (digit-key rating, history row)
- `PKG/ui/pages/ImagePage.kt`, `PKG/ui/pages/GalleryPage.kt` (chapters)
- `PKG/playback/StreamUtils.kt`, `PKG/util/ServerPreferences.kt`, `GQL/Configuration.graphql`, `GQL/FindScenes.graphql`, `GQL/FindGalleries.graphql`

**D-pad focus test checklist**

- [ ] With controls hidden: Channel Up/Down jumps markers. Media Next/Prev jumps markers in single-scene mode and items in a playlist. Long-hold Up/Down still does playlist prev/next (existing).
- [ ] `Menu` during playback opens the drawer without pausing (configurable). Back closes it and focus returns to the previously focused control, or none if controls were hidden (R5).
- [ ] Rate from the drawer: L/R changes value, Center saves, focus returns to the drawer item (R3). Decimal servers show the decimal picker.
- [ ] Digits seek during playback. Digits on Scene details rate. Digits do nothing in zoom-pan mode.
- [ ] A–B loop: set A, set B, plays the loop. Back hides controls but keeps looping. Leaving the player clears it.
- [ ] Source switch keeps position within ±2 s and doesn't lose subtitle/audio selection where possible.
- [ ] Seek-bar scrubbing snaps near markers. Ticks render for 0, 1 and 200 markers without frame drops on a low-end device (e.g. Chromecast HD).
- [ ] Slideshow: Channel Up/Down jumps chapters. The `Menu` → Chapters list opens at the current chapter.

**Acceptance criteria**

- Every marker is visible on the seek bar and reachable with one key press.
- You can rate a scene without leaving the player, at the server's rating precision.
- Loop and marker-loop work for markers with and without `end_seconds`.
- Quality/source can be changed mid-playback from `sceneStreams`, and the auto-fallback still works.
- Play/O history dates are visible on Scene details.
- Gallery chapters can be navigated in the slideshow with correct 1-based → 0-based mapping (unit test).

**Risks:** the key-map clash between Media Next/Prev (playlist vs marker) needs a clear rule plus a setting. Custom seek-bar drawing can hurt performance on 1 GB devices. Signed stream URLs expire. Legacy Leanback `PlaybackSceneFragment` will not get these features (decision in Q2).

---

### Phase 3: Smart Browsing & Discovery (size **L**, ~12–15 dev-days)

**Scope:** G5, G8, G17, G20, G21, G22, G23 (`*_all` sorts; toggles fixed in Phase 1), G24, G25, G26, G27.

**GraphQL ops / endpoints**

- New mutation: `destroySavedFilter(input:{id})`. `saveFilter` with an existing `id` for rename.
- `configureUISetting(key:"defaultFilters.<mode>", value)` (existing mutation in `Configuration.graphql`), gated by Q3.
- `stats` (extend `Statistics` in `ServerInfo.graphql`).
- `sceneMarkerTags(scene_id)`, `markerStrings(q, sort:"count")` (new queries).
- `findScenes`/`find*` with `sort:"random_<seed>"`, `per_page:1`, page = random in `[1, count]` for G17.
- Filter inputs per G21. New sort strings per G27 (validated server-side; version-gate them).

**Files likely touched**

- `PKG/ui/pages/SearchPage.kt`, `PKG/ui/components/EditTextBox.kt` (voice, hints)
- `PKG/ui/components/SavedFiltersButton.kt`, `PKG/ui/components/filter/CreateFilter.kt`, `CreateObjectFilter.kt`, `InputCriterionPickers.kt`
- `PKG/filter/FilterOption.kt`, `PKG/filter/output/FilterWriter.kt`, `PKG/util/FilterParser.kt`, `PKG/data/SortOption.kt`
- `PKG/ui/pages/FilterPage.kt`, `PKG/ui/components/StashGrid.kt` (chips, shuffle-play)
- `PKG/ui/pages/MainPage.kt`, `PKG/util/FrontPageParser.kt`, `PKG/ui/pages/CustomiseHomePage.kt` (premade rows)
- `PKG/ui/pages/SceneDetailsPage.kt`, `PKG/ui/components/scene/SceneDetailsBody.kt` (markers by tag)
- New `PKG/ui/pages/StatsPage.kt` + `Destination.Stats`, `PKG/ui/pages/BrowsePage.kt`
- `GQL/FindSavedFilter.graphql`, `GQL/ServerInfo.graphql`, `GQL/FindSceneMarkers.graphql`, `AndroidManifest.xml` (only if a `<queries>` entry is needed for the speech intent)

**D-pad focus test checklist**

- [ ] Search: Left from the text box reaches the mic. A voice result runs the search and focus moves to the first result row.
- [ ] Filter grid: Up from row 0 reaches the chip row, Center removes a chip, and focus lands on grid index 0 after refetch.
- [ ] Saved filter long-press → Rename (keyboard, pre-filled), Delete (confirm). Focus moves to the next filter after deletion (R4).
- [ ] Shuffle-play from the grid header starts playback. Back returns to the same header button.
- [ ] Home: new premade rows behave like existing rows. Continue Watching Center resumes playback, and long-press offers "Clear resume" (existing action).
- [ ] TabPage "include sub" chip toggles and keeps focus.
- [ ] Markers-by-tag rows: Left/Right inside a row, Up/Down between tag rows, Back scrolls to top.
- [ ] Stats tiles all reachable. Center opens the pre-filtered grid, and Back returns to the same tile.
- [ ] New criteria pickers (3-state boolean, relative timestamp presets) work with D-pad only.

**Acceptance criteria**

- Saved filters can be renamed and deleted from the TV, and the change is visible in the web UI.
- Continue Watching, Recently Played, Most O, Top Rated and Shuffle rows can be added from Customise Home without breaking the web UI's front page.
- Viewer criteria (interactive, captions, resume time, last played, play duration, has markers, orientation, framerate, production date, organized, has chapters, performer co-appearance) can be created, saved and re-parsed round-trip (unit tests in `app/src/test`).
- New sort keys appear only on servers that support them.
- Voice search works where available and is hidden elsewhere.

**Risks:** `frontPageContent` and `defaultFilters` are shared with the web UI, so writes must preserve unknown keys (`FrontPageParser` already does). Random-item lookup costs two queries. `SceneFilterType.groups_filter` is ignored by the v0.32 server, so use `groups` / `movies_filter`. Filter-UI bloat: put the new criteria under an "More criteria" section.

---

### Phase 4: Power-User Curation (size **M–L**, ~9–12 dev-days)

**Scope:** G28, G29, G30, G31, G32, G33, G34, G15 (delete entries). Every mutation is gated by the existing read-only PIN mode.

**GraphQL ops / endpoints (all new in `GQL/` unless noted)**

- `sceneUpdate`/`imageUpdate`/`galleryUpdate`/`studioUpdate` with `organized` (extend the `MutationEngine` signatures)
- `galleryChapterCreate(input:{gallery_id,title,image_index})`, `galleryChapterUpdate`, `galleryChapterDestroy(id)`
- `addGroupSubGroups(input:{containing_group_id, sub_groups:[{group_id}], insert_index})`, `removeGroupSubGroups`, `reorderSubGroups(input:{group_id, sub_group_ids, insert_at_id, insert_after})`
- `addGalleryImages`, `removeGalleryImages`, `resetGalleryCover`
- `sceneMarkerUpdate(title)` (existing `UpdateMarker`), `sceneMarkerDestroy` (existing `DeleteMarker`)
- `sceneGenerateScreenshot(id, at)` → poll with the existing `FindJob`/`waitForJob`, then refresh the screenshot URL (`?t=` cache-bust)
- `tagUpdate(input:{id, parent_ids})`
- `sceneDeleteO(id, times:[ts])`, `sceneDeletePlay(id, times:[ts])`

**10-foot translations**

- **G28 Organized:** a toggle button in the detail action row next to O-counter/rating (✓ icon, dimmed when false). Also a drawer action "Mark organized". Center toggles optimistically (R3). Also a drawer action on cards.
- **G29 Chapters:** in the slideshow, `Menu` → "Add chapter here" (short title via the on-screen keyboard, `image_index = current + 1`). Long-press a chapter row/card → Rename / Delete.
- **G30 Sub-groups:** Group → Sub-Groups tab. Long-press a card → Move up / Move down / Move to top / Remove. An "Add sub-group" tile at the start opens `SearchForDialog(GROUP)`. Focus follows the moved card.
- **G31 Gallery membership:** gallery image grid long-press → "Remove from gallery" (confirm, R4). Slideshow `Menu` → "Add to gallery…" (`SearchForDialog(GALLERY)`). Gallery details drawer → "Reset cover".
- **G32 Marker:** Marker page action row gets "Edit title" (keyboard) and "Delete" (confirm, then go back to the scene with focus on the next marker).
- **G33 Cover from frame:** player drawer → "Set as cover (current frame)". The player pauses, the job is queued, a toast shows progress, and the action is disabled while a job is pending.
- **G34 Tag parents:** Tag details → "Parent tags" row's first tile is "Edit parents…", which opens a multi-select `SearchForDialog(TAG)`. Server cycle errors show as a toast.
- **G15 delete:** long-press a history chip → "Remove entry".

**Files likely touched**

- `GQL/SceneUpdate.graphql`, `ImageUpdate.graphql`, `FindGalleries.graphql`, `FindGroups.graphql`, `FindStudios.graphql`, `FindTags.graphql`, `SaveSceneActivity.graphql`, `FindSceneMarkers.graphql`
- `PKG/util/MutationEngine.kt`, `PKG/ui/components/LongClicker.kt`
- `PKG/ui/pages/SceneDetailsPage.kt`, `ImagePage.kt`, `GalleryPage.kt`, `GroupPage.kt`, `TagPage.kt`, `StudioPage.kt`, `MarkerPage.kt`
- `PKG/ui/components/playback/PlaybackOverlay.kt` (cover action), `PKG/ui/pages/SearchForPage.kt`

**D-pad focus test checklist**

- [ ] Organized toggle flips and focus stays. A card glyph updates after Back (state store refresh).
- [ ] Sub-group Move up/down: the moved card keeps focus at its new index. Order matches the web UI after refresh.
- [ ] Remove from gallery: focus moves to the next image, or the previous one if it was last (R4).
- [ ] Chapter add/rename/delete in the slideshow returns focus to the image, and the OSD shows the new chapter.
- [ ] Marker delete navigates back with focus on the neighbouring marker.
- [ ] Every mutation entry point is hidden or disabled in read-only mode, and the PIN prompt appears where configured.
- [ ] Cover-from-frame: double-pressing doesn't queue two jobs.

**Acceptance criteria**

- Each listed single-item curation task can be done with D-pad only, in ≤ 4 presses after reaching the item, with a confirmation step for anything destructive.
- No bulk or multi-select UI is introduced.
- Chapter `image_index` is validated as 1-based (unit test).
- `reorderSubGroups` produces the same order the web UI shows.
- History entry removal updates counts.

**Risks:** destructive actions on a shared household TV (mitigated by read-only PIN and confirmations). `sceneGenerateScreenshot` is asynchronous and needs a job wait plus cache-busting. A server-side `tagUpdate` cycle rejection must be handled cleanly. Legacy Leanback parity is not planned (Q2).

---

## 7. Open Questions for the User

1. **Existing admin features:** should the already-shipped Utilities page (scan/generate/plugins), tagger dialogs and delete actions stay as they are, move behind the read-only PIN, or move under a "Server tools" section of Settings? This roadmap freezes them but doesn't remove them.
2. **Leanback fallback:** is it OK to build Phases 2–4 **Compose-only** and treat `UseNewUI = false` as maintenance-only? Phase 1 bug fixes would still cover legacy.
3. **Shared server UI config:** writes to `ui.defaultFilters` and `ui.frontPageContent` change the web UI too. Should TV defaults and premade rows sync to the server, or stay local to the device?
4. **Premade rows storage:** should Continue Watching and similar rows be created as real saved filters on the server (visible in the web UI), or as client-only row types?
5. **Media Next/Prev during single-scene playback:** next/prev **marker** (proposed), or keep the current Media3 `seekToNext/Previous` behaviour? Should it be a setting?
6. **Intro skip (G18):** do you use a custom field (e.g. `starts_at`) that you'd like the player to honour? If so, Phase 2 can add an "auto-skip to X s" option.
7. **Interactive/funscript content:** do you have interactive scenes at all? If not, G2 can be dropped.
8. **Quick-rate with digits on Scene details:** worth it (most Android TV remotes lack digits), or keep rating to the on-screen picker only?
9. **Target devices:** which low-end device should be the performance baseline for seek-bar drawing and previews (e.g. Chromecast HD, Fire TV Stick Lite, Shield)?
10. **Phase order:** Phase 3's saved-filter management and Continue Watching may be higher value than parts of Phase 2. Do you want those two pulled forward?

---

## 8. Decisions (approved by user at Gate 1, 2026-12-06)

The user approved the roadmap and accepted all recommendations:

1. **Existing admin features:** frozen as they are (not removed, not expanded). No new admin surfaces.
2. **Leanback fallback:** Phases 2–4 are **Compose-only**; `UseNewUI = false` is maintenance-only. Phase 1 bug fixes still cover legacy where listed.
3. **Shared server UI config:** TV changes to default filters / home rows stay **local to the device** by default (no writes to `ui.defaultFilters` / `ui.frontPageContent`) unless the user explicitly chooses "Save to server".
4. **Premade rows (Continue Watching etc.):** implemented as **client-only row types**, not server saved filters.
5. **Media Next/Prev during single-scene playback:** next/prev **marker** (as proposed), with a setting to restore the old Media3 `seekToNext/Previous` behaviour.
6. **Intro skip (G18):** deferred; optional "auto-skip to custom field `starts_at`" setting only, off by default.
7. **Interactive heatmaps (G2):** kept; rendered only when the scene is interactive / heatmap exists.
8. **Digit quick-rate on Scene details:** not added; on-screen picker only (digits remain player seek keys).
9. **Performance baseline device:** Chromecast with Google TV (HD) class hardware.
10. **Phase order:** **saved-filter management and Continue Watching are pulled forward into Phase 2.** Phase 3 keeps the rest of smart browsing.

Pre-work: all prior uncommitted work was committed as snapshot `7f36fd80` so each phase is reviewable/revertable on its own.

---

## 9. Gate decisions after Phase 1 (approved 2026-12-06)

**Phase 1 open issues, resolved:**
1. **Minimum server version** raised to **v0.31.0** (`MINIMUM_STASH_VERSION` in `Version.kt`); fields newer than v0.31 (e.g. `Scene.production_date`, v0.32) stay version-gated as in `6d44ded0`.
2. **Left overscan edge:** fixed in Phase 2: the collapsed nav rail and grid jump buttons must sit fully outside the 5 % edge band (widen/inset the rail as needed, keep focus behaviour unchanged).
3. **Action dialog default focus:** must never land on a destructive action; default to the first non-destructive item (e.g. Play/Resume). Applies to every long-press/Menu dialog.
4. **Lint:** add a lint baseline (`app/lint-baseline.xml`) capturing the 4 pre-existing errors so `lintDebug` passes; new code must add no lint errors.

**Additions from the StashUI performer action bar** (`Add to favorites` already exists):

| ID | Feature | TV translation | Phase |
|---|---|---|---|
| G36 | **Detailed / compact** performer (and studio/tag/group) header | "Show more / Show less" focusable toggle in the header; remembers last choice per entity type (local pref). Focus stays on the toggle after expanding. | 2 |
| G37 | **Missing scenes** shortcut | Performer page button opens the existing Discover hub pre-filtered to this performer with `DiscoverLibraryFilter.MISSING`. Hidden when the performer has no stash-box link. Back returns to the button. | 2 |
| G38 | **To StashDB** link | Button opens a focus-safe dialog with a **QR code** of the performer's stash-box URL(s) (one per linked endpoint) plus the URL text; no browser launch. Hidden when no stash IDs. | 2 |
| G39 | **Per-performer statistics** | "Statistics" button/tab on the performer page: scene count, total duration, play count, total O-count, average rating, top studios & tags (derived from `findScenes` with performer filter / aggregates). Read-only focusable tiles; Center on a tile opens the matching pre-filtered grid. Built alongside the global Stats page (G8). | 3 |
| G40 | **Add this performer to the focused scene/image** (replacement for "Add scenes and images") | Single-item action in the long-press/Menu drawer of a scene or image, behind the read-only PIN: pick performer via the existing search picker. No bulk selection. | 4 |

Full edit forms and bulk "add scenes and images" remain **excluded**.

**Phase 2 final scope:** original Phase 2 (G1, G2 seek bar, G10–G14, G15 view, G16 navigation) + pulled-forward **saved-filter delete/rename** and **Continue Watching row** (decision 10) + G36, G37, G38 + Phase 1 follow-ups 1–4 above.
