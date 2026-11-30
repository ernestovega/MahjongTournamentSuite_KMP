package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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

/** How long the preview waits after the last change before it asks the server, so typing does not ask on every key. */
const val ID_CARD_PREVIEW_DELAY_MILLIS = 800L

/** Width over height of the preview: a card is 242.88 × 153 pt, and the back goes under the front with a gap of 8 pt. */
private const val PREVIEW_ASPECT_RATIO = 242.88f / (153f * 2 + 8f)

/**
 * The ID card of the tournament as it will be printed: the front over the back, made by the server from the same PDF.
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
        Box(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .aspectRatio(PREVIEW_ASPECT_RATIO)
                .testTag("idCardPreview"),
            contentAlignment = Alignment.Center,
        ) {
            image?.let {
                Image(
                    bitmap = it,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.matchParentSize().alpha(if (isGenerating) 0.4f else 1f).testTag("idCardPreviewImage"),
                )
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

private fun Modifier.matchParentSize(): Modifier = fillMaxWidth().aspectRatio(PREVIEW_ASPECT_RATIO)
