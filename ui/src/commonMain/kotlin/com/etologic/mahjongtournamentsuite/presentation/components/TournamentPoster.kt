package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog

/** The test tag of the dialog that shows the poster of a tournament whole. */
const val TOURNAMENT_POSTER_VIEWER_TAG = "tournament-poster-viewer"

/**
 * The poster of a tournament (Ernesto, 22-dic-2026): the image that the organizer uploads in the settings of the
 * tournament. [url] can be an address or the `data:` URL of an image that the form has not saved yet.
 */
@Composable
fun TournamentPosterImage(
    url: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Fit,
) {
    AsyncImage(
        model = url,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier.clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

/**
 * The poster whole, as large as the window lets it be, with [title] and the cross that closes it, as every dialog
 * (Ernesto, 2026-12-15).
 */
@Composable
fun TournamentPosterViewer(url: String, title: String, onDismiss: () -> Unit) {
    TrackedDialog("TournamentPoster") {
        AlertDialog(
            onDismissRequest = onDismiss,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp).widthIn(max = 900.dp).fillMaxWidth()
                .testTag(TOURNAMENT_POSTER_VIEWER_TAG),
            properties = DialogProperties(usePlatformDefaultWidth = false),
            title = { ClosableDialogTitle(title, onClose = onDismiss) },
            text = {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TournamentPosterImage(
                        url,
                        Modifier.fillMaxWidth().heightIn(max = 1200.dp),
                        contentDescription = title,
                    )
                }
            },
            confirmButton = NoDialogButtons,
        )
    }
}
