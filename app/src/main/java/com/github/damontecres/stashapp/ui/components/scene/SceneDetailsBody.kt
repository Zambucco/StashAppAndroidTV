package com.github.damontecres.stashapp.ui.components.scene

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.FullSceneData
import com.github.damontecres.stashapp.api.fragment.GalleryData
import com.github.damontecres.stashapp.api.fragment.GroupData
import com.github.damontecres.stashapp.api.fragment.MarkerData
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.api.fragment.SlimSceneData
import com.github.damontecres.stashapp.api.fragment.StashData
import com.github.damontecres.stashapp.api.fragment.StudioData
import com.github.damontecres.stashapp.ui.cards.StashCard
import com.github.damontecres.stashapp.api.fragment.TagData
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.cards.CardContext
import com.github.damontecres.stashapp.ui.cards.GroupCard
import com.github.damontecres.stashapp.ui.cards.PerformerCard
import com.github.damontecres.stashapp.ui.compat.FilterChipButton
import com.github.damontecres.stashapp.ui.components.FocusPair
import com.github.damontecres.stashapp.ui.components.ItemOnClicker
import com.github.damontecres.stashapp.ui.components.ItemsRow
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.components.moreInfoSection
import com.github.damontecres.stashapp.ui.titleCount
import com.github.damontecres.stashapp.util.customFieldEntries
import java.time.ZoneId

fun LazyListScope.sceneDetailsBody(
    scene: FullSceneData,
    tags: List<TagData>,
    performers: List<PerformerData>,
    galleries: List<GalleryData>,
    groups: List<GroupData>,
    markers: List<MarkerData>,
    suggestions: List<SlimSceneData>,
    uiConfig: ComposeUiConfig,
    itemOnClick: ItemOnClicker<Any>,
    removeLongClicker: LongClicker<Any>,
    defaultLongClicker: LongClicker<Any>,
    cardOnFocus: (Boolean, Int, Int) -> Unit,
    createFocusPair: (Int) -> FocusPair?,
    startPadding: Dp = 24.dp,
    bottomPadding: Dp = 16.dp,
    // Keeps card rows clear of the right overscan edge (SafeArea.horizontal on TV details)
    endPadding: Dp = 0.dp,
    // Read-only play/O history, loaded lazily (omitted when empty)
    history: SceneHistory = SceneHistory.EMPTY,
    // Music & Events mode: performers, venue and festivals share one compact horizontal row
    studio: StudioData? = null,
) {
    val combineCredits = uiConfig.musicEventsMode
    if (markers.isNotEmpty()) {
        item {
            ItemsRow(
                title = titleCount(R.string.stashapp_markers, markers),
                items = markers,
                uiConfig = uiConfig,
                itemOnClick = itemOnClick,
                longClicker = removeLongClicker,
                cardOnFocus = { isFocused, index ->
                    cardOnFocus.invoke(isFocused, 0, index)
                },
                focusPair = createFocusPair(0),
                modifier =
                    androidx.compose.ui.Modifier
                        .padding(start = startPadding, end = endPadding, bottom = bottomPadding),
            )
        }
    }
    if (!combineCredits && groups.isNotEmpty()) {
        item {
            ItemsRow(
                title = titleCount(R.string.stashapp_groups, groups),
                items = groups,
                uiConfig = uiConfig,
                itemOnClick = itemOnClick,
                longClicker = removeLongClicker,
                cardOnFocus = { isFocused, index ->
                    cardOnFocus.invoke(isFocused, 1, index)
                },
                focusPair = createFocusPair(1),
                modifier =
                    androidx.compose.ui.Modifier
                        .padding(start = startPadding, end = endPadding, bottom = bottomPadding),
                itemContent = { uiConfig, item, itemOnClick, longClicker, getFilterAndPosition, cardModifier ->
                    val index =
                        remember { scene.groups.firstOrNull { it.group.groupData.id == item.id }?.scene_index }
                    GroupCard(
                        uiConfig = uiConfig,
                        item = item,
                        onClick = {
                            itemOnClick.onClick(
                                item,
                                getFilterAndPosition?.invoke(item),
                            )
                        },
                        longClicker = longClicker,
                        getFilterAndPosition = getFilterAndPosition,
                        modifier = cardModifier,
                        cardContext = CardContext.GroupCardContext(index),
                    )
                },
            )
        }
    }
    val credits: List<StashData> = performers + listOfNotNull(studio) + groups
    if (combineCredits && credits.isNotEmpty()) {
        item {
            ItemsRow(
                title = stringResource(R.string.performance_credits),
                items = credits,
                uiConfig = uiConfig,
                itemOnClick = itemOnClick,
                longClicker = removeLongClicker,
                modifier =
                    androidx.compose.ui.Modifier
                        .padding(start = startPadding, end = endPadding, bottom = bottomPadding),
                cardOnFocus = { isFocused, index ->
                    cardOnFocus.invoke(isFocused, 2, index)
                },
                focusPair = createFocusPair(2),
                itemContent = { uiConfig, item, itemOnClick, longClicker, getFilterAndPosition, cardModifier ->
                    if (item is PerformerData) {
                        PerformerCard(
                            uiConfig = uiConfig,
                            item = item,
                            onClick = { itemOnClick.onClick(item, getFilterAndPosition?.invoke(item)) },
                            longClicker = longClicker,
                            getFilterAndPosition = getFilterAndPosition,
                            ageOnDate = scene.date,
                            modifier = cardModifier,
                        )
                    } else {
                        StashCard(
                            uiConfig = uiConfig,
                            item = item,
                            itemOnClick = { itemOnClick.onClick(item, null) },
                            longClicker = longClicker,
                            getFilterAndPosition = null,
                            modifier = cardModifier,
                        )
                    }
                },
            )
        }
    }
    if (!combineCredits && performers.isNotEmpty()) {
        item {
            ItemsRow(
                title = titleCount(R.string.stashapp_performers, performers),
                items = performers,
                uiConfig = uiConfig,
                itemOnClick = itemOnClick,
                longClicker = removeLongClicker,
                modifier =
                    androidx.compose.ui.Modifier
                        .padding(start = startPadding, end = endPadding, bottom = bottomPadding),
                cardOnFocus = { isFocused, index ->
                    cardOnFocus.invoke(isFocused, 2, index)
                },
                focusPair = createFocusPair(2),
                itemContent = { uiConfig, item, itemOnClick, longClicker, getFilterAndPosition, cardModifier ->
                    PerformerCard(
                        uiConfig = uiConfig,
                        item = item,
                        onClick = {
                            itemOnClick.onClick(
                                item,
                                getFilterAndPosition?.invoke(item),
                            )
                        },
                        longClicker = longClicker,
                        getFilterAndPosition = getFilterAndPosition,
                        ageOnDate = scene.date,
                        modifier = cardModifier,
                    )
                },
            )
        }
    }
    if (tags.isNotEmpty()) {
        item {
            ItemsRow(
                title = titleCount(R.string.stashapp_tags, tags),
                items = tags,
                uiConfig = uiConfig,
                itemOnClick = itemOnClick,
                longClicker = removeLongClicker,
                cardOnFocus = { isFocused, index ->
                    cardOnFocus.invoke(isFocused, 3, index)
                },
                focusPair = createFocusPair(3),
                modifier =
                    androidx.compose.ui.Modifier
                        .padding(start = startPadding, end = endPadding, bottom = bottomPadding),
            )
        }
    }
    if (galleries.isNotEmpty()) {
        item {
            ItemsRow(
                title = titleCount(R.string.stashapp_galleries, galleries),
                items = galleries,
                uiConfig = uiConfig,
                itemOnClick = itemOnClick,
                longClicker = removeLongClicker,
                cardOnFocus = { isFocused, index ->
                    cardOnFocus.invoke(isFocused, 4, index)
                },
                focusPair = createFocusPair(4),
                modifier =
                    androidx.compose.ui.Modifier
                        .padding(start = startPadding, end = endPadding, bottom = bottomPadding),
            )
        }
    }
    sceneHistorySection(
        history = history,
        modifier =
            androidx.compose.ui.Modifier
                .padding(start = startPadding, end = endPadding, bottom = bottomPadding),
    )
    if (suggestions.isNotEmpty()) {
        item {
            ItemsRow(
                title = titleCount(R.string.suggestions, suggestions),
                items = suggestions,
                uiConfig = uiConfig,
                itemOnClick = itemOnClick,
                longClicker = defaultLongClicker,
                cardOnFocus = { isFocused, index ->
                    cardOnFocus.invoke(isFocused, 5, index)
                },
                focusPair = createFocusPair(5),
                modifier =
                    androidx.compose.ui.Modifier
                        .padding(start = startPadding, end = endPadding, bottom = bottomPadding),
            )
        }
    }
    // Read-only custom fields, last so it never sits between card rows
    moreInfoSection(
        entries = customFieldEntries(scene.custom_fields),
        modifier = androidx.compose.ui.Modifier.padding(start = startPadding, end = maxOf(startPadding, endPadding)),
    )
}

/**
 * Read-only "History" section with a row of date chips each for plays and O-count, newest first.
 *
 * A row is omitted when its list is empty, and the whole section when both are. Chips are focusable so D-pad
 * Left/Right scrolls through them, but Center does nothing (deleting history entries is out of scope).
 */
fun LazyListScope.sceneHistorySection(
    history: SceneHistory,
    modifier: Modifier = Modifier,
) {
    if (history.isEmpty) return
    item(key = "scene_history_title") {
        Text(
            text = stringResource(R.string.stashapp_history),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = modifier.padding(top = 4.dp),
        )
    }
    if (history.plays.isNotEmpty()) {
        item(key = "scene_history_plays") {
            SceneHistoryRow(
                title = stringResource(R.string.scene_history_plays, history.plays.size),
                timestamps = history.plays,
                modifier = modifier,
            )
        }
    }
    if (history.os.isNotEmpty()) {
        item(key = "scene_history_os") {
            SceneHistoryRow(
                title = stringResource(R.string.scene_history_o_count, history.os.size),
                timestamps = history.os,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun SceneHistoryRow(
    title: String,
    timestamps: List<String>,
    modifier: Modifier = Modifier,
) {
    // Observable locale (lint NonObservableLocale): recomposes if the device locale changes
    val locale = LocalConfiguration.current.locales[0]
    val labels =
        remember(timestamps, locale) {
            val zone = ZoneId.systemDefault()
            timestamps.map { formatHistoryTimestamp(it, locale, zone) }
        }
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            // Room for the focused chip's border and glow
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            itemsIndexed(labels) { _, label ->
                FilterChipButton(
                    label = label,
                    selected = false,
                    // Read-only: Center is a no-op and keeps focus where it is
                    onClick = {},
                )
            }
        }
    }
}
