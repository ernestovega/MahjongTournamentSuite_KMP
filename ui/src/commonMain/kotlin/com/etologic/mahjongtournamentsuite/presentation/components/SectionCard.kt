package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    verticalSpacing: Dp = MtsTheme.spacing.md,
    titleStyle: TextStyle = MaterialTheme.typography.titleMedium,
    titleAction: @Composable (() -> Unit)? = null,
    centerTitle: Boolean = false,
    titleActionAtStart: Boolean = false,
    /** Content at the start (left) of the title row. It works only with [centerTitle]. */
    startContent: @Composable (() -> Unit)? = null,
    actions: @Composable (() -> Unit)? = null,
    /**
     * False draws the section straight on the screen background, without the card and its padding. Use it when the
     * section is the only list of the screen: a big card around the whole screen adds nothing.
     */
    container: Boolean = true,
    /** Content above the title, inside the card: the tables of the round above the table open, for example. */
    header: @Composable (ColumnScope.() -> Unit)? = null,
    /**
     * On a phone, with [centerTitle]: content at the far end of the line of the title, which stays centered. The
     * button to empty a table goes there (Ernesto, 14-dic-2026: at the end of the row of tables it did not work).
     */
    titleEnd: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val compact = LocalCompactLayout.current
    val body: @Composable (Modifier) -> Unit = { columnModifier ->
        Column(
            modifier = columnModifier,
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        ) {
            header?.invoke(this)
            if (compact && centerTitle && (title != null || subtitle != null || titleAction != null || actions != null || startContent != null)) {
                // A phone has no room for the side controls next to a centred title. They go in a row under it.
                CompactCenteredHeader(title, subtitle, titleStyle, titleAction, titleActionAtStart, startContent, actions, titleEnd)
            } else if (centerTitle && (title != null || subtitle != null || titleAction != null || actions != null || startContent != null)) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xxs),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xxs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!title.isNullOrBlank()) Text(text = title, style = titleStyle)
                            if (!titleActionAtStart) titleAction?.invoke()
                        }
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (startContent != null) {
                        Box(modifier = Modifier.align(Alignment.CenterStart)) { startContent() }
                    }
                    if (titleActionAtStart && titleAction != null) {
                        Box(modifier = Modifier.align(Alignment.CenterStart)) { titleAction() }
                    }
                    if (actions != null) {
                        Box(modifier = Modifier.align(Alignment.CenterEnd)) { actions() }
                    }
                }
            } else if (title != null || subtitle != null || titleAction != null || actions != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xxs),
                    ) {
                        if (!title.isNullOrBlank() || titleAction != null) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xxs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (!title.isNullOrBlank()) {
                                    Text(
                                        text = title,
                                        style = titleStyle,
                                    )
                                }
                                titleAction?.invoke()
                            }
                        }
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    actions?.invoke()
                }
            }

            content()
        }
    }
    if (container) {
        // The card enters as a whole, so its rows inside do not enter again on their own.
        MtsCard(modifier = modifier.entrance().fillMaxWidth()) {
            NoEntrance { body(Modifier.padding(screenLayout.cardPadding)) }
        }
    } else {
        body(modifier.fillMaxWidth())
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompactCenteredHeader(
    title: String?,
    subtitle: String?,
    titleStyle: TextStyle,
    titleAction: @Composable (() -> Unit)?,
    titleActionAtStart: Boolean,
    startContent: @Composable (() -> Unit)?,
    actions: @Composable (() -> Unit)?,
    titleEnd: @Composable (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
    ) {
        val titleRow: @Composable () -> Unit = {
            Row(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xxs), verticalAlignment = Alignment.CenterVertically) {
                if (!title.isNullOrBlank()) Text(text = title, style = titleStyle, textAlign = TextAlign.Center)
                if (!titleActionAtStart) titleAction?.invoke()
            }
        }
        if (titleEnd == null) {
            titleRow()
        } else {
            // The same room on both sides, so the title stays in the middle of the card.
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                titleRow()
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { titleEnd() }
            }
        }
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        val hasStart = startContent != null || (titleActionAtStart && titleAction != null)
        if (hasStart || actions != null) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm, if (hasStart) Alignment.Start else Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                startContent?.invoke()
                if (titleActionAtStart) titleAction?.invoke()
                if (hasStart && actions != null) Spacer(Modifier.weight(1f))
                actions?.invoke()
            }
        }
    }
}

@Preview(device = Devices.DESKTOP)
@Composable
private fun SectionCardPreview() {
    MtsTheme(useDarkTheme = false) {
        SectionCard(
            title = "Section title",
            subtitle = "Section subtitle",
            actions = {
                AppTextButton(onClick = {}) {
                    ButtonText("Action")
                }
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                Text("Primary content line.")
                Text(
                    text = "Secondary detail line.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
