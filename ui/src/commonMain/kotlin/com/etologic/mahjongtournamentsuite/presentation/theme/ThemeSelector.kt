package com.etologic.mahjongtournamentsuite.presentation.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.LARGE_TEXT_SCALE
import com.etologic.mahjongtournamentsuite.presentation.components.MtsRadioRow
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.theme_title
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSegmentedButton as SegmentedButton

/**
 * The choice of the theme: a small title above, and one low button for each theme with its icon and its name.
 * The user can select only one.
 */
@Composable
fun ThemeSelector(modifier: Modifier = Modifier) {
    val controller = LocalThemeController.current
    val options = ThemePreference.entries
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(Res.string.theme_title),
            modifier = Modifier.padding(start = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Each label takes two lines (icon above, word below) with a big text, and every button grows to the tallest
        // (Ernesto, 2026-12-07). A word is never split: when one does not fit in a third of the width, the three
        // themes go one below the other as radio lines.
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val measurer = rememberTextMeasurer()
            val style = MaterialTheme.typography.labelMedium
            val density = LocalDensity.current
            val labels = options.map { it.label }
            val widestWord = labels.flatMap { it.split(' ') }.maxOf { word ->
                with(density) { measurer.measure(word, style, maxLines = 1, softWrap = false).size.width.toDp() }
            }
            val largeText = density.fontScale >= LARGE_TEXT_SCALE
            val iconRoom = if (largeText) 0.dp else 20.dp.withTextScale()
            if (widestWord + iconRoom > maxWidth / options.size - SegmentChrome) {
                Column(Modifier.fillMaxWidth().testTag(THEME_OPTIONS_LIST_TAG)) {
                    options.forEachIndexed { index, option ->
                        MtsRadioRow(
                            selected = controller.preference == option,
                            onClick = { controller.onSelectPreference(option) },
                            modifier = Modifier.fillMaxWidth(),
                            gap = 8.dp,
                        ) {
                            Icon(option.icon, contentDescription = null, Modifier.size(16.dp.withTextScale()))
                            Text(labels[index], style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    options.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = controller.preference == option,
                            onClick = { controller.onSelectPreference(option) },
                            shape = SegmentedButtonDefaults.itemShape(index, options.size),
                            modifier = Modifier.fillMaxHeight().heightIn(min = 36.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp),
                            icon = {},
                            label = {
                                val icon: @Composable () -> Unit = {
                                    Icon(option.icon, contentDescription = null, Modifier.size(16.dp.withTextScale()))
                                }
                                val text: @Composable () -> Unit = {
                                    Text(
                                        labels[index],
                                        style = style,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (largeText) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        icon()
                                        text()
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        icon()
                                        text()
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

/** The test tag of the themes as radio lines, when a word does not fit in a segmented button. */
const val THEME_OPTIONS_LIST_TAG = "themeOptionsList"

/** What a segmented button keeps around its label: its padding, its border and the room Material leaves. */
private val SegmentChrome = 12.dp
