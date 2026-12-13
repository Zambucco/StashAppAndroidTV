# Changelog

All notable changes to **Stashoid** are documented in this file.
New releases automatically publish matching sections to GitHub Releases and bundle this changelog inside the app under **Preferences → About → Changelog**.

## [Unreleased]

### Added
- **Music &amp; Events Mode (per server)**: New **Settings → Server &amp; Security → Library mode → Music &amp; Events mode** toggle that presents a single Stash server as a music &amp; events library — Scenes become **Performances**, Groups become **Festivals**, Performers become **Artists**, Studios become **Venues**, Tags become **Genres**, and Markers become **Tracks**. Adult-only details (O counter, body measurements, stash-box links, Discover, batch tagger and duplicate tools) are hidden while it is enabled. The setting is stored per server, so other servers keep their normal labels and UI.
- **Music &amp; Events home rows**: Home row titles are rebuilt from the library's own vocabulary instead of the server's wording, so "Recently Added Scenes" becomes **Recently Added Performances**, "Recently Released Groups" becomes **Latest Festivals** and "Recently Added Studios" becomes **Recently Added Venues**. The same titles are used in the home row editor.
- **Band pages in Music &amp; Events mode**: Artist pages open with **Performances**, **Festivals**, **Performs with** and **Tracks** tabs first, so a band entry shows every gig and festival it played, its galleries, and the line-up (the artists credited on those gigs) — each member opens their own page with their own gigs.
- **Band line-up row**: A band's details page now shows a derived **Line-up** row — the artists credited on at least half of its performances, most frequent first, with a long-press menu showing how many performances each member played and a shortcut to just those gigs. Nothing is written to the server, so members need not be tagged.
- **Optional Bands tab**: **Settings → Server &amp; Security → Library mode → Band tag** takes the name of a tag (for example `Band`). When set on a music &amp; events server, a **Bands** tab appears in the sidebar that lists only the artists carrying that tag; leave it blank to hide the tab. Bands is also available in the sidebar tabs editor, and the tab is hidden outside music &amp; events mode.
- **Music &amp; Events sort &amp; venue wording**: Sort labels follow the library vocabulary (**Venue**, **Artist count**, **Performance count**, **Track count**, **Genre count**, **Stage count**, **Active years**) and adult-only sorts (O counter, measurements, penis length, last O) are removed. Venue pages show **Part of** for the parent venue, **Stages** for sub-venues, and **Include stage content** on their filters.

### Fixed
- **Sort option lists could contain a null on some launch orders**: A default method on the sort-option interface made the JVM initialize the interface (and its shared list of sorts) while a sort option was still being constructed, which could cache a `null` entry and crash the sort menu. The music/events label is now resolved through an extension property instead, and a regression test guards every sort list.


## [1.0.2] - 2026-12-02

### Added
- **Sidebar Tabs Editor**: Added **Sidebar Tabs** in Settings (Basic Interface and Show/Hide Tabs) to reorder sidebar navigation tabs and toggle which tabs appear.

### Changed
- **Default Sidebar Layout**: Ordered default sidebar tabs as **Search, Home, Scenes, Galleries, Performers, Studios, Tags, Groups, Utilities, Settings**, hiding **Images** by default (can be re-enabled anytime in Settings).

## [1.0.1] - 2026-12-02

### Changed
- **Update Performer Image**: Automatically detects the performer from the image, its gallery, or the active performer filter and updates immediately in one click when a single performer matches (showing only the gallery/image performers when multiple match, and falling back to search only on untagged standalone images).

## [1.0.0] - 2026-12-02

### Added
- **Midnight & Visual Themes**: Exact Stash UI **Midnight** theme as default alongside **Forest**, **Ocean**, **Plum**, **Apple TV+**, **Plex Cinema**, and **Classic Default**, paired with bundled **Barlow Semi Condensed** fonts.
- **Stash Right-Click & TV Long-Press Menus**: Full context actions across grids and full-screen views — Add Tag/Performer/Gallery/Scene, Auto-Tag, Delete Tag/Performer/Gallery, `Edit Scene…` (Set Studio, Add Group, 2-step Delete), `Update Performer Image…`, and `Set Gallery Cover Image…` (including OK long-press and Menu button in Full-Screen Images).
- **Quick Filter Pills Everywhere**: **All / Unwatched / Watched / Favourites / Markers** pills added to Scenes and inside Studio, Performer, Tag, Gallery, and Group scene tabs while keeping sub-studio toggles and sort orders.
- **In-App Changelog & Auto-Updater**: Bundled **Changelog** viewer in **Preferences → About** and ABI-aware GitHub updater targeting `Zambucco/StashAppAndroidTV`.

### Changed
- **Rebranded to Stashoid**: Updated launcher app name, TV safe-zone Midnight banner (`STASHOID`), adaptive app icon, and reset versioning to `v1.0.0`.
- **Scene Details TV Layout**: Bottom-aligned wide header leaving the cover art clear, unified pill button focus styling, and D-pad-friendly layout placing the star rating bar on the top title row so Up from Play goes cleanly to Description without accidentally changing stars.
- **Scene Cards**: Moved Watched/Unwatched eye icon (+ play count) and CC badge into the card icon bar alongside tags, performers, markers, and O-counter, freeing space for a larger Studio logo/name strip.
