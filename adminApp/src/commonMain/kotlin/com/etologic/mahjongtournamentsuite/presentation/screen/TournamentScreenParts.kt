package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.etologic.mahjongtournamentsuite.domain.model.ControlMode
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.domain.model.map
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.round_control_auto
import mahjongtournamentsuite.adminapp.generated.resources.round_control_closed
import mahjongtournamentsuite.adminapp.generated.resources.round_control_open
import kotlin.time.Clock

internal sealed class RoundEditorAction {
    data object Back : RoundEditorAction()
    data class SelectRound(val roundId: Int) : RoundEditorAction()
    data class SelectTable(val tableId: Int) : RoundEditorAction()

    /** Opens the next table that needs data. It runs after the current table is saved. */
    data class NextTable(val fromTableId: Int) : RoundEditorAction()
    data object Players : RoundEditorAction()
    data object Rankings : RoundEditorAction()
    data object Statistics : RoundEditorAction()
    data object Timer : RoundEditorAction()
    data object Activity : RoundEditorAction()
    data object RoundControl : RoundEditorAction()
    data object Export : RoundEditorAction()
    data object TableQr : RoundEditorAction()
    data object TableQrControl : RoundEditorAction()
}

/**
 * The round that the Timer opens at: the round whose clock runs (or is paused), or else the round after the last round
 * that started or has hands. A round whose time is over counts as played, even when its tables are still open, so the
 * Timer is ready for the gong of the next round. A round with hands was played, even when its clock is missing (hands
 * entered in the editor without the Timer). After the last round it opens at the last round.
 */
internal fun Tournament.timerRound(
    roundsWithHands: Set<Int> = emptySet(),
    nowMs: Long = kotlin.time.Clock.System.now().toEpochMilliseconds(),
): Int {
    val running = roundClocks.runningRound(matchDurationMinutes, nowMs)
    if (running != null) return running
    val lastPlayed = (roundClocks.map { it.roundId } + roundsWithHands).maxOrNull() ?: 0
    return (lastPlayed + 1).coerceAtMost(numRounds).coerceAtLeast(1)
}

internal fun List<TournamentTable>.roundsWithHands(): Set<Int> = filter { it.hasProgress }.map { it.roundId }.toSet()

/** A save that waits for the user to confirm the hands with a valid result and Done off. */
internal data class HandsNotDoneSave(
    val action: RoundEditorAction?,
    val tableIds: List<Int>?,
    val hands: List<HandNotDone>,
)

/** The name of a mode of Round control, as its radio button says it. */
internal fun ControlMode.label() = when (this) {
    ControlMode.AUTO -> Res.string.round_control_auto
    ControlMode.OPEN -> Res.string.round_control_open
    ControlMode.CLOSED -> Res.string.round_control_closed
}
