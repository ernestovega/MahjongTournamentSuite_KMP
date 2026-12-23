package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import kotlinx.coroutines.launch
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.form_section_check
import mahjongtournamentsuite.ui.generated.resources.form_section_missing
import org.jetbrains.compose.resources.stringResource

/** The keys of the sections of the tournament form, shared by the create and edit forms and their tests. */
const val SECTION_TOURNAMENT = "tournament"
const val SECTION_FORMAT = "format"
const val SECTION_SCORING = "scoring"
const val SECTION_PRIZES = "prizes"
const val SECTION_VENUE = "venue"
const val SECTION_ORGANIZERS = "organizers"
const val SECTION_DATES = "dates"
const val SECTION_DATA = "data"

/** The test tag of the button in the top bar that saves the form (Save, or Create in a new tournament). */
const val TOURNAMENT_FORM_SAVE_TAG = "tournamentFormSave"

/** How complete a section of the tournament form is, shown beside its name in the index of a wide window. */
enum class TournamentFormSectionStatus { DONE, MISSING, ERROR }

/** A group of fields of the tournament form: a title with its icon above a card. */
class TournamentFormSection(
    val key: String,
    val title: String,
    val icon: ImageVector,
    val status: TournamentFormSectionStatus? = null,
    /** What the section is for, in the info icon of its title (Ernesto, 14-dic-2026: no explanatory text on screen). */
    val info: String? = null,
    val content: @Composable ColumnScope.() -> Unit,
)

/** The scroll of the tournament form, and where each section starts in it, so the index and the errors go there. */
@Stable
class TournamentFormState(val scrollState: ScrollState) {
    internal val offsets = mutableStateMapOf<String, Int>()

    /** Scrolls to the start of the section [key]. */
    suspend fun scrollTo(key: String) {
        val offset = offsets[key] ?: return
        scrollState.animateScrollTo(offset.coerceAtMost(scrollState.maxValue))
    }
}

@Composable
fun rememberTournamentFormState(): TournamentFormState {
    val scrollState = rememberScrollState()
    return remember(scrollState) { TournamentFormState(scrollState) }
}

/** From this width the index of the sections goes in a column at the left of the form. */
private val WideFormMinWidth = 840.dp
private val FormIndexWidth = 260.dp
private val FormMaxWidth = 820.dp

/**
 * The form to create or edit a tournament, as a screen over the current one (Ernesto, 29-nov-2026): its fields in
 * sections, one under the other, in place of the tabs of a dialog. In a wide window an index at the left lists the
 * sections and says which are complete. The back of the top bar and of the system close it, like [onBack].
 *
 * Saving is a pink floating button in the bottom right corner, over the form and always in sight, as in the table
 * editor (Ernesto, 1-dic-2026): at the end of the scroll it was easy to forget. It shows only when the form has
 * [hasChanges]. Leaving with changes asks first whether to save them, discard them or stay.
 */
@Composable
fun TournamentFormDialog(
    /** The name of the view for the analytics (dialog_view). */
    trackingName: String,
    title: String,
    subtitle: String?,
    onBack: () -> Unit,
    isLoading: Boolean,
    state: TournamentFormState,
    sections: List<TournamentFormSection>,
    /** Whether the form differs from what it opened with: the save button shows, and leaving asks first. */
    hasChanges: Boolean,
    /** The text of the save button: Save, or Create in a new tournament. */
    saveLabel: String,
    /** Checks the form and saves it. A wrong field keeps the form open. */
    onSave: () -> Unit,
    /**
     * Whether the save button can be pressed. A form that sends something new, such as a registration, turns it on
     * when it is complete rather than when it changed.
     */
    saveEnabled: Boolean = hasChanges,
    /** The icon of the save button. */
    saveIcon: ImageVector = Icons.Default.Check,
    /** The test tag of the save button. */
    saveTag: String = TOURNAMENT_FORM_SAVE_TAG,
    /** Content above the first section, such as the info icon with the note on the required fields. */
    header: (@Composable ColumnScope.() -> Unit)? = null,
    /** Content at the end of the form, under the last section, such as the explanation of the draw. */
    footer: (@Composable ColumnScope.() -> Unit)? = null,
) {
    var confirmLeave by remember { mutableStateOf(false) }
    val back = {
        if (!isLoading) {
            if (hasChanges) confirmLeave = true else onBack()
        }
    }
    // A screen over the current one. It is a full-size dialog, so it keeps the state of the screen below and the
    // callbacks of the dialogs it replaces.
    TrackedDialog(trackingName) {
        DialogBackHandler(onDismiss = back)
        Dialog(
            onDismissRequest = back,
            properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                // Each field shows its title above it, with its help in an info icon (Ernesto, 30-nov and 14-dic).
                FieldTitlesAbove {
                    AppScaffold(
                        title = title,
                        subtitle = subtitle,
                        isLoading = isLoading,
                        onBack = back,
                        autoFocusFirst = false,
                        // Save at the right end of the top bar, pink, greyed out until something changes (Ernesto, 2026-12-20).
                        primaryAction = {
                            TopBarPrimaryButton(
                                label = saveLabel,
                                icon = saveIcon,
                                onClick = onSave,
                                enabled = saveEnabled && !isLoading,
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier.testTag(saveTag),
                            )
                        },
                    ) {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            // With a single section the index has nothing to choose: the form goes alone, centred
                            // (Ernesto, 2026-12-22).
                            if (maxWidth >= WideFormMinWidth && sections.size <= 1) {
                                FormSections(
                                    state = state,
                                    sections = sections,
                                    header = header,
                                    footer = footer,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .widthIn(max = FormMaxWidth + MtsTheme.spacing.lg * 2)
                                        .fillMaxHeight(),
                                    horizontalPadding = MtsTheme.spacing.lg,
                                )
                            } else if (maxWidth >= WideFormMinWidth) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .widthIn(max = FormIndexWidth + FormMaxWidth + MtsTheme.spacing.lg * 3)
                                        .fillMaxHeight()
                                        .padding(horizontal = MtsTheme.spacing.lg),
                                    horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.lg),
                                ) {
                                    FormIndex(
                                        state = state,
                                        sections = sections,
                                        modifier = Modifier.width(FormIndexWidth).fillMaxHeight(),
                                    )
                                    FormSections(
                                        state = state,
                                        sections = sections,
                                        header = header,
                                        footer = footer,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                    )
                                }
                            } else {
                                FormSections(
                                    state = state,
                                    sections = sections,
                                    header = header,
                                    footer = footer,
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalPadding = MtsTheme.spacing.lg,
                                )
                            }
                        }
                    }
                }
            }
            if (confirmLeave) {
                UnsavedChangesDialog(
                    isSaving = isLoading,
                    saveLabel = saveLabel,
                    onSave = {
                        confirmLeave = false
                        onSave()
                    },
                    onDiscard = {
                        confirmLeave = false
                        onBack()
                    },
                    onCancel = { confirmLeave = false },
                )
            }
        }
    }
}

@Composable
private fun FormSections(
    state: TournamentFormState,
    sections: List<TournamentFormSection>,
    header: (@Composable ColumnScope.() -> Unit)?,
    footer: (@Composable ColumnScope.() -> Unit)?,
    modifier: Modifier,
    horizontalPadding: androidx.compose.ui.unit.Dp = 0.dp,
) {
    ScrollableColumnWithScrollbar(
        state = state.scrollState,
        modifier = modifier.testTag("tournamentForm"),
        contentPadding = PaddingValues(horizontal = horizontalPadding),
    ) {
        if (header != null) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = MtsTheme.spacing.md),
                verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xxs),
                content = header,
            )
        }
        sections.forEach { section ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { state.offsets[section.key] = it.positionInParent().y.toInt() }
                    .testTag("formSection_${section.key}"),
            ) {
                Row(
                    modifier = Modifier
                        .padding(top = MtsTheme.spacing.xl, bottom = MtsTheme.spacing.sm, start = MtsTheme.spacing.xs)
                        .semantics { heading() },
                    horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(section.icon, contentDescription = null, modifier = Modifier.size(20.dp.withTextScale()))
                    TextWithInfo(section.title, section.info, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Start)
                }
                // Every field of a section parted from the next by a plain line, no diamond (Ernesto, 14-dic-2026).
                SectionCard(verticalSpacing = MtsTheme.spacing.sm) { MtsDividedColumn { section.content(this) } }
            }
        }
        if (footer != null) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = MtsTheme.spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = footer,
            )
        }
        // The same room under the last section as above the first: Save is in the top bar (Ernesto, 2026-12-20).
        Spacer(Modifier.height(MtsTheme.spacing.xl))
    }
}

@Composable
private fun FormIndex(
    state: TournamentFormState,
    sections: List<TournamentFormSection>,
    modifier: Modifier,
) {
    val scope = rememberCoroutineScope()
    // The section at the top of the form, or the last one when the form is at its end.
    val current by remember(sections) {
        derivedStateOf {
            val scroll = state.scrollState
            if (scroll.maxValue > 0 && scroll.value >= scroll.maxValue) {
                sections.lastOrNull()?.key
            } else {
                sections.lastOrNull { (state.offsets[it.key] ?: Int.MAX_VALUE) <= scroll.value + 24 }?.key
                    ?: sections.firstOrNull()?.key
            }
        }
    }
    ScrollableColumnWithScrollbar(
        state = rememberScrollState(),
        modifier = modifier.testTag("tournamentFormIndex"),
        contentPadding = PaddingValues(top = MtsTheme.spacing.lg, bottom = MtsTheme.spacing.lg),
    ) {
        sections.forEach { section ->
            FormIndexItem(
                section = section,
                selected = section.key == current,
                onClick = { scope.launch { state.scrollTo(section.key) } },
            )
        }
    }
}

@Composable
private fun FormIndexItem(section: TournamentFormSection, selected: Boolean, onClick: () -> Unit) {
    val shape = MtsTheme.shapes.pill
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.background,
        contentColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .focusRing(focused, shape)
            .onFocusChanged { focused = it.isFocused }
            .testTag("formIndex_${section.key}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = MtsTheme.spacing.md, vertical = MtsTheme.spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(section.icon, contentDescription = null, modifier = Modifier.size(20.dp.withTextScale()))
            Text(
                section.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            when (section.status) {
                TournamentFormSectionStatus.DONE -> Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = MtsTheme.colors.scoreOk,
                    modifier = Modifier.size(18.dp.withTextScale()),
                )
                TournamentFormSectionStatus.MISSING -> Text(
                    stringResource(Res.string.form_section_missing),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TournamentFormSectionStatus.ERROR -> Icon(
                    Icons.Default.ErrorOutline,
                    contentDescription = stringResource(Res.string.form_section_check),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp.withTextScale()),
                )
                null -> Unit
            }
        }
    }
}
