# Changelog

All notable changes to **Stashoid** are documented in this file.
New releases automatically publish matching sections to GitHub Releases and bundle this changelog inside the app under **Preferences → About → Changelog**.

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
