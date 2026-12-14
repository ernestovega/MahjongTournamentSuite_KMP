package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.MtsTextTab
import com.etologic.mahjongtournamentsuite.presentation.components.StaggeredColumns
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.buttonCaps
import com.etologic.mahjongtournamentsuite.presentation.components.horizontalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.components.mtsTabContentColor
import com.etologic.mahjongtournamentsuite.presentation.components.mtsTabRowColor
import com.etologic.mahjongtournamentsuite.presentation.components.screenLayout
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.round_n
import org.jetbrains.compose.resources.stringResource

/** The narrowest column of [ControlCardsGrid]: on a narrower screen the cards go one under the other. */
internal val CONTROL_CARD_MIN_WIDTH = 420.dp

/**
 * The rounds of a control screen (Ranking, Timer and QR control) as tabs in the color of the top bar and joined to it,
 * as in the tournament (Ernesto, 2026-11-30). They stay centered while they fit and scroll sideways when they do not.
 * [enabled] tells which rounds can be chosen; [leading] and [trailing] add icons before and after the name of a round,
 * such as the play of the round in play and its status. [focusRequester] goes to the selected tab.
 */
@Composable
internal fun ControlRoundTabs(
    numRounds: Int,
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: (Int) -> Boolean = { true },
    focusRequester: FocusRequester? = null,
    leading: @Composable (Int) -> Unit = {},
    trailing: @Composable (Int) -> Unit = {},
) {
    val content = mtsTabContentColor()
    val scroll = rememberScrollState()
    // The chosen round comes into view, also a late one of a long tournament when the screen opens.
    val selectedInView = remember { BringIntoViewRequester() }
    LaunchedEffect(selected, numRounds) {
        if (selected != null && selected in 1..numRounds) {
            // After the first frame, once the tab is laid out: before it there is nothing to bring into view.
            withFrameNanos { }
            selectedInView.bringIntoView()
        }
    }
    BoxWithConstraints(modifier.fillMaxWidth().background(mtsTabRowColor()).testTag("round_tabs")) {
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
                (1..numRounds).forEach { round ->
                    val isSelected = round == selected
                    val canChoose = enabled(round)
                    MtsTextTab(
                        selected = isSelected,
                        onClick = { onSelect(round) },
                        enabled = canChoose,
                        modifier = Modifier
                            .testTag("round_tab_$round")
                            .then(if (isSelected && focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                            .then(if (isSelected) Modifier.bringIntoViewRequester(selectedInView) else Modifier)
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
                                leading(round)
                                // In capitals, like every tab (Ernesto, 2026-11-25). Readers and tests get it as written.
                                val title = stringResource(Res.string.round_n, round)
                                Text(
                                    buttonCaps(title),
                                    modifier = Modifier.clearAndSetSemantics { text = AnnotatedString(title) },
                                    color = content,
                                    style = MaterialTheme.typography.titleSmall.emphasized(),
                                    maxLines = 1,
                                )
                                trailing(round)
                            }
                        },
                    )
                }
            }
        }
    }
}

/**
 * The cards of a control screen over the whole width, in columns of at least [CONTROL_CARD_MIN_WIDTH] that fill like
 * the statistics: each card goes into the shortest column, and on a narrow screen they go one under the other
 * (Ernesto, 2026-11-30). [content] gets the number of columns, to order the cards by it.
 */
@Composable
internal fun ControlCardsGrid(modifier: Modifier = Modifier, content: @Composable (columns: Int) -> Unit) {
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = screenLayout.screenGutter, vertical = screenLayout.sectionGap)) {
        val gap = screenLayout.sectionGap
        val columns = ((maxWidth + gap) / (CONTROL_CARD_MIN_WIDTH + gap)).toInt().coerceAtLeast(1)
        StaggeredColumns(
            modifier = Modifier.fillMaxWidth(),
            minColumnWidth = CONTROL_CARD_MIN_WIDTH,
            spacing = gap,
            content = { content(columns) },
        )
    }
}
