package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.text
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.extra_time_hint
import mahjongtournamentsuite.adminapp.generated.resources.extra_time_minutes
import mahjongtournamentsuite.adminapp.generated.resources.finish_the_hand_in_play
import mahjongtournamentsuite.adminapp.generated.resources.match_duration_hint
import mahjongtournamentsuite.adminapp.generated.resources.match_duration_minutes
import mahjongtournamentsuite.adminapp.generated.resources.time_zone_hint
import mahjongtournamentsuite.adminapp.generated.resources.when_the_time_is_off
import mahjongtournamentsuite.adminapp.generated.resources.when_the_time_is_over_the
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import kotlin.time.Instant
import com.etologic.mahjongtournamentsuite.presentation.components.MtsOutlinedTextField as OutlinedTextField

internal fun displayDateToEpochMillis(value: String): Long? = runCatching {
    val isoDate = value.toIsoTournamentDateOrNull() ?: return@runCatching null
    LocalDate.parse(isoDate).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
}.getOrNull()

internal fun epochMillisToDisplayDate(value: Long): String = Instant.fromEpochMilliseconds(value)
    .toLocalDateTime(TimeZone.UTC)
    .date
    .toString()
    .toDisplayTournamentDate()

internal data class RgbColor(val red: Int, val green: Int, val blue: Int) {
    fun toHexColor(): String = buildString {
        append('#')
        append(red.toString(16).uppercase().padStart(2, '0'))
        append(green.toString(16).uppercase().padStart(2, '0'))
        append(blue.toString(16).uppercase().padStart(2, '0'))
    }

    fun toComposeColor(): Color = Color(red / 255f, green / 255f, blue / 255f)

    fun toHsvColor(): HsvColor {
        val redValue = red / 255f
        val greenValue = green / 255f
        val blueValue = blue / 255f
        val maxValue = maxOf(redValue, greenValue, blueValue)
        val minValue = minOf(redValue, greenValue, blueValue)
        val delta = maxValue - minValue
        val hue = when {
            delta == 0f -> 0f
            maxValue == redValue -> 60f * (((greenValue - blueValue) / delta) % 6f)
            maxValue == greenValue -> 60f * (((blueValue - redValue) / delta) + 2f)
            else -> 60f * (((redValue - greenValue) / delta) + 4f)
        }
        val saturation = if (maxValue == 0f) 0f else delta / maxValue
        return HsvColor(normalizeHue(hue), saturation, maxValue)
    }
}

internal data class HsvColor(val hue: Float, val saturation: Float, val value: Float) {
    fun toRgbColor(): RgbColor {
        val chroma = value * saturation
        val sector = hue / 60f
        val second = chroma * (1f - kotlin.math.abs((sector % 2f) - 1f))
        val (redPart, greenPart, bluePart) = when (sector.toInt().coerceIn(0, 5)) {
            0 -> Triple(chroma, second, 0f)
            1 -> Triple(second, chroma, 0f)
            2 -> Triple(0f, chroma, second)
            3 -> Triple(0f, second, chroma)
            4 -> Triple(second, 0f, chroma)
            else -> Triple(chroma, 0f, second)
        }
        val match = value - chroma
        return RgbColor(
            red = ((redPart + match) * 255f).roundToInt().coerceIn(0, 255),
            green = ((greenPart + match) * 255f).roundToInt().coerceIn(0, 255),
            blue = ((bluePart + match) * 255f).roundToInt().coerceIn(0, 255),
        )
    }
}

internal fun String.toRgbColorOrNull(): RgbColor? {
    val normalized = trim().uppercase()
    if (!Regex("^#[0-9A-F]{6}$").matches(normalized)) return null
    return RgbColor(
        red = normalized.substring(1, 3).toInt(16),
        green = normalized.substring(3, 5).toInt(16),
        blue = normalized.substring(5, 7).toInt(16),
    )
}

internal fun normalizeHue(value: Float): Float = ((value % 360f) + 360f) % 360f

internal val DefaultTournamentColor = Color(red = 2 / 255f, green = 177 / 255f, blue = 107 / 255f)

internal val DefaultTournamentHsv = RgbColor(2, 177, 107).toHsvColor()

/**
 * Switch for a tournament option: the switch before its label, on the same line, and what it does in the tooltip of an
 * info icon after the line (Ernesto, 14-dic-2026: a switch alone under its title lost its context; when the label does
 * not fit, the label wraps).
 */
@Composable
fun TournamentOptionSwitch(
    label: String,
    /** What the option does, in the tooltip of the info icon. Null: no icon. */
    description: String?,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        FocusHighlightContainer(
            modifier = Modifier.weight(1f),
            interactionSource = interactionSource,
        ) {
            MtsSwitchRow(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                gap = 12.dp,
                interactionSource = interactionSource,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = label, modifier = Modifier.weight(1f).padding(vertical = 4.dp))
            }
        }
        if (description != null) InfoTip(description, Modifier.padding(start = 4.dp))
    }
}

/** Longest match duration that the forms accept, in minutes. */
const val MAX_MATCH_DURATION_MINUTES = 600

/** The minutes of a match typed in a form, or null when the text is not a whole number from 1 to the maximum. */
fun matchDurationOrNull(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 1..MAX_MATCH_DURATION_MINUTES }

/** Longest extra time that the forms accept, in minutes. */
const val MAX_MATCH_EXTRA_MINUTES = 120

/** The extra minutes typed in a form, or null when the text is not a whole number from 1 to the maximum. */
fun matchExtraMinutesOrNull(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 1..MAX_MATCH_EXTRA_MINUTES }

private val TimeZoneIdPattern = Regex("^(UTC|[A-Za-z_]+(/[A-Za-z0-9_+-]+)+)$")

/** True when the text looks like an IANA time zone, for example "Europe/Madrid". The server checks the name. */
fun isTimeZoneIdShape(text: String): Boolean = TimeZoneIdPattern.matches(text.trim())

/** The time zone of the venue. The round times use it. The create and edit forms show it in the venue tab. */
@Composable
fun VenueTimeZoneField(
    timeZoneText: String,
    onTimeZoneChange: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    timeZoneError: String? = null,
) {
    TimeZoneDropdown(
        value = timeZoneText,
        onValueChange = onTimeZoneChange,
        required = true,
        isError = timeZoneError != null,
        supportingText = timeZoneError,
        info = stringResource(Res.string.time_zone_hint),
        enabled = enabled,
        modifier = modifier,
    )
}

/**
 * The match time fields: duration, what happens when the time is over and, for the mode
 * "finish the hand", the extra minutes. The same fields are in the create and edit forms.
 * An error text marks its field as wrong.
 */
@Composable
fun MatchTimeFields(
    durationText: String,
    onDurationChange: (String) -> Unit,
    finishHand: Boolean,
    onFinishHandChange: (Boolean) -> Unit,
    extraMinutesText: String,
    onExtraMinutesChange: (String) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    durationFocusRequester: FocusRequester? = null,
    durationError: String? = null,
    extraMinutesError: String? = null,
) {
    // Each field parted from the next by a plain line, like the rest of the form (Ernesto, 14-dic-2026).
    MtsDividedColumn(modifier = modifier) {
        OutlinedTextField(
            value = durationText,
            onValueChange = { onDurationChange(it.toDigitsInput(3)) },
            title = stringResource(Res.string.match_duration_minutes),
            required = true,
            isError = durationError != null,
            supportingText = if (durationError != null) {
                { Text(durationError) }
            } else {
                null
            },
            info = stringResource(Res.string.match_duration_hint),
            modifier = Modifier.fillMaxWidth().let { base ->
                if (durationFocusRequester != null) base.focusRequester(durationFocusRequester) else base
            },
            singleLine = true,
            enabled = enabled,
        )
        TournamentOptionSwitch(
            label = stringResource(Res.string.finish_the_hand_in_play),
            description = stringResource(Res.string.when_the_time_is_over_the) + "\n" +
                stringResource(Res.string.when_the_time_is_off),
            checked = finishHand,
            enabled = enabled,
            onCheckedChange = onFinishHandChange,
        )
        if (finishHand) {
            OutlinedTextField(
                value = extraMinutesText,
                onValueChange = { onExtraMinutesChange(it.toDigitsInput(3)) },
                title = stringResource(Res.string.extra_time_minutes),
                required = true,
                isError = extraMinutesError != null,
                supportingText = if (extraMinutesError != null) {
                    { Text(extraMinutesError) }
                } else {
                    null
                },
                info = stringResource(Res.string.extra_time_hint),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = enabled,
            )
        }
    }
}
