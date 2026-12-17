package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.etologic.mahjongtournamentsuite.domain.model.seatPoints
import com.etologic.mahjongtournamentsuite.domain.model.seatScores
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFabClearance
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.ResultsSummaryCard
import com.etologic.mahjongtournamentsuite.presentation.components.ResultsSummaryMaxWidth
import com.etologic.mahjongtournamentsuite.presentation.components.ResultsSummaryMinWidth
import com.etologic.mahjongtournamentsuite.presentation.components.ResultsSummaryRow
import com.etologic.mahjongtournamentsuite.presentation.components.ScrollableColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.SeatWind
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.horizontalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.roomForText
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import kotlinx.coroutines.launch
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.summary_my_results
import mahjongtournamentsuite.playerapp.generated.resources.summary_share
import mahjongtournamentsuite.playerapp.generated.resources.summary_share_error
import mahjongtournamentsuite.playerapp.generated.resources.summary_share_mine
import mahjongtournamentsuite.playerapp.generated.resources.summary_share_results
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedExtendedFloatingActionButton as ExtendedFloatingActionButton

/** The test tag of the summary of a player, the part that becomes the shared image. */
internal const val RESULTS_SUMMARY_TAG = "results-summary"

/** The space around the card in the shared image, so the image has the background of the app around the card. */
private val ImageMargin = 8.dp

/**
 * One row for each table of the player in [slotId], by round. The totals and the place come from the ranking after
 * the round, as the Ranking tab counts them. A table that is not finished yet has only its round, table and seat.
 */
internal fun PlayerTournamentView.summaryRows(slotId: Int): List<ResultsSummaryRow> {
    val tables = tables.filter { slotId in it.playerSlots() }.sortedBy { it.roundId }
    if (tables.isEmpty()) return emptyList()
    val rankings = rankingsByRound()
    return tables.map { table ->
        val seat = table.seatIds().indexOf(slotId).takeIf { table.seatsAssigned && it >= 0 }
        val finished = table.isComplete && seat != null
        val after = if (finished) rankings[table.roundId]?.players?.firstOrNull { it.playerId == slotId } else null
        ResultsSummaryRow(
            round = table.roundId,
            table = table.tableId,
            wind = seat?.let { SeatWind.entries[it] },
            points = if (finished) table.table.seatPoints[seat].trim().replace(',', '.').toDoubleOrNull() else null,
            score = if (finished) table.table.seatScores[seat].trim().toIntOrNull() else null,
            totalPoints = after?.points,
            totalScore = after?.score,
            place = after?.position,
        )
    }
}

/** Whether the player in [slotId] has a hand or a finished table to show in the summary of the results. */
internal fun PlayerTournamentView.hasResultsOf(slotId: Int): Boolean = tables.any { slotId in it.playerSlots() && (it.doneHands > 0 || it.isComplete) }

/** The test tags of the floating button that shares the results and of its dialog. */
internal const val SHARE_RESULTS_FAB_TAG = "share-results-fab"
internal const val RESULTS_SHARE_DIALOG_TAG = "results-share-dialog"

/**
 * The floating button "Share my results" (or "Share results" on the page of another player). It opens a preview of all
 * the rounds of the player in one table, as the image that is shared, with its Share button. The table is no longer in
 * the middle of the statistics (Ernesto, 15-dic-2026). It goes above "Go to my table" when that button shows.
 */
@Composable
internal fun ShareResultsFab(view: PlayerTournamentView, slotId: Int, emaId: String?, modifier: Modifier = Modifier) {
    var open by rememberSaveable(slotId) { mutableStateOf(false) }
    val label = stringResource(if (slotId == view.mySlotId) Res.string.summary_share_mine else Res.string.summary_share_results)
    ExtendedFloatingActionButton(
        onClick = { open = true },
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = LocalFabClearance.current)
            .padding(MtsTheme.spacing.lg)
            .testTag(SHARE_RESULTS_FAB_TAG),
        // The accent of the brand, as every floating button of the apps.
        containerColor = MaterialTheme.colorScheme.tertiary,
        contentColor = MaterialTheme.colorScheme.onTertiary,
    ) {
        Icon(Icons.Default.Share, contentDescription = null, Modifier.size(24.dp.withTextScale()))
        Spacer(Modifier.width(MtsTheme.spacing.sm))
        ButtonText(label)
    }
    if (open) ResultsShareDialog(view, slotId, emaId, title = label, onDismiss = { open = false })
}

/**
 * Leaves room under the content for [ShareResultsFab], over the room that "Go to my table" already takes, when
 * [withFab] is true.
 */
@Composable
internal fun ShareResultsFabClearance(withFab: Boolean, content: @Composable () -> Unit) {
    val outer = LocalFabClearance.current
    CompositionLocalProvider(LocalFabClearance provides if (withFab) outer + FabClearance else outer, content = content)
}

/**
 * A preview of all the rounds of the player in one table, as [ResultsSummaryCard] draws it, with a Share button under
 * it. The image has the card and its margin. On a narrow phone the card keeps its smallest width and scrolls sideways;
 * the image still has all of it.
 */
@Composable
private fun ResultsShareDialog(view: PlayerTournamentView, slotId: Int, emaId: String?, title: String, onDismiss: () -> Unit) {
    val rows = remember(view, slotId) { view.summaryRows(slotId) }
    // What the card draws, kept so the Share button turns it into an image.
    val layer = rememberGraphicsLayer()
    var shareError by remember { mutableStateOf(false) }
    if (shareError) AppErrorDialog(UiText.of(Res.string.summary_share_error), onDismiss = { shareError = false })
    val shareTitle = stringResource(Res.string.summary_share)
    val share = rememberShareLayer(
        layer = layer,
        fileName = summaryFileName(view.tournament.name, view.nameOf(slotId)),
        title = shareTitle,
        event = TelemetryEvent.RESULTS_SHARED,
        onError = { shareError = true },
    )
    val scroll = rememberScrollState()
    TrackedDialog("ResultsShare") {
        AlertDialog(
            // A custom width: the dialog is a preview of the image, which needs room for its eight columns. A phone keeps
            // 8 dp on each side, so the card fits whole at its smallest width; with big letters it scrolls sideways.
            modifier = Modifier.appFocusGroup().padding(horizontal = 8.dp, vertical = 16.dp).widthIn(max = ResultsSummaryMaxWidth.roomForText() + 72.dp)
                .fillMaxWidth().testTag(RESULTS_SHARE_DIALOG_TAG),
            properties = DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = onDismiss,
            // The cross of the title closes it, with no Close button (Ernesto, 2026-12-15).
            title = { ClosableDialogTitle(title, onClose = onDismiss) },
            text = {
                ScrollableColumnWithScrollbar(scroll, Modifier.fillMaxWidth(), inDialog = true) {
                    ShareableResultsSummary(view, slotId, emaId, layer, rows)
                    MtsDialogScrollButtons {
                        FocusedButton(onClick = share, modifier = Modifier.testTag(SHARE_RESULTS_TAG)) {
                            Icon(Icons.Default.Share, contentDescription = null, Modifier.size(18.dp.withTextScale()))
                            Spacer(Modifier.width(MtsTheme.spacing.sm))
                            ButtonText(shareTitle)
                        }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

/** Where the shared image says that the apps are: the page of the downloads. */
internal const val SHARED_IMAGE_LINK = "mts.mahjongmadrid.com/download"

/**
 * [ResultsSummaryCard] of the player in [slotId], with the margin of the shared image around it, recorded in [layer]
 * so a Share button turns it into the image. On a narrow phone the card keeps its smallest width and scrolls sideways;
 * the image still has all of it.
 *
 * As a [preview] the card on screen is the image. Otherwise (the Me tab) the card on screen has a Share button in its
 * header while there are results to share ([onShare]), the marked row of [selectedRound], rows that open their table
 * ([onRowClick]) and [bottom]; the image is a copy of it that never shows, with no marked row and with the name of the apps and the page
 * of the downloads at the bottom (Ernesto, 17-dic-2026).
 */
@Composable
internal fun ShareableResultsSummary(
    view: PlayerTournamentView,
    slotId: Int,
    emaId: String?,
    layer: GraphicsLayer,
    rows: List<ResultsSummaryRow> = remember(view, slotId) { view.summaryRows(slotId) },
    modifier: Modifier = Modifier,
    selectedRound: Int? = null,
    onRowClick: ((ResultsSummaryRow) -> Unit)? = null,
    /** Shares the image: a Share button in the corner of the header, outside the image. */
    onShare: (() -> Unit)? = null,
    /** At the bottom of the card on screen, never in the image. */
    bottom: (@Composable () -> Unit)? = null,
    /**
     * The card on screen is the image itself. Me is never a preview, also before the first hand, when there is nothing
     * to share yet: its rows still open their tables (17-dic-2026, the first table of a tournament could not open).
     */
    preview: Boolean = onShare == null && onRowClick == null,
) {
    val background = MaterialTheme.colorScheme.background
    val shareRoom = 48.dp.withTextScale()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // The smallest width grows with the letters, so big letters scroll sideways instead of cutting the numbers.
        val cardWidth = (maxWidth - ImageMargin * 2)
            .coerceIn(ResultsSummaryMinWidth.roomForText(), ResultsSummaryMaxWidth.roomForText())

        @Composable
        fun SummaryCard(onScreen: Boolean) = ResultsSummaryCard(
            tournament = view.tournament.name,
            player = view.nameOf(slotId),
            country = view.players[slotId]?.country.orEmpty(),
            emaId = emaId,
            rows = rows,
            modifier = Modifier.width(cardWidth),
            headerEndSpace = if (onScreen) shareRoom else 0.dp,
            playerCount = view.players.size,
            selectedRound = if (onScreen) selectedRound else null,
            onRowClick = if (onScreen) onRowClick else null,
            brandLink = if (onScreen) null else SHARED_IMAGE_LINK,
            bottom = if (onScreen) bottom else null,
            title = if (onScreen) stringResource(Res.string.summary_my_results) else null,
        )

        // The image: recorded in the layer. As a preview it shows; behind a Share button it is laid out with no room
        // and never drawn, with no semantics.
        val recorded = Modifier
            .drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                if (preview) drawLayer(layer)
            }
            .background(background)
            .padding(ImageMargin)
        Box(Modifier.fillMaxWidth().horizontalScrollWithIndicators(), contentAlignment = Alignment.TopCenter) {
            if (preview) {
                Box(recorded.testTag(RESULTS_SUMMARY_TAG)) { SummaryCard(onScreen = false) }
            } else {
                Box(
                    Modifier.clearAndSetSemantics { hideFromAccessibility() }.layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity))
                        layout(0, 0) { placeable.place(0, 0) }
                    },
                ) {
                    Box(recorded) { SummaryCard(onScreen = false) }
                }
                Box(Modifier.testTag(RESULTS_SUMMARY_TAG).padding(ImageMargin)) {
                    SummaryCard(onScreen = true)
                    if (onShare != null) {
                        // Over the corner of the header (Ernesto, 17-dic-2026: in place of a floating button).
                        FocusedIconButton(
                            onClick = onShare,
                            modifier = Modifier.align(Alignment.TopEnd).padding(top = MtsTheme.spacing.xs, end = MtsTheme.spacing.xs),
                            buttonModifier = Modifier.testTag(SHARE_SUMMARY_TAG),
                        ) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = stringResource(Res.string.summary_share),
                                Modifier.size(24.dp.withTextScale()),
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The test tag of the Share button of the summary in the Me tab. */
internal const val SHARE_SUMMARY_TAG = "share-summary"

/**
 * Shares what [layer] recorded, the summary of the results of the player in [slotId], as an image, with no preview
 * dialog: the summary is already on screen (Me, Ernesto 17-dic-2026). Shows an error dialog when it cannot.
 */
@Composable
internal fun rememberSummaryShare(view: PlayerTournamentView, slotId: Int, layer: GraphicsLayer): () -> Unit {
    var shareError by remember { mutableStateOf(false) }
    if (shareError) AppErrorDialog(UiText.of(Res.string.summary_share_error), onDismiss = { shareError = false })
    return rememberShareLayer(
        layer = layer,
        fileName = summaryFileName(view.tournament.name, view.nameOf(slotId)),
        title = stringResource(Res.string.summary_share),
        event = TelemetryEvent.RESULTS_SHARED,
        onError = { shareError = true },
    )
}

/**
 * Turns what [layer] recorded into a PNG and shares it with [rememberShareImage], counting [event] in the analytics.
 * The returned function does it; [onError] runs when the image cannot be made or shared.
 */
@Composable
internal fun rememberShareLayer(
    layer: GraphicsLayer,
    fileName: String,
    title: String,
    event: String,
    onError: () -> Unit,
    params: Map<String, Any> = emptyMap(),
): () -> Unit {
    val scope = rememberCoroutineScope()
    val telemetry = LocalTelemetry.current
    val share = rememberShareImage(onError)
    return {
        scope.launch {
            val png = runCatching { layer.toImageBitmap().encodePng() }.getOrNull()
            if (png == null) {
                onError()
                return@launch
            }
            telemetry.event(event, params)
            share(fileName, png, title)
        }
    }
}

/** The test tag of the Share button of the dialog of the results. */
internal const val SHARE_RESULTS_TAG = "share-results"

/** A file name for the image, from the names of the tournament and of the player, with only safe characters. */
internal fun summaryFileName(tournament: String, player: String): String {
    val safe = "$tournament $player".map { if (it.isLetterOrDigit()) it else '-' }.joinToString("")
        .replace(Regex("-+"), "-").trim('-').take(80)
    return "${safe.ifEmpty { "results" }}.png"
}

/** The image as the bytes of a PNG file. */
internal expect fun ImageBitmap.encodePng(): ByteArray

/**
 * Shares a PNG image with the tools of the platform. The returned function takes the file name, the bytes and the
 * title of the share sheet. [onError] runs when the platform cannot share or save it.
 */
@Composable
internal expect fun rememberShareImage(onError: () -> Unit): (fileName: String, png: ByteArray, title: String) -> Unit
