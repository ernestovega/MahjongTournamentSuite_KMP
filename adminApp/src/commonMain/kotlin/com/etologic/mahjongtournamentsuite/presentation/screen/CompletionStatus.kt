package com.etologic.mahjongtournamentsuite.presentation.screen

import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import org.jetbrains.compose.resources.StringResource
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.presentation.components.HintTooltip
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.completed
import mahjongtournamentsuite.adminapp.generated.resources.icon_status_closed_incomplete
import mahjongtournamentsuite.adminapp.generated.resources.icon_status_completed
import mahjongtournamentsuite.adminapp.generated.resources.icon_status_empty
import mahjongtournamentsuite.adminapp.generated.resources.icon_status_in_progress
import mahjongtournamentsuite.adminapp.generated.resources.icon_status_manual
import mahjongtournamentsuite.adminapp.generated.resources.status_closed_incomplete
import mahjongtournamentsuite.adminapp.generated.resources.status_empty
import mahjongtournamentsuite.adminapp.generated.resources.status_incomplete
import mahjongtournamentsuite.adminapp.generated.resources.status_partial
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal enum class CompletionStatus(
    val label: StringResource,
    val description: StringResource,
    val image: DrawableResource,
) {
    Empty(Res.string.status_empty, Res.string.status_empty, Res.drawable.icon_status_empty),
    InProgress(Res.string.status_incomplete, Res.string.status_incomplete, Res.drawable.icon_status_in_progress),
    Manual(Res.string.status_partial, Res.string.status_partial, Res.drawable.icon_status_manual),
    Completed(Res.string.completed, Res.string.completed, Res.drawable.icon_status_completed),

    /**
     * Closed but without complete results: an orange check, like a warning (Ernesto, 16-dic-2026: a check rather than a
     * padlock, and not the blue one of [Manual]). Only shown, never a status of the data: the green check stays for
     * complete results, and a closed table without them no longer looks like an empty one.
     */
    ClosedIncomplete(Res.string.status_closed_incomplete, Res.string.status_closed_incomplete, Res.drawable.icon_status_closed_incomplete),
}

/** The status to show for a table: an empty or incomplete table that is closed shows the orange check. */
internal fun CompletionStatus.shownFor(closed: Boolean): CompletionStatus = if (closed && (this == CompletionStatus.Empty || this == CompletionStatus.InProgress)) CompletionStatus.ClosedIncomplete else this

/** Status icon with a hover and click tooltip. An empty status shows no icon. */
@Composable
internal fun StatusIconWithTooltip(status: CompletionStatus) {
    if (status == CompletionStatus.Empty) return
    HintTooltip(stringResource(status.description)) {
        Image(
            painter = painterResource(status.image),
            contentDescription = stringResource(status.label),
            modifier = Modifier.size(StatusIconSize.withTextScale()),
        )
    }
}

/** Size of the status icon next to round and table numbers. */
private val StatusIconSize = 16.dp

internal fun tableCompletionStatus(table: TournamentTable): CompletionStatus = when (table.completionStatus) {
    "empty" -> CompletionStatus.Empty
    "incomplete" -> CompletionStatus.InProgress
    "partial" -> CompletionStatus.Manual
    "completed" -> CompletionStatus.Completed
    else -> CompletionStatus.Empty
}

internal fun firstTournamentTableToOpen(tables: List<TournamentTable>): TournamentTable? {
    val orderedTables = tables.sortedWith(compareBy(TournamentTable::roundId, TournamentTable::tableId))
    return orderedTables.firstOrNull { table ->
        tableCompletionStatus(table) in setOf(CompletionStatus.Empty, CompletionStatus.InProgress)
    } ?: orderedTables.firstOrNull()
}

/** A round is complete only when all its tables are. Any other data makes it incomplete. */
internal fun roundCompletionStatus(tables: List<TournamentTable>): CompletionStatus {
    if (tables.isEmpty()) return CompletionStatus.Empty
    val statuses = tables.map(::tableCompletionStatus)
    val finished = setOf(CompletionStatus.Manual, CompletionStatus.Completed)
    return when {
        statuses.all { it in finished } ->
            if (CompletionStatus.Manual in statuses) CompletionStatus.Manual else CompletionStatus.Completed
        // Every table closed, some without results: the orange check, not the hourglass of a round in play.
        tables.all { it.isCompleted } -> CompletionStatus.ClosedIncomplete
        statuses.any { it != CompletionStatus.Empty } -> CompletionStatus.InProgress
        else -> CompletionStatus.Empty
    }
}
