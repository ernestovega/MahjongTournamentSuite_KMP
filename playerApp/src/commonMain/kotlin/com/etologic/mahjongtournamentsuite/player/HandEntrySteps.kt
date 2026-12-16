package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.PenaltyEntry
import com.etologic.mahjongtournamentsuite.presentation.components.FieldTitlesAbove
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCheckboxRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsOutlinedTextField
import com.etologic.mahjongtournamentsuite.presentation.components.SeatWind
import com.etologic.mahjongtournamentsuite.presentation.components.SelfDrawIcon
import com.etologic.mahjongtournamentsuite.presentation.components.chairOf
import com.etologic.mahjongtournamentsuite.presentation.components.label
import com.etologic.mahjongtournamentsuite.presentation.components.requestFocusOnOpen
import com.etologic.mahjongtournamentsuite.presentation.components.windOfChair
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.entry_numpad_clear
import mahjongtournamentsuite.playerapp.generated.resources.entry_numpad_delete
import mahjongtournamentsuite.playerapp.generated.resources.entry_penalized_player
import mahjongtournamentsuite.playerapp.generated.resources.entry_penalized_short
import mahjongtournamentsuite.playerapp.generated.resources.entry_points
import mahjongtournamentsuite.playerapp.generated.resources.entry_share_short
import mahjongtournamentsuite.playerapp.generated.resources.entry_shared_multiple
import mahjongtournamentsuite.playerapp.generated.resources.entry_updating_table
import org.jetbrains.compose.resources.stringResource

/** A penalty that the player is writing. The amount is a positive number. The app shows the minus sign. */
internal data class PenaltyDraft(val seat: Int? = null, val amount: String = "", val shared: Boolean = false) {
    fun toEntry() = PenaltyEntry(seat ?: -1, amount.toIntOrNull() ?: 0, shared)
}

/** The three things that a player can add to the table. */
internal enum class EntryMode { WIN, DRAW, PENALTY }

/** The steps of a win: one small dialog each. The review comes after the score. */
internal enum class WinStep { WINNER, LOSER, SCORE }

/**
 * The steps of a penalty, like the steps of a win: who is penalized, then the points and whether the others share them
 * (Ernesto, 2026-12-15). The check comes after the points.
 */
internal enum class PenaltyStep { PLAYER, POINTS }

/** The progress of a save. After the server accepted the data, the app waits for the new table data. */
@Composable
internal fun SavingRow(waitingForTable: Boolean, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
        Text(if (waitingForTable) stringResource(Res.string.entry_updating_table) else text)
    }
}

/** True where the score of a hand is typed on [ScoreNumpad]: the phone and tablet apps, not the web. */
val LocalNumpadEntry = staticCompositionLocalOf { false }

/** The longest score the numpad types. */
private const val NUMPAD_MAX_DIGITS = 4

/**
 * A numpad for the score of a hand: 1 to 9, then clear, 0 and delete. The keys answer at once, with no debounce,
 * so fast typing keeps every digit.
 */
@Composable
internal fun ScoreNumpad(value: String, maxDigits: Int = NUMPAD_MAX_DIGITS, onChange: (String) -> Unit) {
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", NUMPAD_CLEAR, "0", NUMPAD_DELETE)
    Column(Modifier.fillMaxWidth().testTag(SCORE_NUMPAD_TAG), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        keys.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    val isDigit = key.first().isDigit()
                    MtsCard(
                        onClick = {
                            onChange(
                                when (key) {
                                    NUMPAD_CLEAR -> ""
                                    NUMPAD_DELETE -> value.dropLast(1)
                                    // No leading zero, and no more digits than a score has.
                                    else -> if (value.length >= maxDigits || (value.isEmpty() && key == "0")) value else value + key
                                },
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        style = MtsCardStyle.Outlined,
                        containerColor = if (isDigit) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            when (key) {
                                NUMPAD_DELETE -> Icon(
                                    Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = stringResource(Res.string.entry_numpad_delete),
                                    Modifier.size(24.dp),
                                )
                                NUMPAD_CLEAR -> Text(stringResource(Res.string.entry_numpad_clear), style = MaterialTheme.typography.titleMedium.inTextFont().emphasized())
                                else -> Text(key, style = MaterialTheme.typography.headlineSmall.inTextFont().emphasized().holdingTitle())
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val NUMPAD_CLEAR = "C"

private const val NUMPAD_DELETE = "DEL"

/** The tag of the numpad of the score, for the tests. */
const val SCORE_NUMPAD_TAG = "score-numpad"

/** The number of the hand in the title of the dialogs, without the wind: "#5". */
@Composable
internal fun HandNumberLabel(handId: Int) {
    // In the text font, like every number of the table and its dialogs (Ernesto, 2026-11-25).
    // The number never breaks: "#1 / 2" read as two numbers. The title beside it wraps instead.
    Text("#$handId", color = MaterialTheme.colorScheme.onSurfaceVariant, style = LocalTextStyle.current.inTextFont().holdingTitle(), softWrap = false, maxLines = 1)
}

/** The tag of each player to choose in the dialogs of a hand, for the tests. */
const val PLAYER_CHOICE_TAG = "player-choice"

/** The test tag of the notice that a hand or a penalty was saved. */
const val SAVED_NOTICE_TAG = "saved-notice"

/** How long the "saved" notice stays: long enough to read it calmly. */
internal const val SAVED_NOTICE_MILLIS = 3_000L

/** The question of a step of a win. */
@Composable
internal fun StepQuestion(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium.inTextFont().emphasized())
}

/** What the steps before chose, in the boxes of the review of the hand: who wins, and on the score step who pays. */
@Composable
internal fun WinSoFar(view: PlayerTournamentView, winner: Int?, loser: Int? = null, selfDraw: Boolean = false) {
    WinnerPayerBoxes(view, winner, loser, selfDraw, score = null)
}

/**
 * Self-draw, above the players who could have discarded, in the same card as a player: the mushroom cloud and the word
 * take the place of the wind, the flag and the name (Ernesto, 2026-11-25).
 */
@Composable
internal fun SelfDrawButton(label: String, onClick: () -> Unit) {
    ChoiceButton(label, color = MtsTheme.colors.selfPick, icon = { SelfDrawIcon(28.dp) }, onClick = onClick)
}

/** The wind of [slot] in hand [handNumber]. [seats] are the slots in the order east, south, west, north of hand 1. */
internal fun currentWindOf(seats: List<Int?>, slot: Int, handNumber: Int): SeatWind? {
    val index = seats.indexOf(slot).takeIf { it >= 0 } ?: return null
    return windOfChair(chairOf(index, handNumber), handNumber)
}

/** The players of the table in the order of their winds in hand [handNumber]: East first. */
internal fun byWind(seats: List<Int?>, handNumber: Int): List<Int> = seats.filterNotNull().sortedBy { currentWindOf(seats, it, handNumber)?.ordinal ?: 0 }

/** The players to choose from, one per row: the common [PlayerChoiceButton] with the whole name. */
@Composable
internal fun PlayerChoices(
    slots: List<Int>,
    selected: Int?,
    view: PlayerTournamentView,
    /** The seats of the table in the order east, south, west, north of hand 1. With them, each choice shows its wind. */
    seats: List<Int?>? = null,
    /** The hand in play, for the wind of each player now. */
    handNumber: Int = 1,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        slots.forEach { slot ->
            PlayerChoiceButton(
                slot = slot,
                name = view.nameOf(slot),
                country = view.players[slot]?.country,
                selected = slot == selected,
                modifier = Modifier.testTag(PLAYER_CHOICE_TAG),
                wind = seats?.let { currentWindOf(it, slot, handNumber) },
            ) { onSelect(slot) }
        }
    }
}

/** The first step of a penalty: who is penalized. A tap on a player goes on to the points. */
@Composable
internal fun PenaltyPlayerStep(
    draft: PenaltyDraft,
    seats: List<Int?>,
    view: PlayerTournamentView,
    onSeat: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StepQuestion(stringResource(Res.string.entry_penalized_player))
        // One player per row, so the flag and the number leave the whole name visible.
        PlayerChoices(seats.filterNotNull(), draft.seat?.let { seats.getOrNull(it) }, view) { slot -> onSeat(seats.indexOf(slot)) }
    }
}

/**
 * The second step of a penalty: the red box of the penalized player, the points and whether the other three share them.
 * The amount is positive and the app shows the minus sign. A shared penalty gives a third of the amount to each of the
 * other players. On a phone or a tablet app the numpad types the points, as the score of a win; elsewhere the field
 * takes the focus as the step opens (Ernesto, 2026-12-15).
 */
@Composable
internal fun PenaltyPointsStep(
    draft: PenaltyDraft,
    seats: List<Int?>,
    view: PlayerTournamentView,
    onChange: (PenaltyDraft) -> Unit,
) {
    val amount = draft.amount.toIntOrNull()
    val notSplittable = draft.shared && amount != null && amount % 3 != 0
    val numpad = LocalNumpadEntry.current
    val pointsFocus = rememberOpenFocus(enabled = !numpad)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        draft.seat?.let { seats.getOrNull(it) }?.let { slot ->
            ReviewSideBox(Modifier.fillMaxWidth().height(IntrinsicSize.Min), color = MaterialTheme.colorScheme.error, word = stringResource(Res.string.entry_penalized_short)) {
                SmallFlagAndNumber(view.players[slot]?.country, slot, large = true)
                ReviewSideName(view.nameOf(slot))
            }
        }
        FieldTitlesAbove {
            MtsOutlinedTextField(
                value = draft.amount,
                onValueChange = { onChange(draft.copy(amount = it.filter(Char::isDigit).take(PENALTY_MAX_DIGITS))) },
                title = stringResource(Res.string.entry_points),
                // The minus goes with the number, in the middle of the field.
                visualTransformation = MinusPrefix,
                singleLine = true,
                readOnly = numpad,
                isError = notSplittable,
                // Only the error goes under the field, no explanation (Ernesto, 2026-11-25).
                supportingText = if (notSplittable) {
                    { Text(stringResource(Res.string.entry_shared_multiple)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                // A short field in the middle, and the box on the right with its short label (Ernesto, 2026-11-25).
                textStyle = MaterialTheme.typography.headlineSmall.inTextFont().copy(textAlign = TextAlign.Center).emphasized().holdingTitle(),
                modifier = Modifier.width(ScoreFieldWidth).align(Alignment.CenterHorizontally),
                fieldModifier = if (numpad) Modifier.focusProperties { canFocus = false } else Modifier.focusRequester(pointsFocus),
            )
        }
        // The short line goes in the middle, under the field (Ernesto, 2026-11-25).
        CheckRow(
            stringResource(Res.string.entry_share_short),
            draft.shared,
            boxLast = true,
            modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = ChoiceMinHeight),
            fillWidth = false,
        ) { onChange(draft.copy(shared = it)) }
        if (numpad) ScoreNumpad(draft.amount, maxDigits = PENALTY_MAX_DIGITS) { onChange(draft.copy(amount = it)) }
    }
}

/** The longest penalty: three digits. */
private const val PENALTY_MAX_DIGITS = 3

/**
 * A focus requester that the field of the points of a step takes as the step opens, so the keyboard comes up at once.
 * Off where the numpad types the points: there the field never takes the focus.
 */
@Composable
internal fun rememberOpenFocus(enabled: Boolean): FocusRequester {
    val requester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        requester.requestFocusOnOpen()
        keyboard?.show()
    }
    return requester
}

@Composable
internal fun CheckRow(
    label: String,
    checked: Boolean,
    icon: (@Composable () -> Unit)? = null,
    boxLast: Boolean = false,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = true,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    MtsCheckboxRow(
        checked = checked,
        onCheckedChange = onChange,
        enabled = enabled,
        modifier = if (fillWidth) modifier.fillMaxWidth() else modifier,
        gap = MtsTheme.spacing.none,
        contentPadding = if (boxLast) PaddingValues(start = MtsTheme.spacing.md) else PaddingValues(),
        boxLast = boxLast,
        // No gray background on the line after a tap, only the box changes (Ernesto, 2026-11-25).
        indication = null,
    ) {
        // With the box at the end, the icon, the text and the box go together on the right (Ernesto, 2026-11-25).
        // Without the whole width the text still gives way, so a big text wraps it and never pushes the box out.
        Column(Modifier.weight(1f, fill = fillWidth), horizontalAlignment = if (boxLast) Alignment.End else Alignment.Start) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                if (boxLast) icon?.invoke()
                Text(label, Modifier.weight(1f, fill = false))
                if (!boxLast) icon?.invoke()
            }
        }
    }
}
