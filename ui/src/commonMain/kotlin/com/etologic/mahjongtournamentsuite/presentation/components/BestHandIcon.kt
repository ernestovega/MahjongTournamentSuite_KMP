package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsFixedColors
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.stat_best_hand
import mahjongtournamentsuite.ui.generated.resources.stat_best_hand_score
import mahjongtournamentsuite.ui.generated.resources.stat_best_table_score
import org.jetbrains.compose.resources.stringResource

/**
 * The best hand icon of both apps: a raised hand. It is gold, silver or bronze for the first three best hands, and it
 * has the color of the content for the other places or when [place] is null. The trophies are for the places of the
 * players, so a best hand never shows a trophy.
 */
@Composable
fun BestHandIcon(
    place: Int? = null,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = stringResource(Res.string.stat_best_hand),
) {
    val content = LocalContentColor.current
    Icon(
        Icons.Default.PanTool,
        contentDescription = contentDescription,
        modifier = modifier.size(size.withTextScale()),
        tint = if (place != null && place in 1..3) MtsTheme.colors.position(place, content) else content,
    )
}

/**
 * The icon of the best table scores (the highest score of a player in one table): a table. Like [BestHandIcon], it is
 * gold, silver or bronze for the first three places and has the color of the content otherwise. With [wood] it is the
 * wooden table of the self-draw icon, whatever the place: the icon of the ranking itself (Ernesto, 2026-12-12).
 */
@Composable
fun BestTableScoreIcon(
    place: Int? = null,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = stringResource(Res.string.stat_best_table_score),
    wood: Boolean = false,
) {
    val content = LocalContentColor.current
    Icon(
        Icons.Default.TableRestaurant,
        contentDescription = contentDescription,
        modifier = modifier.size(size.withTextScale()),
        tint = when {
            wood -> MtsFixedColors.iconTableWood
            place != null && place in 1..3 -> MtsTheme.colors.position(place, content)
            else -> content
        },
    )
}

/**
 * The icon of the best hand scores (the points that the winner of a hand got from the others): a palm-up hand. Like
 * [BestHandIcon], it is gold, silver or bronze for the first three places and has the color of the content otherwise.
 */
@Composable
fun BestHandScoreIcon(
    place: Int? = null,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = stringResource(Res.string.stat_best_hand_score),
) {
    val content = LocalContentColor.current
    Icon(
        PalmUpHand,
        contentDescription = contentDescription,
        modifier = modifier.size(size.withTextScale()),
        tint = if (place != null && place in 1..3) MtsTheme.colors.position(place, content) else content,
    )
}
