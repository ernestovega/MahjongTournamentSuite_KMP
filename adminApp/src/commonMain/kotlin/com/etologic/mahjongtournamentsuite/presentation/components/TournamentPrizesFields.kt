package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.PrizeCategory
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPrize
import com.etologic.mahjongtournamentsuite.domain.model.maxPrizePlaces
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.best_hand_scores
import mahjongtournamentsuite.adminapp.generated.resources.best_hands
import mahjongtournamentsuite.adminapp.generated.resources.best_table_scores
import mahjongtournamentsuite.adminapp.generated.resources.chicken_hands
import mahjongtournamentsuite.adminapp.generated.resources.prize_category_ranking
import mahjongtournamentsuite.adminapp.generated.resources.prize_category_teams
import mahjongtournamentsuite.adminapp.generated.resources.prize_places
import mahjongtournamentsuite.adminapp.generated.resources.prize_places_first_n
import mahjongtournamentsuite.adminapp.generated.resources.prize_places_first_only
import org.jetbrains.compose.resources.stringResource

/** The test tag of the switch row of a prize category. */
fun prizeSwitchTag(category: PrizeCategory): String = "prize_switch_${category.name}"

/** The test tag of the places field of a prize category. */
fun prizePlacesTag(category: PrizeCategory): String = "prize_places_${category.name}"

/**
 * The places that a category gets when its prize is turned on: the podium in the individual ranking, only the winner in
 * the others, teams included (Ernesto, 22-dic-2026).
 */
fun PrizeCategory.defaultPrizePlaces(): Int = when (this) {
    PrizeCategory.RANKING -> 3
    else -> 1
}

/**
 * The prizes of the tournament form (Ernesto, 22-dic-2026): for each category that the tournament counts ([categories],
 * in the order of the rankings), a switch for whether it has prizes and how many places get one. A ranking that the
 * tournament counts does not always have prizes. [places] holds the places of each category with a prize.
 */
@Composable
fun TournamentPrizesFields(
    categories: List<PrizeCategory>,
    places: Map<PrizeCategory, Int>,
    onPlacesChange: (Map<PrizeCategory, Int>) -> Unit,
    enabled: Boolean,
) {
    categories.forEach { category ->
        val chosen = places[category]
        Column(Modifier.fillMaxWidth()) {
            Column(Modifier.testTag(prizeSwitchTag(category))) {
                TournamentOptionSwitch(
                    label = category.prizeLabel(),
                    description = null,
                    checked = chosen != null,
                    enabled = enabled,
                    onCheckedChange = { on ->
                        onPlacesChange(if (on) places + (category to category.defaultPrizePlaces()) else places - category)
                    },
                )
            }
            if (chosen != null) {
                SelectField(
                    label = stringResource(Res.string.prize_places),
                    options = (1..category.maxPrizePlaces()).map { count -> SelectOption(count, prizePlacesLabel(count)) },
                    selected = chosen.coerceIn(1, category.maxPrizePlaces()),
                    onSelect = { onPlacesChange(places + (category to it)) },
                    enabled = enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 8.dp)
                        .testTag(prizePlacesTag(category)),
                )
            }
        }
    }
}

/** «Only the 1st» or «The first N». */
@Composable
fun prizePlacesLabel(count: Int): String = if (count == 1) {
    stringResource(Res.string.prize_places_first_only)
} else {
    stringResource(Res.string.prize_places_first_n, count)
}

/** The name of a prize category, as the switches of the form call its ranking. */
@Composable
fun PrizeCategory.prizeLabel(): String = when (this) {
    PrizeCategory.RANKING -> stringResource(Res.string.prize_category_ranking)
    PrizeCategory.TEAMS -> stringResource(Res.string.prize_category_teams)
    PrizeCategory.CHICKEN_HANDS -> stringResource(Res.string.chicken_hands)
    PrizeCategory.BEST_HANDS -> stringResource(Res.string.best_hands)
    PrizeCategory.BEST_HAND_SCORES -> stringResource(Res.string.best_hand_scores)
    PrizeCategory.BEST_TABLE_SCORES -> stringResource(Res.string.best_table_scores)
}

/** The places of each category with a prize, from the stored prizes. */
fun List<TournamentPrize>?.toPrizePlaces(): Map<PrizeCategory, Int> = orEmpty().filter { it.places > 0 }.associate { it.category to it.places }

/** The prizes to save: only the categories that the tournament counts ([categories]), in their order. */
fun Map<PrizeCategory, Int>.toTournamentPrizes(categories: List<PrizeCategory>): List<TournamentPrize> = categories.mapNotNull { category -> this[category]?.let { TournamentPrize(category, it) } }
