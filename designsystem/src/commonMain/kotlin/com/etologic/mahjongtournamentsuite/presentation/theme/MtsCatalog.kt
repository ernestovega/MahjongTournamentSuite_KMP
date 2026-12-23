package com.etologic.mahjongtournamentsuite.presentation.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathData
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.BusyButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardDefaults
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCheckboxRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCornerRibbon
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDividedColumn
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDotSeparatedText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsFilterChip
import com.etologic.mahjongtournamentsuite.presentation.components.MtsInputChip
import com.etologic.mahjongtournamentsuite.presentation.components.MtsNotice
import com.etologic.mahjongtournamentsuite.presentation.components.MtsNoticeTone
import com.etologic.mahjongtournamentsuite.presentation.components.MtsOutlinedTag
import com.etologic.mahjongtournamentsuite.presentation.components.MtsRadioRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSectionDivider
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSwitchRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsTab
import com.etologic.mahjongtournamentsuite.presentation.components.MtsTabRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsTableCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsTextTab
import com.etologic.mahjongtournamentsuite.presentation.components.MtsTintedChip
import com.etologic.mahjongtournamentsuite.presentation.components.MtsTitledDivider
import com.etologic.mahjongtournamentsuite.presentation.components.signedColor
import com.etologic.mahjongtournamentsuite.presentation.components.signedText
import com.etologic.mahjongtournamentsuite.presentation.components.verticalScrollWithIndicators

/**
 * A page that shows every token of the design system (colors, text styles, spacing and shapes) and its components.
 * It is for review in the IDE previews and in the admin app (Profile > Design system).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MtsCatalog(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val colors = MtsTheme.colors
    Surface(modifier = modifier, color = scheme.background) {
        Column(
            modifier = Modifier.verticalScrollWithIndicators(rememberScrollState(), MtsScrollbar.Overlay).padding(MtsTheme.layout.screenGutter),
            verticalArrangement = Arrangement.spacedBy(MtsTheme.layout.sectionGap),
        ) {
            CatalogTitle("Window: ${MtsTheme.windowWidth}")

            CatalogTitle("Material color scheme")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(MtsSpacing.sm), verticalArrangement = Arrangement.spacedBy(MtsSpacing.sm)) {
                Swatch("primary", scheme.primary, scheme.onPrimary)
                Swatch("primaryContainer", scheme.primaryContainer, scheme.onPrimaryContainer)
                Swatch("secondary", scheme.secondary, scheme.onSecondary)
                Swatch("secondaryContainer", scheme.secondaryContainer, scheme.onSecondaryContainer)
                Swatch("tertiary", scheme.tertiary, scheme.onTertiary)
                Swatch("error", scheme.error, scheme.onError)
                Swatch("surface", scheme.surface, scheme.onSurface)
                Swatch("surfaceVariant", scheme.surfaceVariant, scheme.onSurfaceVariant)
                Swatch("surfaceContainerHigh", scheme.surfaceContainerHigh, scheme.onSurface)
            }

            CatalogTitle("Domain colors (MtsTheme.colors)")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(MtsSpacing.sm), verticalArrangement = Arrangement.spacedBy(MtsSpacing.sm)) {
                Swatch("gain", colors.gain, Color.White)
                Swatch("scoreOk", colors.scoreOk, Color.White)
                Swatch("scoreWarning", colors.scoreWarning, Color.White)
                Swatch("changed", colors.changed, Color.White)
                Swatch("warning", colors.warning, Color.White)
                Swatch("info", colors.info, colors.onInfo)
                Swatch("selfPick", colors.selfPick, Color.White)
                Swatch("draw", colors.draw, Color.White)
                Swatch("medalGold", colors.medalGold, colors.onMedal)
                Swatch("medalSilver", colors.medalSilver, colors.onMedal)
                Swatch("medalBronze", colors.medalBronze, colors.onMedal)
                Swatch("firstPlace", colors.firstPlaceHighlight, colors.onMedal)
                Swatch("header", colors.header, colors.onHeader)
                Swatch("selection", colors.selection, colors.onHeader)
                colors.levels.forEachIndexed { index, c ->
                    Swatch("level ${index + 1}", c.fill, c.content, border = c.rim)
                }
                colors.outcomes.all.forEachIndexed { index, c -> Swatch("outcome ${index + 1}", c, Color.White) }
            }

            CatalogTitle("Text styles")
            val type = MaterialTheme.typography
            Column(verticalArrangement = Arrangement.spacedBy(MtsSpacing.xs)) {
                Text("headlineMedium", style = type.headlineMedium)
                Text("titleLarge", style = type.titleLarge)
                Text("titleMedium", style = type.titleMedium)
                Text("bodyLarge", style = type.bodyLarge)
                Text("bodyMedium", style = type.bodyMedium)
                Text("emphasis", style = MtsTheme.typography.emphasis)
                Text("labelLarge", style = type.labelLarge)
                Text("bodySmall", style = type.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(MtsSpacing.lg)) {
                    Text("+1.250", style = MtsTheme.typography.score, color = colors.gain, modifier = Modifier.width(72.dp))
                    Text("-875", style = MtsTheme.typography.score, color = scheme.error, modifier = Modifier.width(72.dp))
                    Text("12:34", style = MtsTheme.typography.scoreLarge)
                }
            }

            CatalogTitle("Spacing (MtsTheme.spacing)")
            listOf(
                "xxs" to MtsSpacing.xxs,
                "xs" to MtsSpacing.xs,
                "sm" to MtsSpacing.sm,
                "md" to MtsSpacing.md,
                "lg" to MtsSpacing.lg,
                "xl" to MtsSpacing.xl,
                "xxl" to MtsSpacing.xxl,
                "xxxl" to MtsSpacing.xxxl,
            ).forEach { (name, value) -> SpacingBar(name, value) }

            CatalogTitle("Shapes")
            Row(horizontalArrangement = Arrangement.spacedBy(MtsSpacing.md)) {
                ShapeSample("xs 4", MaterialTheme.shapes.extraSmall)
                ShapeSample("s 8", MaterialTheme.shapes.small)
                ShapeSample("m 12", MaterialTheme.shapes.medium)
                ShapeSample("l 16", MaterialTheme.shapes.large)
                ShapeSample("xl 28", MaterialTheme.shapes.extraLarge)
                ShapeSample("pill", MtsTheme.shapes.pill)
                ShapeSample("tag", MtsTheme.shapes.tag)
            }

            CatalogTitle("Components")
            Row(horizontalArrangement = Arrangement.spacedBy(MtsSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                MtsOutlinedTag(scheme.tertiary) { Text("In progress", style = type.labelMedium, color = scheme.tertiary) }
                MtsOutlinedTag(colors.info) { Text("Upcoming", style = type.labelMedium, color = colors.info) }
                listOf(250L, 0L, -125L).forEach { value ->
                    Text(signedText(value), style = MtsTheme.typography.score, color = signedColor(value))
                }
            }

            CatalogTitle("Cards")
            Row(horizontalArrangement = Arrangement.spacedBy(MtsSpacing.md)) {
                MtsCardStyle.entries.forEach { style ->
                    MtsCard(Modifier.weight(1f), style = style) {
                        Text(style.name, Modifier.padding(MtsSpacing.md), style = type.labelLarge.emphasized())
                    }
                }
            }
            MtsCard(containerColor = MtsCardDefaults.ownContainerColor(), contentColor = MtsCardDefaults.ownContentColor()) {
                Text("Raised, own", Modifier.padding(MtsSpacing.md), style = type.labelLarge.emphasized())
            }

            CatalogTitle("Notices")
            MtsNoticeTone.entries.forEach { tone ->
                MtsNotice("${tone.name}: a notice with its text", tone = tone)
            }

            CatalogTitle("Dividers")
            // One sample per card, each line with the same room above and below (the separator audit checks it).
            MtsCard {
                Column(Modifier.padding(MtsSpacing.md), verticalArrangement = Arrangement.spacedBy(MtsSpacing.sm)) {
                    Text("MtsDivider: between the rows", style = type.bodyMedium)
                    MtsDivider()
                    Text("of a list", style = type.bodyMedium)
                }
            }
            MtsCard {
                Column(Modifier.padding(MtsSpacing.md), verticalArrangement = Arrangement.spacedBy(MtsSpacing.sm)) {
                    Text("MtsSectionDivider: between", style = type.bodyMedium)
                    MtsSectionDivider()
                    Text("the sections", style = type.bodyMedium)
                }
            }
            MtsCard {
                Column(Modifier.padding(MtsSpacing.md), verticalArrangement = Arrangement.spacedBy(MtsSpacing.sm)) {
                    Text("A section", style = type.bodyMedium)
                    MtsTitledDivider("Titled divider")
                    Text("The next section", style = type.bodyMedium)
                }
            }
            MtsCard {
                MtsDividedColumn(Modifier.padding(MtsSpacing.md), spacing = MtsSpacing.sm) {
                    Text("MtsDividedColumn", style = type.bodyMedium)
                    Text("puts a line", style = type.bodyMedium)
                    Text("between its children", style = type.bodyMedium)
                }
            }

            CatalogTitle("Dialog parts")
            MtsCard {
                Column(Modifier.padding(MtsSpacing.md), verticalArrangement = Arrangement.spacedBy(MtsSpacing.sm)) {
                    MtsDialogTitle("MtsDialogTitle", subtitle = "With its subtitle")
                    MtsDialogText("MtsDialogText: the text of a dialog.")
                    // The buttons themselves live in ui (Debounced*, with the press threshold): here only their texts.
                    MtsDialogButtons {
                        Surface(shape = MtsTheme.shapes.pill, color = scheme.primary, contentColor = scheme.onPrimary) {
                            ButtonText("MtsDialogButtons", Modifier.padding(horizontal = MtsSpacing.lg, vertical = MtsSpacing.sm))
                        }
                        Surface(shape = MtsTheme.shapes.pill, border = BorderStroke(1.dp, scheme.outline)) {
                            BusyButtonText("BusyButtonText", busy = true, modifier = Modifier.padding(horizontal = MtsSpacing.lg, vertical = MtsSpacing.sm))
                        }
                    }
                }
            }

            CatalogTitle("Controls with their text")
            Column {
                MtsCheckboxRow("MtsCheckboxRow", checked = true, onCheckedChange = {})
                MtsSwitchRow(checked = true, onCheckedChange = {}) { Text("MtsSwitchRow", style = type.bodyMedium) }
                MtsRadioRow(selected = true, onClick = {}) { Text("MtsRadioRow", style = type.bodyMedium) }
                MtsRadioRow(selected = false, onClick = {}) { Text("Another option", style = type.bodyMedium) }
            }

            CatalogTitle("Chips and tags")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(MtsSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(MtsSpacing.sm),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                MtsFilterChip(selected = true, onClick = {}, label = { Text("MtsFilterChip") })
                MtsFilterChip(selected = false, onClick = {}, label = { Text("Not selected") })
                MtsInputChip(selected = false, onClick = {}, label = { Text("MtsInputChip") })
                MtsTintedChip(CatalogDiamond, "MtsTintedChip", colors.warning)
                MtsTintedChip(CatalogDiamond, "Small", colors.info, small = true)
            }

            CatalogTitle("Tabs")
            MtsTabRow(selectedTabIndex = 0) {
                MtsTab(selected = true, onClick = {}, title = "MtsTab")
                MtsTab(selected = false, onClick = {}, title = "Another")
            }
            Row(Modifier.fillMaxWidth()) {
                MtsTextTab(selected = true, onClick = {}, text = { Text("MtsTextTab") }, modifier = Modifier.weight(1f))
                MtsTextTab(selected = false, onClick = {}, text = { Text("Another") }, modifier = Modifier.weight(1f))
            }

            CatalogTitle("Text")
            MtsDotSeparatedText("MtsDotSeparatedText · keeps each part whole · Madrid · 2026", style = type.bodyMedium)

            CatalogTitle("Table card and ribbon")
            Box(Modifier.fillMaxWidth()) {
                MtsTableCard(onClick = {}) {
                    Text("MtsTableCard", Modifier.padding(MtsSpacing.lg), style = type.titleMedium.emphasized())
                }
                MtsCornerRibbon("Playing", scheme.tertiary, Modifier.align(Alignment.TopEnd))
            }
        }
    }
}

/** A small diamond, for the samples that need an icon: the design system has no icon set of its own. */
private val CatalogDiamond: ImageVector = ImageVector.Builder("CatalogDiamond", 24.dp, 24.dp, 24f, 24f).apply {
    val diamond = PathData {
        moveTo(12f, 2f)
        lineTo(22f, 12f)
        lineTo(12f, 22f)
        lineTo(2f, 12f)
        close()
    }
    addPath(diamond, fill = SolidColor(Color.Black))
}.build()

@Composable
private fun CatalogTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
}

@Composable
private fun Swatch(name: String, background: Color, content: Color, border: Color = Color.Transparent) {
    Box(
        modifier = Modifier
            .size(width = 112.dp, height = 56.dp)
            .background(background, MaterialTheme.shapes.small)
            .border(2.dp, border, MaterialTheme.shapes.small)
            .padding(MtsSpacing.xs),
        contentAlignment = Alignment.Center,
    ) {
        Text(name, color = content, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SpacingBar(name: String, value: Dp) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsSpacing.sm)) {
        Text("$name ${value.value.toInt()}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(64.dp))
        Box(Modifier.size(width = value, height = MtsSpacing.md).background(MaterialTheme.colorScheme.primary))
    }
}

@Composable
private fun ShapeSample(name: String, shape: Shape) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(MtsSpacing.xs)) {
        Box(Modifier.size(56.dp).background(MaterialTheme.colorScheme.primaryContainer, shape))
        Text(name, style = MaterialTheme.typography.labelSmall)
    }
}

@Preview(widthDp = 900, heightDp = 1400)
@Composable
private fun MtsCatalogLightPreview() {
    MtsTheme(useDarkTheme = false) { MtsCatalog() }
}

@Preview(widthDp = 900, heightDp = 1400)
@Composable
private fun MtsCatalogDarkPreview() {
    MtsTheme(useDarkTheme = true) { MtsCatalog() }
}

@Preview(widthDp = 380, heightDp = 1600)
@Composable
private fun MtsCatalogCompactPreview() {
    MtsTheme(useDarkTheme = false) { MtsCatalog() }
}
