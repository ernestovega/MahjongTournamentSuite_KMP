package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.presentation.platform.SelectedImage
import com.etologic.mahjongtournamentsuite.presentation.platform.rememberImagePicker
import com.etologic.mahjongtournamentsuite.presentation.presenter.TournamentsPresenter
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.error_star_prefix
import mahjongtournamentsuite.adminapp.generated.resources.form_section_poster
import mahjongtournamentsuite.adminapp.generated.resources.poster_change
import mahjongtournamentsuite.adminapp.generated.resources.poster_choose
import mahjongtournamentsuite.adminapp.generated.resources.poster_hint
import mahjongtournamentsuite.adminapp.generated.resources.poster_must_be_4mb
import mahjongtournamentsuite.adminapp.generated.resources.poster_must_be_jpeg_png
import mahjongtournamentsuite.adminapp.generated.resources.remove
import org.jetbrains.compose.resources.stringResource

/** The section of the poster in the forms of a tournament. */
const val SECTION_POSTER = "poster"

/** The test tag of the poster that the form shows. */
const val TOURNAMENT_FORM_POSTER_TAG = "tournament-form-poster"

/** The test tag of the button that chooses the poster. */
const val TOURNAMENT_FORM_POSTER_CHOOSE_TAG = "tournament-form-poster-choose"

/** The test tag of the button that takes the poster away. */
const val TOURNAMENT_FORM_POSTER_REMOVE_TAG = "tournament-form-poster-remove"

/** The largest poster that the server takes. */
internal const val MAX_POSTER_BYTES = 4 * 1024 * 1024

/**
 * The poster that a tournament form shows and saves (Ernesto, 22-dic-2026): the one the tournament has ([savedUrl]), a
 * new one that the organizer chose, or none once it is removed.
 */
@Stable
class TournamentPosterState(private val savedUrl: String?) {
    var picked by mutableStateOf<SelectedImage?>(null)
    var removed by mutableStateOf(false)

    /** What the form shows: the new image, else the saved one unless it is removed. */
    val shownUrl: String? get() = picked?.dataUrl ?: savedUrl?.takeUnless { removed }

    /** What changed, for the snapshot of the form. */
    val change: Any? get() = picked?.fileName to removed

    /** Saves the new poster or takes the old one away; nothing when nothing changed. */
    suspend fun save(presenter: TournamentsPresenter, tournamentId: String): AppResult<Unit> {
        val image = picked
        return when {
            image != null -> when (val result = presenter.setTournamentPoster(tournamentId, image.contentType, image.bytes)) {
                is AppResult.Success -> AppResult.Success(Unit)
                is AppResult.Failure -> result
            }
            removed && savedUrl != null -> presenter.removeTournamentPoster(tournamentId)
            else -> AppResult.Success(Unit)
        }
    }
}

@Composable
fun rememberTournamentPosterState(key: Any?, savedUrl: String?): TournamentPosterState = remember(key) { TournamentPosterState(savedUrl) }

/** The section of the poster: the image, Choose / Change and Remove. A wrong file shows in [onError]. */
@Composable
fun TournamentPosterSection(state: TournamentPosterState, enabled: Boolean, onError: (UiText) -> Unit): TournamentFormSection = TournamentFormSection(
    key = SECTION_POSTER,
    title = stringResource(Res.string.form_section_poster),
    icon = Icons.Default.Image,
    info = stringResource(Res.string.poster_hint),
) { PosterFields(state, enabled, onError) }

@Composable
private fun PosterFields(state: TournamentPosterState, enabled: Boolean, onError: (UiText) -> Unit) {
    val picker = rememberImagePicker(
        onImageSelected = { image ->
            when {
                image.contentType !in setOf("image/jpeg", "image/png") -> onError(UiText.of(Res.string.error_star_prefix, UiText.of(Res.string.poster_must_be_jpeg_png)))
                image.bytes.size > MAX_POSTER_BYTES -> onError(UiText.of(Res.string.error_star_prefix, UiText.of(Res.string.poster_must_be_4mb)))
                else -> {
                    state.picked = image
                    state.removed = false
                }
            }
        },
        onError = { message -> onError(UiText.of(Res.string.error_star_prefix, message)) },
    )
    val url = state.shownUrl
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
        if (url != null) {
            TournamentPosterImage(url, Modifier.widthIn(max = 320.dp).heightIn(max = 420.dp).testTag(TOURNAMENT_FORM_POSTER_TAG))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            FocusedOutlinedButton(onClick = picker::launch, enabled = enabled, modifier = Modifier.testTag(TOURNAMENT_FORM_POSTER_CHOOSE_TAG)) {
                ButtonText(stringResource(if (url == null) Res.string.poster_choose else Res.string.poster_change))
            }
            if (url != null) {
                FocusedTextButton(
                    onClick = {
                        state.picked = null
                        state.removed = true
                    },
                    enabled = enabled,
                    modifier = Modifier.testTag(TOURNAMENT_FORM_POSTER_REMOVE_TAG),
                ) { ButtonText(stringResource(Res.string.remove)) }
            }
        }
    }
}
