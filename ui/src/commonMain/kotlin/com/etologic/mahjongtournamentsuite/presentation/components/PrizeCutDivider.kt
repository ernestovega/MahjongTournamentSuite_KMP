package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.prize_cut
import org.jetbrains.compose.resources.stringResource

/** The test tag of the prize line of a ranking. */
const val PRIZE_CUT_TAG = "prize_cut"

/**
 * The prize line of a ranking (Ernesto, 22-dic-2026): it goes under the last place that gets a prize, as the tournament
 * set it in its prizes, with a trophy and «Prizes» in its middle. Shared by the rankings of both apps.
 */
@Composable
fun PrizeCutDivider(
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelMedium.emphasized(),
    /** Thicker on a projected ranking, read from the back of the room. */
    lineHeight: Dp = MtsDividerDefaults.LineHeight,
    /** A fill behind the trophy and the text, where the line crosses other things (the projected ranking). */
    labelBackground: Color = Color.Unspecified,
    /** The size of the trophy at 100 % letters: it grows with them, as every icon beside a text. */
    iconSize: Dp = 16.dp,
) {
    val color = MtsTheme.colors.link
    MtsTitledDivider(modifier.testTag(PRIZE_CUT_TAG), color = color.copy(alpha = 0.8f), lineHeight = lineHeight) {
        Row(
            Modifier
                .align(Alignment.CenterVertically)
                .then(if (labelBackground.isSpecified) Modifier.background(labelBackground, CircleShape).padding(horizontal = 8.dp) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = color, modifier = Modifier.size(iconSize.withTextScale()))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(Res.string.prize_cut).uppercase(), style = style, color = color, maxLines = 1)
        }
    }
}
