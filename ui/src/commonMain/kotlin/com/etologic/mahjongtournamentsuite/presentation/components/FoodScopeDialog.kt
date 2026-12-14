package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.FoodRegistration
import com.etologic.mahjongtournamentsuite.domain.model.FoodRestrictionsPlaces
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.action_cancel
import mahjongtournamentsuite.ui.generated.resources.action_save
import mahjongtournamentsuite.ui.generated.resources.food_scope_none
import mahjongtournamentsuite.ui.generated.resources.food_scope_only_here
import mahjongtournamentsuite.ui.generated.resources.food_scope_others
import mahjongtournamentsuite.ui.generated.resources.food_scope_others_profile
import mahjongtournamentsuite.ui.generated.resources.food_scope_profile
import mahjongtournamentsuite.ui.generated.resources.food_scope_profile_hint
import mahjongtournamentsuite.ui.generated.resources.food_scope_text
import mahjongtournamentsuite.ui.generated.resources.food_scope_title_profile
import mahjongtournamentsuite.ui.generated.resources.food_scope_title_registration
import org.jetbrains.compose.resources.stringResource

/** Where a change of the food restrictions goes: the profile, and the registrations of these tournaments. */
data class FoodScope(val profile: Boolean, val tournaments: List<String>)

/**
 * What to ask the person who changed its food restrictions to [food] (Ernesto, 2026-12-02).
 * - In a registration ([tournamentId] not null) it chooses between this tournament only and its profile too, when its
 *   profile has other ones. An empty profile takes them without asking: the first registration fills it.
 * - In the profile ([tournamentId] null) the profile changes always.
 * - Its other registrations in tournaments that go on, with other food restrictions, may change too.
 * Null when there is nothing to ask: then the change goes to the profile as before.
 */
data class FoodScopeQuestion(val askProfile: Boolean, val others: List<FoodRegistration>) {
    companion object {
        fun of(places: FoodRestrictionsPlaces, food: String, tournamentId: String?): FoodScopeQuestion? {
            val text = food.trim()
            val profile = places.foodRestrictions.trim()
            val askProfile = tournamentId != null && profile.isNotEmpty() && profile != text
            val others = places.registrations.filter { it.tournamentId != tournamentId && it.foodRestrictions.trim() != text }
            return if (askProfile || others.isNotEmpty()) FoodScopeQuestion(askProfile, others) else null
        }
    }
}

/**
 * Asks where a change of the food restrictions goes. In a registration ([inRegistration]) the title asks where to
 * save it, otherwise whether the registrations change too. With [FoodScopeQuestion.askProfile] the person must pick
 * "only this tournament" or "my profile too" before saving. The other registrations start unchecked: their organizers
 * read them.
 */
@Composable
fun FoodScopeDialog(
    question: FoodScopeQuestion,
    inRegistration: Boolean,
    onConfirm: (FoodScope) -> Unit,
    onDismiss: () -> Unit,
) {
    var toProfile by remember(question) { mutableStateOf<Boolean?>(null) }
    var picked by remember(question) { mutableStateOf(emptySet<String>()) }
    val ready = !question.askProfile || toProfile != null
    TrackedDialog("FoodScope") {
        AlertDialog(
            textScrolls = true,
            modifier = Modifier.appFocusGroup().testTag(FOOD_SCOPE_TAG),
            onDismissRequest = onDismiss,
            title = {
                MtsDialogTitle(stringResource(if (inRegistration) Res.string.food_scope_title_registration else Res.string.food_scope_title_profile))
            },
            text = {
                ScrollableColumnWithScrollbar(
                    inDialog = true,
                    state = rememberScrollState(),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (question.askProfile) {
                        MtsDialogText(stringResource(Res.string.food_scope_text))
                        MtsRadioRow(
                            selected = toProfile == false,
                            onClick = { toProfile = false },
                            modifier = Modifier.fillMaxWidth().testTag(FOOD_SCOPE_ONLY_HERE_TAG),
                        ) { Text(stringResource(Res.string.food_scope_only_here)) }
                        // The info icon goes beside the line of the radio button, which is one control.
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            MtsRadioRow(
                                selected = toProfile == true,
                                onClick = { toProfile = true },
                                modifier = Modifier.weight(1f).testTag(FOOD_SCOPE_PROFILE_TAG),
                            ) { Text(stringResource(Res.string.food_scope_profile)) }
                            InfoTip(stringResource(Res.string.food_scope_profile_hint), Modifier.padding(start = 4.dp))
                        }
                    }
                    if (question.others.isNotEmpty()) {
                        Text(
                            stringResource(if (inRegistration) Res.string.food_scope_others else Res.string.food_scope_others_profile),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        question.others.forEach { other ->
                            MtsCheckboxRow(
                                checked = other.tournamentId in picked,
                                onCheckedChange = { picked = if (it) picked + other.tournamentId else picked - other.tournamentId },
                                modifier = Modifier.fillMaxWidth().testTag("$FOOD_SCOPE_TOURNAMENT_TAG-${other.tournamentId}"),
                            ) {
                                Column {
                                    Text(other.tournamentName)
                                    Text(
                                        other.foodRestrictions.ifBlank { stringResource(Res.string.food_scope_none) },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    MtsDialogButtons {
                        FocusedButton(
                            onClick = { onConfirm(FoodScope(profile = toProfile ?: true, tournaments = question.others.map { it.tournamentId }.filter { it in picked })) },
                            enabled = ready,
                        ) { ButtonText(stringResource(Res.string.action_save)) }
                        FocusedTextButton(onClick = onDismiss) { ButtonText(stringResource(Res.string.action_cancel)) }
                    }
                }
            },
            confirmButton = {},
        )
    }
}

const val FOOD_SCOPE_TAG = "food-scope"
const val FOOD_SCOPE_ONLY_HERE_TAG = "food-scope-only-here"
const val FOOD_SCOPE_PROFILE_TAG = "food-scope-profile"
const val FOOD_SCOPE_TOURNAMENT_TAG = "food-scope-tournament"
