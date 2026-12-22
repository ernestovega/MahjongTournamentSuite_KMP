package com.etologic.mahjongtournamentsuite.domain.telemetry

import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole

/** The events of both apps. A new event needs a line here, so the list stays small and easy to read in GA4. */
object TelemetryEvent {
    const val LOGIN = "login"
    const val LOGOUT = "logout"
    const val PASSWORD_RESET_REQUESTED = "password_reset_requested"

    /** A request failed. The log writer sends it, with [TelemetryParam.ACTION] and [TelemetryParam.REASON]. */
    const val ACTION_FAILED = "action_failed"

    /** The app handled an error that points to a bug. It has a [TelemetryParam.REPORT_ID]. */
    const val APP_ERROR = "app_error"

    /** The app stopped because of an error that nobody handled. It has a [TelemetryParam.REPORT_ID]. */
    const val APP_CRASH = "app_crash"

    const val TOURNAMENT_CREATED = "tournament_created"
    const val TOURNAMENT_DELETED = "tournament_deleted"
    const val TABLE_SAVED = "table_saved"
    const val PLAYERS_IMPORTED = "players_imported"
    const val PLAYERS_EXPORTED = "players_exported"
    const val ACCOUNTS_SENT = "accounts_sent"
    const val STATISTICS_VIEWED = "statistics_viewed"

    /**
     * An administrator or editor tried to change or export something. [TelemetryParam.ACTION] is one word of
     * [TelemetryAction]. [TelemetryParam.OUTCOME] tells if the request worked.
     */
    const val ADMIN_ACTION = "admin_action"

    /** The user opened a dialog. */
    const val DIALOG_VIEW = "dialog_view"

    /** The user opened a tab. */
    const val TAB_VIEW = "tab_view"

    /** How long a screen, a dialog or a tab stayed open. */
    const val VIEW_TIME = "view_time"

    /**
     * How long a screen took to show its content, in [TelemetryParam.MILLISECONDS]. [TelemetryParam.KIND] is "open" for
     * the first load of the screen and "tab" for a later load, for example after a tab change.
     */
    const val SCREEN_LOAD = "screen_load"

    const val HAND_PREVIEWED = "hand_previewed"
    const val HAND_RECORDED = "hand_recorded"
    const val PENALTY_ADDED = "penalty_added"
    const val SEATS_ASSIGNED = "seats_assigned"

    /**
     * The user pressed a button of the Timer. [TelemetryParam.ACTION] is one word of [TelemetryClockAction].
     * [TelemetryParam.KIND] is [TelemetryTimerKind.TOURNAMENT] or [TelemetryTimerKind.INDEPENDENT].
     */
    const val ROUND_CLOCK = "round_clock"

    /** The organizer used Ranking control, the remote of the projected ranking. [TelemetryParam.ACTION] is one word of [TelemetryRankingControlAction]. */
    const val RANKING_CONTROL = "ranking_control"

    /** The tables of Round control. [TelemetryParam.ACTION] is one word of [TelemetryRoundTablesAction]. */
    const val ROUND_CONTROL_TABLES = "round_control_tables"

    /**
     * The organizer used Timer control, the remote of the projected Timer (admin app). [TelemetryParam.ACTION] is one
     * word of [TelemetryTimerControlAction]. A projection also has [TelemetryParam.KIND], one word of
     * [TelemetryTimerKind]; a switch of the alerts has [TelemetryParam.KIND], one word of [TelemetryTimerAlertKind].
     */
    const val TIMER_CONTROL = "timer_control"

    /**
     * A projected Timer showed an alert of a hand over the clock (admin app). [TelemetryParam.KIND] is one word of
     * [TelemetryTimerAlertKind]. Each open projection counts the alert it shows.
     */
    const val TIMER_ALERT_SHOWN = "timer_alert_shown"

    /** The organizer used QR control, the remote of the projected QR of the tables (admin app). [TelemetryParam.ACTION] is one word of [TelemetryQrControlAction]. */
    const val QR_CONTROL = "qr_control"

    /**
     * The person answered a dialog that asks before going on (admin app for now). [TelemetryParam.DIALOG] is the name of the
     * dialog, [TelemetryParam.ACTION] one word of [TelemetryDialogChoice] and [TelemetryParam.SCREEN] the open screen.
     */
    const val DIALOG_CHOICE = "dialog_choice"

    /**
     * The person picked an EMA player in the shared EMA search (both apps). [TelemetryParam.KIND] is one word of
     * [TelemetryEmaPick] and [TelemetryParam.SCREEN] the open screen.
     */
    const val EMA_PLAYER_PICKED = "ema_player_picked"

    /**
     * The person applied the filters of a list or of the statistics (both apps). [TelemetryParam.DIALOG] is the name of
     * the filters dialog, [TelemetryParam.KIND] one word of [TelemetryDatePeriod] (how the dates were chosen) and
     * [TelemetryParam.SCREEN] the open screen. The chosen values themselves are not sent.
     */
    const val FILTERS_APPLIED = "filters_applied"

    /** The support form sent a message. */
    const val SUPPORT_SENT = "support_sent"

    /**
     * The reminder of the own table of the player app. [TelemetryParam.ACTION] is one word of [TelemetryReminderAction].
     * [TelemetryParam.KIND] is one word of [TelemetryReminderMoment].
     */
    const val TABLE_REMINDER = "table_reminder"

    /** The user opened a web page or an app outside the app. [TelemetryParam.KIND] is one word of [TelemetryLink]. */
    const val LINK_OPENED = "link_opened"

    /**
     * The page and the notice of the apps of the web. [TelemetryParam.ACTION] is one word of [TelemetryAppsAction]. A
     * download also has [TelemetryParam.KIND], one word of [TelemetryAppPlatform], and [TelemetryParam.SCOPE], one word
     * of [TelemetryAppsSpot].
     */
    const val APPS = "apps"

    /**
     * The user changed the own profile (both apps). [TelemetryParam.ACTION] is one word of [TelemetryProfileAction].
     * Only a change that worked is counted.
     */
    const val PROFILE_UPDATED = "profile_updated"

    /**
     * The user changed a preference of the app. [TelemetryParam.KIND] is one word of [TelemetryPreference] and
     * [TelemetryParam.ACTION] the new value: `system`, `light` or `dark` for the theme, the language tag for the language.
     */
    const val PREFERENCE_CHANGED = "preference_changed"

    /**
     * A person registered in a tournament, or changed the own registration (player app). [TelemetryParam.ACTION] is
     * one word of [TelemetryRegistrationAction]. Only a change that worked is counted.
     */
    const val REGISTRATION = "registration"

    /** The player app shared the summary of the results of a player as an image (Summary tab of a player). */
    const val RESULTS_SHARED = "results_shared"

    /**
     * The player app shared a ranking as an image (Ranking tab of a tournament). [TelemetryParam.SCOPE] is `now` for
     * the ranking of now, or `round` for the ranking after a past round.
     */
    const val RANKING_SHARED = "ranking_shared"

    /**
     * The person pulled a list down to load it again (both apps, Android, iOS and the web on a touch screen).
     * [TelemetryParam.SCREEN] is the open screen and [TelemetryParam.TAB] its tab, if any.
     */
    const val LIST_REFRESHED = "list_refreshed"

    /**
     * The person tapped a version or an ID and it went to the clipboard (both apps, every platform).
     * [TelemetryParam.KIND] is what was copied (`app_version`, `data_revision`, `table_version`, `report_id`, `user_id`, `ema_number`)
     * and [TelemetryParam.SCREEN] the open screen.
     */
    const val VALUE_COPIED = "value_copied"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(
        REGISTRATION,
        LOGIN,
        LOGOUT,
        PASSWORD_RESET_REQUESTED,
        ACTION_FAILED,
        APP_ERROR,
        APP_CRASH,
        TOURNAMENT_CREATED,
        TOURNAMENT_DELETED,
        TABLE_SAVED,
        PLAYERS_IMPORTED,
        PLAYERS_EXPORTED,
        ACCOUNTS_SENT,
        STATISTICS_VIEWED,
        ADMIN_ACTION,
        DIALOG_VIEW,
        TAB_VIEW,
        VIEW_TIME,
        SCREEN_LOAD,
        HAND_PREVIEWED,
        HAND_RECORDED,
        PENALTY_ADDED,
        SEATS_ASSIGNED,
        ROUND_CLOCK,
        RANKING_CONTROL,
        ROUND_CONTROL_TABLES,
        TIMER_CONTROL,
        TIMER_ALERT_SHOWN,
        QR_CONTROL,
        DIALOG_CHOICE,
        EMA_PLAYER_PICKED,
        FILTERS_APPLIED,
        SUPPORT_SENT,
        TABLE_REMINDER,
        LINK_OPENED,
        APPS,
        PROFILE_UPDATED,
        PREFERENCE_CHANGED,
        RESULTS_SHARED,
        RANKING_SHARED,
        LIST_REFRESHED,
        VALUE_COPIED,
    )
}

object TelemetryParam {
    const val ACTION = "action"
    const val OUTCOME = "outcome"
    const val REASON = "reason"
    const val SCOPE = "scope"
    const val FORMAT = "format"
    const val PLAYERS = "players"
    const val ROUNDS = "rounds"
    const val IS_TEAMS = "is_teams"
    const val HANDS = "hands"
    const val KIND = "kind"
    const val MESSAGE = "message"
    const val SCREEN = "screen"
    const val VIEW = "view"
    const val DIALOG = "dialog"
    const val TAB = "tab"
    const val SECONDS = "seconds"
    const val MILLISECONDS = "ms"

    /** The id of an error. The same id is in the error log of the API. It joins the log with Analytics. */
    const val REPORT_ID = "report_id"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(
        ACTION,
        OUTCOME,
        REASON,
        SCOPE,
        FORMAT,
        PLAYERS,
        ROUNDS,
        IS_TEAMS,
        HANDS,
        KIND,
        MESSAGE,
        SCREEN,
        VIEW,
        DIALOG,
        TAB,
        SECONDS,
        MILLISECONDS,
        REPORT_ID,
    )
}

/** The values of [TelemetryParam.OUTCOME] in `admin_action`. */
object TelemetryOutcome {
    const val OK = "ok"
    const val FAILED = "failed"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(
        OK,
        FAILED,
    )
}

/** The values of [TelemetryParam.ACTION] in `admin_action`. One word for each kind of work in the admin app. */
object TelemetryAction {
    const val TOURNAMENT_RENAMED = "tournament_renamed"
    const val TOURNAMENT_SETTINGS_UPDATED = "tournament_settings_updated"

    /** The hidden results of a tournament were revealed at the prize giving, or hidden again. */
    const val RESULTS_VISIBILITY_CHANGED = "results_visibility_changed"

    /** The prizes of a tournament were set or changed: on its creation with prizes, or in its settings. */
    const val PRIZES_UPDATED = "prizes_updated"

    /** The poster of a tournament was uploaded, changed or removed. */
    const val POSTER_UPDATED = "poster_updated"
    const val PLAYER_ASSIGNED = "player_assigned"
    const val PLAYER_UNASSIGNED = "player_unassigned"
    const val PLAYER_SUBSTITUTED = "player_substituted"
    const val SUBSTITUTION_CLEARED = "substitution_cleared"
    const val TEAM_UPDATED = "team_updated"
    const val EMAILS_SAVED = "emails_saved"
    const val ID_CARDS_EXPORTED = "id_cards_exported"
    const val ID_LIST_EXPORTED = "id_list_exported"
    const val TABLE_QR_EXPORTED = "table_qr_exported"
    const val SCORE_SHEETS_EXPORTED = "score_sheets_exported"
    const val ID_CARD_PROOF_CREATED = "id_card_proof_created"
    const val EMA_REPORT_EXPORTED = "ema_report_exported"
    const val ACCOUNT_CREATED = "account_created"
    const val ACCOUNT_UPDATED = "account_updated"
    const val ACCOUNT_DISABLED = "account_disabled"
    const val ACCOUNT_ENABLED = "account_enabled"
    const val ACCOUNT_DELETED = "account_deleted"
    const val ACCOUNT_PHOTO_UPDATED = "account_photo_updated"
    const val ACCOUNT_PHOTO_REMOVED = "account_photo_removed"

    /** A club admin took an account out of its organizations, maybe with a request to the super admins. */
    const val ACCOUNT_REMOVED_FROM_ORGANIZATIONS = "account_removed_from_organizations"
    const val ACCOUNT_REQUEST_APPROVED = "account_request_approved"
    const val ACCOUNT_REQUEST_REJECTED = "account_request_rejected"

    /** The custom role or the single permissions of an account changed. */
    const val ACCOUNT_PERMISSIONS_UPDATED = "account_permissions_updated"
    const val ROLE_CREATED = "role_created"
    const val ROLE_UPDATED = "role_updated"
    const val ROLE_DELETED = "role_deleted"
    const val ORGANIZATION_CREATED = "organization_created"
    const val ORGANIZATION_UPDATED = "organization_updated"
    const val ORGANIZATION_DELETED = "organization_deleted"
    const val REGISTRY_PLAYER_CREATED = "registry_player_created"
    const val REGISTRY_PLAYER_UPDATED = "registry_player_updated"
    const val REGISTRY_PHOTO_UPDATED = "registry_photo_updated"
    const val REGISTRY_PLAYERS_DELETED = "registry_players_deleted"
    const val TABLE_RESET = "table_reset"

    /** The manual control of a round (the plan B of the Timer) changed. */
    const val ROUND_CONTROL_CHANGED = "round_control_changed"

    /** The tables checked in Round control were marked as completed at once. */
    const val TABLES_COMPLETED = "tables_completed"

    /** The registrations of a tournament, before its draw. */
    const val REGISTRATION_ADDED = "registration_added"
    const val REGISTRATION_UPDATED = "registration_updated"
    const val REGISTRATION_REMOVED = "registration_removed"
    const val REGISTRATION_SETTINGS_UPDATED = "registration_settings_updated"

    /** The fee of the registration (or its currency) changed. */
    const val REGISTRATION_FEE_UPDATED = "registration_fee_updated"

    /** An extra option of the form (the lunch, the dinner...) was added, changed, moved or removed. */
    const val REGISTRATION_EXTRA_ADDED = "registration_extra_added"
    const val REGISTRATION_EXTRA_UPDATED = "registration_extra_updated"
    const val REGISTRATION_EXTRA_MOVED = "registration_extra_moved"
    const val REGISTRATION_EXTRA_REMOVED = "registration_extra_removed"

    /** The people already registered got an email about a new extra option. */
    const val REGISTRATION_EXTRAS_NOTIFIED = "registration_extras_notified"
    const val REGISTRATIONS_IMPORTED = "registrations_imported"

    /** The organizer accepted the terms to read the food restrictions of the people (GDPR). */
    const val FOOD_TERMS_ACCEPTED = "food_terms_accepted"

    /** The list of the registrations went to a CSV file, the same format that the import reads. */
    const val REGISTRATIONS_EXPORTED = "registrations_exported"

    /** The draw of a tournament with registrations, with the confirmed people. */
    const val DRAW_MADE = "draw_made"

    /** The number of players of a tournament changed before its first hand, with a new draw. */
    const val PLAYER_COUNT_CHANGED = "player_count_changed"

    /** Players left a tournament that had started: the rounds left were drawn again. */
    const val PLAYERS_LEFT = "players_left"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(
        TOURNAMENT_RENAMED,
        TOURNAMENT_SETTINGS_UPDATED,
        RESULTS_VISIBILITY_CHANGED,
        PRIZES_UPDATED,
        POSTER_UPDATED,
        PLAYER_ASSIGNED,
        PLAYER_UNASSIGNED,
        PLAYER_SUBSTITUTED,
        SUBSTITUTION_CLEARED,
        TEAM_UPDATED,
        EMAILS_SAVED,
        ID_CARDS_EXPORTED,
        ID_LIST_EXPORTED,
        TABLE_QR_EXPORTED,
        SCORE_SHEETS_EXPORTED,
        ID_CARD_PROOF_CREATED,
        EMA_REPORT_EXPORTED,
        ACCOUNT_CREATED,
        ACCOUNT_UPDATED,
        ACCOUNT_DISABLED,
        ACCOUNT_ENABLED,
        ACCOUNT_DELETED,
        ACCOUNT_PHOTO_UPDATED,
        ACCOUNT_PHOTO_REMOVED,
        ACCOUNT_REMOVED_FROM_ORGANIZATIONS,
        ACCOUNT_REQUEST_APPROVED,
        ACCOUNT_REQUEST_REJECTED,
        ACCOUNT_PERMISSIONS_UPDATED,
        ROLE_CREATED,
        ROLE_UPDATED,
        ROLE_DELETED,
        ORGANIZATION_CREATED,
        ORGANIZATION_UPDATED,
        ORGANIZATION_DELETED,
        REGISTRY_PLAYER_CREATED,
        REGISTRY_PLAYER_UPDATED,
        REGISTRY_PHOTO_UPDATED,
        REGISTRY_PLAYERS_DELETED,
        TABLE_RESET,
        ROUND_CONTROL_CHANGED,
        TABLES_COMPLETED,
        REGISTRATION_ADDED,
        REGISTRATION_UPDATED,
        REGISTRATION_REMOVED,
        REGISTRATION_SETTINGS_UPDATED,
        REGISTRATION_FEE_UPDATED,
        REGISTRATION_EXTRA_ADDED,
        REGISTRATION_EXTRA_UPDATED,
        REGISTRATION_EXTRA_MOVED,
        REGISTRATION_EXTRA_REMOVED,
        REGISTRATION_EXTRAS_NOTIFIED,
        REGISTRATIONS_IMPORTED,
        FOOD_TERMS_ACCEPTED,
        REGISTRATIONS_EXPORTED,
        DRAW_MADE,
        PLAYER_COUNT_CHANGED,
        PLAYERS_LEFT,
    )
}

/** The values of [TelemetryParam.ACTION] in `registration`. */
object TelemetryRegistrationAction {
    /** The person registered. With an account the place is confirmed; without one, the email link comes next. */
    const val REGISTERED = "registered"

    /** The link of the email confirmed the registration. */
    const val CONFIRMED = "confirmed"
    const val CANCELLED = "cancelled"
    const val FOOD_UPDATED = "food_updated"

    /** The person changed its answers to the extra options (the lunch, the dinner...). */
    const val EXTRAS_UPDATED = "extras_updated"
    const val TEAM_CREATED = "team_created"
    const val TEAM_RENAMED = "team_renamed"
    const val TEAM_LEFT = "team_left"
    const val TEAM_MEMBER_ADDED = "team_member_added"
    const val TEAM_MEMBER_REMOVED = "team_member_removed"

    /** A person without an EMA number registered, with the number pending. */
    const val NO_EMA_REGISTERED = "no_ema_registered"

    /** A person from another country wrote the EMA number that its federation gave it. */
    const val EMA_NUMBER_SENT = "ema_number_sent"

    /** The form asked to sign in, because the EMA number has an account, and the person pressed Sign in. */
    const val SIGN_IN_ASKED = "sign_in_asked"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(
        REGISTERED,
        CONFIRMED,
        CANCELLED,
        FOOD_UPDATED,
        EXTRAS_UPDATED,
        TEAM_CREATED,
        TEAM_RENAMED,
        TEAM_LEFT,
        TEAM_MEMBER_ADDED,
        TEAM_MEMBER_REMOVED,
        NO_EMA_REGISTERED,
        EMA_NUMBER_SENT,
        SIGN_IN_ASKED,
    )
}

/** The values of [TelemetryParam.ACTION] in `round_clock`: the buttons of the Timer. */
object TelemetryClockAction {
    /** The gong, or Play after a pause, when the round had not started. */
    const val STARTED = "started"
    const val PAUSED = "paused"
    const val RESUMED = "resumed"

    /** "The round started N minutes ago". */
    const val STARTED_AGO = "started_ago"

    /** "Set time": the minutes left. */
    const val TIME_SET = "time_set"
    const val RESET = "reset"

    /** Stop: the round ends before its time is over. */
    const val STOPPED = "stopped"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(STARTED, PAUSED, RESUMED, STARTED_AGO, TIME_SET, RESET, STOPPED)
}

/** The values of [TelemetryParam.ACTION] in `ranking_control`: the controls of Ranking control (Ernesto, 2026-11-27). */
/** The words of [TelemetryEvent.ROUND_CONTROL_TABLES]. */
object TelemetryRoundTablesAction {
    /** Review went to the first round that still has open tables. */
    const val REVIEWED = "reviewed"

    /** "Select open tables" checked every open table of the round. */
    const val ALL_SELECTED = "all_selected"

    /** The button of the clock card opened Timer control, where the clock lives. */
    const val CLOCK_OPENED = "clock_opened"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(REVIEWED, ALL_SELECTED, CLOCK_OPENED)
}

object TelemetryRankingControlAction {
    /** The button that opens the projected ranking in its own window or tab. */
    const val PROJECTION_OPENED = "projection_opened"
    const val PLAYED = "played"
    const val PAUSED = "paused"

    /** A list of the ranking chosen to show now. */
    const val LIST_SHOWN = "list_shown"

    /** One more place of the hidden top three: third, second, then first. */
    const val PLACE_REVEALED = "place_revealed"

    /** A revealed place hidden again, with the better ones revealed after it. */
    const val PLACE_HIDDEN = "place_hidden"
    const val TOP_THREE_SHOWN = "top_three_shown"
    const val TOP_THREE_HIDDEN = "top_three_hidden"

    /** While the public cannot see the results: the room may see the ranking, or not any more. */
    const val HIDDEN_RESULTS_SHOWN = "hidden_results_shown"
    const val HIDDEN_RESULTS_HIDDEN = "hidden_results_hidden"

    /** How a list shows its top three changed. */
    const val PODIUM_MODE_CHANGED = "podium_mode_changed"

    /** The ranking of another round chosen to show. */
    const val ROUND_CHANGED = "round_changed"

    /** One screen back or on, by hand. */
    const val PAGE_STEPPED = "page_stepped"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(
        PROJECTION_OPENED,
        PLAYED,
        PAUSED,
        LIST_SHOWN,
        PLACE_REVEALED,
        PLACE_HIDDEN,
        TOP_THREE_SHOWN,
        TOP_THREE_HIDDEN,
        HIDDEN_RESULTS_SHOWN,
        HIDDEN_RESULTS_HIDDEN,
        PODIUM_MODE_CHANGED,
        ROUND_CHANGED,
        PAGE_STEPPED,
    )
}

/** The values of [TelemetryParam.ACTION] in `timer_control`: the controls of Timer control. */
object TelemetryTimerControlAction {
    /** The button that opens the projected Timer, or one more projection. */
    const val PROJECTION_OPENED = "projection_opened"

    /** A switch of the alerts of the hands turned on, or off. */
    const val ALERT_ON = "alert_on"
    const val ALERT_OFF = "alert_off"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(PROJECTION_OPENED, ALERT_ON, ALERT_OFF)
}

/** The values of [TelemetryParam.KIND] in `timer_alert_shown` and in the switches of `timer_control`. */
object TelemetryTimerAlertKind {
    const val BEST_HAND = "best_hand"
    const val CHICKEN_HAND = "chicken_hand"

    /** Biggest payout: what the winner of a hand gets paid. */
    const val BEST_HAND_SCORE = "best_hand_score"
    const val BEST_TABLE_SCORE = "best_table_score"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(BEST_HAND, CHICKEN_HAND, BEST_HAND_SCORE, BEST_TABLE_SCORE)
}

/** The values of [TelemetryParam.ACTION] in `qr_control`. */
object TelemetryQrControlAction {
    /** The button that opens the projected QR, or one more projection. */
    const val PROJECTION_OPENED = "projection_opened"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(PROJECTION_OPENED)
}

/** The values of [TelemetryParam.ACTION] in `dialog_choice`: the button the person chose. */
object TelemetryDialogChoice {
    const val SAVE = "save"
    const val DISCARD = "discard"
    const val CANCEL = "cancel"

    /** Hands without Done: mark them done and save. */
    const val MARK_DONE_AND_SAVE = "mark_done_and_save"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(SAVE, DISCARD, CANCEL, MARK_DONE_AND_SAVE)
}

/** The values of [TelemetryParam.KIND] in `ema_player_picked`: how the person picked the EMA player. */
object TelemetryEmaPick {
    /** A tap or a click on a suggestion. */
    const val SUGGESTION = "suggestion"

    /** Enter picked the first suggestion. */
    const val ENTER = "enter"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(SUGGESTION, ENTER)
}

/** The values of [TelemetryParam.KIND] in `filters_applied`: how the filter chose its dates. */
object TelemetryDatePeriod {
    /** No date filter. */
    const val ANY = "any"

    /** One year. */
    const val YEAR = "year"

    /** One month of a year. */
    const val MONTH = "month"

    /** Between two exact dates, or from or until one. */
    const val DATES = "dates"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(ANY, YEAR, MONTH, DATES)
}

/** The values of [TelemetryParam.KIND] in `round_clock`. */
object TelemetryTimerKind {
    /** The Timer of a tournament: its clock is on the server. */
    const val TOURNAMENT = "tournament"

    /** The Timer without a tournament, from the tournament list. Its clock lives only on the device. */
    const val INDEPENDENT = "independent"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(TOURNAMENT, INDEPENDENT)
}

/** The values of [TelemetryParam.ACTION] in `table_reminder`. */
object TelemetryReminderAction {
    const val SHOWN = "shown"

    /** The player pressed the button that opens the table. */
    const val OPENED = "opened"

    /** The player closed the reminder. */
    const val CLOSED = "closed"

    /** The player pressed the floating button "Go to my table" while the round plays. */
    const val BUTTON = "button"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(SHOWN, OPENED, CLOSED, BUTTON)
}

/** The values of [TelemetryParam.KIND] in `table_reminder`: what the reminder said when the player saw it. */
object TelemetryReminderMoment {
    const val STARTS_SOON = "starts_soon"
    const val AWAITING_GONG = "awaiting_gong"
    const val PLAYING = "playing"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(STARTS_SOON, AWAITING_GONG, PLAYING)
}

/** The values of [TelemetryParam.ACTION] in `apps`. */
object TelemetryAppsAction {
    /** A button that opens a store or downloads an installer. */
    const val DOWNLOAD = "download"

    /** The notice of the apps closed until the next visit. */
    const val NOTICE_CLOSED = "notice_closed"

    /** "Don't show again" in the notice of the apps. */
    const val NOTICE_HIDDEN = "notice_hidden"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(DOWNLOAD, NOTICE_CLOSED, NOTICE_HIDDEN)
}

/** The values of [TelemetryParam.KIND] in `apps`: the app that the user downloads. */
object TelemetryAppPlatform {
    const val ANDROID = "android"
    const val IOS = "ios"
    const val MAC = "mac"

    /** The DMG for Intel Macs. */
    const val MAC_INTEL = "mac_intel"
    const val WINDOWS = "windows"
    const val LINUX = "linux"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(ANDROID, IOS, MAC, MAC_INTEL, WINDOWS, LINUX)
}

/** The values of [TelemetryParam.SCOPE] in `apps`: where the button of the download was. */
object TelemetryAppsSpot {
    /** The app of the device of the browser, first and big. */
    const val FEATURED = "featured"

    /** One of the other systems. */
    const val OTHER = "other"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(FEATURED, OTHER)
}

/** The values of [TelemetryParam.KIND] in `link_opened`: which page outside the app opened. */
object TelemetryLink {
    const val PRIVACY_POLICY = "privacy_policy"
    const val VERSIONS = "versions"
    const val SCREENSHOT_GALLERY = "screenshot_gallery"
    const val API_DOCS = "api_docs"

    /** The health check of the backend API (DEV menu). */
    const val API_HEALTH = "api_health"

    /** The documentation of the architecture on GitHub (DEV menu). */
    const val ARCHITECTURE_DOCS = "architecture_docs"
    const val STAGING = "staging"

    /** The page of the apps of the web, from the DEV menu of the admin app. */
    const val DOWNLOADS = "downloads"
    const val GREEN_BOOK = "green_book"

    /** A download of an app from the page of the apps of the web (Google Play, App Store, GitHub). */
    const val APP_DOWNLOAD = "app_download"

    /** The map of the venue of a tournament. */
    const val VENUE_MAP = "venue_map"

    /** An email to the organizer of a tournament. */
    const val ORGANIZER_EMAIL = "organizer_email"

    /** The web site of an organizer of a tournament (a club or a federation). */
    const val ORGANIZER_WEBSITE = "organizer_website"

    /** The source of the list of combinations (the site of Martin Persson). */
    const val COMBINATIONS_SOURCE = "combinations_source"

    /** The page of a work in the credits (the gong, Twemoji). The tiles keep [COMBINATIONS_SOURCE]. */
    const val CREDITS_SOURCE = "credits_source"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(
        PRIVACY_POLICY,
        VERSIONS,
        SCREENSHOT_GALLERY,
        API_DOCS,
        API_HEALTH,
        ARCHITECTURE_DOCS,
        STAGING,
        DOWNLOADS,
        GREEN_BOOK,
        APP_DOWNLOAD,
        VENUE_MAP,
        ORGANIZER_EMAIL,
        ORGANIZER_WEBSITE,
        COMBINATIONS_SOURCE,
        CREDITS_SOURCE,
    )
}

/** The values of [TelemetryParam.ACTION] in `profile_updated`. */
object TelemetryProfileAction {
    const val ALIAS = "alias"
    const val PHOTO_UPDATED = "photo_updated"
    const val PHOTO_REMOVED = "photo_removed"

    /** The person shows its photo publicly again, or hides it. */
    const val PHOTO_SHOWN = "photo_shown"
    const val PHOTO_HIDDEN = "photo_hidden"
    const val ACCOUNT_DELETED = "account_deleted"

    /** The person changed the food restrictions of its profile, outside a registration. */
    const val FOOD_UPDATED = "food_updated"

    /** The person copied its food restrictions to other registrations of its own (it picked them in the dialog). */
    const val FOOD_COPIED = "food_copied"

    /** A super admin changed the own EMA number in the profile. */
    const val EMA_ID = "ema_id"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(ALIAS, PHOTO_UPDATED, PHOTO_REMOVED, PHOTO_SHOWN, PHOTO_HIDDEN, ACCOUNT_DELETED, FOOD_UPDATED, FOOD_COPIED, EMA_ID)
}

/** The values of [TelemetryParam.KIND] in `preference_changed`. */
object TelemetryPreference {
    const val THEME = "theme"
    const val LANGUAGE = "language"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(THEME, LANGUAGE)
}

object TelemetryProperty {
    const val APP = "app"
    const val PLATFORM = "platform"
    const val ENVIRONMENT = "env"
    const val ROLE = "role"
    const val LANGUAGE = "language"

    /** Every value of this object. A test checks it against the rules of GA4. */
    val all: List<String> = listOf(
        APP,
        PLATFORM,
        ENVIRONMENT,
        ROLE,
        LANGUAGE,
    )
}

/** Counts [event] when the request worked. A failure is already counted by the log writer of the data module. */
fun <T> AppResult<T>.track(telemetry: Telemetry, event: String, params: Map<String, Any> = emptyMap()): AppResult<T> {
    if (this is AppResult.Success) telemetry.event(event, params)
    return this
}

/**
 * Counts one `admin_action` for every try, with the outcome `ok` or `failed`. The reason of a failure is in the
 * `action_failed` event that the log writer of the data module sends.
 */
fun <T> AppResult<T>.trackAction(telemetry: Telemetry, action: String): AppResult<T> {
    val outcome = if (this is AppResult.Success) TelemetryOutcome.OK else TelemetryOutcome.FAILED
    telemetry.event(TelemetryEvent.ADMIN_ACTION, mapOf(TelemetryParam.ACTION to action, TelemetryParam.OUTCOME to outcome))
    return this
}

/** The role that GA4 uses to split the users. An account with several roles counts as the strongest one. */
fun Collection<GlobalUserRole>.telemetryRole(): String = when {
    GlobalUserRole.SUPER_ADMIN in this -> "super_admin"
    GlobalUserRole.CLUB_ADMIN in this -> "club_admin"
    GlobalUserRole.EDITOR in this -> "editor"
    else -> "player"
}

/** The kinds of view that the app measures. The value goes in [TelemetryParam.KIND] of `view_time`. */
object TelemetryViewKind {
    const val SCREEN = "screen"
    const val DIALOG = "dialog"
    const val TAB = "tab"
}
