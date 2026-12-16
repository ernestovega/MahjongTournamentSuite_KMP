package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogPadding
import com.etologic.mahjongtournamentsuite.presentation.components.NoDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.dialog_done_title
import mahjongtournamentsuite.adminapp.generated.resources.ema_players_delete_partial_title
import mahjongtournamentsuite.adminapp.generated.resources.result_section_deactivated
import mahjongtournamentsuite.adminapp.generated.resources.result_section_deleted
import mahjongtournamentsuite.adminapp.generated.resources.result_section_not_deleted
import org.jetbrains.compose.resources.stringResource

/** One line in a [PlayerLinesCard]: a name (a player or an account) and the lines under it. */
internal class PlayerLine(val name: String, val details: List<String>)

/**
 * A soft card with the list of players or accounts, so the list reads apart from the text around it. The delete and
 * email result dialogs use it. The list never scrolls inside the card (Ernesto, 2026-12-14: no scroll inside a card):
 * it shows whole, and the dialog scrolls.
 */
@Composable
internal fun PlayerLinesCard(
    lines: List<PlayerLine>,
    detailColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    // The dialog is already surfaceContainerHigh: the lowest container and a thin border set the card apart in both themes.
    MtsCard(style = MtsCardStyle.Outlined) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            lines.forEach { line ->
                Column {
                    Text(line.name, style = MaterialTheme.typography.bodyMedium.emphasized())
                    line.details.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = detailColor) }
                }
            }
        }
    }
}

/**
 * A part of a result dialog: an icon, a short title and the count on one line, and the players under it in a
 * [PlayerLinesCard]. [color] tints the icon, the title and the count.
 */
@Composable
internal fun PlayerLinesSection(
    icon: ImageVector,
    title: String,
    lines: List<PlayerLine>,
    color: Color = MtsTheme.colors.link,
    detailColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp.withTextScale()))
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = color)
            Surface(shape = CircleShape, color = color.copy(alpha = 0.12f)) {
                Text(
                    lines.size.toString(),
                    Modifier.padding(horizontal = MtsTheme.spacing.md, vertical = MtsTheme.spacing.xxs),
                    style = MaterialTheme.typography.labelLarge,
                    color = color,
                )
            }
        }
        PlayerLinesCard(lines, detailColor = detailColor)
    }
}

/**
 * The result of a bulk delete of players or accounts: one section for each outcome that happened, with its title, its
 * count and its lines. [failed] lines carry why. The title says when some failed.
 */
@Composable
internal fun DeleteResultsDialog(
    trackingName: String,
    deleted: List<PlayerLine>,
    deactivated: List<PlayerLine>,
    failed: List<PlayerLine>,
    onDismiss: () -> Unit,
) {
    TrackedDialog(trackingName) {
        AlertDialog(
            textScrolls = true,
            modifier = Modifier.appFocusGroup(),
            onDismissRequest = onDismiss,
            // The cross of the title closes it, with no OK button (Ernesto, 2026-12-15).
            title = { ClosableDialogTitle(stringResource(if (failed.isEmpty()) Res.string.dialog_done_title else Res.string.ema_players_delete_partial_title), onClose = onDismiss) },
            text = {
                Column(Modifier.fillMaxWidth().padding(bottom = MtsDialogPadding), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (deleted.isNotEmpty()) {
                        PlayerLinesSection(Icons.Filled.Delete, stringResource(Res.string.result_section_deleted), deleted)
                    }
                    if (deactivated.isNotEmpty()) {
                        PlayerLinesSection(
                            Icons.Filled.Block,
                            stringResource(Res.string.result_section_deactivated),
                            deactivated,
                            // Grey, like a deactivated player in the list.
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (failed.isNotEmpty()) {
                        PlayerLinesSection(
                            Icons.Filled.ErrorOutline,
                            stringResource(Res.string.result_section_not_deleted),
                            failed,
                            color = MaterialTheme.colorScheme.error,
                            detailColor = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = NoDialogButtons,
        )
    }
}
