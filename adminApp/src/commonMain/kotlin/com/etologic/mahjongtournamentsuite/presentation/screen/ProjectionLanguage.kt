package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton
import com.etologic.mahjongtournamentsuite.presentation.language.AppLanguage
import com.etologic.mahjongtournamentsuite.presentation.language.LanguageSelector
import com.etologic.mahjongtournamentsuite.presentation.language.ProjectionLanguageStorage
import com.etologic.mahjongtournamentsuite.presentation.language.ProvideResourceLanguage
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.TitleFontFamily
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.projection_language
import org.jetbrains.compose.resources.stringResource

/** The screens that the room sees. Each one has its own language (Ernesto, 2026-11-29). */
enum class Projection(val key: String) {
    TIMER("timer"),
    RANKING("ranking"),
    QR("qr"),
}

/**
 * The language of each projection, chosen on this device and English until the organizer chooses another one
 * (Ernesto, 2026-11-29): the organizer may run the app in their own language while the room reads English, or keep
 * everything in the local language at a local tournament. A change reaches the open projections at once: on the
 * desktop, Android and iOS they share this object, and on the web the tabs hear it on the channel of the ranking.
 */
object ProjectionLanguages {
    private val json = Json { ignoreUnknownKeys = true }
    private val languages = MutableStateFlow<Map<Projection, AppLanguage>>(emptyMap())
    private var listening = false

    val all: StateFlow<Map<Projection, AppLanguage>> get() = start().let { languages.asStateFlow() }

    fun of(projection: Projection): AppLanguage = all.value[projection] ?: AppLanguage.English

    fun set(projection: Projection, language: AppLanguage) {
        start()
        runCatching { ProjectionLanguageStorage.save(projection.key, language) }
        languages.update { it + (projection to language) }
        RankingDisplayCrossWindow.post(json.encodeToString(ProjectionLanguageMessage(projection.key, language.tag)))
    }

    /** Forgets the choices, between tests. */
    internal fun reset(saved: Map<Projection, AppLanguage> = emptyMap()) {
        languages.value = Projection.entries.associateWith { saved[it] ?: AppLanguage.English }
    }

    internal fun receive(text: String) {
        val message = runCatching { json.decodeFromString<ProjectionLanguageMessage>(text) }.getOrNull() ?: return
        val projection = Projection.entries.firstOrNull { it.key == message.projectionLanguage } ?: return
        languages.update { it + (projection to AppLanguage.fromTag(message.tag)) }
    }

    private fun start() {
        if (listening) return
        listening = true
        if (languages.value.isEmpty()) {
            languages.value = Projection.entries.associateWith { runCatching { ProjectionLanguageStorage.load(it.key) }.getOrDefault(AppLanguage.English) }
        }
        RankingDisplayCrossWindow.listen(::receive)
    }
}

/** A change of language between the tabs. It shares the channel of the ranking, whose messages it does not decode. */
@Serializable
internal data class ProjectionLanguageMessage(val projectionLanguage: String, val tag: String)

/** Draws [content], the screen that the room sees, in the language of [projection]. */
@Composable
fun ProvideProjectionLanguage(projection: Projection, content: @Composable () -> Unit) {
    val languages by ProjectionLanguages.all.collectAsState()
    ProvideResourceLanguage(languages[projection] ?: AppLanguage.English, content)
}

/** The choice of the language that the room reads on [projection], English by default. */
@Composable
fun ProjectionLanguageSelector(projection: Projection, modifier: Modifier = Modifier) {
    val languages by ProjectionLanguages.all.collectAsState()
    // A bold title above the field, like the other settings of the control screens, and no label in the field
    // (Ernesto, 2026-11-30).
    Column(modifier, verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
        Text(stringResource(Res.string.projection_language), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
        LanguageSelector(
            selected = languages[projection] ?: AppLanguage.English,
            onSelect = { ProjectionLanguages.set(projection, it) },
            label = null,
            modifier = Modifier.fillMaxWidth().testTag("projection_language_${projection.key}"),
        )
    }
}

/** The languages of [projection] in a menu, the current one with a check. A choice applies at once. */
@Composable
fun ProjectionLanguageMenu(projection: Projection, expanded: Boolean, onDismiss: () -> Unit) {
    val languages by ProjectionLanguages.all.collectAsState()
    val current = languages[projection] ?: AppLanguage.English
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        AppLanguage.entries.forEach { language ->
            DropdownMenuItem(
                text = { Text(language.endonym, fontFamily = TitleFontFamily(language.tag)) },
                leadingIcon = { CountryFlag(code = language.flagCode, width = 24.dp) },
                trailingIcon = if (language == current) {
                    { Icon(Icons.Default.Check, contentDescription = null) }
                } else {
                    null
                },
                onClick = {
                    onDismiss()
                    ProjectionLanguages.set(projection, language)
                },
                modifier = Modifier.testTag("projection_language_${projection.key}_${language.tag}"),
            )
        }
    }
}

/** A button with the flag of the language of [projection], for the buttons on the projection itself, like the timer's. */
@Composable
fun ProjectionLanguageButton(
    projection: Projection,
    focusRequester: FocusRequester? = null,
    buttonModifier: Modifier = Modifier,
) {
    val languages by ProjectionLanguages.all.collectAsState()
    val current = languages[projection] ?: AppLanguage.English
    var open by remember { mutableStateOf(false) }
    val label = stringResource(Res.string.projection_language)
    Box {
        FocusedIconButton(
            onClick = { open = true },
            focusRequester = focusRequester,
            buttonModifier = buttonModifier.semantics { contentDescription = "$label: ${current.endonym}" }.testTag("projection_language_${projection.key}"),
        ) {
            CountryFlag(code = current.flagCode, width = 24.dp)
        }
        ProjectionLanguageMenu(projection, expanded = open, onDismiss = { open = false })
    }
}

/** An item of a menu, "Projection language" with the current language, that opens the menu of the languages. */
@Composable
fun ProjectionLanguageMenuItem(projection: Projection) {
    val languages by ProjectionLanguages.all.collectAsState()
    val current = languages[projection] ?: AppLanguage.English
    var open by remember { mutableStateOf(false) }
    Box {
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.projection_language) + ": " + current.endonym) },
            leadingIcon = { CountryFlag(code = current.flagCode, width = 24.dp) },
            trailingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowRight, contentDescription = null) },
            onClick = { open = true },
            modifier = Modifier.testTag("projection_language_${projection.key}"),
        )
        ProjectionLanguageMenu(projection, expanded = open, onDismiss = { open = false })
    }
}
