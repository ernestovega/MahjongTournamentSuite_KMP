package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuBoxScope
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.matchesSearch
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.dropdown_more_options
import mahjongtournamentsuite.ui.generated.resources.dropdown_no_match
import mahjongtournamentsuite.ui.generated.resources.dropdown_search
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * One choice of a [SelectField] or a [SelectMenu].
 * The search looks at [label] and at [searchText].
 */
@Stable
class SelectOption<out K>(
    val key: K,
    val label: String,
    val enabled: Boolean = true,
    /** More text that the search matches, for example a country code. */
    val searchText: String = "",
    val leadingIcon: (@Composable () -> Unit)? = null,
    val trailingIcon: (@Composable () -> Unit)? = null,
    /** The color of [label] in the menu. Unspecified keeps the color of the menu. */
    val color: Color = Color.Unspecified,
    /** The font of [label] in the menu, when it needs letters that the font of the menu lacks. Null keeps the menu font. */
    val fontFamily: FontFamily? = null,
)

/** The menus show a search field as first item when they have more options than this. */
const val SELECT_SEARCH_THRESHOLD = 8

/**
 * Whether the search field of a menu takes the focus when the menu opens: only where the main pointer is not a finger
 * (the desktop app and the web with a mouse), the same places that have no pull to refresh. A phone or a tablet would
 * open its on-screen keyboard over the options.
 */
internal val focusesMenuSearchOnOpen: Boolean get() = !pullToRefreshByTouch

/** The test tag of the search field of a menu. */
const val SELECT_SEARCH_TAG = "select-search"

/** The most options that a menu of a very long list composes at once. The search narrows the list. */
const val SELECT_MAX_SHOWN = 50

/**
 * The open state of a select menu.
 * A tap on the field while the menu is open closes the popup on the press and calls the click on the release.
 * Without the guard, that release opens the menu again.
 */
@Stable
class SelectMenuState {
    var expanded by mutableStateOf(false)
        private set
    private var dismissMark: TimeMark? = null

    fun open() {
        if ((dismissMark?.elapsedNow() ?: 1.seconds) < REOPEN_GUARD) return
        expanded = true
    }

    /** Closes the menu after the user chose an option. The user can open it again at once. */
    fun choose() {
        expanded = false
    }

    /** Closes the menu without a choice, for example after a tap outside of it. */
    fun close() {
        dismissMark = TimeSource.Monotonic.markNow()
        expanded = false
    }

    fun request(open: Boolean) = if (open) open() else close()

    private companion object {
        val REOPEN_GUARD = 400.milliseconds
    }
}

@Composable
fun rememberSelectMenuState(): SelectMenuState = remember { SelectMenuState() }

/** The height of one item of a Material 3 dropdown menu. */
private val MENU_ITEM_HEIGHT = 48.dp

/**
 * The scroll state of a select menu. Each time the menu opens, it scrolls so that the item at [selectedIndex] is the first one
 * below the search row. Without a selected item, it scrolls to [defaultIndex]. The default is the start of the menu.
 */
@Composable
internal fun rememberMenuScrollState(expanded: Boolean, selectedIndex: Int?, defaultIndex: Int = 0): ScrollState {
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentDefault by rememberUpdatedState(defaultIndex)
    LaunchedEffect(expanded) {
        if (!expanded) return@LaunchedEffect
        val target = currentSelected?.takeIf { it >= 0 } ?: currentDefault
        scroll.scrollTo(with(density) { (MENU_ITEM_HEIGHT * target).roundToPx() })
    }
    return scroll
}

/**
 * A field that shows the chosen option and opens a menu with all options.
 * The field is not a text field. The user cannot type in it, put a cursor in it or select its text.
 * A menu with many options has a search field as sticky first item.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <K> SelectField(
    label: String?,
    options: List<SelectOption<K>>,
    selected: K?,
    onSelect: (K) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    supportingText: String? = null,
    /** Shows a red star after the label. */
    required: Boolean = false,
    /** A field of 40 dp height with a magnifier icon in place of the label. The standard field is 56 dp high. */
    compact: Boolean = false,
    /** The text of the field. The default is the label of the selected option. */
    valueText: String? = null,
    /** The icon in front of the text. The default is the icon of the selected option. */
    leadingIcon: (@Composable () -> Unit)? = null,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    /** The font of the text of the field and of the options. The default is the font of the theme. */
    fontFamily: FontFamily? = null,
    searchable: Boolean = options.size > SELECT_SEARCH_THRESHOLD,
    maxShown: Int = Int.MAX_VALUE,
    /** The item that the menu shows first when nothing is selected. */
    defaultIndex: Int = 0,
    /** Gives the field more modifiers, for example the focus and the key handling. */
    fieldModifier: Modifier = Modifier,
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors(),
    /** True lets the user open the menu of a disabled field to read it. The caller disables the options. */
    openWhenDisabled: Boolean = false,
    /** Runs when the menu closes, with or without a choice. */
    onClosed: () -> Unit = {},
    state: SelectMenuState = rememberSelectMenuState(),
    /** What the field is for, in the tooltip of an info icon after its title (Ernesto, 14-dic-2026). */
    info: String? = null,
) {
    val selectedOption = options.firstOrNull { it.key == selected }
    val text = valueText ?: selectedOption?.label.orEmpty()
    val icon = leadingIcon ?: selectedOption?.leadingIcon
    val canOpen = enabled || openWhenDisabled
    val expanded = state.expanded && canOpen
    val scroll = rememberMenuScrollState(expanded, shownIndexOf(options, selected, maxShown), defaultIndex)
    // Inside FieldTitlesAbove the label is a title above the field (the field keeps it for screen readers and tests).
    val titleAbove = LocalFieldTitlesAbove.current && !compact && label != null
    if (titleAbove) {
        Column(modifier) {
            FieldTitle(label.orEmpty(), required, info = info)
            SelectFieldMenu(options, selected, onSelect, Modifier.fillMaxWidth(), enabled, isError, supportingText, false, compact, text, icon, textStyle, fontFamily, searchable, maxShown, fieldModifier, colors, canOpen, expanded, scroll, onClosed, state, label, titleAbove = true)
        }
    } else if (info != null) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            SelectFieldMenu(options, selected, onSelect, Modifier.weight(1f), enabled, isError, supportingText, required, compact, text, icon, textStyle, fontFamily, searchable, maxShown, fieldModifier, colors, canOpen, expanded, scroll, onClosed, state, label, titleAbove = false)
            InfoTip(info, Modifier.padding(start = 4.dp))
        }
    } else {
        SelectFieldMenu(options, selected, onSelect, modifier, enabled, isError, supportingText, required, compact, text, icon, textStyle, fontFamily, searchable, maxShown, fieldModifier, colors, canOpen, expanded, scroll, onClosed, state, label, titleAbove = false)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <K> SelectFieldMenu(
    options: List<SelectOption<K>>,
    selected: K?,
    onSelect: (K) -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    isError: Boolean,
    supportingText: String?,
    required: Boolean,
    compact: Boolean,
    text: String,
    icon: (@Composable () -> Unit)?,
    textStyle: TextStyle,
    fontFamily: FontFamily?,
    searchable: Boolean,
    maxShown: Int,
    fieldModifier: Modifier,
    colors: TextFieldColors,
    canOpen: Boolean,
    expanded: Boolean,
    scroll: ScrollState,
    onClosed: () -> Unit,
    state: SelectMenuState,
    label: String?,
    titleAbove: Boolean,
) {
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { if (canOpen) state.request(it) }, modifier = modifier) {
        SelectFieldBox(
            label = if (titleAbove) null else label,
            readLabel = label.takeIf { titleAbove },
            required = required,
            text = text,
            expanded = expanded,
            enabled = enabled,
            canOpen = canOpen,
            isError = isError,
            supportingText = supportingText,
            compact = compact,
            icon = icon,
            textStyle = if (fontFamily == null) textStyle else textStyle.copy(fontFamily = fontFamily),
            colors = colors,
            fieldModifier = fieldModifier,
            onOpen = state::open,
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = {
                state.close()
                onClosed()
            },
            scrollState = scroll,
        ) {
            SelectMenuItems(options, selected, scroll, searchable, maxShown, fontFamily) {
                state.choose()
                onSelect(it)
                onClosed()
            }
        }
    }
}

/** A [SelectField] for options that are a key and a text. It is for long lists such as all players, so it shows 50 options at most. */
@Composable
fun <K> SelectField(
    label: String,
    options: List<Pair<K, String>>,
    selected: K?,
    onSelect: (K) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val selectOptions = remember(options) { options.map { SelectOption(it.first, it.second) } }
    SelectField(label, selectOptions, selected, onSelect, modifier, compact = compact, maxShown = SELECT_MAX_SHOWN)
}

/**
 * The menu of a button that chooses one option, for example the round button.
 * The caller opens it with [SelectMenuState.open] and puts the menu in the same box as the button.
 */
@Composable
fun <K> SelectMenu(
    state: SelectMenuState,
    options: List<SelectOption<K>>,
    selected: K?,
    onSelect: (K) -> Unit,
    modifier: Modifier = Modifier,
    searchable: Boolean = options.size > SELECT_SEARCH_THRESHOLD,
    maxShown: Int = Int.MAX_VALUE,
    defaultIndex: Int = 0,
) {
    val scroll = rememberMenuScrollState(state.expanded, shownIndexOf(options, selected, maxShown), defaultIndex)
    MtsDropdownMenu(expanded = state.expanded, onDismissRequest = state::close, modifier = modifier, scrollState = scroll) {
        SelectMenuItems(options, selected, scroll, searchable, maxShown, fontFamily = null, fitLongest = true) {
            state.choose()
            onSelect(it)
        }
    }
}

/**
 * The box of a [SelectField]: a border, a label, the text, an icon in front and an arrow at the end.
 * It draws the same decoration as an outlined text field, but it holds no text field, so a tap always opens the menu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExposedDropdownMenuBoxScope.SelectFieldBox(
    label: String?,
    /** The title above the field, which screen readers and tests read on the field. */
    readLabel: String?,
    required: Boolean,
    text: String,
    expanded: Boolean,
    enabled: Boolean,
    canOpen: Boolean,
    isError: Boolean,
    supportingText: String?,
    compact: Boolean,
    icon: (@Composable () -> Unit)?,
    textStyle: TextStyle,
    colors: TextFieldColors,
    fieldModifier: Modifier,
    onOpen: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focus = remember { FocusRequester() }
    // A color in the text style wins, for example the color of a status. The default is the color of the surface.
    val textColor = textStyle.color.takeOrElse { MaterialTheme.colorScheme.onSurface }.let { if (enabled) it else it.copy(alpha = DISABLED_ALPHA) }
    Box(
        modifier = Modifier
            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = canOpen)
            .fillMaxWidth()
            .then(fieldModifier)
            // An outlined text field with a label leaves this space above its border for the label. The same space keeps the two in line in a row.
            .padding(top = if (compact || label == null) 0.dp else OUTLINED_FIELD_TOP_PADDING)
            .defaultMinSize(
                minWidth = if (compact) 0.dp else OutlinedTextFieldDefaults.MinWidth,
                minHeight = if (compact) COMPACT_FIELD_HEIGHT else OutlinedTextFieldDefaults.MinHeight,
            )
            .semantics(mergeDescendants = true) {
                role = Role.DropdownList
                if (!enabled) disabled()
                if (readLabel != null) this.text = AnnotatedString(readLabel)
            }
            .pointerHoverIcon(if (canOpen) PointerIcon.Hand else PointerIcon.Default)
            // A tap gives the field the focus, as a tap in a text field does. The tap itself goes on to the menu anchor.
            .pointerInput(canOpen) {
                if (!canOpen) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial).let { event ->
                            if (event.changes.any { it.pressed && !it.previousPressed }) focus.requestFocus()
                        }
                    }
                }
            }
            .onKeyEvent { event ->
                val opens = event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.Spacebar
                if (canOpen && opens && event.type == KeyEventType.KeyDown) {
                    onOpen()
                    true
                } else {
                    false
                }
            }
            .focusRequester(focus)
            .focusable(enabled = canOpen, interactionSource = interactionSource),
    ) {
        OutlinedTextFieldDefaults.DecorationBox(
            value = text,
            innerTextField = {
                // Two lines, as every name: "LUCÍA MARTÍN (04010001)" lost its EMA number on a phone (UX audit, 12-dic-2026).
                // More lines with big letters, so a number at the end ("LUCÍA MARTÍN (04010001)") still shows whole.
                val lines = if (LocalDensity.current.fontScale >= LARGE_TEXT_SCALE) 4 else 2
                Text(text = text, style = textStyle, color = textColor, maxLines = lines, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth())
            },
            enabled = enabled,
            singleLine = true,
            visualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
            interactionSource = interactionSource,
            isError = isError,
            label = if (compact || label == null) null else ({ SelectLabel(label, required) }),
            // The magnifier and the label as a hint, so the field says what it is for (UX review, 5-dic-2026).
            placeholder = if (compact) {
                {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                        Icon(Icons.Default.Search, contentDescription = label.orEmpty(), modifier = Modifier.size(20.dp.withTextScale()))
                        // The magnifier already says it to a screen reader.
                        Text(label.orEmpty(), Modifier.clearAndSetSemantics {}, style = textStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
                null
            },
            leadingIcon = icon,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            supportingText = supportingText?.let { message -> { Text(message) } },
            colors = colors,
            contentPadding = if (compact) {
                PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            } else {
                OutlinedTextFieldDefaults.contentPadding()
            },
        )
    }
}

private val COMPACT_FIELD_HEIGHT = 40.dp
private val OUTLINED_FIELD_TOP_PADDING = 8.dp
private const val DISABLED_ALPHA = 0.38f

@Composable
private fun SelectLabel(text: String, required: Boolean) {
    if (!required) {
        Text(text)
        return
    }
    Row {
        Text(text)
        Text(" *", color = MaterialTheme.colorScheme.error)
    }
}

/**
 * The options that a menu composes: the ones that match [query], [maxShown] at most. A menu composes all of its items
 * at once, so a list of thousands of players takes seconds to open on a phone. Without a search, a [selected] option
 * that falls out of the first ones takes the second place, so the menu still shows it.
 */
internal fun <K> shownOptions(options: List<SelectOption<K>>, selected: K?, query: String, maxShown: Int): List<SelectOption<K>> {
    val matching = if (query.isEmpty()) options else options.filter { it.label.matchesSearch(query) || it.searchText.matchesSearch(query) }
    if (matching.size <= maxShown) return matching
    val first = matching.take(maxShown)
    if (query.isNotEmpty() || selected == null || first.any { it.key == selected }) return first
    val chosen = matching.firstOrNull { it.key == selected } ?: return first
    return first.take(1) + chosen + first.drop(1).take(maxShown - 2)
}

/** The place of [selected] in the menu without a search, or null when the menu does not show it. */
private fun <K> shownIndexOf(options: List<SelectOption<K>>, selected: K?, maxShown: Int): Int? {
    val index = options.indexOfFirst { it.key == selected }
    return when {
        index < 0 -> null
        index < maxShown || options.size <= maxShown -> index
        else -> 1
    }
}

/** The content of every select menu: an optional sticky search field, then the options. */
@Composable
private fun <K> ColumnScope.SelectMenuItems(
    options: List<SelectOption<K>>,
    selected: K?,
    scroll: ScrollState,
    searchable: Boolean,
    maxShown: Int,
    fontFamily: FontFamily?,
    /** Grows the menu so that its longest option fits in one line. A field menu keeps the width of its field instead. */
    fitLongest: Boolean = false,
    onSelect: (K) -> Unit,
) {
    // The menu content leaves the composition when the menu closes, so the query starts empty at each opening.
    var query by remember { mutableStateOf("") }
    val trimmed = query.trim()
    val shown = remember(options, selected, trimmed, maxShown) { shownOptions(options, selected, trimmed, maxShown) }
    val matching = remember(options, trimmed, maxShown) {
        if (trimmed.isEmpty() || options.size <= maxShown) options.size else options.count { it.label.matchesSearch(trimmed) || it.searchText.matchesSearch(trimmed) }
    }
    LaunchedEffect(trimmed) { if (trimmed.isNotEmpty()) scroll.scrollTo(0) }
    if (searchable) {
        SelectSearchRow(query, { query = it }, scroll) { shown.firstOrNull { it.enabled }?.let { option -> onSelect(option.key) } }
    }
    if (shown.isEmpty()) {
        DropdownMenuItem(text = { Text(stringResource(Res.string.dropdown_no_match)) }, onClick = {}, enabled = false)
    }
    val width = if (fitLongest) Modifier.widthIn(min = menuWidthFor(shown, fontFamily)) else Modifier
    shown.forEach { option ->
        val highlight = if (option.key == selected) Modifier.background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)) else Modifier
        DropdownMenuItem(
            text = { Text(option.label, color = option.color, fontFamily = option.fontFamily ?: fontFamily) },
            leadingIcon = option.leadingIcon,
            trailingIcon = option.trailingIcon,
            enabled = option.enabled,
            modifier = width.then(highlight).menuArrowKeys(),
            onClick = { onSelect(option.key) },
        )
    }
    // A long list shows only its first options. Without this line the person scrolled to the end and did not find the
    // one they wanted, with no hint that the rest is one search away (Ernesto, 12-dic-2026).
    if (matching > shown.size && shown.isNotEmpty()) {
        Text(
            stringResource(Res.string.dropdown_more_options, shown.size, matching),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = width.padding(horizontal = MenuItemGap, vertical = 8.dp).testTag(SELECT_MORE_TAG),
        )
    }
}

/** The test tag of the line at the end of a long menu that says how many options it shows of how many. */
const val SELECT_MORE_TAG = "select-more"

/**
 * The width that fits the longest option of a menu in one line: its text, its icons and the paddings of a menu item.
 * A Material menu item stops at 280 dp, so with big letters the options broke into two lines although the screen had
 * room. This width lets the menu grow past it, up to the width of the window, where the text breaks again
 * (Ernesto, 12-dic-2026). With normal letters it is the width the menu already had, so no space is left over.
 */
@Composable
private fun <K> menuWidthFor(options: List<SelectOption<K>>, fontFamily: FontFamily?): Dp {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge
    val density = LocalDensity.current
    val icon = 24.dp.withTextScale()
    return remember(options, fontFamily, style, density, icon) {
        options.maxOfOrNull { option ->
            val text = measurer.measure(option.label, style.copy(fontFamily = option.fontFamily ?: fontFamily ?: style.fontFamily), softWrap = false).size.width
            // The item pads 12 dp at each end and puts 12 dp between an icon and the text.
            val icons = (icon + MenuItemGap) * listOfNotNull(option.leadingIcon, option.trailingIcon).size
            with(density) { text.toDp() } + icons + MenuItemGap * 2
        } ?: 0.dp
    }
}

/** The padding of a Material menu item at its ends and between its icons and its text. */
private val MenuItemGap = 12.dp

/**
 * The search field at the top of a long menu. It stays at the top while the options scroll below it.
 * On a computer (the desktop app, and the web with a mouse) it takes the focus when the menu opens, so the user types
 * the search at once (Ernesto, 19-dic-2026). On a phone or a tablet it does not, so the on-screen keyboard stays closed
 * until the user taps it.
 * Enter chooses the first match; Down goes on to the options ([menuArrowKeys]).
 */
@Composable
private fun SelectSearchRow(query: String, onQueryChange: (String) -> Unit, scroll: ScrollState, onEnter: () -> Unit) {
    val focusManager = LocalFocusManager.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (focusesMenuSearchOnOpen) focus.requestFocusOnOpen() }
    Row(
        modifier = Modifier
            .zIndex(1f)
            // The column scrolls this row up. The same offset in the other direction keeps it in place.
            .graphicsLayer { translationY = scroll.value.toFloat() }
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = { Text(stringResource(Res.string.dropdown_search)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(SELECT_SEARCH_TAG)
                .focusRequester(focus)
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.Enter, Key.NumPadEnter -> {
                            onEnter()
                            true
                        }
                        // Down goes on to the options, so the keyboard reaches them from the search (12-dic-2026).
                        Key.DirectionDown -> focusManager.moveFocus(FocusDirection.Down)
                        else -> false
                    }
                },
        )
    }
}
