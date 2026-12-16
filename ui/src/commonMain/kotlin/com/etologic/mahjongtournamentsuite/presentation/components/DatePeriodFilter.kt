package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.DatePeriod
import com.etologic.mahjongtournamentsuite.domain.model.isoYearMonth
import com.etologic.mahjongtournamentsuite.domain.model.normalized
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryDatePeriod
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.telemetry.rememberFiltersTracking
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.formatLocalizedDate
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.date_period_all
import mahjongtournamentsuite.ui.generated.resources.date_period_by_dates
import mahjongtournamentsuite.ui.generated.resources.date_period_by_month
import mahjongtournamentsuite.ui.generated.resources.date_period_by_year
import mahjongtournamentsuite.ui.generated.resources.date_period_dialog_title
import mahjongtournamentsuite.ui.generated.resources.date_period_from
import mahjongtournamentsuite.ui.generated.resources.date_period_from_value
import mahjongtournamentsuite.ui.generated.resources.date_period_month
import mahjongtournamentsuite.ui.generated.resources.date_period_month_value
import mahjongtournamentsuite.ui.generated.resources.date_period_range_value
import mahjongtournamentsuite.ui.generated.resources.date_period_title
import mahjongtournamentsuite.ui.generated.resources.date_period_to
import mahjongtournamentsuite.ui.generated.resources.date_period_to_value
import mahjongtournamentsuite.ui.generated.resources.date_period_year
import mahjongtournamentsuite.ui.generated.resources.month_1
import mahjongtournamentsuite.ui.generated.resources.month_10
import mahjongtournamentsuite.ui.generated.resources.month_11
import mahjongtournamentsuite.ui.generated.resources.month_12
import mahjongtournamentsuite.ui.generated.resources.month_2
import mahjongtournamentsuite.ui.generated.resources.month_3
import mahjongtournamentsuite.ui.generated.resources.month_4
import mahjongtournamentsuite.ui.generated.resources.month_5
import mahjongtournamentsuite.ui.generated.resources.month_6
import mahjongtournamentsuite.ui.generated.resources.month_7
import mahjongtournamentsuite.ui.generated.resources.month_8
import mahjongtournamentsuite.ui.generated.resources.month_9
import mahjongtournamentsuite.ui.generated.resources.stats_filter_apply
import mahjongtournamentsuite.ui.generated.resources.stats_filter_clear
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The tags of the fields of [DatePeriodFields], for the tests. */
const val DATE_PERIOD_KIND_TAG = "date-period-kind"
const val DATE_PERIOD_YEAR_TAG = "date-period-year"
const val DATE_PERIOD_MONTH_TAG = "date-period-month"
const val DATE_PERIOD_FROM_TAG = "date-period-from"
const val DATE_PERIOD_TO_TAG = "date-period-to"
const val DATE_PERIOD_BUTTON_TAG = "date-period-button"

/** How a filter chooses its dates: every date, one year, one month or between two dates. */
enum class DatePeriodKind { ANY, YEAR, MONTH, DATES }

val DatePeriod?.kind: DatePeriodKind
    get() = when (this) {
        null -> DatePeriodKind.ANY
        is DatePeriod.Year -> DatePeriodKind.YEAR
        is DatePeriod.Month -> DatePeriodKind.MONTH
        is DatePeriod.Dates -> DatePeriodKind.DATES
    }

/** The word of the period in the analytics (`filters_applied`). */
val DatePeriod?.telemetryWord: String
    get() = when (normalized().kind) {
        DatePeriodKind.ANY -> TelemetryDatePeriod.ANY
        DatePeriodKind.YEAR -> TelemetryDatePeriod.YEAR
        DatePeriodKind.MONTH -> TelemetryDatePeriod.MONTH
        DatePeriodKind.DATES -> TelemetryDatePeriod.DATES
    }

private val MONTHS: List<StringResource> = listOf(
    Res.string.month_1, Res.string.month_2, Res.string.month_3, Res.string.month_4, Res.string.month_5, Res.string.month_6,
    Res.string.month_7, Res.string.month_8, Res.string.month_9, Res.string.month_10, Res.string.month_11, Res.string.month_12,
)

/** The name of a month and its year, such as «March 2026». */
@Composable
fun monthLabel(year: Int, month: Int): String = stringResource(Res.string.date_period_month_value, stringResource(MONTHS[month - 1]), year)

/** The period in a few words, for a chip or a button: «2026», «March 2026», «1 Mar 2026 – 15 Apr 2026», «From 1 Mar 2026». */
@Composable
fun datePeriodLabel(period: DatePeriod): String = when (period) {
    is DatePeriod.Year -> period.year.toString()
    is DatePeriod.Month -> monthLabel(period.year, period.month)
    is DatePeriod.Dates -> {
        val from = period.from?.let(::formatLocalizedDate)
        val to = period.to?.let(::formatLocalizedDate)
        when {
            from != null && to != null && from == to -> from
            from != null && to != null -> stringResource(Res.string.date_period_range_value, from, to)
            from != null -> stringResource(Res.string.date_period_from_value, from)
            to != null -> stringResource(Res.string.date_period_to_value, to)
            else -> stringResource(Res.string.date_period_all)
        }
    }
}

/**
 * The common date filter of the lists and the statistics (Ernesto, 16-dic-2026): a field that chooses how ([DatePeriodKind]),
 * and under it the year, the month or the two exact dates (calendars of [DateField], [MtsDatePickerDialog]). [dates] are
 * the first days of the tournaments: the years and the months offered are theirs, the newest first. A period of exact
 * dates may have no ends while it is chosen; [normalized] turns it into no filter. The fields show their titles above
 * them when the caller wraps them in [FieldTitlesAbove].
 */
@Composable
fun DatePeriodFields(
    period: DatePeriod?,
    onChange: (DatePeriod?) -> Unit,
    dates: List<String?>,
    modifier: Modifier = Modifier,
) {
    val months = remember(dates) { dates.mapNotNull(::isoYearMonth).distinct().sortedWith(compareByDescending<Pair<Int, Int>> { it.first }.thenByDescending { it.second }) }
    val years = remember(months) { months.map { it.first }.distinct() }
    // The chosen year or month stays in its list, also when no tournament has it any more.
    val yearOptions = (years + listOfNotNull((period as? DatePeriod.Year)?.year)).distinct().sortedDescending()
    val monthOptions = (months + listOfNotNull((period as? DatePeriod.Month)?.let { it.year to it.month }))
        .distinct().sortedWith(compareByDescending<Pair<Int, Int>> { it.first }.thenByDescending { it.second })
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md)) {
        val kinds = buildList {
            add(SelectOption(DatePeriodKind.ANY, stringResource(Res.string.date_period_all)))
            if (yearOptions.isNotEmpty()) add(SelectOption(DatePeriodKind.YEAR, stringResource(Res.string.date_period_by_year)))
            if (monthOptions.isNotEmpty()) add(SelectOption(DatePeriodKind.MONTH, stringResource(Res.string.date_period_by_month)))
            add(SelectOption(DatePeriodKind.DATES, stringResource(Res.string.date_period_by_dates)))
        }
        SelectField(
            stringResource(Res.string.date_period_title),
            kinds,
            period.kind,
            { kind ->
                if (kind == period.kind) return@SelectField
                // A new kind starts on the newest year or month, or on the year of the period already chosen.
                val year = period?.from?.take(4)?.toIntOrNull()
                onChange(
                    when (kind) {
                        DatePeriodKind.ANY -> null
                        DatePeriodKind.YEAR -> DatePeriod.Year(year?.takeIf { it in yearOptions } ?: yearOptions.first())
                        DatePeriodKind.MONTH -> monthOptions.firstOrNull { it.first == year }.let { it ?: monthOptions.first() }
                            .let { (y, m) -> DatePeriod.Month(y, m) }
                        DatePeriodKind.DATES -> DatePeriod.Dates(period?.from, period?.to)
                    },
                )
            },
            Modifier.fillMaxWidth().testTag(DATE_PERIOD_KIND_TAG),
        )
        when (period) {
            is DatePeriod.Year -> SelectField(
                stringResource(Res.string.date_period_year),
                yearOptions.map { SelectOption(it, it.toString()) },
                period.year,
                { onChange(DatePeriod.Year(it)) },
                Modifier.fillMaxWidth().testTag(DATE_PERIOD_YEAR_TAG),
            )
            is DatePeriod.Month -> SelectField(
                stringResource(Res.string.date_period_month),
                monthOptions.map { (y, m) -> SelectOption(y * 100 + m, monthLabel(y, m)) },
                period.year * 100 + period.month,
                { onChange(DatePeriod.Month(it / 100, it % 100)) },
                Modifier.fillMaxWidth().testTag(DATE_PERIOD_MONTH_TAG),
            )
            is DatePeriod.Dates -> {
                // One under the other, each with its calendar. With big letters the clear button goes, so the whole
                // date shows (numbers always complete); the kind of dates or Clear empty it then.
                val showClear = LocalDensity.current.fontScale < LARGE_TEXT_SCALE
                DateField(
                    stringResource(Res.string.date_period_from),
                    period.from.orEmpty(),
                    { from -> onChange(DatePeriod.Dates(from.ifEmpty { null }, period.to?.takeIf { from.isEmpty() || it >= from })) },
                    Modifier.fillMaxWidth().testTag(DATE_PERIOD_FROM_TAG),
                    showClear = showClear,
                )
                DateField(
                    stringResource(Res.string.date_period_to),
                    period.to.orEmpty(),
                    { to -> onChange(DatePeriod.Dates(period.from?.takeIf { to.isEmpty() || it <= to }, to.ifEmpty { null })) },
                    Modifier.fillMaxWidth().testTag(DATE_PERIOD_TO_TAG),
                    showClear = showClear,
                )
            }
            null -> Unit
        }
    }
}

/**
 * A button with the chosen dates («All dates», «2026», «March 2026»…) that opens [DatePeriodDialog]: the date filter of
 * a list without a filters dialog of its own, such as the tournaments of a player in the statistics.
 */
@Composable
fun DatePeriodButton(
    period: DatePeriod?,
    onChange: (DatePeriod?) -> Unit,
    dates: List<String?>,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    DebouncedOutlinedButton(
        onClick = { open = true },
        modifier = modifier.heightIn(min = 44.dp).testTag(DATE_PERIOD_BUTTON_TAG),
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Icon(Icons.Default.CalendarMonth, contentDescription = null, Modifier.size(18.dp.withTextScale()))
        Spacer(Modifier.width(MtsTheme.spacing.sm))
        ButtonText(period?.let { datePeriodLabel(it) } ?: stringResource(Res.string.date_period_all), maxLines = 1)
    }
    if (open) {
        DatePeriodDialog(
            period = period,
            dates = dates,
            onApply = {
                open = false
                onChange(it)
            },
            onDismiss = { open = false },
        )
    }
}

/** The dialog of [DatePeriodButton]. Nothing changes until Apply. */
@Composable
fun DatePeriodDialog(
    period: DatePeriod?,
    dates: List<String?>,
    onApply: (DatePeriod?) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf(period) }
    val track = rememberFiltersTracking("DatePeriod")
    TrackedDialog("DatePeriod") {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { ClosableDialogTitle(stringResource(Res.string.date_period_dialog_title), onClose = onDismiss) },
            text = {
                FieldTitlesAbove {
                    Column(Modifier.fillMaxWidth().dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md)) {
                        DatePeriodFields(draft, { draft = it }, dates)
                        MtsDialogScrollButtons {
                            DebouncedButton(onClick = {
                                val chosen = draft.normalized()
                                track(chosen)
                                onApply(chosen)
                            }) { ButtonText(stringResource(Res.string.stats_filter_apply)) }
                            DebouncedTextButton(onClick = { draft = null }) { ButtonText(stringResource(Res.string.stats_filter_clear)) }
                        }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}
