package com.github.damontecres.stashapp.ui.nav

import com.github.damontecres.stashapp.data.DataType

enum class SidebarTab(
    val key: String,
    val drawerPage: DrawerPage,
    val required: Boolean = false,
) {
    SEARCH("SEARCH", DrawerPage.SearchPage),
    HOME("HOME", DrawerPage.HomePage),
    SCENES("SCENES", DrawerPage.DataTypePage(DataType.SCENE)),
    GALLERIES("GALLERIES", DrawerPage.DataTypePage(DataType.GALLERY)),
    PERFORMERS("PERFORMERS", DrawerPage.DataTypePage(DataType.PERFORMER)),
    STUDIOS("STUDIOS", DrawerPage.DataTypePage(DataType.STUDIO)),
    TAGS("TAGS", DrawerPage.DataTypePage(DataType.TAG)),
    GROUPS("GROUPS", DrawerPage.DataTypePage(DataType.GROUP)),
    MARKERS("MARKERS", DrawerPage.DataTypePage(DataType.MARKER)),
    IMAGES("IMAGES", DrawerPage.DataTypePage(DataType.IMAGE)),
    DISCOVER("DISCOVER", DrawerPage.DiscoverPage),
    BANDS("BANDS", DrawerPage.BandPage),
    BROWSE("BROWSE", DrawerPage.BrowsePage),
    UTILITIES("UTILITIES", DrawerPage.UtilitiesPage),
    SETTINGS("SETTINGS", DrawerPage.SettingPage, required = true),
    ;

    companion object {
        fun fromKey(key: String): SidebarTab? = entries.firstOrNull { it.key == key }
    }
}

val DEFAULT_SIDEBAR_TABS: List<SidebarTab> =
    listOf(
        SidebarTab.HOME,
        SidebarTab.SEARCH,
        SidebarTab.SCENES,
        SidebarTab.PERFORMERS,
        SidebarTab.DISCOVER,
        SidebarTab.BROWSE,
        SidebarTab.SETTINGS,
    )

fun resolveEnabledSidebarTabs(
    savedKeys: List<String>,
    customized: Boolean,
): List<SidebarTab> {
    if (!customized || savedKeys.isEmpty()) {
        return DEFAULT_SIDEBAR_TABS
    }
    val resolved = savedKeys.mapNotNull { SidebarTab.fromKey(it) }.distinct()
    if (resolved.isEmpty()) {
        return DEFAULT_SIDEBAR_TABS
    }
    return if (SidebarTab.SETTINGS in resolved) {
        resolved
    } else {
        resolved + SidebarTab.SETTINGS
    }
}

fun resolveSidebarDrawerPages(
    savedKeys: List<String>,
    customized: Boolean,
    showDataType: (DataType) -> Boolean,
): List<DrawerPage> =
    resolveEnabledSidebarTabs(savedKeys, customized)
        .filter { tab ->
            val page = tab.drawerPage
            page !is DrawerPage.DataTypePage || showDataType(page.dataType)
        }.map { it.drawerPage }

fun buildEditableSidebarEntries(
    savedKeys: List<String>,
    customized: Boolean,
): List<Pair<SidebarTab, Boolean>> {
    val enabled = resolveEnabledSidebarTabs(savedKeys, customized)
    val enabledSet = enabled.toSet()
    val hidden = SidebarTab.entries.filterNot { it in enabledSet }
    return enabled.map { it to true } + hidden.map { it to false }
}

fun moveSidebarEntry(
    entries: List<Pair<SidebarTab, Boolean>>,
    index: Int,
    delta: Int,
): List<Pair<SidebarTab, Boolean>> {
    val target = index + delta
    if (index !in entries.indices || target !in entries.indices || delta == 0) {
        return entries
    }
    return entries.toMutableList().apply {
        val item = removeAt(index)
        add(target, item)
    }
}

fun toggleSidebarEntry(
    entries: List<Pair<SidebarTab, Boolean>>,
    index: Int,
): List<Pair<SidebarTab, Boolean>> {
    if (index !in entries.indices) return entries
    val (tab, enabled) = entries[index]
    if (tab.required) return entries
    return entries.toMutableList().apply {
        this[index] = tab to !enabled
    }
}

fun extractEnabledSidebarKeys(entries: List<Pair<SidebarTab, Boolean>>): List<String> {
    val enabledKeys = entries.filter { it.second }.map { it.first.key }
    return if (SidebarTab.SETTINGS.key in enabledKeys) {
        enabledKeys
    } else {
        enabledKeys + SidebarTab.SETTINGS.key
    }
}
