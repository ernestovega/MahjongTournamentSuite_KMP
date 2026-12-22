package com.etologic.mahjongtournamentsuite.domain.model

import kotlin.math.abs

/**
 * The fee of the registrations and the extra options of the form, such as the lunch or the dinner of the tournament.
 * The same rules as the server (firebase/functions/src/services/registrationExtras.ts). See docs/registrations.md,
 * "Fee and extra options".
 */
enum class RegistrationExtraType {
    /** A question of yes or no: "Gala dinner". Its two options are [RegistrationExtra.YES] and [RegistrationExtra.NO]. */
    YES_NO,

    /** One option of a list: "Menu: meat, fish, vegetarian". */
    ONE,

    /** Any options of a list: "Days of lunch: Saturday, Sunday". */
    MANY,

    /** A free text: "When do you arrive?". */
    TEXT,
}

data class RegistrationExtraOption(
    val id: String,
    /** Empty for the two options of a YES_NO question: the apps write yes and no. */
    val label: String = "",
    /** What the option adds to the fee, in cents. Negative takes from it: "No lunch: −15 €". */
    val priceCents: Long = 0,
)

data class RegistrationExtra(
    /** Empty for a new option: the server gives it its id. */
    val id: String = "",
    val title: String,
    val description: String = "",
    val type: RegistrationExtraType,
    val options: List<RegistrationExtraOption> = emptyList(),
    /** The options that the form of a new registration marks at first. */
    val defaultOptionIds: List<String> = emptyList(),
    /** The person must answer it to register. */
    val required: Boolean = false,
    /** The last day (yyyy-MM-dd, inclusive) when the person changes its answer. Null: until the tournament starts. */
    val changeUntil: String? = null,
    /** The id of an earlier YES_NO question: this one shows only when the answer to that one is yes. */
    val dependsOn: String? = null,
) {
    fun option(id: String): RegistrationExtraOption? = options.firstOrNull { it.id == id }

    companion object {
        const val YES = "yes"
        const val NO = "no"
        const val MAX_FIELDS = 20
        const val MAX_OPTIONS = 20
        const val MAX_TITLE_LENGTH = 80
        const val MAX_DESCRIPTION_LENGTH = 300
        const val MAX_OPTION_LENGTH = 60
        const val MAX_TEXT_LENGTH = 300

        /** The two options of a yes or no question, with their prices. */
        fun yesNoOptions(yesCents: Long = 0, noCents: Long = 0) = listOf(
            RegistrationExtraOption(YES, priceCents = yesCents),
            RegistrationExtraOption(NO, priceCents = noCents),
        )
    }
}

/** The answer of a person to one extra option: the marked options, or the text of a TEXT question. */
data class RegistrationExtraAnswer(
    val optionIds: List<String> = emptyList(),
    val text: String = "",
) {
    val isEmpty: Boolean get() = optionIds.isEmpty() && text.isBlank()
}

/** The fee, the currency and the extra options of a tournament, as the organizer saves them. */
data class RegistrationOptions(
    val feeCents: Long? = null,
    val currency: String = DEFAULT_REGISTRATION_CURRENCY,
    val extras: List<RegistrationExtra> = emptyList(),
    /** What the fee includes, one line each, such as "Lunch on Saturday" (Ernesto, 22-dic-2026). */
    val includes: List<String> = emptyList(),
    /** The people already registered get an email with the new options. */
    val notify: Boolean = false,
)

data class RegistrationOptionsResult(
    val settings: RegistrationSettings,
    /** How many emails told the people about the new options. */
    val notified: Int,
)

const val DEFAULT_REGISTRATION_CURRENCY = "EUR"

/** The currencies that the organizer picks from, the European ones first. */
val REGISTRATION_CURRENCIES = listOf("EUR", "GBP", "CHF", "DKK", "SEK", "NOK", "PLN", "CZK", "HUF", "RON", "UAH", "RUB", "USD", "JPY", "CNY")

object RegistrationExtras {
    /** The questions that the person sees with these answers: a question that depends on a "no" or on nothing is hidden. */
    fun visible(fields: List<RegistrationExtra>, answers: Map<String, RegistrationExtraAnswer>): List<RegistrationExtra> {
        val visible = mutableListOf<RegistrationExtra>()
        for (field in fields) {
            val parent = field.dependsOn
            if (parent != null && (visible.none { it.id == parent } || answers[parent]?.optionIds?.contains(RegistrationExtra.YES) != true)) continue
            visible += field
        }
        return visible
    }

    /** The answers of the form of a new registration: the options that the organizer marks at first. */
    fun defaults(fields: List<RegistrationExtra>): Map<String, RegistrationExtraAnswer> = fields.filter { it.defaultOptionIds.isNotEmpty() }.associate { it.id to RegistrationExtraAnswer(optionIds = it.defaultOptionIds) }

    /** Only the answers of the visible questions, without the empty ones: what the app sends. */
    fun clean(fields: List<RegistrationExtra>, answers: Map<String, RegistrationExtraAnswer>): Map<String, RegistrationExtraAnswer> = visible(fields, answers).mapNotNull { field ->
        answers[field.id]?.let { answer -> RegistrationExtraAnswer(answer.optionIds, answer.text.trim()) }?.takeUnless { it.isEmpty }?.let { field.id to it }
    }.toMap()

    /** The first visible required question without an answer, or null when the form is complete. */
    fun firstMissing(fields: List<RegistrationExtra>, answers: Map<String, RegistrationExtraAnswer>): RegistrationExtra? = visible(fields, answers).firstOrNull { it.required && answers[it.id]?.isEmpty != false }

    /** The fee and the prices of the marked options of the visible questions, in cents. Null without fee and without prices. */
    fun totalCents(feeCents: Long?, fields: List<RegistrationExtra>, answers: Map<String, RegistrationExtraAnswer>): Long? {
        var total = feeCents ?: 0
        var priced = feeCents != null
        for (field in visible(fields, answers)) {
            val marked = answers[field.id]?.optionIds.orEmpty()
            for (option in field.options) {
                if (option.priceCents != 0L && option.id in marked) {
                    total += option.priceCents
                    priced = true
                }
            }
        }
        return if (priced) total else null
    }

    /** True when the person can no longer change the answer on the local date [today] (yyyy-MM-dd) of the venue. */
    fun isLocked(field: RegistrationExtra, today: String, eventStartDate: String?): Boolean {
        if (!eventStartDate.isNullOrBlank() && today >= eventStartDate) return true
        val until = field.changeUntil ?: return false
        return today > until
    }

    /** True when the tournament asks for anything: a fee or an extra option. */
    fun hasAny(settings: RegistrationSettings?): Boolean = settings != null && (settings.feeCents != null || settings.extras.isNotEmpty())

    /**
     * How many people marked each option of [field], in the order of its options. Only the people who see the
     * question count. A TEXT question gives one count: the people who wrote something.
     */
    fun counts(field: RegistrationExtra, fields: List<RegistrationExtra>, answers: List<Map<String, RegistrationExtraAnswer>>): List<Pair<String, Int>> {
        val seen = answers.filter { person -> visible(fields, person).any { it.id == field.id } }
        if (field.type == RegistrationExtraType.TEXT) return listOf("" to seen.count { it[field.id]?.text?.isNotBlank() == true })
        return field.options.map { option -> option.id to seen.count { it[field.id]?.optionIds?.contains(option.id) == true } }
    }
}

/**
 * An amount of money for the people: "60 €", "12.50 €", "£60", "$60", "60 CHF". The decimals show only when they
 * are not zero. [decimalSeparator] follows the language of the app.
 */
fun formatMoney(cents: Long, currency: String, decimalSeparator: Char = ','): String {
    val sign = if (cents < 0) "−" else ""
    val units = abs(cents) / 100
    val rest = abs(cents) % 100
    val number = if (rest == 0L) "$units" else "$units$decimalSeparator${rest.toString().padStart(2, '0')}"
    return when (currency) {
        "EUR" -> "$sign$number €"
        "GBP" -> "$sign£$number"
        "USD" -> "$sign$$number"
        "JPY" -> "$sign¥$number"
        "CNY" -> "$sign¥$number"
        else -> "$sign$number $currency"
    }
}

/** The symbol of a currency for a small mark: "€", "£", "$", "¥", or the code itself ("CHF"). */
fun currencySymbol(currency: String): String = when (currency) {
    "EUR" -> "€"
    "GBP" -> "£"
    "USD" -> "$"
    "JPY", "CNY" -> "¥"
    else -> currency
}

/** A price that adds or takes: "+35 €", "−15 €", the sign stuck to the number (Ernesto, 22-dic-2026). Empty for zero. */
fun formatPriceChange(cents: Long, currency: String, decimalSeparator: Char = ','): String = when {
    cents > 0 -> "+${formatMoney(cents, currency, decimalSeparator)}"
    cents < 0 -> "−${formatMoney(-cents, currency, decimalSeparator)}"
    else -> ""
}

/** Reads an amount that a person typed ("60", "12,5", "12.50", "-15") into cents, or null when it is not one. */
fun parseMoneyCents(text: String): Long? {
    val clean = text.trim().replace('−', '-').replace(" ", "").replace(',', '.')
    if (clean.isEmpty()) return null
    if (!Regex("^-?\\d{1,6}(\\.\\d{1,2})?$").matches(clean)) return null
    val negative = clean.startsWith("-")
    val parts = clean.removePrefix("-").split('.')
    val units = parts[0].toLong()
    val decimals = parts.getOrNull(1)?.padEnd(2, '0')?.toLong() ?: 0
    val cents = units * 100 + decimals
    return if (negative) -cents else cents
}

/** The amount as a person types it again: "60", "12.5" → "12,50". */
fun moneyInput(cents: Long, decimalSeparator: Char = ','): String {
    val sign = if (cents < 0) "-" else ""
    val units = abs(cents) / 100
    val rest = abs(cents) % 100
    return if (rest == 0L) "$sign$units" else "$sign$units$decimalSeparator${rest.toString().padStart(2, '0')}"
}
