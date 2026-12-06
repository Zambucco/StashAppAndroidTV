package com.github.damontecres.stashapp.ui.cards

import androidx.annotation.DrawableRes
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.PlayerSurface
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import androidx.media3.ui.compose.modifiers.resizeWithContentScale
import androidx.media3.ui.compose.state.rememberPresentationState
import androidx.tv.material3.Border
import androidx.tv.material3.CardBorder
import androidx.tv.material3.CardColors
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.CardGlow
import androidx.tv.material3.CardScale
import androidx.tv.material3.CardShape
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.ProvideTextStyle
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.Disposable
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.github.damontecres.stashapp.R
import com.github.damontecres.stashapp.actions.StashAction
import com.github.damontecres.stashapp.api.fragment.FullSceneData
import com.github.damontecres.stashapp.api.fragment.GalleryData
import com.github.damontecres.stashapp.api.fragment.GroupData
import com.github.damontecres.stashapp.api.fragment.GroupRelationshipData
import com.github.damontecres.stashapp.api.fragment.ImageData
import com.github.damontecres.stashapp.api.fragment.MarkerData
import com.github.damontecres.stashapp.api.fragment.PerformerData
import com.github.damontecres.stashapp.api.fragment.SlimSceneData
import com.github.damontecres.stashapp.api.fragment.StudioData
import com.github.damontecres.stashapp.api.fragment.TagData
import com.github.damontecres.stashapp.data.DataType
import com.github.damontecres.stashapp.navigation.FilterAndPosition
import com.github.damontecres.stashapp.playback.maybeMuteAudio
import com.github.damontecres.stashapp.presenters.StashPresenter.Companion.isDefaultUrl
import com.github.damontecres.stashapp.suppliers.FilterArgs
import com.github.damontecres.stashapp.ui.ComposeUiConfig
import com.github.damontecres.stashapp.ui.FontAwesome
import com.github.damontecres.stashapp.ui.LocalGlobalContext
import com.github.damontecres.stashapp.ui.LocalPlayerContext
import com.github.damontecres.stashapp.ui.compat.Card
import com.github.damontecres.stashapp.ui.components.LocalLastActionOrigin
import com.github.damontecres.stashapp.ui.components.LongClicker
import com.github.damontecres.stashapp.ui.enableMarquee
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.theme.TABULAR_NUMS
import com.github.damontecres.stashapp.ui.util.playOnClickSound
import com.github.damontecres.stashapp.util.CreateNew
import com.github.damontecres.stashapp.util.asSlimeSceneData
import com.github.damontecres.stashapp.util.isNotNullOrBlank
import com.github.damontecres.stashapp.views.getRatingAsDecimalString
import kotlinx.coroutines.delay
import java.util.EnumMap
import android.view.KeyEvent as AndroidKeyEvent

@Composable
fun ImageOverlay(
    ratingsAsStars: Boolean,
    modifier: Modifier = Modifier,
    rating100: Int? = null,
    favorite: Boolean = false,
    organized: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val tokens = LocalAppDesignTokens.current
    val showRatings = LocalGlobalContext.current.preferences.interfacePreferences.showRatingOnCards

    Box(modifier = modifier.fillMaxSize()) {
        if (showRatings && rating100 != null && rating100 > 0) {
            val ratingText = getRatingAsDecimalString(rating100, ratingsAsStars)
            val display = if (ratingsAsStars) "★ $ratingText" else ratingText

            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .background(
                            color = Color(0xBF0A0A0D),
                            shape = RoundedCornerShape(6.dp),
                        ).padding(horizontal = 6.dp, vertical = 3.dp),
            ) {
                Text(
                    text = display,
                    color = tokens.ratingStarTint,
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = TABULAR_NUMS,
                        ),
                )
            }
        }
        CardCornerGlyphs(
            favorite = favorite,
            organized = organized,
            modifier = Modifier.align(Alignment.TopEnd),
        )
        content.invoke(this)
    }
}

/**
 * Tint used for the "organized" corner glyph on cards
 */
val OrganizedGlyphTint = Color(0xFF66BB6A)

/**
 * Small, non-focusable status glyphs (♥ favourite, ✓ organized) shown in the top-end corner of a card's image.
 *
 * The caller is responsible for aligning this (typically [Alignment.TopEnd]). The inner padding keeps the glyphs
 * inside the card bounds and away from the focus border. Renders nothing if neither flag is set.
 */
@Composable
fun CardCornerGlyphs(
    favorite: Boolean,
    organized: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!favorite && !organized) return
    val tokens = LocalAppDesignTokens.current
    Row(
        modifier = modifier.padding(7.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (favorite) {
            CornerGlyph(
                imageVector = Icons.Default.Favorite,
                contentDescription = stringResource(R.string.stashapp_favourite),
                tint = tokens.favoriteTint,
            )
        }
        if (organized) {
            CornerGlyph(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = stringResource(R.string.stashapp_organized),
                tint = OrganizedGlyphTint,
            )
        }
    }
}

@Composable
private fun CornerGlyph(
    imageVector: ImageVector,
    contentDescription: String?,
    tint: Color,
) {
    Box(
        modifier =
            Modifier
                .size(24.dp)
                .background(Color(0xA6000000), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

val iconOrder =
    listOf(
        DataType.SCENE,
        DataType.GROUP,
        DataType.IMAGE,
        DataType.GALLERY,
        DataType.TAG,
        DataType.PERFORMER,
        DataType.MARKER,
        DataType.STUDIO,
    )

@Suppress("ktlint:standard:function-naming")
@Composable
fun IconRowText(
    sfwMode: Boolean,
    iconMap: EnumMap<DataType, Int>,
    oCounter: Int?,
    modifier: Modifier = Modifier,
    leadingIcons: (@Composable AnnotatedString.Builder.() -> Unit)? = null,
    additionalIcons: (@Composable AnnotatedString.Builder.() -> Unit)? = null,
) {
    val annotatedString =
        buildAnnotatedString {
            leadingIcons?.invoke(this)
            iconOrder.forEach {
                val count = iconMap[it]
                if (count != null && count > 0) {
                    withStyle(SpanStyle(fontFamily = FontAwesome)) {
                        append(stringResource(it.iconStringId))
                    }
                    append(" $count")
                    append("  ")
                }
            }
            additionalIcons?.invoke(this)
            if (oCounter != null && oCounter > 0) {
                if (sfwMode) {
                    withStyle(SpanStyle(fontFamily = FontAwesome)) {
                        append(stringResource(R.string.fa_thumbs_up))
                    }
                } else {
                    appendInlineContent(id = "ocounter", "O")
                }
                append(" $oCounter")
            }
        }
    val fontSize = MaterialTheme.typography.bodySmall.fontSize
    val inlineContentMap =
        mapOf(
            "ocounter" to
                InlineTextContent(
                    Placeholder(fontSize, fontSize, PlaceholderVerticalAlign.TextCenter),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.sweat_drops),
                        modifier = Modifier.fillMaxSize(),
                        contentDescription = "",
                        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant),
                    )
                },
        )
    Text(
        annotatedString,
        inlineContent = inlineContentMap,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR_NUMS),
        maxLines = 1,
        modifier =
            modifier
                .fillMaxWidth(),
    )
}

/**
 * Outcome of a raw key event for the card Menu-key handling, see [resolveCardMenuKey]
 */
enum class CardMenuKeyResult {
    /** Not the Menu key, let it propagate */
    IGNORE,

    /** Menu key event that should be swallowed without doing anything (key down/repeats, or an orphan key up) */
    CONSUME,

    /** Menu key released after it was pressed on this card: open the long-press action dialog */
    TRIGGER,
}

/**
 * Maps a native key event to what a card should do with it. The Menu key opens the same actions as a long-press
 * on key up, but only if the key down was also seen by the card (so a Menu press that started elsewhere, e.g. in a
 * dialog, doesn't re-open actions when focus lands on a card).
 */
fun resolveCardMenuKey(
    nativeKeyCode: Int,
    action: Int,
    downSeen: Boolean,
): CardMenuKeyResult =
    when {
        nativeKeyCode != AndroidKeyEvent.KEYCODE_MENU -> CardMenuKeyResult.IGNORE
        action == AndroidKeyEvent.ACTION_UP && downSeen -> CardMenuKeyResult.TRIGGER
        action == AndroidKeyEvent.ACTION_UP || action == AndroidKeyEvent.ACTION_DOWN -> CardMenuKeyResult.CONSUME
        else -> CardMenuKeyResult.IGNORE
    }

/**
 * Main card based on [Card]
 */
@OptIn(UnstableApi::class)
@Composable
fun RootCard(
    item: Any?,
    onClick: () -> Unit,
    title: AnnotatedString,
    uiConfig: ComposeUiConfig,
    imageWidth: Dp,
    imageHeight: Dp,
    longClicker: LongClicker<Any>,
    getFilterAndPosition: ((item: Any) -> FilterAndPosition)?,
    modifier: Modifier = Modifier,
    imageUrl: String? = null,
    @DrawableRes defaultImageDrawableRes: Int? = null,
    imageContent: @Composable (BoxScope.() -> Unit)? = null,
    videoUrl: String? = null,
    imageOverlay: @Composable AnimatedVisibilityScope.() -> Unit = {},
    focusedImageFooter: (@Composable BoxScope.() -> Unit)? = null,
    subtitle: @Composable (focused: Boolean) -> Unit = {},
    description: @Composable BoxScope.(focused: Boolean) -> Unit = {},
    footerBadges: (@Composable () -> Unit)? = null,
    shape: CardShape? = null,
    colors: CardColors? = null,
    scale: CardScale? = null,
    border: CardBorder? = null,
    glow: CardGlow? = null,
    contentPadding: PaddingValues = PaddingValues(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    extraImageUrls: List<String> = listOf(),
    menuKeyOpensActions: Boolean = true,
) {
    val tokens = LocalAppDesignTokens.current
    val resolvedCornerShape = RoundedCornerShape(tokens.cardCornerRadius)
    val resolvedShape = shape ?: CardDefaults.shape(shape = resolvedCornerShape)
    val resolvedColors =
        colors ?: CardDefaults.colors(containerColor = tokens.cardContainer)
    val resolvedScale =
        scale ?: CardDefaults.scale(focusedScale = tokens.focusScale)
    val resolvedBorder =
        border
            ?: CardDefaults.border(
                border = Border(BorderStroke(1.dp, tokens.cardBorderUnfocused), shape = resolvedCornerShape),
                focusedBorder = Border(BorderStroke(tokens.focusBorderWidth, tokens.focusBorder), shape = resolvedCornerShape),
            )
    val resolvedGlow =
        glow
            ?: CardDefaults.glow(
                focusedGlow = Glow(elevationColor = tokens.focusGlow, elevation = tokens.focusGlowElevation),
            )
    val context = LocalContext.current
    val videoDelay = uiConfig.preferences.interfacePreferences.cardPreviewDelayMs

    val focused = interactionSource.collectIsFocusedAsState().value
    var focusedAfterDelay by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }

    val playVideoPreviews = uiConfig.preferences.interfacePreferences.playVideoPreviews

    if (focused) {
        LaunchedEffect(Unit) {
            if (uiConfig.playSoundOnFocus) playOnClickSound(context)
            delay(videoDelay)
            if (focused) {
                focusedAfterDelay = true
            } else {
                focusedAfterDelay = false
            }
        }
        if (extraImageUrls.isNotEmpty()) {
            val disposable =
                context.imageLoader.enqueue(
                    ImageRequest.Builder(context).data(extraImageUrls.first()).build(),
                )
            DisposableEffect(Unit) {
                onDispose { disposable.dispose() }
            }
        }
    } else {
        focusedAfterDelay = false
    }

    val height =
        (imageHeight * (1 + (5f - uiConfig.cardSettings.columns) / uiConfig.cardSettings.columns))
            .coerceAtMost(280.dp) // Prevent tall cards from being excessively tall
    val width =
        imageWidth * (1 + (5f - uiConfig.cardSettings.columns) / uiConfig.cardSettings.columns)

    // Long-press and the Menu key share this exact code path, so both open the same action list
    // (and read-only gating inside the LongClicker applies equally to both)
    val lastActionOrigin = LocalLastActionOrigin.current
    val cardFocusRequester = remember { FocusRequester() }
    var menuKeyDown by remember { mutableStateOf(false) }
    if (lastActionOrigin != null) {
        DisposableEffect(lastActionOrigin) {
            onDispose { lastActionOrigin.clearIf(cardFocusRequester) }
        }
    }
    val performLongClick: () -> Unit = {
        if (uiConfig.playSoundOnFocus) playOnClickSound(context)
        item?.let {
            lastActionOrigin?.record(cardFocusRequester)
            longClicker.longClick(
                item,
                getFilterAndPosition?.invoke(item),
            )
        }
    }

    Card(
        onClick = {
            if (uiConfig.playSoundOnFocus) playOnClickSound(context)
            onClick.invoke()
        },
        onLongClick = performLongClick,
        modifier =
            modifier
                .padding(0.dp)
                .width(width)
                .focusRequester(cardFocusRequester)
                .onPreviewKeyEvent { event ->
                    if (item == null || !menuKeyOpensActions) return@onPreviewKeyEvent false
                    when (
                        resolveCardMenuKey(
                            event.nativeKeyEvent.keyCode,
                            event.nativeKeyEvent.action,
                            menuKeyDown,
                        )
                    ) {
                        CardMenuKeyResult.IGNORE -> {
                            false
                        }

                        CardMenuKeyResult.CONSUME -> {
                            if (event.nativeKeyEvent.action == AndroidKeyEvent.ACTION_DOWN) menuKeyDown = true
                            true
                        }

                        CardMenuKeyResult.TRIGGER -> {
                            menuKeyDown = false
                            performLongClick()
                            true
                        }
                    }
                },
        interactionSource = interactionSource,
        shape = resolvedShape,
        colors = resolvedColors,
        scale = resolvedScale,
        border = resolvedBorder,
        glow = resolvedGlow,
    ) {
        // Image/Video
        Box(
            modifier =
                Modifier
                    .height(height)
//                    .fillMaxHeight(.7f)
                    .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            if (focusedAfterDelay && playVideoPreviews && videoUrl.isNotNullOrBlank()) {
                val player =
                    LocalPlayerContext.current.player(
                        context,
                        LocalGlobalContext.current.server,
                    )
                LaunchedEffect(player) {
                    maybeMuteAudio(uiConfig.preferences, true, player)
                    val mediaItem =
                        MediaItem
                            .Builder()
                            .setUri(videoUrl.toUri())
                            .setMimeType(MimeTypes.VIDEO_MP4)
                            .build()

                    player.setMediaItem(mediaItem, C.TIME_UNSET)
                    player.playWhenReady = true
                    player.prepare()
                }
                LifecycleStartEffect(Unit) {
                    onStopOrDispose {
                        player.stop()
                    }
                }
                val contentScale = ContentScale.Fit
                val presentationState = rememberPresentationState(player)
                val scaledModifier =
                    Modifier.resizeWithContentScale(contentScale, presentationState.videoSizeDp)

                PlayerSurface(
                    player = player,
                    surfaceType = SURFACE_TYPE_TEXTURE_VIEW, // TODO more investigation needed for why this works
                    modifier = scaledModifier,
                )
                if (!focusedAfterDelay || presentationState.coverSurface) {
                    CardImage(
                        imageHeight = height,
                        imageUrl = imageUrl,
                        defaultImageDrawableRes = defaultImageDrawableRes,
                        imageContent =
                            imageContent ?: {
                                Box(
                                    Modifier
                                        .matchParentSize()
                                        .background(Color.Black),
                                )
                            },
                        modifier = Modifier.padding(contentPadding),
                    )
                }
            } else {
                var extraImageUrl by remember(imageUrl) { mutableStateOf(imageUrl) }
                if (playVideoPreviews && focusedAfterDelay && extraImageUrls.isNotEmpty()) {
                    var enqueued by remember { mutableStateOf<Disposable?>(null) }
                    LaunchedEffect(Unit) {
                        var idx = 0
                        while (true) {
                            extraImageUrl = extraImageUrls[idx]
                            if (++idx >= extraImageUrls.size) idx = 0
                            // Prefetch next image
                            enqueued =
                                context.imageLoader.enqueue(
                                    ImageRequest.Builder(context).data(extraImageUrls[idx]).build(),
                                )
                            delay(2000L)
                        }
                    }
                    DisposableEffect(Unit) {
                        onDispose {
                            extraImageUrl = imageUrl
                            enqueued?.dispose()
                        }
                    }
                }
                CardImage(
                    imageHeight = height,
                    imageUrl = extraImageUrl,
                    defaultImageDrawableRes = defaultImageDrawableRes,
                    imageContent = imageContent,
                    crossFade = false,
                    modifier = Modifier.padding(contentPadding),
                )
            }
            this@Card.AnimatedVisibility(
                visible = !focusedAfterDelay,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                imageOverlay.invoke(this)
            }
            // Non-focusable decoration shown only while the card is focused; it stays visible over the
            // video preview (no fade), unlike imageOverlay
            if (focused && focusedImageFooter != null) {
                focusedImageFooter.invoke(this)
            }
        }
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Title
            ProvideTextStyle(
                MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            ) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier =
                        Modifier
                            .enableMarquee(focusedAfterDelay),
                )
            }
            // Subtitle
            ProvideTextStyle(
                MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(),
                ) { subtitle.invoke(focusedAfterDelay) }
            }
            // Footer Badges (at full opacity so status/rating/CC icons stay crisp)
            if (footerBadges != null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                ) { footerBadges.invoke() }
            }
            // Description
            ProvideTextStyle(
                MaterialTheme.typography.bodySmall
                    .copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            ) {
                Box(
                    Modifier.fillMaxWidth(),
                ) { description.invoke(this, focusedAfterDelay) }
            }
        }
    }
}

@Composable
fun CardImage(
    imageHeight: Dp,
    imageUrl: String?,
    @DrawableRes defaultImageDrawableRes: Int?,
    imageContent: @Composable (BoxScope.() -> Unit)?,
    modifier: Modifier = Modifier,
    crossFade: Boolean = true,
) {
    Box(
        modifier =
            modifier
                .height(imageHeight)
//                .fillMaxHeight()
                .fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        if (imageUrl.isDefaultUrl && defaultImageDrawableRes != null) {
            Image(
                painter = painterResource(id = defaultImageDrawableRes),
                contentDescription = null,
            )
        } else if (imageUrl.isNotNullOrBlank()) {
            AsyncImage(
                modifier = Modifier.fillMaxSize(),
                model =
                    ImageRequest
                        .Builder(LocalContext.current)
                        .data(imageUrl)
                        .crossfade(crossFade)
                        .build(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
            )
        } else {
            imageContent?.invoke(this)
        }
    }
}

@Composable
fun StashCard(
    uiConfig: ComposeUiConfig,
    item: Any?,
    itemOnClick: (item: Any) -> Unit,
    longClicker: LongClicker<Any>,
    getFilterAndPosition: ((item: Any) -> FilterAndPosition)?,
    modifier: Modifier = Modifier,
    cardContext: CardContext = CardContext.None,
    placeholderDataType: DataType? = null,
) {
    when {
        item is SlimSceneData || (item == null && (placeholderDataType == null || placeholderDataType == DataType.SCENE)) -> {
            SceneCard(
                uiConfig,
                item as? SlimSceneData,
                onClick = { item?.let(itemOnClick) },
                longClicker,
                getFilterAndPosition,
                modifier,
                cardContext = cardContext as? CardContext.SceneCardContext,
            )
        }

        item is FullSceneData -> {
            SceneCard(
                uiConfig,
                item.asSlimeSceneData,
                onClick = { itemOnClick(item) },
                longClicker,
                getFilterAndPosition,
                modifier,
                cardContext = cardContext as? CardContext.SceneCardContext,
            )
        }

        item is PerformerData || (item == null && placeholderDataType == DataType.PERFORMER) -> {
            PerformerCard(
                uiConfig,
                item as? PerformerData,
                onClick = { item?.let(itemOnClick) },
                longClicker,
                getFilterAndPosition,
                modifier,
            )
        }

        item is ImageData || (item == null && placeholderDataType == DataType.IMAGE) -> {
            ImageCard(
                uiConfig,
                item as? ImageData,
                onClick = { item?.let(itemOnClick) },
                longClicker,
                getFilterAndPosition,
                modifier,
            )
        }

        item is GalleryData || (item == null && placeholderDataType == DataType.GALLERY) -> {
            GalleryCard(
                uiConfig,
                item as? GalleryData,
                onClick = { item?.let(itemOnClick) },
                longClicker,
                getFilterAndPosition,
                modifier,
            )
        }

        item is MarkerData || (item == null && placeholderDataType == DataType.MARKER) -> {
            MarkerCard(
                uiConfig,
                item as? MarkerData,
                onClick = { item?.let(itemOnClick) },
                longClicker,
                getFilterAndPosition,
                modifier,
            )
        }

        item is GroupData || (item == null && placeholderDataType == DataType.GROUP) -> {
            GroupCard(
                uiConfig,
                item as? GroupData,
                onClick = { item?.let(itemOnClick) },
                longClicker,
                getFilterAndPosition,
                modifier,
                cardContext = cardContext as? CardContext.GroupCardContext,
            )
        }

        item is GroupRelationshipData -> {
            GroupCard(
                uiConfig,
                item.group,
                onClick = { itemOnClick(item) },
                longClicker,
                getFilterAndPosition,
                modifier,
                subtitle = item.description,
            )
        }

        item is StudioData || (item == null && placeholderDataType == DataType.STUDIO) -> {
            StudioCard(
                uiConfig,
                item as? StudioData,
                onClick = { item?.let(itemOnClick) },
                longClicker,
                getFilterAndPosition,
                modifier,
            )
        }

        item is TagData || (item == null && placeholderDataType == DataType.TAG) -> {
            TagCard(
                uiConfig,
                item as? TagData,
                onClick = { item?.let(itemOnClick) },
                longClicker,
                getFilterAndPosition,
                modifier,
            )
        }

        item is FilterArgs -> {
            ViewAllCard(
                filter = item,
                itemOnClick = itemOnClick,
                longClicker = longClicker,
                getFilterAndPosition = getFilterAndPosition,
                uiConfig = uiConfig,
                modifier = modifier,
            )
        }

        item is CreateNew -> {
            RootCard(
                item = item,
                title = AnnotatedString(StashAction.CREATE_NEW.actionName),
                subtitle = {
                    Text(text = item.name.replaceFirstChar(Char::titlecase))
                },
                uiConfig = uiConfig,
                imageWidth = dataTypeImageWidth(item.dataType).dp / 2,
                imageHeight = dataTypeImageHeight(item.dataType).dp / 2,
                imageContent = {
                    Image(
                        painter = painterResource(id = R.drawable.baseline_add_box_24),
                        contentDescription = null,
                    )
                },
                onClick = { itemOnClick.invoke(item) },
                longClicker = longClicker,
                getFilterAndPosition = getFilterAndPosition,
                modifier = modifier,
            )
        }

        else -> {
            throw UnsupportedOperationException("Item with class ${item?.javaClass} not supported.")
        }
    }
}

/**
 * Context about where this card is being shown to alter its display
 */
interface CardContext {
    data object None : CardContext

    data class SceneCardContext(
        // If listing scenes of a group, this is the group id
        val sceneInGroupId: String,
    ) : CardContext

    data class GroupCardContext(
        // If listing groups that a scene is in, this is the scene's index
        val indexInGroup: Int?,
    ) : CardContext
}
