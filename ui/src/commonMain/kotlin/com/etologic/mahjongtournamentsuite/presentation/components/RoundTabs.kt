package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.round_n
import org.jetbrains.compose.resources.stringResource

/** The test tag of the row of [MtsRoundTabs]. */
const val ROUND_TABS_TAG = "round_tabs"

/** The test tag of the tab of [round] in [MtsRoundTabs], or of the tab of every round when [round] is null. */
fun roundTabTag(round: Int?): String = if (round == null) "round_tab_all" else "round_tab_$round"

/**
 * The rounds as tabs in the color of the top bar, joined to what is above them, as in the tournament of the admin app
 * and in the control screens (Ernesto, 2026-11-30; 2026-12-14 also in the tables and the ranking of the player app and
 * the groups by table of the players of the admin app). They stay centered while they fit and scroll sideways when
 * they do not. With [allLabel] the first tab, or the last one with [allLast], chooses every round (null). [enabled]
 * tells which rounds can be chosen; [leading] and [trailing] add icons before and after the name of a round, such as
 * the play of the round in play. [focusRequester] goes to the selected tab.
 */
@Composable
fun MtsRoundTabs(
    rounds: List<Int>,
    selected: Int?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    allLabel: String? = null,
    /** True puts the tab of [allLabel] after the rounds, such as Now after the past rounds of the ranking. */
    allLast: Boolean = false,
    enabled: (Int) -> Boolean = { true },
    focusRequester: FocusRequester? = null,
    leading: @Composable (Int) -> Unit = {},
    trailing: @Composable (Int) -> Unit = {},
) {
    val all: List<Int?> = if (allLabel != null) listOf(null) else emptyList()
    val allLabelText = allLabel.orEmpty()
    MtsChoiceTabs(
        items = if (allLast) rounds + all else all + rounds,
        selected = selected,
        onSelect = onSelect,
        label = { round -> if (round == null) allLabelText else stringResource(Res.string.round_n, round) },
        tag = ::roundTabTag,
        modifier = modifier.testTag(ROUND_TABS_TAG),
        enabled = { round -> round == null || enabled(round) },
        focusRequester = focusRequester,
        leading = { round -> round?.let { leading(it) } },
        trailing = { round -> round?.let { trailing(it) } },
    )
}

/**
 * Choices as tabs in the color of the top bar, joined to what is above them: the look of [MtsRoundTabs] for any kind of
 * choice, such as the kinds of ranking of the player app on a big screen (Ernesto, 2026-12-18). They stay centered
 * while they fit and scroll sideways when they do not; the chosen one comes into view. [label] is the name of a choice
 * (shown in capitals, read as written), [tag] its test tag, [enabled] tells which can be chosen, and [leading] and
 * [trailing] add icons before and after its name. [focusRequester] goes to the selected tab.
 */
@Composable
fun <T> MtsChoiceTabs(
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    tag: (T) -> String,
    modifier: Modifier = Modifier,
    enabled: (T) -> Boolean = { true },
    focusRequester: FocusRequester? = null,
    leading: @Composable (T) -> Unit = {},
    trailing: @Composable (T) -> Unit = {},
) {
    val tabs = items
    val content = mtsTabContentColor()
    val scroll = rememberScrollState()
    // The chosen tab comes into view, also a late round of a long tournament when the screen opens. Only the row of the
    // tabs scrolls: a bring-into-view would also scroll the screen around it, so a page with the tabs low down would
    // open in the middle (Stats tab, 17-dic-2026).
    var selectedSpan by remember { mutableStateOf<IntRange?>(null) }
    var viewport by remember { mutableIntStateOf(0) }
    // The tabs are placed inside the side padding of the row, which scrolls with them.
    val sidePadding = with(LocalDensity.current) { MtsTheme.spacing.sm.roundToPx() }
    LaunchedEffect(selected, tabs, selectedSpan, viewport) {
        val span = selectedSpan ?: return@LaunchedEffect
        if (selected !in tabs || viewport <= 0) return@LaunchedEffect
        val target = when {
            span.first < scroll.value -> span.first
            span.last > scroll.value + viewport -> span.last - viewport
            else -> return@LaunchedEffect
        }
        scroll.scrollTo(target.coerceIn(0, scroll.maxValue))
    }
    BoxWithConstraints(modifier.fillMaxWidth().background(mtsTabRowColor()).onSizeChanged { viewport = it.width }) {
        Row(
            modifier = Modifier
                .horizontalScrollWithIndicators(scroll)
                .widthIn(min = maxWidth)
                .padding(horizontal = MtsTheme.spacing.sm)
                .appFocusGroup(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalContentColor provides content) {
                tabs.forEach { item ->
                    val isSelected = item == selected
                    val canChoose = enabled(item)
                    MtsTextTab(
                        selected = isSelected,
                        onClick = { onSelect(item) },
                        enabled = canChoose,
                        modifier = Modifier
                            .testTag(tag(item))
                            .then(if (isSelected && focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                            .then(
                                if (isSelected) {
                                    Modifier.onPlaced { selectedSpan = (it.positionInParent().x.toInt() + sidePadding).let { x -> x..(x + it.size.width + sidePadding) } }
                                } else {
                                    Modifier
                                },
                            )
                            .drawBehind {
                                if (isSelected) {
                                    val height = 3.dp.toPx()
                                    val inset = 12.dp.toPx()
                                    drawRoundRect(
                                        color = content,
                                        topLeft = Offset(inset, size.height - height),
                                        size = Size(size.width - inset * 2, height),
                                        cornerRadius = CornerRadius(height, height),
                                    )
                                }
                            },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
                                modifier = Modifier.alpha(
                                    when {
                                        isSelected -> 1f
                                        canChoose -> 0.72f
                                        else -> 0.4f
                                    },
                                ),
                            ) {
                                leading(item)
                                // In capitals, like every tab (Ernesto, 2026-11-25). Readers and tests get it as written.
                                val title = label(item)
                                Text(
                                    buttonCaps(title),
                                    modifier = Modifier.clearAndSetSemantics { text = AnnotatedString(title) },
                                    color = content,
                                    style = MaterialTheme.typography.titleSmall.emphasized(),
                                    maxLines = 1,
                                )
                                trailing(item)
                            }
                        },
                    )
                }
            }
        }
    }
}
