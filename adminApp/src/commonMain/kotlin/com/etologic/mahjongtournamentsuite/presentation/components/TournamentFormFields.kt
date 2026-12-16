package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.CalendarLocale
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DateRangePickerDefaults
import androidx.compose.material3.DateRangePickerState
import androidx.compose.material3.DisplayMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.etologic.mahjongtournamentsuite.domain.validation.TournamentDateRangeValidator
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.DialogBackHandler
import com.etologic.mahjongtournamentsuite.presentation.platform.SelectedImage
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.roomForText
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.brightness
import mahjongtournamentsuite.adminapp.generated.resources.cancel
import mahjongtournamentsuite.adminapp.generated.resources.choose_tournament_color
import mahjongtournamentsuite.adminapp.generated.resources.color_wheel_use_arrows_or_select
import mahjongtournamentsuite.adminapp.generated.resources.crop_tournament_logo
import mahjongtournamentsuite.adminapp.generated.resources.drag_the_image_or_use_the
import mahjongtournamentsuite.adminapp.generated.resources.ok
import mahjongtournamentsuite.adminapp.generated.resources.rrggbb
import mahjongtournamentsuite.adminapp.generated.resources.select_time
import mahjongtournamentsuite.adminapp.generated.resources.tournament_color
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import com.etologic.mahjongtournamentsuite.presentation.components.MtsOutlinedTextField as OutlinedTextField

@OptIn(ExperimentalMaterial3Api::class)
internal expect fun mondayFirstCalendarLocale(): CalendarLocale

@Composable
fun TournamentColorField(
    value: String,
    enabled: Boolean,
    isError: Boolean,
    onValueChange: (String) -> Unit,
    onPreviewClick: () -> Unit,
    fieldModifier: Modifier = Modifier,
    errorMessage: String? = null,
    /** What the color is for, in the info icon of the title. */
    info: String? = null,
) {
    val previewColor = value.toTournamentColorOrNull() ?: DefaultTournamentColor
    val chooseColorDescription = stringResource(Res.string.choose_tournament_color)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FocusedIconButton(
            enabled = enabled,
            onClick = onPreviewClick,
            buttonModifier = Modifier
                .size(56.dp)
                .semantics { contentDescription = chooseColorDescription },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(previewColor, MaterialTheme.shapes.small)
                    .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small),
            )
        }
        OutlinedTextField(
            value = value,
            onValueChange = { onValueChange(it.toHexColorInput()) },
            modifier = fieldModifier.weight(1f),
            title = stringResource(Res.string.tournament_color),
            required = true,
            placeholder = { Text(stringResource(Res.string.rrggbb)) },
            enabled = enabled,
            singleLine = true,
            isError = isError,
            supportingText = errorMessage?.let { message -> { Text(message) } },
            info = info,
        )
    }
}

@Composable
fun TournamentColorPickerDialog(
    initialColor: String,
    onDismiss: () -> Unit,
    onColorSelected: (String) -> Unit,
) {
    val initialHsv = remember(initialColor) {
        initialColor.toRgbColorOrNull()?.toHsvColor() ?: DefaultTournamentHsv
    }
    var hue by remember(initialColor) { mutableFloatStateOf(initialHsv.hue) }
    var saturation by remember(initialColor) { mutableFloatStateOf(initialHsv.saturation) }
    var brightness by remember(initialColor) { mutableFloatStateOf(initialHsv.value) }
    var hexValue by remember(initialColor) {
        val hexText = initialHsv.toRgbColor().toHexColor()
        mutableStateOf(TextFieldValue(hexText, selection = TextRange(0, hexText.length)))
    }
    var isColorFieldFocused by remember { mutableStateOf(false) }
    val colorFieldFocusRequester = remember { FocusRequester() }
    val wheelFocusRequester = remember { FocusRequester() }

    fun updateFromHsv(newHue: Float, newSaturation: Float, newBrightness: Float) {
        hue = normalizeHue(newHue)
        saturation = newSaturation.coerceIn(0f, 1f)
        brightness = newBrightness.coerceIn(0f, 1f)
        val hexText = HsvColor(hue, saturation, brightness).toRgbColor().toHexColor()
        hexValue = TextFieldValue(hexText, selection = TextRange(hexText.length))
    }

    LaunchedEffect(Unit) {
        colorFieldFocusRequester.requestFocus()
    }

    TrackedDialog("ChooseTournamentColor") {
        AlertDialog(
            modifier = Modifier.appFocusGroup(),
            onDismissRequest = onDismiss,
            title = { MtsDialogTitle(stringResource(Res.string.choose_tournament_color)) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    VisualColorWheel(
                        hue = hue,
                        saturation = saturation,
                        brightness = brightness,
                        focusRequester = wheelFocusRequester,
                        onColorChanged = { newHue, newSaturation ->
                            updateFromHsv(newHue, newSaturation, brightness)
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(Res.string.brightness), style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = brightness,
                            onValueChange = { updateFromHsv(hue, saturation, it) },
                            modifier = Modifier.weight(1f),
                        )
                        // The value of the slider, so the user knows where it is.
                        // Room for "100%" at the size of the text: 40 dp put "69%" on two lines with big letters.
                        FitNumber(
                            "${(brightness * 100).roundToInt()}%",
                            modifier = Modifier.widthIn(min = 40.dp.roomForText()).testTag("brightness_value"),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.End,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .background(
                                HsvColor(hue, saturation, brightness).toRgbColor().toComposeColor(),
                                MaterialTheme.shapes.small,
                            )
                            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small),
                    )
                    OutlinedTextField(
                        value = hexValue,
                        onValueChange = { newValue ->
                            val limitedText = newValue.text.toHexColorInput()
                            hexValue = newValue.copy(
                                text = limitedText,
                                selection = TextRange(
                                    start = newValue.selection.start.coerceAtMost(limitedText.length),
                                    end = newValue.selection.end.coerceAtMost(limitedText.length),
                                ),
                            )
                            limitedText.toRgbColorOrNull()?.toHsvColor()?.let { hsv ->
                                hue = hsv.hue
                                saturation = hsv.saturation
                                brightness = hsv.value
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(colorFieldFocusRequester)
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused && !isColorFieldFocused) {
                                    hexValue = hexValue.copy(
                                        selection = TextRange(0, hexValue.text.length),
                                    )
                                }
                                isColorFieldFocused = focusState.isFocused
                            },
                        title = stringResource(Res.string.tournament_color),
                        placeholder = { Text(stringResource(Res.string.rrggbb)) },
                        singleLine = true,
                        isError = hexValue.text.toRgbColorOrNull() == null,
                    )
                }
            },
            confirmButton = {
                MtsDialogButtons {
                    FocusedButton(
                        enabled = hexValue.text.toRgbColorOrNull() != null,
                        onClick = { onColorSelected(hexValue.text.uppercase()) },
                    ) {
                        ButtonText(stringResource(Res.string.ok))
                    }

                    FocusedTextButton(onClick = onDismiss) {
                        ButtonText(stringResource(Res.string.cancel))
                    }
                }
            },
        )
    }
}

@Composable
private fun VisualColorWheel(
    hue: Float,
    saturation: Float,
    brightness: Float,
    focusRequester: FocusRequester,
    onColorChanged: (hue: Float, saturation: Float) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val colorWheelDescription = stringResource(Res.string.color_wheel_use_arrows_or_select)
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    fun selectAt(position: Offset) {
        if (canvasSize == IntSize.Zero) return
        val center = Offset(canvasSize.width / 2f, canvasSize.height / 2f)
        val dx = position.x - center.x
        val dy = position.y - center.y
        val radius = min(canvasSize.width, canvasSize.height) / 2f
        val selectedSaturation = (sqrt(dx * dx + dy * dy) / radius).coerceIn(0f, 1f)
        val selectedHue = normalizeHue(atan2(dy, dx) * 180f / PI.toFloat())
        onColorChanged(selectedHue, selectedSaturation)
    }

    FocusHighlightContainer(
        modifier = Modifier,
        interactionSource = interactionSource,
        lightsUpContent = true,
    ) {
        Canvas(
            modifier = Modifier
                .size(240.dp)
                .focusRequester(focusRequester)
                .focusable(interactionSource = interactionSource)
                .semantics { contentDescription = colorWheelDescription }
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionLeft -> onColorChanged(normalizeHue(hue - 2f), saturation)
                        Key.DirectionRight -> onColorChanged(normalizeHue(hue + 2f), saturation)
                        Key.DirectionUp -> onColorChanged(hue, (saturation + 0.02f).coerceAtMost(1f))
                        Key.DirectionDown -> onColorChanged(hue, (saturation - 0.02f).coerceAtLeast(0f))
                        else -> return@onPreviewKeyEvent false
                    }
                    true
                }
                .onSizeChanged { canvasSize = it }
                .pointerInput(Unit) { detectTapGestures(onTap = ::selectAt) }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = ::selectAt,
                        onDrag = { change, _ ->
                            change.consume()
                            selectAt(change.position)
                        },
                    )
                },
        ) {
            val radius = size.minDimension / 2f
            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(
                        Color.Red,
                        Color.Yellow,
                        Color.Green,
                        Color.Cyan,
                        Color.Blue,
                        Color.Magenta,
                        Color.Red,
                    ),
                    center = center,
                ),
                radius = radius,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, Color.Transparent),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
            )
            if (brightness < 1f) {
                drawCircle(Color.Black.copy(alpha = 1f - brightness), radius = radius)
            }

            val angle = hue * PI.toFloat() / 180f
            val markerCenter = Offset(
                x = center.x + cos(angle) * saturation * radius,
                y = center.y + sin(angle) * saturation * radius,
            )
            drawCircle(Color.White, radius = 9.dp.toPx(), center = markerCenter)
            drawCircle(Color.Black, radius = 7.dp.toPx(), center = markerCenter, style = Stroke(2.dp.toPx()))
        }
    }
}

@Composable
fun TournamentLogoCropDialog(
    image: SelectedImage,
    onDismiss: () -> Unit,
    onCropped: (SelectedImage) -> Unit,
    onError: (UiText) -> Unit,
) {
    ImageCropDialog(
        image = image,
        title = stringResource(Res.string.crop_tournament_logo),
        hint = stringResource(Res.string.drag_the_image_or_use_the),
        onDismiss = onDismiss,
        onCropped = onCropped,
        onError = onError,
    )
}

/** Today has an outline. Only a selected day has a filled background. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun tournamentDatePickerColors() = DatePickerDefaults.colors(
    todayContentColor = MaterialTheme.colorScheme.primary,
    todayDateBorderColor = MaterialTheme.colorScheme.primary,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentDatePickerDialog(
    selectedDisplayDate: String,
    minimumDisplayDate: String? = null,
    maximumDisplayDate: String? = null,
    onDismiss: () -> Unit,
    onDateSelected: (String) -> Unit,
) {
    val initialMillis = displayDateToEpochMillis(selectedDisplayDate)
    val minimumMillis = minimumDisplayDate?.let(::displayDateToEpochMillis)
    val maximumMillis = maximumDisplayDate
        ?.let(::displayDateToEpochMillis)
        ?.takeIf { minimumMillis == null || it >= minimumMillis }
    val selectableDates = remember(minimumMillis, maximumMillis) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = (minimumMillis == null || utcTimeMillis >= minimumMillis) &&
                (maximumMillis == null || utcTimeMillis <= maximumMillis)
        }
    }
    val locale = remember { mondayFirstCalendarLocale() }
    // Counts day clicks, including clicks on the day that is already selected.
    var dayClickCount by remember { mutableIntStateOf(0) }
    val state = remember(initialMillis, minimumMillis, maximumMillis) {
        // Without a date, no day is selected. The calendar opens at the earliest allowed month,
        // and today keeps its outline instead of a filled selection.
        val delegate = DatePickerState(
            locale = locale,
            initialSelectedDateMillis = initialMillis?.coerceIn(
                minimumValue = minimumMillis ?: Long.MIN_VALUE,
                maximumValue = maximumMillis ?: Long.MAX_VALUE,
            ),
            initialDisplayedMonthMillis = initialMillis ?: minimumMillis,
            selectableDates = selectableDates,
        )
        DayClickDatePickerState(delegate) { dayClickCount++ }
    }
    val currentOnDateSelected by rememberUpdatedState(onDateSelected)

    // Picking a day confirms it immediately. The OK button stays available.
    LaunchedEffect(state) {
        snapshotFlow { dayClickCount }
            .drop(1)
            .collect {
                state.selectedDateMillis?.let { currentOnDateSelected(epochMillisToDisplayDate(it)) }
            }
    }

    TrackedDialog("TournamentDatePicker") {
        DialogBackHandler(onDismiss = onDismiss)
        MtsDatePickerDialog(
            onDismissRequest = onDismiss,
            buttons = {
                FocusedButton(
                    enabled = state.selectedDateMillis != null,
                    onClick = {
                        state.selectedDateMillis?.let { onDateSelected(epochMillisToDisplayDate(it)) }
                    },
                ) {
                    ButtonText(stringResource(Res.string.ok))
                }
                FocusedTextButton(onClick = onDismiss) {
                    ButtonText(stringResource(Res.string.cancel))
                }
            },
        ) {
            PickerTextScale(CALENDAR_MAX_FONT_SCALE) {
                DatePicker(state = state, colors = tournamentDatePickerColors(), headline = { CalendarHeadline(state) })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentTimePickerDialog(
    selectedTime: String,
    onDismiss: () -> Unit,
    onTimeSelected: (String) -> Unit,
) {
    val parsedTime = remember(selectedTime) { selectedTime.toPickerHourAndMinute() }
    val delegate = rememberTimePickerState(
        initialHour = parsedTime.first,
        initialMinute = parsedTime.second,
        is24Hour = true,
    )
    // Counts minute selections, including selecting the minute that is already set.
    var minuteSelectionCount by remember { mutableIntStateOf(0) }
    val state = remember(delegate) { MinuteSelectionTimePickerState(delegate) { minuteSelectionCount++ } }
    val currentOnTimeSelected by rememberUpdatedState(onTimeSelected)
    val confirmFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        confirmFocusRequester.requestFocus()
    }

    // Picking a minute confirms the time immediately. The OK button stays available.
    // The short delay lets a dial drag settle before confirming.
    LaunchedEffect(state) {
        snapshotFlow { minuteSelectionCount }
            .drop(1)
            .collectLatest {
                delay(350)
                currentOnTimeSelected(
                    "${state.hour.toString().padStart(2, '0')}:" +
                        state.minute.toString().padStart(2, '0'),
                )
            }
    }

    TrackedDialog("TimePicker") {
        AlertDialog(
            onDismissRequest = onDismiss,
            modifier = Modifier.appFocusGroup(),
            title = { MtsDialogTitle(stringResource(Res.string.select_time)) },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    PickerTextScale(CLOCK_MAX_FONT_SCALE) { TimePicker(state = state) }
                }
            },
            confirmButton = {
                MtsDialogButtons {
                    FocusedButton(
                        onClick = {
                            onTimeSelected(
                                "${state.hour.toString().padStart(2, '0')}:" +
                                    state.minute.toString().padStart(2, '0'),
                            )
                        },
                        focusRequester = confirmFocusRequester,
                    ) {
                        ButtonText(stringResource(Res.string.ok))
                    }

                    FocusedTextButton(onClick = onDismiss) {
                        ButtonText(stringResource(Res.string.cancel))
                    }
                }
            },
        )
    }
}

/** Reports every day click made in the picker, even when the clicked day is already selected. */
@OptIn(ExperimentalMaterial3Api::class)
private class DayClickDatePickerState(
    private val delegate: DatePickerState,
    private val onDayClick: () -> Unit,
) : DatePickerState by delegate {
    override var selectedDateMillis: Long?
        get() = delegate.selectedDateMillis
        set(value) {
            delegate.selectedDateMillis = value
            // Typed dates in input mode must not confirm the dialog while the user is still typing.
            if (delegate.displayMode == DisplayMode.Picker) onDayClick()
        }
}

/** Reports every minute selection made on the dial, even when the minute is already set. */
@OptIn(ExperimentalMaterial3Api::class)
private class MinuteSelectionTimePickerState(
    private val delegate: TimePickerState,
    private val onMinuteSelected: () -> Unit,
) : TimePickerState by delegate {
    override var minuteInput: Int
        get() = delegate.minuteInput
        set(value) {
            delegate.minuteInput = value
            onMinuteSelected()
        }
}

private fun String.toPickerHourAndMinute(): Pair<Int, Int> {
    val parts = trim().split(':')
    val hour = parts.getOrNull(0)?.toIntOrNull()
    val minute = parts.getOrNull(1)?.toIntOrNull()
    return if (hour != null && minute != null && hour in 0..23 && minute in 0..59) {
        hour to minute
    } else {
        9 to 0
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentDateRangePickerDialog(
    selectedStartDisplayDate: String,
    selectedEndDisplayDate: String,
    onDismiss: () -> Unit,
    onDatesSelected: (startDisplayDate: String, endDisplayDate: String) -> Unit,
) {
    val initialStartMillis = displayDateToEpochMillis(selectedStartDisplayDate)
    val initialEndMillis = displayDateToEpochMillis(selectedEndDisplayDate)
    val locale = remember { mondayFirstCalendarLocale() }
    val pickerColors = tournamentDatePickerColors()
    val dateFormatter = remember { DatePickerDefaults.dateFormatter() }
    val state = remember(initialStartMillis, initialEndMillis) {
        DateRangePickerState(
            locale = locale,
            initialSelectedStartDateMillis = initialStartMillis,
            initialSelectedEndDateMillis = initialEndMillis,
        )
    }

    // This picker needs added height to show the next month. The 420 dp cap keeps day spacing compact.
    // Outer padding keeps the custom dialog clear of small window edges.
    TrackedDialog("TournamentDateRangePicker") {
        DialogBackHandler(onDismiss = onDismiss)
        BasicAlertDialog(
            onDismissRequest = onDismiss,
            modifier = Modifier.appFocusGroup(),
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            // The calendar needs 360 dp for its seven columns. On a small phone the side padding gives way, so Sunday is not cut.
            BoxWithConstraints {
                Surface(
                    modifier = Modifier
                        .padding(horizontal = ((maxWidth - 360.dp) / 2).coerceIn(0.dp, 16.dp), vertical = 12.dp)
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .fillMaxHeight(0.9f)
                        .heightIn(max = 720.dp),
                    shape = DatePickerDefaults.shape,
                    color = pickerColors.containerColor,
                    tonalElevation = DatePickerDefaults.TonalElevation,
                ) {
                    Column {
                        PickerTextScale(CALENDAR_MAX_FONT_SCALE) {
                            DateRangePicker(
                                state = state,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                colors = pickerColors,
                                title = {
                                    DateRangePickerDefaults.DateRangePickerTitle(
                                        displayMode = state.displayMode,
                                        modifier = Modifier.padding(
                                            start = 24.dp,
                                            top = 24.dp,
                                            end = 24.dp,
                                            bottom = 8.dp,
                                        ),
                                        contentColor = pickerColors.titleContentColor,
                                    )
                                },
                                headline = {
                                    PickerHeadline {
                                        ProvideTextStyle(MaterialTheme.typography.titleMedium) {
                                            DateRangePickerDefaults.DateRangePickerHeadline(
                                                selectedStartDateMillis = state.selectedStartDateMillis,
                                                selectedEndDateMillis = state.selectedEndDateMillis,
                                                displayMode = state.displayMode,
                                                dateFormatter = dateFormatter,
                                                modifier = Modifier.padding(start = 24.dp, end = 8.dp, bottom = 16.dp),
                                                contentColor = pickerColors.headlineContentColor,
                                            )
                                        }
                                    }
                                },
                            )
                        }
                        // OK on top and Cancel under it, centered, like every dialog (Ernesto, 2026-12-01).
                        MtsDialogButtons(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
                            FocusedButton(
                                enabled = state.selectedStartDateMillis != null && state.selectedEndDateMillis != null,
                                onClick = {
                                    val startMillis = state.selectedStartDateMillis
                                    val endMillis = state.selectedEndDateMillis
                                    if (startMillis != null && endMillis != null) {
                                        onDatesSelected(
                                            epochMillisToDisplayDate(startMillis),
                                            epochMillisToDisplayDate(endMillis),
                                        )
                                    }
                                },
                            ) {
                                ButtonText(stringResource(Res.string.ok))
                            }
                            FocusedTextButton(onClick = onDismiss) {
                                ButtonText(stringResource(Res.string.cancel))
                            }
                        }
                    }
                }
            }
        }
    }
}

fun String?.toDisplayTournamentDate(): String {
    val isoDate = this?.trim().orEmpty()
    if (!TournamentDateRangeValidator.isValidDate(isoDate)) return ""
    return "${isoDate.substring(8, 10)}/${isoDate.substring(5, 7)}/${isoDate.substring(0, 4)}"
}

fun String.toIsoTournamentDateOrNull(): String? {
    val displayDate = trim()
    if (!Regex("^\\d{2}/\\d{2}/\\d{4}$").matches(displayDate)) return null
    val isoDate = buildString {
        append(displayDate.substring(6, 10))
        append('-')
        append(displayDate.substring(3, 5))
        append('-')
        append(displayDate.substring(0, 2))
    }
    return isoDate.takeIf(TournamentDateRangeValidator::isValidDate)
}

fun adjustedEndDate(startDisplayDate: String, endDisplayDate: String): String {
    val startIso = startDisplayDate.toIsoTournamentDateOrNull() ?: return endDisplayDate
    if (endDisplayDate.isBlank()) return startDisplayDate
    val endIso = endDisplayDate.toIsoTournamentDateOrNull()
    return if (endIso != null && endIso < startIso) startDisplayDate else endDisplayDate
}

fun formatByteSize(bytes: Long): String = when {
    bytes < 1_024L -> "$bytes B"
    bytes < 1_048_576L -> "${(bytes + 512L) / 1_024L} KB"
    else -> {
        val tenths = (bytes * 10L + 524_288L) / 1_048_576L
        "${tenths / 10L}.${tenths % 10L} MB"
    }
}

internal fun String.toTournamentColorOrNull(): Color? = toRgbColorOrNull()?.toComposeColor()
