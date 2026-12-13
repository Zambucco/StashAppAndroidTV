package com.github.damontecres.stashapp.ui.pages

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.api.fragment.TagData
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.Destination
import com.github.damontecres.stashapp.navigation.NavigationListener
import com.github.damontecres.stashapp.navigation.NavigationManager
import com.github.damontecres.stashapp.ui.AppColorScheme
import com.github.damontecres.stashapp.ui.AppTheme
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.PreviewTheme
import com.github.damontecres.stashapp.ui.cards.IconRowText
import com.github.damontecres.stashapp.ui.cards.RootCard
import com.github.damontecres.stashapp.ui.chooseColorScheme
import com.github.damontecres.stashapp.ui.compat.Button
import com.github.damontecres.stashapp.ui.compat.Card
import com.github.damontecres.stashapp.ui.compat.FilterChipButton
import com.github.damontecres.stashapp.ui.compat.PrimaryActionButton
import com.github.damontecres.stashapp.ui.getTheme
import com.github.damontecres.stashapp.ui.parseThemeJson
import com.github.damontecres.stashapp.ui.readThemeJson
import com.github.damontecres.stashapp.ui.theme.BuiltInThemeDefinition
import com.github.damontecres.stashapp.ui.theme.DYNAMIC_MONET_THEME_NAME
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.theme.NavActiveIndicatorStyle
import com.github.damontecres.stashapp.ui.theme.STASH_UI_MIDNIGHT_THEME_NAME
import com.github.damontecres.stashapp.ui.theme.StashUiHatchedBar
import com.github.damontecres.stashapp.ui.theme.TABULAR_NUMS
import com.github.damontecres.stashapp.ui.theme.ThemeBrandMark
import com.github.damontecres.stashapp.ui.theme.ThemeCategory
import com.github.damontecres.stashapp.ui.theme.ThemePreset
import com.github.damontecres.stashapp.ui.theme.builtInThemePresets
import com.github.damontecres.stashapp.ui.theme.dynamicThemeDefinition
import com.github.damontecres.stashapp.ui.theme.isDynamicThemeName
import com.github.damontecres.stashapp.ui.theme.resolveBuiltInTheme
import com.github.damontecres.stashapp.ui.theme.themeAmbientBackground
import com.github.damontecres.stashapp.ui.uiConfigPreview
import com.github.damontecres.stashapp.util.StashCoroutineExceptionHandler
import com.github.damontecres.stashapp.util.StashServer
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.util.preferences
import com.github.damontecres.stashapp.util.updateInterfacePreferences
import com.github.damontecres.stashapp.views.durationToString
import kotlinx.coroutines.launch
import java.io.File
import java.util.EnumMap

private const val TAG = "ChooseTheme"

@Composable
fun ChooseThemePage(
    server: StashServer,
    navigationManager: NavigationManager,
    uiConfig: ComposeUiConfig,
    onChooseTheme: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isSystemInDark = isSystemInDarkTheme()
    val themeStyle = uiConfig.preferences.interfacePreferences.themeStyle
    val dynamicTheme = remember(context) { dynamicThemeDefinition(context) }
    val builtInThemes =
        remember(dynamicTheme) {
            listOfNotNull(dynamicTheme) + builtInThemePresets()
        }

    val initialThemeName =
        uiConfig.preferences.interfacePreferences.theme
            .ifBlank {
                if (dynamicTheme != null) DYNAMIC_MONET_THEME_NAME else STASH_UI_MIDNIGHT_THEME_NAME
            }

    var selectedName by remember { mutableStateOf(initialThemeName) }
    var previewedName by remember { mutableStateOf(initialThemeName) }
    var previewAppScheme by remember {
        mutableStateOf(
            getTheme(
                context = context,
                themeStyle = themeStyle,
                themeName = initialThemeName,
                isSystemInDarkTheme = isSystemInDark,
            ),
        )
    }

    var customThemes by remember { mutableStateOf(getThemes(context)) }
    var showDialog by remember { mutableStateOf(false) }

    val activeTokens = LocalAppDesignTokens.current
    val selectedBuiltIn =
        if (isDynamicThemeName(selectedName)) dynamicTheme else resolveBuiltInTheme(selectedName)
    val selectedTitle = selectedBuiltIn?.preset?.displayName ?: selectedName
    val selectedSubtitle =
        selectedBuiltIn?.preset?.subtitle ?: "Custom Stash tag theme"
    val previewedBuiltIn =
        if (isDynamicThemeName(previewedName)) dynamicTheme else resolveBuiltInTheme(previewedName)
    val previewTitle = previewedBuiltIn?.preset?.displayName ?: previewedName
    val headerStatusText =
        if (previewedName.equals(selectedName, ignoreCase = true)) {
            "Selected: $selectedTitle — $selectedSubtitle"
        } else {
            "Selected: $selectedTitle  •  Previewing: $previewTitle"
        }

    val dynamicThemes =
        remember(builtInThemes) {
            builtInThemes.filter { it.preset.category == ThemeCategory.DYNAMIC }
        }
    val stashUiThemes =
        remember(builtInThemes) {
            builtInThemes.filter { it.preset.category == ThemeCategory.STASH_UI }
        }
    val streamingThemes =
        remember(builtInThemes) {
            builtInThemes.filter { it.preset.category == ThemeCategory.STREAMING }
        }
    val initialFocusThemeId =
        remember(builtInThemes, initialThemeName) {
            if (isDynamicThemeName(initialThemeName) && dynamicTheme != null) {
                dynamicTheme.preset.id
            } else {
                resolveBuiltInTheme(initialThemeName)?.preset?.id
                    ?: dynamicThemes.firstOrNull()?.preset?.id
                    ?: stashUiThemes.firstOrNull()?.preset?.id
            }
        }
    val initialFocusRequester = remember { FocusRequester() }
    val applyButtonFocusRequester = remember { FocusRequester() }
    val applySelectedTheme: () -> Unit = {
        scope.launch(StashCoroutineExceptionHandler()) {
            context.preferences.updateData {
                it.updateInterfacePreferences {
                    theme = selectedName
                }
            }
            onChooseTheme.invoke(selectedName)
            navigationManager.goToMain()
        }
    }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { initialFocusRequester.requestFocus() }
    }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .themeAmbientBackground(activeTokens),
    ) {
        // Pinned Compact Header
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "Appearance & themes",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = headerStatusText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Pinned Live Interactive Theme Preview Stage at Top (includes Apply button)
        Box(modifier = Modifier.padding(horizontal = 24.dp)) {
            ThemeLivePreviewStage(
                previewAppScheme = previewAppScheme,
                uiConfig = uiConfig,
                applyLabel = "Apply $selectedTitle",
                applyFocusRequester = applyButtonFocusRequester,
                onApplyFocus = {
                    previewedName = selectedName
                    previewAppScheme =
                        getTheme(
                            context = context,
                            themeStyle = themeStyle,
                            themeName = selectedName,
                            isSystemInDarkTheme = isSystemInDark,
                        )
                },
                onApplyClick = applySelectedTheme,
            )
        }

        Spacer(Modifier.height(10.dp))

        // Scrollable Theme Carousels
        LazyColumn(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (dynamicThemes.isNotEmpty()) {
                item {
                    BuiltInThemeRow(
                        title = ThemeCategory.DYNAMIC.label,
                        themes = dynamicThemes,
                        selectedName = selectedName,
                        initialFocusThemeId = initialFocusThemeId,
                        initialFocusRequester = initialFocusRequester,
                        onPreview = { def ->
                            previewedName = def.preset.id
                            previewAppScheme =
                                chooseColorScheme(
                                    themeStyle,
                                    isSystemInDark,
                                    def.colorSchemeSet,
                                )
                        },
                        onSelect = { def ->
                            selectedName = def.preset.id
                            previewedName = def.preset.id
                            previewAppScheme =
                                chooseColorScheme(
                                    themeStyle,
                                    isSystemInDark,
                                    def.colorSchemeSet,
                                )
                            runCatching { applyButtonFocusRequester.requestFocus() }
                        },
                    )
                }
            }
            // Stash UI Themes Carousel
            item {
                BuiltInThemeRow(
                    title = "${ThemeCategory.STASH_UI.label} (${stashUiThemes.size})",
                    themes = stashUiThemes,
                    selectedName = selectedName,
                    initialFocusThemeId = initialFocusThemeId,
                    initialFocusRequester = initialFocusRequester,
                    onPreview = { def ->
                        previewedName = def.preset.id
                        previewAppScheme =
                            chooseColorScheme(
                                themeStyle,
                                isSystemInDark,
                                def.colorSchemeSet,
                            )
                    },
                    onSelect = { def ->
                        selectedName = def.preset.id
                        previewedName = def.preset.id
                        previewAppScheme =
                            chooseColorScheme(
                                themeStyle,
                                isSystemInDark,
                                def.colorSchemeSet,
                            )
                        runCatching { applyButtonFocusRequester.requestFocus() }
                    },
                )
            }

            // Streaming & Media Themes Carousel
            item {
                BuiltInThemeRow(
                    title = "${ThemeCategory.STREAMING.label} (${streamingThemes.size})",
                    themes = streamingThemes,
                    selectedName = selectedName,
                    initialFocusThemeId = initialFocusThemeId,
                    initialFocusRequester = initialFocusRequester,
                    onPreview = { def ->
                        previewedName = def.preset.id
                        previewAppScheme =
                            chooseColorScheme(
                                themeStyle,
                                isSystemInDark,
                                def.colorSchemeSet,
                            )
                    },
                    onSelect = { def ->
                        selectedName = def.preset.id
                        previewedName = def.preset.id
                        previewAppScheme =
                            chooseColorScheme(
                                themeStyle,
                                isSystemInDark,
                                def.colorSchemeSet,
                            )
                        runCatching { applyButtonFocusRequester.requestFocus() }
                    },
                )
            }

            // Custom JSON Themes
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Custom tag themes",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item {
                            Button(
                                onClick = { showDialog = true },
                            ) {
                                Text(
                                    text = "Import from Stash tag",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                        items(customThemes, key = { it }) { themeName ->
                            val isSelected = selectedName == themeName
                            FilterChipButton(
                                label = themeName,
                                selected = isSelected,
                                modifier =
                                    Modifier.onFocusChanged {
                                        if (it.isFocused) {
                                            previewedName = themeName
                                            previewAppScheme =
                                                chooseColorScheme(
                                                    themeStyle,
                                                    isSystemInDark,
                                                    readThemeJson(context, themeName),
                                                )
                                        }
                                    },
                                onClick = {
                                    selectedName = themeName
                                    previewedName = themeName
                                    val theme = readThemeJson(context, themeName)
                                    previewAppScheme =
                                        chooseColorScheme(
                                            themeStyle,
                                            isSystemInDark,
                                            theme,
                                        )
                                    runCatching { applyButtonFocusRequester.requestFocus() }
                                },
                            )
                        }
                    }
                    if (customThemes.isNotEmpty()) {
                        Text(
                            text = "Tip: Long-press a custom theme in the legacy picker or overwrite by re-importing its tag.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    SearchForDialog(
        show = showDialog,
        startingSearchQuery = "Theme",
        dialogTitle = "Choose tag to import theme",
        dataType = DataType.TAG,
        uiConfig = uiConfig,
        onDismissRequest = { showDialog = false },
        onItemClick = { item ->
            item as TagData
            if (item.description.isNotNullOrBlank()) {
                val colorSchemeSet =
                    try {
                        parseThemeJson(item.description)
                    } catch (ex: Exception) {
                        Log.w(TAG, "Cannot parse JSON", ex)
                        Toast
                            .makeText(
                                context,
                                "Could not parse JSON: ${ex.localizedMessage}",
                                Toast.LENGTH_LONG,
                            ).show()
                        return@SearchForDialog
                    }
                try {
                    writeJson(context, item.name, item.description)
                } catch (ex: Exception) {
                    Log.w(TAG, "Cannot save JSON file", ex)
                    Toast
                        .makeText(
                            context,
                            "Could not save file: ${ex.localizedMessage}",
                            Toast.LENGTH_LONG,
                        ).show()
                    return@SearchForDialog
                }
                selectedName = item.name
                previewedName = item.name
                previewAppScheme =
                    chooseColorScheme(
                        themeStyle,
                        isSystemInDark,
                        colorSchemeSet,
                    )
                customThemes = getThemes(context)
                runCatching { applyButtonFocusRequester.requestFocus() }
            } else {
                Toast
                    .makeText(context, "Tag description is empty.", Toast.LENGTH_SHORT)
                    .show()
            }
        },
        showRecent = false,
        showSuggestions = false,
        allowCreate = false,
    )
}

@Composable
private fun BuiltInThemeRow(
    title: String,
    themes: List<BuiltInThemeDefinition>,
    selectedName: String,
    initialFocusThemeId: String? = null,
    initialFocusRequester: FocusRequester? = null,
    onPreview: (BuiltInThemeDefinition) -> Unit,
    onSelect: (BuiltInThemeDefinition) -> Unit,
) {
    val initialIndex =
        remember(themes) {
            themes
                .indexOfFirst {
                    selectedName.equals(it.preset.id, ignoreCase = true) ||
                        (it.preset == ThemePreset.STASH_UI_MIDNIGHT && selectedName.equals("default", ignoreCase = true))
                }.coerceAtLeast(0)
        }
    val rowState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        LazyRow(
            state = rowState,
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
        ) {
            items(themes, key = { it.preset.id }) { def ->
                val isSelected =
                    selectedName.equals(def.preset.id, ignoreCase = true) ||
                        (def.preset == ThemePreset.STASH_UI_MIDNIGHT && selectedName.equals("default", ignoreCase = true))
                BuiltInThemeSwatchCard(
                    definition = def,
                    isSelected = isSelected,
                    focusRequester = if (def.preset.id == initialFocusThemeId) initialFocusRequester else null,
                    onPreview = { onPreview(def) },
                    onSelect = { onSelect(def) },
                )
            }
        }
    }
}

@Composable
private fun BuiltInThemeSwatchCard(
    definition: BuiltInThemeDefinition,
    isSelected: Boolean,
    focusRequester: FocusRequester? = null,
    onPreview: () -> Unit,
    onSelect: () -> Unit,
) {
    val tokens = LocalAppDesignTokens.current
    val cardShape = RoundedCornerShape(tokens.cardCornerRadius)
    Card(
        onClick = onSelect,
        modifier =
            Modifier
                .width(196.dp)
                .then(
                    if (focusRequester != null) {
                        Modifier.focusRequester(focusRequester)
                    } else {
                        Modifier
                    },
                ).onFocusChanged {
                    if (it.isFocused) {
                        onPreview()
                    }
                },
        shape = cardShape,
        containerColor = if (isSelected) tokens.elevatedSurface else tokens.cardContainer,
        unfocusedBorder =
            BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) tokens.accent else tokens.subtleBorder,
            ),
        focusedBorder = BorderStroke(tokens.focusBorderWidth, tokens.focusBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    definition.swatchColors.forEach { swatch ->
                        Box(
                            modifier =
                                Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(1.dp, Color(0x44FFFFFF), CircleShape),
                        )
                    }
                }
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = tokens.accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = definition.preset.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = definition.preset.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ThemeLivePreviewStage(
    previewAppScheme: AppColorScheme,
    uiConfig: ComposeUiConfig,
    applyLabel: String,
    applyFocusRequester: FocusRequester,
    onApplyFocus: () -> Unit,
    onApplyClick: () -> Unit,
) {
    AppTheme(colorScheme = previewAppScheme) {
        val tokens = LocalAppDesignTokens.current
        val stageShape = RoundedCornerShape(tokens.dialogCornerRadius)
        val columnScale = (5f / uiConfig.cardSettings.columns.toFloat().coerceAtLeast(1f)).coerceAtLeast(0.5f)
        val previewImageWidth = 178.dp / columnScale
        val previewImageHeight = 100.dp / columnScale
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(204.dp)
                    .background(MaterialTheme.colorScheme.background, stageShape)
                    .clip(stageShape)
                    .themeAmbientBackground(tokens)
                    .border(1.dp, tokens.subtleBorder, stageShape),
        ) {
            // Left Mini Navigation Rail Preview
            Column(
                modifier =
                    Modifier
                        .width(164.dp)
                        .fillMaxHeight()
                        .background(tokens.drawerBackground)
                        .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ThemeBrandMark(
                    tokens = tokens,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                PreviewNavItem(label = "Home", selected = true)
                PreviewNavItem(label = "Scenes", selected = false)
                PreviewNavItem(label = "Performers", selected = false)
                PreviewNavItem(label = "Utilities", selected = false)
            }

            // Vertical divider
            Box(
                modifier =
                    Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(tokens.drawerDivider),
            )

            // Right Content & Card Preview
            Row(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val dataTypeMap =
                    remember {
                        EnumMap<DataType, Int>(DataType::class.java).apply {
                            this[DataType.TAG] = 2
                            this[DataType.PERFORMER] = 3
                            this[DataType.GROUP] = 1
                            this[DataType.MARKER] = 5
                        }
                    }
                RootCard(
                    item = "",
                    onClick = {},
                    title = AnnotatedString("Midnight Cinema Showcase"),
                    modifier = Modifier.focusProperties { canFocus = false },
                    imageContent = {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                tokens.accent.copy(alpha = 0.25f),
                                                MaterialTheme.colorScheme.surfaceVariant,
                                            ),
                                        ),
                                    ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                modifier = Modifier.fillMaxSize(0.45f),
                                painter = painterResource(R.drawable.baseline_camera_indoor_48),
                                contentDescription = null,
                            )
                        }
                    },
                    subtitle = {
                        Text(
                            text = "2026-12-02 • Studio Showcase",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    footerBadges = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .background(tokens.watchedBg, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = "Watched",
                                    color = tokens.watchedInk,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(
                                text = "★ 4.5",
                                color = tokens.ratingStarTint,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                            )
                        }
                    },
                    description = {
                        IconRowText(
                            sfwMode = uiConfig.hideAdultContent,
                            dataTypeMap,
                            2,
                            Modifier.align(Alignment.Center),
                        )
                    },
                    uiConfig = uiConfig,
                    imageWidth = previewImageWidth,
                    imageHeight = previewImageHeight,
                    longClicker = { _: Any, _ -> },
                    getFilterAndPosition = null,
                    imageOverlay = {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier =
                                    Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .fillMaxHeight(0.45f)
                                        .background(
                                            Brush.verticalGradient(
                                                0f to Color.Transparent,
                                                1f to Color(0xCC000000),
                                            ),
                                        ),
                            )
                            Text(
                                text = "4K",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                modifier =
                                    Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(start = 8.dp, bottom = 7.dp),
                            )
                            Text(
                                text = durationToString(1625.2),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                                modifier =
                                    Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 8.dp, bottom = 7.dp),
                            )
                            Box(
                                modifier =
                                    Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .background(tokens.progressTrack),
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(0.6f)
                                            .background(tokens.progressFill),
                                )
                            }
                        }
                    },
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = tokens.preset.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = tokens.preset.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChipButton(
                            label = "All",
                            selected = true,
                            onClick = {},
                            modifier = Modifier.focusProperties { canFocus = false },
                        )
                        FilterChipButton(
                            label = "Unwatched",
                            selected = false,
                            onClick = {},
                            modifier = Modifier.focusProperties { canFocus = false },
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryActionButton(
                            onClick = onApplyClick,
                            modifier =
                                Modifier
                                    .focusRequester(applyFocusRequester)
                                    .onFocusChanged {
                                        if (it.isFocused) {
                                            onApplyFocus()
                                        }
                                    },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = applyLabel,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Button(
                            onClick = {},
                            modifier = Modifier.focusProperties { canFocus = false },
                        ) {
                            Text(text = "More", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewNavItem(
    label: String,
    selected: Boolean,
) {
    val tokens = LocalAppDesignTokens.current
    val bgModifier =
        if (selected && tokens.navActiveStyle == NavActiveIndicatorStyle.PILL_GLASS) {
            Modifier.background(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
            )
        } else {
            Modifier
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(bgModifier)
                .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (selected && tokens.navActiveStyle == NavActiveIndicatorStyle.LEFT_ACCENT_BAR) {
            Box(
                modifier =
                    Modifier
                        .width(3.dp)
                        .height(16.dp)
                        .background(tokens.accent, RoundedCornerShape(2.dp)),
            )
        }
        Text(
            text = label,
            color =
                if (selected) {
                    if (tokens.navActiveStyle == NavActiveIndicatorStyle.PILL_GLASS) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        tokens.accent
                    }
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        if (selected && tokens.navActiveStyle == NavActiveIndicatorStyle.HATCHED_BAR) {
            StashUiHatchedBar(
                modifier = Modifier.width(18.dp).height(10.dp),
                stripeColor = tokens.accent,
            )
        }
    }
}

fun writeJson(
    context: Context,
    name: String,
    content: String,
) {
    val dir = context.getDir("themes", Context.MODE_PRIVATE)
    File(dir, "$name.json").writeText(content)
}

fun getThemes(context: Context): List<String> {
    val dir = context.getDir("themes", Context.MODE_PRIVATE)
    return dir
        ?.listFiles { _, name -> name.endsWith(".json") }
        ?.map { it.name.removeSuffix(".json") } ?: listOf()
}

fun deleteJson(
    context: Context,
    name: String,
): Boolean {
    val dir = context.getDir("themes", Context.MODE_PRIVATE)
    return File(dir, "$name.json").delete()
}

@Preview
@Composable
private fun ChooseThemePagePreview() {
    PreviewTheme {
        ChooseThemePage(
            server = StashServer("0.0.0.0", null),
            navigationManager =
                object : NavigationManager {
                    override var previousDestination: Destination?
                        get() = TODO("Not yet implemented")
                        set(value) {}

                    override fun navigate(destination: Destination) {
                        TODO("Not yet implemented")
                    }

                    override fun goBack() {
                        TODO("Not yet implemented")
                    }

                    override fun goToMain() {
                        TODO("Not yet implemented")
                    }

                    override fun clearPinFragment() {
                        TODO("Not yet implemented")
                    }

                    override fun addListener(listener: NavigationListener) {
                        TODO("Not yet implemented")
                    }
                },
            uiConfig = uiConfigPreview,
            onChooseTheme = {},
            modifier = Modifier,
        )
    }
}
