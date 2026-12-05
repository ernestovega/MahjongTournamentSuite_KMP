package com.etologic.mahjongtournamentsuite.presentation.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.text_size_extra_large
import mahjongtournamentsuite.ui.generated.resources.text_size_large
import mahjongtournamentsuite.ui.generated.resources.text_size_normal
import mahjongtournamentsuite.ui.generated.resources.text_size_title
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSegmentedButton as SegmentedButton

/**
 * The size of the text inside the app, on top of the size of the system. A person who reads with difficulty makes the
 * text bigger here without changing the whole phone (UX review for older players, 5-dic-2026).
 */
enum class TextSizePreference(val scale: Float) {
    Normal(1f),
    Large(1.15f),
    ExtraLarge(1.3f),
}

/** The name of the size in the language of the app. */
val TextSizePreference.label: String
    @Composable get() = stringResource(
        when (this) {
            TextSizePreference.Normal -> Res.string.text_size_normal
            TextSizePreference.Large -> Res.string.text_size_large
            TextSizePreference.ExtraLarge -> Res.string.text_size_extra_large
        },
    )

@Immutable
data class TextSizeController(
    val preference: TextSizePreference,
    val onSelectPreference: (TextSizePreference) -> Unit,
)

/** Null in an app without the choice of the text size: then the profile does not show it. */
val LocalTextSizeController = staticCompositionLocalOf<TextSizeController?> { null }

fun storedTextSizePreference(): TextSizePreference? = ThemePreferenceStorage.loadTextSize()
    ?.let { stored -> runCatching { TextSizePreference.valueOf(stored) }.getOrNull() }

@Composable
fun rememberTextSizeController(): TextSizeController {
    val initial = remember { storedTextSizePreference() ?: TextSizePreference.Normal }
    var preferenceName by rememberSaveable { mutableStateOf(initial.name) }
    val preference = remember(preferenceName) {
        runCatching { TextSizePreference.valueOf(preferenceName) }.getOrDefault(TextSizePreference.Normal)
    }
    return remember(preference) {
        TextSizeController(preference) { chosen ->
            preferenceName = chosen.name
            ThemePreferenceStorage.saveTextSize(chosen.name)
        }
    }
}

/** Gives [content] the text size of [controller], multiplied by the text size of the system. */
@Composable
fun ProvideTextSize(controller: TextSizeController, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val scaled = remember(density, controller.preference) {
        Density(density.density, density.fontScale * controller.preference.scale)
    }
    CompositionLocalProvider(LocalDensity provides scaled, LocalTextSizeController provides controller) {
        content()
    }
}

/** The test tag of each button of [TextSizeSelector], followed by the name of its size. */
const val TEXT_SIZE_OPTION_TAG = "text-size-"

/**
 * The choice of the text size, under the theme: a small title, and three buttons with a letter "A" that grows. The
 * letters keep their size whatever the size chosen, so the three are always told apart. A screen reader reads the name.
 */
@Composable
fun TextSizeSelector(modifier: Modifier = Modifier) {
    val controller = LocalTextSizeController.current ?: return
    val options = TextSizePreference.entries
    val fontScale = LocalDensity.current.fontScale
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(Res.string.text_size_title),
            modifier = Modifier.padding(start = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().heightIn(min = 44.dp)) {
            options.forEachIndexed { index, option ->
                val label = option.label
                SegmentedButton(
                    selected = controller.preference == option,
                    onClick = { controller.onSelectPreference(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    modifier = Modifier.testTag(TEXT_SIZE_OPTION_TAG + option.name),
                    icon = {},
                    label = {
                        Text(
                            "A",
                            modifier = Modifier.clearAndSetSemantics { contentDescription = label },
                            style = LocalTextStyle.current.emphasized(),
                            fontSize = (LETTER_SIZES[index] / fontScale).sp,
                            maxLines = 1,
                        )
                    },
                )
            }
        }
    }
}

/** The size of the letter of each button, in sp at the size of the system. */
private val LETTER_SIZES = listOf(14f, 18f, 22f)
