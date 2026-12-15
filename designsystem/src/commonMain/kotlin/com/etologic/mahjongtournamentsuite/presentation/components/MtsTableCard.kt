package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.navigation.opensInNewTab
import com.etologic.mahjongtournamentsuite.presentation.navigation.screenRoute
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme

/** The values of [MtsTableCard], in one place. */
object MtsTableCardDefaults {
    /** How thick the wooden rim around the felt is. */
    val RimWidth = 6.dp

    /** How much darker than the rim the legs are. */
    internal const val LegShade = 0.3f
}

/**
 * A mahjong table seen from above: a felt ([com.etologic.mahjongtournamentsuite.presentation.theme.MtsColors.tableFelt])
 * with a wooden rim and two legs under it (Ernesto, 2026-12-12). The players on it go as small tiles
 * ([tileEdge] with `small`, back `tableTileBack`). The whole table opens it with [onClick]. White text reads on the felt
 * in both themes. An [com.etologic.mahjongtournamentsuite.presentation.navigation.OpenScreen] click also opens its
 * screen in a new tab of the browser.
 */
@Composable
fun MtsTableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MtsTheme.colors
    val outer = MaterialTheme.shapes.large
    val inner = MaterialTheme.shapes.medium
    Column(modifier) {
        Surface(onClick = onClick, modifier = Modifier.fillMaxWidth().opensInNewTab(onClick.screenRoute), shape = outer, color = colors.tableWood, contentColor = Color.White) {
            Column(
                Modifier
                    .padding(MtsTableCardDefaults.RimWidth)
                    .clip(inner)
                    .background(colors.tableFelt)
                    .border(1.dp, Color.Black.copy(alpha = 0.18f), inner),
                content = content,
            )
        }
        // The legs, under the rim near both ends.
        Row(Modifier.fillMaxWidth().padding(horizontal = 26.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            repeat(2) {
                Box(
                    Modifier
                        .width(20.dp)
                        .height(26.dp)
                        .clip(MaterialTheme.shapes.extraSmall.copy(topStart = CornerSize(0), topEnd = CornerSize(0)))
                        .background(lerp(colors.tableWood, Color.Black, MtsTableCardDefaults.LegShade)),
                )
            }
        }
    }
}
