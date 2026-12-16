package com.etologic.mahjongtournamentsuite.domain.model

/**
 * The dates that a filter keeps: one year, one month of a year, or the days between two exact dates (Ernesto,
 * 16-dic-2026). Every kind is a range of ISO dates (yyyy-MM-dd), both ends included, so the server reads all of them the
 * same way. A tournament counts by its first day.
 */
sealed interface DatePeriod {
    /** The first day kept, or null for no lower end. */
    val from: String?

    /** The last day kept, or null for no upper end. */
    val to: String?

    data class Year(val year: Int) : DatePeriod {
        override val from: String get() = isoDate(year, 1, 1)
        override val to: String get() = isoDate(year, 12, 31)
    }

    /** One month ([month] 1 to 12) of one year. */
    data class Month(val year: Int, val month: Int) : DatePeriod {
        override val from: String get() = isoDate(year, month, 1)
        override val to: String get() = isoDate(year, month, daysInMonth(year, month))
    }

    /** The days from [from] to [to]. One of them may be null. With both null the period keeps every date. */
    data class Dates(override val from: String?, override val to: String?) : DatePeriod

    /** True when [isoDate] is in the period. A missing date is only kept by a period that keeps every date. */
    fun keeps(isoDate: String?): Boolean {
        val start = from
        val end = to
        if (start == null && end == null) return true
        val date = isoDate?.take(10)?.takeIf { it.length == 10 } ?: return false
        return (start == null || date >= start) && (end == null || date <= end)
    }

    /** A short text that [decode] reads back, such as `y2026`, `m2026-03` or `d2026-03-01_2026-04-15`. */
    fun encode(): String = when (this) {
        is Year -> "y$year"
        is Month -> "m$year-${month.toString().padStart(2, '0')}"
        is Dates -> "d${from.orEmpty()}_${to.orEmpty()}"
    }

    companion object {
        private val ISO_DATE = Regex("""\d{4}-\d{2}-\d{2}""")

        /**
         * The period that [encode] wrote, or null when [text] is empty or not a period. A bare year (`2026`), as the
         * filters kept it before the months and the dates, reads as that year.
         */
        fun decode(text: String?): DatePeriod? {
            val value = text?.trim().orEmpty()
            if (value.isEmpty()) return null
            value.toIntOrNull()?.let { return Year(it) }
            val body = value.drop(1)
            return when (value.first()) {
                'y' -> body.toIntOrNull()?.let(::Year)
                'm' -> {
                    val year = body.substringBefore('-').toIntOrNull()
                    val month = body.substringAfter('-', "").toIntOrNull()?.takeIf { it in 1..12 }
                    if (year != null && month != null) Month(year, month) else null
                }
                'd' -> dates(body.substringBefore('_').takeIf(ISO_DATE::matches), body.substringAfter('_', "").takeIf(ISO_DATE::matches))
                else -> null
            }
        }

        /** The days from [from] to [to], or null when both are null. Ends in the wrong order are swapped. */
        fun dates(from: String?, to: String?): DatePeriod? = when {
            from == null && to == null -> null
            from != null && to != null && from > to -> Dates(to, from)
            else -> Dates(from, to)
        }

        /** The period of the years from [fromYear] to [toYear], as the statistics kept them before 16-dic-2026. */
        fun years(fromYear: Int?, toYear: Int?): DatePeriod? = when {
            fromYear != null && fromYear == toYear -> Year(fromYear)
            else -> dates(fromYear?.let { isoDate(it, 1, 1) }, toYear?.let { isoDate(it, 12, 31) })
        }
    }
}

/** A period without ends keeps everything, as no period at all. */
fun DatePeriod?.normalized(): DatePeriod? = this?.takeUnless { it.from == null && it.to == null }

/** The year and month of an ISO date, or null when it is not one. */
fun isoYearMonth(isoDate: String?): Pair<Int, Int>? {
    val year = isoDate?.take(4)?.toIntOrNull() ?: return null
    val month = isoDate.drop(5).take(2).toIntOrNull()?.takeIf { it in 1..12 } ?: return null
    return year to month
}

internal fun isoDate(year: Int, month: Int, day: Int): String =
    "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"

internal fun daysInMonth(year: Int, month: Int): Int = when (month) {
    2 -> if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 29 else 28
    4, 6, 9, 11 -> 30
    else -> 31
}
