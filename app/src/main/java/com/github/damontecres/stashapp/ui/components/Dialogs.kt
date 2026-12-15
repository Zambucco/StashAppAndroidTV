package com.github.damontecres.stashapp.ui.components

import android.view.KeyEvent
import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.github.damontecres.stashapp.ui.FontAwesome
import com.github.damontecres.stashapp.ui.compat.ListItem
import com.github.damontecres.stashapp.ui.compat.isTvDevice
import com.github.damontecres.stashapp.ui.theme.LocalAppDesignTokens
import com.github.damontecres.stashapp.ui.tryRequestFocus
import com.github.damontecres.stashapp.util.StashCoroutineExceptionHandler
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

enum class DialogActionColumn {
    LEFT,
    RIGHT,
}

sealed interface DialogItemEntry

data object DialogItemDivider : DialogItemEntry

data class DialogItem(
    val headlineContent: @Composable () -> Unit,
    val onClick: () -> Unit,
    val overlineContent: @Composable (() -> Unit)? = null,
    val supportingContent: @Composable (() -> Unit)? = null,
    val leadingContent: @Composable (BoxScope.() -> Unit)? = null,
    val trailingContent: @Composable (() -> Unit)? = null,
    val enabled: Boolean = true,
    val column: DialogActionColumn = DialogActionColumn.LEFT,
    val sectionHeader: String? = null,
    val isDestructive: Boolean = false,
    /**
     * When true, clicking this item keeps the parent dialog open (used for multi-add pickers).
     */
    val keepMenuOpen: Boolean = false,
    /**
     * Optional secondary action, triggered by long-pressing DPAD-center (primary) or the Menu key
     */
    val onLongClick: (() -> Unit)? = null,
) : DialogItemEntry {
    constructor(
        text: String,
        @StringRes iconStringRes: Int,
        onClick: () -> Unit,
    ) : this(
        headlineContent = {
            Text(
                text = text,
//                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        },
        leadingContent = {
            Text(
                text = stringResource(id = iconStringRes),
//                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontFamily = FontAwesome,
            )
        },
        onClick = onClick,
    )

    constructor(
        text: String,
        icon: ImageVector,
        iconTintColor: Color? = null,
        onClick: () -> Unit,
    ) : this(
        headlineContent = {
            Text(
                text = text,
//                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        },
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = iconTintColor ?: LocalContentColor.current,
            )
        },
        onClick = onClick,
    )

    constructor(
        text: String,
        onClick: () -> Unit,
    ) : this(
        headlineContent = {
            Text(
                text = text,
//                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        },
        onClick = onClick,
    )

    companion object {
        fun divider(): DialogItemEntry = DialogItemDivider
    }
}

/**
 * Index of the entry that should receive focus when an action dialog opens: the first enabled,
 * non-destructive [DialogItem], falling back to the first enabled item, else -1.
 */
internal fun defaultFocusIndex(items: List<DialogItemEntry>): Int {
    val safe = items.indexOfFirst { it is DialogItem && it.enabled && !it.isDestructive }
    if (safe >= 0) return safe
    return items.indexOfFirst { it is DialogItem && it.enabled }
}

/**
 * [initialFocusIndex] if it points at an enabled [DialogItem], otherwise [defaultFocusIndex]
 */
internal fun resolveFocusIndex(
    items: List<DialogItemEntry>,
    initialFocusIndex: Int?,
): Int =
    initialFocusIndex?.takeIf { (items.getOrNull(it) as? DialogItem)?.enabled == true }
        ?: defaultFocusIndex(items)

/**
 * Modifier that triggers [onLongClick] when the Menu key is pressed on the focused item. Long-press
 * DPAD-center stays the primary trigger (Fire TV remotes lack KEYCODE_MENU).
 */
private fun Modifier.menuKeyLongClick(
    enabled: Boolean,
    onLongClick: (() -> Unit)?,
): Modifier =
    if (onLongClick == null || !enabled) {
        this
    } else {
        this.onPreviewKeyEvent {
            if (it.key != Key.Menu) {
                return@onPreviewKeyEvent false
            }
            if (it.type == KeyEventType.KeyUp) {
                onLongClick.invoke()
            }
            true
        }
    }

private fun dialogItemLongClick(
    item: DialogItem,
    dismissOnClick: Boolean,
    onDismissRequest: () -> Unit,
): (() -> Unit)? =
    item.onLongClick?.let { longClick ->
        {
            if (dismissOnClick && !item.keepMenuOpen) {
                onDismissRequest.invoke()
            }
            longClick.invoke()
        }
    }

/**
 * Default focus target for the two-column layout: a non-destructive item in the LEFT column, then
 * in the RIGHT column; otherwise any enabled item (LEFT first). Returns null if nothing is enabled.
 */
internal fun defaultFocusTarget(
    left: List<DialogItemEntry>,
    right: List<DialogItemEntry>,
): Pair<DialogActionColumn, Int>? {
    fun safeIndex(items: List<DialogItemEntry>) = items.indexOfFirst { it is DialogItem && it.enabled && !it.isDestructive }
    safeIndex(left).takeIf { it >= 0 }?.let { return DialogActionColumn.LEFT to it }
    safeIndex(right).takeIf { it >= 0 }?.let { return DialogActionColumn.RIGHT to it }
    defaultFocusIndex(left).takeIf { it >= 0 }?.let { return DialogActionColumn.LEFT to it }
    defaultFocusIndex(right).takeIf { it >= 0 }?.let { return DialogActionColumn.RIGHT to it }
    return null
}

/**
 * Requests focus on the attached item once it is composed. While the dialog is still swallowing
 * the long press ([waiting]) the item may not be focusable yet, so the request is repeated when
 * [waiting] flips to false, unless the item already got focus (never steal focus from the user).
 */
@Composable
private fun defaultFocusModifier(waiting: Boolean): Modifier {
    val focusRequester = remember { FocusRequester() }
    var hadFocus by remember { mutableStateOf(false) }
    LaunchedEffect(waiting) {
        if (!hadFocus) {
            focusRequester.tryRequestFocus()
        }
    }
    return Modifier
        .focusRequester(focusRequester)
        .onFocusChanged { if (it.isFocused) hadFocus = true }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialogPopup(
    showDialog: Boolean,
    title: String,
    dialogItems: List<DialogItemEntry>,
    onDismissRequest: () -> Unit,
    dismissOnClick: Boolean = true,
    waitToLoad: Boolean = true,
    properties: DialogProperties = DialogProperties(),
    initialFocusIndex: Int? = null,
) {
    var waiting by remember { mutableStateOf(waitToLoad) }
    if (showDialog) {
        if (waitToLoad) {
            LaunchedEffect(Unit) {
                // This is a hack because a long click will propagate here and click the first list item
                // So this disables the list items assuming the user will stop pressing when the dialog appears
                // This is also bypassed in the code below if the user releases the enter/d-pad center button
                waiting = true
                delay(1000)
                waiting = false
            }
        } else {
            waiting = false
        }
        val hasRightColumn = dialogItems.any { it is DialogItem && it.column == DialogActionColumn.RIGHT }
        val useTwoColumns = hasRightColumn && isTvDevice
        val effectiveProperties =
            if (useTwoColumns) {
                DialogProperties(
                    dismissOnBackPress = properties.dismissOnBackPress,
                    dismissOnClickOutside = properties.dismissOnClickOutside,
                    usePlatformDefaultWidth = false,
                )
            } else {
                properties
            }
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = effectiveProperties,
        ) {
            val tokens = LocalAppDesignTokens.current
            val dialogShape = RoundedCornerShape(tokens.dialogCornerRadius)
            val keyUpModifier =
                Modifier.onKeyEvent { event ->
                    val code = event.nativeKeyEvent.keyCode
                    if (event.nativeKeyEvent.action == KeyEvent.ACTION_UP &&
                        code in
                        setOf(
                            KeyEvent.KEYCODE_ENTER,
                            KeyEvent.KEYCODE_DPAD_CENTER,
                            KeyEvent.KEYCODE_NUMPAD_ENTER,
                        )
                    ) {
                        waiting = false
                    }
                    false
                }

            if (useTwoColumns) {
                val leftItems =
                    dialogItems.filter { it is DialogItem && it.column == DialogActionColumn.LEFT }
                val rightItems =
                    dialogItems.filter { it is DialogItem && it.column == DialogActionColumn.RIGHT }
                val focusTarget = defaultFocusTarget(leftItems, rightItems)
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier =
                        Modifier
                            .widthIn(min = 580.dp, max = 780.dp)
                            .heightIn(max = 500.dp)
                            .graphicsLayer {
                                this.clip = true
                                this.shape = dialogShape
                            }.drawBehind { drawRect(color = tokens.elevatedSurface) }
                            .border(1.dp, tokens.subtleBorder, dialogShape)
                            .padding(20.dp)
                            .then(keyUpModifier),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    HorizontalDivider(color = tokens.subtleBorder)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    ) {
                        DialogActionColumnPane(
                            entries = leftItems,
                            waiting = waiting,
                            dismissOnClick = dismissOnClick,
                            onDismissRequest = onDismissRequest,
                            focusIndex = focusTarget?.takeIf { it.first == DialogActionColumn.LEFT }?.second ?: -1,
                            modifier = Modifier.weight(1f).focusGroup(),
                        )
                        DialogActionColumnPane(
                            entries = rightItems,
                            waiting = waiting,
                            dismissOnClick = dismissOnClick,
                            onDismissRequest = onDismissRequest,
                            focusIndex = focusTarget?.takeIf { it.first == DialogActionColumn.RIGHT }?.second ?: -1,
                            modifier = Modifier.weight(1f).focusGroup(),
                        )
                    }
                }
            } else {
                val focusIndex = resolveFocusIndex(dialogItems, initialFocusIndex)
                val listState =
                    rememberLazyListState(
                        // Make sure an explicitly requested item is composed so it can take focus
                        initialFirstVisibleItemIndex = if (initialFocusIndex != null) focusIndex.coerceAtLeast(0) else 0,
                    )
                LazyColumn(
                    state = listState,
                    modifier =
                        Modifier
                            .graphicsLayer {
                                this.clip = true
                                this.shape = dialogShape
                            }.drawBehind { drawRect(color = tokens.elevatedSurface) }
                            .border(1.dp, tokens.subtleBorder, dialogShape)
                            .padding(PaddingValues(24.dp))
                            .then(keyUpModifier),
                ) {
                    stickyHeader {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    itemsIndexed(dialogItems) { index, it ->
                        when (it) {
                            is DialogItemDivider -> {
                                HorizontalDivider(Modifier.height(16.dp))
                            }

                            is DialogItem -> {
                                if (it.sectionHeader != null) {
                                    Text(
                                        text = it.sectionHeader,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.accent,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                                    )
                                }
                                ListItem(
                                    selected = false,
                                    enabled = !waiting && it.enabled,
                                    onClick = {
                                        if (dismissOnClick && !it.keepMenuOpen) {
                                            onDismissRequest.invoke()
                                        }
                                        it.onClick.invoke()
                                    },
                                    onLongClick = dialogItemLongClick(it, dismissOnClick, onDismissRequest),
                                    headlineContent = it.headlineContent,
                                    overlineContent = it.overlineContent,
                                    supportingContent = it.supportingContent,
                                    leadingContent = it.leadingContent,
                                    trailingContent = it.trailingContent,
                                    modifier =
                                        if (index == focusIndex) {
                                            defaultFocusModifier(waiting)
                                        } else {
                                            Modifier
                                        }.menuKeyLongClick(
                                            !waiting && it.enabled,
                                            dialogItemLongClick(it, dismissOnClick, onDismissRequest),
                                        ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogActionColumnPane(
    entries: List<DialogItemEntry>,
    waiting: Boolean,
    dismissOnClick: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    focusIndex: Int = -1,
) {
    val tokens = LocalAppDesignTokens.current
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier,
    ) {
        itemsIndexed(entries) { index, entry ->
            when (entry) {
                is DialogItemDivider -> {
                    HorizontalDivider(
                        color = tokens.subtleBorder,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }

                is DialogItem -> {
                    if (entry.sectionHeader != null) {
                        Text(
                            text = entry.sectionHeader,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.accent,
                            modifier =
                                Modifier.padding(
                                    start = 4.dp,
                                    top = if (index > 0) 8.dp else 0.dp,
                                    bottom = 4.dp,
                                ),
                        )
                    }
                    if (entry.isDestructive) {
                        HorizontalDivider(
                            color = tokens.subtleBorder,
                            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                        )
                    }
                    ListItem(
                        selected = false,
                        enabled = !waiting && entry.enabled,
                        onClick = {
                            if (dismissOnClick && !entry.keepMenuOpen) {
                                onDismissRequest.invoke()
                            }
                            entry.onClick.invoke()
                        },
                        onLongClick = dialogItemLongClick(entry, dismissOnClick, onDismissRequest),
                        headlineContent = entry.headlineContent,
                        overlineContent = entry.overlineContent,
                        supportingContent = entry.supportingContent,
                        leadingContent = entry.leadingContent,
                        trailingContent = entry.trailingContent,
                        modifier =
                            if (index == focusIndex) {
                                defaultFocusModifier(waiting)
                            } else {
                                Modifier
                            }.menuKeyLongClick(
                                !waiting && entry.enabled,
                                dialogItemLongClick(entry, dismissOnClick, onDismissRequest),
                            ),
                    )
                }
            }
        }
    }
}

@Composable
fun ScrollableDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    val scrollAmount = 100f
    val columnState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.tryRequestFocus()
    }

    fun scroll(reverse: Boolean = false) {
        scope.launch(StashCoroutineExceptionHandler()) {
            columnState.scrollBy(if (reverse) -scrollAmount else scrollAmount)
        }
    }
    Dialog(
        onDismissRequest = onDismissRequest,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
            ),
    ) {
        val tokens = LocalAppDesignTokens.current
        val dialogShape = RoundedCornerShape(tokens.dialogCornerRadius)
        LazyColumn(
            state = columnState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
            modifier =
                modifier
                    .width(600.dp)
                    .height(380.dp)
                    .background(
                        tokens.elevatedSurface,
                        shape = dialogShape,
                    ).border(1.dp, tokens.subtleBorder, dialogShape)
                    .onPreviewKeyEvent {
                        if (it.type != KeyEventType.KeyDown) {
                            return@onPreviewKeyEvent false
                        }
                        if (it.key == Key.DirectionDown) {
                            scroll(false)
                            return@onPreviewKeyEvent true
                        }
                        if (it.key == Key.DirectionUp) {
                            scroll(true)
                            return@onPreviewKeyEvent true
                        }
                        return@onPreviewKeyEvent false
                    }.focusRequester(focusRequester)
                    .focusable(),
        )
    }
}

@Composable
fun MarkerDurationDialog(
    onDismissRequest: () -> Unit,
    onClick: (Long) -> Unit,
) {
    val dialogItems =
        remember {
            listOf(
                15.seconds,
                20.seconds,
                30.seconds,
                60.seconds,
                5.minutes,
                10.minutes,
                20.minutes,
            ).map {
                DialogItem(it.toString()) {
                    onClick.invoke(it.inWholeMilliseconds)
                }
            }
        }
    DialogPopup(
        showDialog = true,
        title = "How long?",
        dialogItems = dialogItems,
        onDismissRequest = onDismissRequest,
        dismissOnClick = false,
        waitToLoad = false,
        properties = DialogProperties(),
    )
}

@Composable
fun BasicDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    elevation: Dp = 8.dp,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        val tokens = LocalAppDesignTokens.current
        val dialogShape = RoundedCornerShape(tokens.dialogCornerRadius)
        Box(
            modifier =
                Modifier
                    .shadow(elevation = elevation, shape = dialogShape)
                    .background(
                        tokens.elevatedSurface,
                        shape = dialogShape,
                    ).border(1.dp, tokens.subtleBorder, dialogShape),
        ) {
            content()
        }
    }
}
