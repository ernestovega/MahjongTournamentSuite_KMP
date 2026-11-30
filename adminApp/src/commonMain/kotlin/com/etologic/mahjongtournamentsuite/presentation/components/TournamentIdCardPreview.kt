package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.IdCardProofRequest
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRoundSchedule
import com.etologic.mahjongtournamentsuite.presentation.presenter.IdCardProofPresenter
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlinx.coroutines.delay
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.id_card_preview
import mahjongtournamentsuite.adminapp.generated.resources.id_card_preview_failed
import mahjongtournamentsuite.adminapp.generated.resources.id_card_preview_generating
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.math.roundToInt

/** How long the preview waits after the last change before it asks the server, so typing does not ask on every key. */
const val ID_CARD_PREVIEW_DELAY_MILLIS = 800L

/**
 * The ID card of the tournament as it will be printed, made by the server from the same PDF: the front over the back,
 * or the back to the right of the front on a wide screen.
 * It is made again [ID_CARD_PREVIEW_DELAY_MILLIS] after the last change of what it shows. While it is being made, the
 * last image stays, faded, with a progress indicator over it.
 */
@OptIn(ExperimentalResourceApi::class)
@Composable
fun TournamentIdCardPreview(
    shortName: String,
    primaryColor: String,
    year: String,
    associationLogoUrl: String?,
    roundSchedules: List<TournamentRoundSchedule> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val presenter = koinInject<IdCardProofPresenter>()
    val request = IdCardProofRequest(
        shortName = shortName.trim(),
        year = year,
        primaryColor = primaryColor,
        associationLogoContentType = null,
        associationLogoBytes = null,
        associationLogoUrl = associationLogoUrl,
        roundSchedules = roundSchedules,
    )
    var image by remember { mutableStateOf<ImageBitmap?>(null) }
    var isGenerating by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }

    // A new request cancels the one that was waiting or running, so only the last change reaches the server.
    LaunchedEffect(request) {
        isGenerating = true
        delay(ID_CARD_PREVIEW_DELAY_MILLIS)
        val bitmap = when (val result = presenter.generate(request)) {
            is AppResult.Success -> runCatching { result.value.decodeToImageBitmap() }.getOrNull()
            is AppResult.Failure -> null
        }
        if (bitmap != null) image = bitmap
        failed = bitmap == null
        isGenerating = false
    }

    val title = stringResource(Res.string.id_card_preview)
    val generating = stringResource(Res.string.id_card_preview_generating)
    Column(modifier) {
        FieldTitle(title)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // On a wide screen the back goes to the right of the front, where there is room (Ernesto, 30-nov).
            val sideBySide = maxWidth >= SIDE_BY_SIDE_MIN_WIDTH
            Box(
                modifier = Modifier
                    .widthIn(max = if (sideBySide) CARD_PREVIEW_WIDTH * 2 + CARD_GAP else CARD_PREVIEW_WIDTH)
                    .fillMaxWidth()
                    .aspectRatio(if (sideBySide) SIDE_BY_SIDE_ASPECT_RATIO else STACKED_ASPECT_RATIO)
                    .testTag("idCardPreview"),
                contentAlignment = Alignment.Center,
            ) {
                image?.let { bitmap ->
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(if (isGenerating) 0.4f else 1f)
                            .semantics { contentDescription = title }
                            .testTag("idCardPreviewImage"),
                    ) { drawCards(bitmap, sideBySide) }
                }
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(32.dp).semantics { contentDescription = generating },
                        strokeWidth = 3.dp,
                    )
                } else if (failed && image == null) {
                    Text(
                        stringResource(Res.string.id_card_preview_failed),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(MtsTheme.spacing.lg),
                    )
                }
            }
        }
        if (failed && image != null && !isGenerating) {
            Text(
                stringResource(Res.string.id_card_preview_failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = MtsTheme.spacing.xs),
            )
        }
    }
}

/** Width over height of a card: 242.88 × 153 pt. */
private const val CARD_RATIO = 242.88f / 153f

/** The widest a card is drawn, and the gap between the front and the back. */
private val CARD_PREVIEW_WIDTH = 360.dp
private val CARD_GAP = 12.dp

/** From this width of the form the back goes beside the front: two cards of at least 280 dp and the gap. */
private val SIDE_BY_SIDE_MIN_WIDTH = 572.dp

private const val GAP_OVER_CARD_WIDTH = 12f / 360f
private const val STACKED_ASPECT_RATIO = 1f / (2f / CARD_RATIO + GAP_OVER_CARD_WIDTH)
private const val SIDE_BY_SIDE_ASPECT_RATIO = (2f + GAP_OVER_CARD_WIDTH) * CARD_RATIO / 1f

/**
 * Draws the image of the server, the front over the back (with a gap between them), as two cards: one under the
 * other, or side by side when [sideBySide]. An image with only the front draws only the front.
 */
private fun DrawScope.drawCards(bitmap: ImageBitmap, sideBySide: Boolean) {
    val sourceHeight = (bitmap.width / CARD_RATIO).roundToInt().coerceAtMost(bitmap.height)
    val sourceSize = IntSize(bitmap.width, sourceHeight)
    val hasBack = bitmap.height >= sourceHeight * 2
    val cardWidth = if (sideBySide) size.width / (2f + GAP_OVER_CARD_WIDTH) else size.width
    val cardHeight = cardWidth / CARD_RATIO
    val gap = cardWidth * GAP_OVER_CARD_WIDTH
    val cardSize = IntSize(cardWidth.roundToInt(), cardHeight.roundToInt())
    drawImage(bitmap, srcOffset = IntOffset.Zero, srcSize = sourceSize, dstOffset = IntOffset.Zero, dstSize = cardSize)
    if (hasBack) {
        val backOffset = if (sideBySide) IntOffset((cardWidth + gap).roundToInt(), 0) else IntOffset(0, (cardHeight + gap).roundToInt())
        drawImage(
            bitmap,
            srcOffset = IntOffset(0, bitmap.height - sourceHeight),
            srcSize = sourceSize,
            dstOffset = backOffset,
            dstSize = cardSize,
        )
    }
}
