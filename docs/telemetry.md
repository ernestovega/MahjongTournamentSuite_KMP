# Telemetry: Analytics and error log

Both apps send usage data to Firebase Analytics (GA4). They send errors with their stack trace to our own error log in Firestore.
Both are anonymous and optional. The app asks once; after "Decline" it works the same and sends nothing.

## What each platform sends

| App | Platform | Analytics | Error log |
| --- | --- | --- | --- |
| Admin and player | Android | Firebase SDK | Handled errors at once. A crash at the next start. |
| Admin and player | Web | Firebase JS SDK (`telemetry.js`) | Handled errors at once. A crash at once, from `telemetry.js`. |
| Admin | Desktop | GA4 Measurement Protocol | Handled errors at once. A crash at the next start. |

Crashlytics is not used, because it has no web or desktop version.
Nothing is sent until the settings of the platform are filled in. The apps build and run without them.
A platform without Analytics settings also sends no error log and shows no consent screen.

## Consent

- On the first start the app shows the screen "Anonymous analytics": one short question that asks for help (a happy face
  on Accept, Ernesto 2026-11-27), and "More details" folds out
  why, what and where the data goes. "Accept" and "Decline" are the same size (GDPR art. 7(4), App Store 5.1.1).
- Both answers open the app. After "Decline" nothing is sent: no events, no error log, and on the web the SDK is not
  even loaded. The app does not ask again (`Telemetry.hasAnswered`).
- The answer is saved on the device. Android: `SharedPreferences` file `mts_telemetry`. iOS: `NSUserDefaults` key
  `mts.telemetry.consent`. Web: `localStorage` key `mtsAnalyticsConsent` (`"1"` or `"0"`). Desktop: Java preferences.
- The profile dialog has the red text button "Anonymous analytics" among the account actions under the line (not a
  switch, Ernesto 2026-11-27). It opens the same screen again; "Decline" stops the data at once and "Accept" turns it
  back on. The app stays open. On the web, declining also removes the `_ga` cookies of Google Analytics.
- On Android, `firebase_analytics_collection_enabled` is `false` in the manifest. Collection starts only after the user accepts.
- The Android app has no advertising ID: the manifest removes the `AD_ID` permission that Firebase Analytics adds and sets
  `google_analytics_adid_collection_enabled` to `false`. Analytics count users by the app instance id. In Play Console the
  advertising ID declaration is "No".
- The Android UI tests save the consent before they start the app, so builds with Firebase settings still run them.

## Rules for the data

- The apps send no email, no name, no EMA id and no tournament id.
- A parameter holds a fixed word or a count.
- The user properties are `app`, `platform`, `env`, `role` and `language`.
- `app` is `admin` or `player`. On Android one app holds both parts, so `app` is the part that is open: each part starts its telemetry again when the user switches (`AndroidPlatformContext.currentApp`).
- `env` is `prod`, `dev` or `debug`. Filter the reports on `env = prod`.
- The server removes emails, long numbers and tokens from the text of an error report before it saves it.

## Events

| Event | When | Parameters |
| --- | --- | --- |
| `screen_view` | The user opens a screen | `firebase_screen`: the name of the route, for example `Tournaments`, `Tournament`, `Tables`, `Players`, `Statistics`, `Timer`. The Timer without a tournament is `IndependentTimer`; the window that projects the QR of a tournament is `TableQrProjection` |
| `dialog_view` | A dialog opens | `dialog`, `screen` |
| `tab_view` | A tab is selected | `tab`, `screen` |
| `view_time` | A screen, dialog or tab closes | `kind` (`screen`, `dialog` or `tab`), `view`, `screen`, `seconds` |
| `screen_load` | A screen shows its content after loading | `kind` (`open` for the first load of the screen, `tab` for a later load such as a tab change), `screen`, `tab` (the open tab, if any), `ms` |
| `list_refreshed` | The person pulled a list down to load it again (both apps, on Android, iOS and the web on a touch screen) | `screen`, `tab` (the open tab, if any) |
| `value_copied` | The person tapped a version or an ID and it went to the clipboard, with a short notice (both apps, every platform) | `kind` (`app_version`, `data_revision`, `table_version`, `report_id`, `user_id`, `ema_number`), `screen` |
| `login`, `logout` | Sign in worked, sign out | none |
| `password_reset_requested` | A reset email went out | `kind=bulk`, `players` for the mass reset. `kind=single`, `players=1` for the reset of one account in Users. Nothing for the reset of the sign-in screen |
| `tournament_created` | A tournament is created | `players`, `rounds`, `is_teams` |
| `tournament_deleted` | A tournament is deleted | none |
| `table_saved` | An editor saves a table | `hands` |
| `players_imported`, `players_exported` | Import or export of players | `format`: `csv` or `xlsx` |
| `accounts_sent` | Invite or reminder to players | `players` |
| `statistics_viewed` | Statistics load | `scope`: `tournament`, `overview`, `group`, `person`, `me` |
| `admin_action` | An administrator or editor tries to change or export something (admin app). One event for each try | `action`, one word of the list below. `outcome`: `ok` or `failed` |
| `hand_previewed`, `hand_recorded`, `penalty_added` | A player enters a hand (player app) | `hands` for penalties |
| `seats_assigned` | A player sets the seats of the table before the first hand (player app) | |
| `round_clock` | A button of the Timer (admin app) | `action`: `started` (the gong), `paused`, `resumed`, `started_ago` ("The round started N minutes ago"), `time_set`, `reset`, `stopped` (the round ends before its time). `kind`: `tournament` or `independent`. The confirmation of a reset of a round with hands is not counted again |
| `ranking_control` | A control of Ranking control, the remote of the projected ranking (admin app, desktop and web) | `action`: `projection_opened` (the button that opens the projection), `played`, `paused`, `list_shown` (a list chosen to show now), `place_revealed` (one more place of the hidden top three), `place_hidden` (a revealed place hidden again), `top_three_shown`, `top_three_hidden`, `hidden_results_shown`, `hidden_results_hidden` (the room may see the ranking while the public cannot, or not). `podium_mode_changed` (how a list shows its top three), `round_changed` (the ranking of another round), `page_stepped` (one screen back or on, by hand). The sliders, the logos and the theme are not counted |
| `timer_control` | A control of Timer control, the remote of the projected Timer (admin app) | `action`: `projection_opened` (the button that opens the projection, or one more), with `kind` `tournament` or `independent`; `alert_on`, `alert_off` (a switch of the alerts of the hands), with `kind` one of the alerts below. The logos, the theme and the language of the projection are not counted |
| `timer_alert_shown` | A projected Timer showed an alert of a hand over the clock (admin app). Each open projection counts the alert it shows, so two screens count it twice | `kind`: `best_hand` (Highest hand), `chicken_hand`, `best_hand_score` (Biggest payout), `best_table_score` |
| `qr_control` | A control of QR control, the remote of the projected QR of the tables (admin app) | `action`: `projection_opened` (the button that opens the projection, or one more). The theme is not counted |
| `round_control_tables` | The tables of Round control (admin app) | `action`: `reviewed` (Review, above the rounds, went to the first round that still has open tables), `all_selected` ("Select open tables" checked every open table of the round), `clock_opened` (the button of the clock card opened Timer control, where the clock lives) |
| `table_reminder` | The reminder of the own table (player app) | `action`: `shown` (once for each round), `opened` (the button to the table), `closed`, `button` (the floating "Go to my table" button while the round plays). `kind`: `starts_soon`, `awaiting_gong` or `playing` |
| `results_shared` | The results of a player are shared as an image: Results of the page of a player (player app). Android opens the share sheet, the web the share sheet of the browser or a download, the desktop a save dialog | none |
| `ranking_shared` | A ranking is shared as an image: Share button of the Ranking tab of a tournament, from its preview dialog (player app). Same ways to share as `results_shared` | `scope`: `now` (the ranking of now) or `round` (the ranking after a past round) |
| `dialog_choice` | The person answered a dialog that asks before going on (admin app) | `dialog`: `UnsavedChanges` (leaving a form or a table with changes) or `HandsNotDone` (saving hands with a result and Done off). `action`: `save`, `discard`, `cancel` (also closing it outside), `mark_done_and_save` (the main button of `HandsNotDone`). `screen` |
| `ema_player_picked` | The person picked an EMA player in the shared EMA search: registrations, the places of a tournament, the account editor (both apps) | `kind`: `suggestion` (a tap or a click) or `enter` (Enter picked the first one). `screen` |
| `filters_applied` | The person applied a filters dialog (both apps): the tournaments of the Player, the statistics (both apps), the dates of the tournaments of a player in the statistics | `dialog`: `TournamentFilters`, `StatisticsFilters` or `DatePeriod`. `kind`: how the dates were chosen, `any` (no date), `year`, `month` or `dates` (between two exact dates, or from or until one). `screen`. The chosen values are not sent |
| `support_sent` | The support form sent a message (sign-in of both apps) | none |
| `link_opened` | A page, a map or an email outside the app opens (both apps) | `kind`: `privacy_policy`, `versions`, `screenshot_gallery`, `api_docs`, `api_health`, `architecture_docs`, `staging`, `downloads` (DEV menu), `green_book`, `app_download` (the page of the apps of the web), `venue_map`, `organizer_email`, `organizer_website`, `combinations_source` (the tiles of Martin Persson), `credits_source` (another work of the Credits). The address is never sent |
| `apps` | The page and the notice of the apps of the web (player app, web only) | `action`: `download` (a button that opens a store or downloads an installer), `notice_closed` (Close, until the next visit), `notice_hidden` ("Don't show again"). A download also has `kind`: `android`, `ios`, `mac`, `mac_intel` (the DMG for Intel Macs), `windows` or `linux`; and `scope`: `featured` (the app of the device of the browser, first and big) or `other` (one of the other systems). It also counts `link_opened` with `app_download` |
| `profile_updated` | The user changed the own profile (both apps). Only a change that worked | `action`: `alias`, `photo_updated`, `photo_removed`, `photo_shown`, `photo_hidden`, `account_deleted`, `food_updated` (the food restrictions of the profile), `food_copied` (the person copied them to other registrations of its own), `ema_id` (a super admin changed the own EMA number) |
| `registration` | A person registered in a tournament or changed the own registration (player app). Only a change that worked | `action`: `registered`, `confirmed` (the link of the email), `cancelled`, `food_updated`, `extras_updated` (the answers to the extra options, such as the lunch or the dinner), `team_set` (the person wrote its team: it joined the team with that name or made it; teams have no captain), `team_left`, `no_ema_registered` (a person without an EMA number registered with it pending), `ema_number_sent` (that person wrote the EMA number it got), `sign_in_asked` (the form asked to sign in because the EMA number has an account, and the person pressed Sign in) |
| `preference_changed` | The user changed the theme or the language (profile dialog or top bar) | `kind`: `theme` or `language`. `action`: the new value, `system`, `light` or `dark`, or the language tag such as `es` |
| `action_failed` | Any request fails | `action`, `reason` |
| `app_error` | The app caught a bug | `report_id`, `action`, `kind`, `reason` |
| `app_crash` | The app stopped | `report_id`, `kind` |

`outcome` of `admin_action` is `failed` when the request failed. The same failure also sends `action_failed` with the `reason`. To see why an action failed, look at `action_failed` for the same minute, or use the BigQuery export.

`action` of `admin_action` is one of:

| Group | Words |
| --- | --- |
| Tournament | `tournament_renamed`, `tournament_settings_updated`, `prizes_updated` (the prizes set on creation or changed in the settings), `poster_updated` (the poster uploaded, changed or removed), `results_visibility_changed`, `table_reset` |
| Round control (Timer) | `round_control_changed` (the manual control, plan B), `tables_completed` (the tables checked in the list of a round, completed at once) |
| Players and teams | `player_assigned`, `player_unassigned`, `player_substituted`, `substitution_cleared`, `team_updated`, `emails_saved` |
| Exports | `id_cards_exported`, `id_list_exported`, `table_qr_exported`, `id_card_proof_created`, `ema_report_exported`, `score_sheets_exported` (the printable score sheets of the tables) |
| Accounts | `account_created`, `account_updated`, `account_disabled`, `account_enabled`, `account_deleted`, `account_photo_updated`, `account_photo_removed`, `account_removed_from_organizations`, `account_request_approved`, `account_request_rejected`, `account_permissions_updated` |
| Roles | `role_created`, `role_updated`, `role_deleted` |
| Organizations | `organization_created`, `organization_updated`, `organization_deleted` |
| Registrations | `registration_added`, `registration_updated`, `registration_removed`, `registration_settings_updated`, `registration_fee_updated` (the fee or its currency), `registration_extra_added`, `registration_extra_updated`, `registration_extra_moved`, `registration_extra_removed` (the extra options of the form: lunch, dinners...), `registration_extras_notified` (the people already registered got an email about a new option), `registrations_imported`, `food_terms_accepted` (the organizer accepted the terms to read the food restrictions), `registrations_exported` (the CSV file of the list, made in the app), `draw_made` (the draw with the confirmed people), `player_count_changed` (whole tables leave or come before the first hand, with a new draw), `players_left` (people leave a tournament that started; the rounds left are drawn again) |
| EMA registry | `registry_player_created`, `registry_player_updated`, `registry_photo_updated`, `registry_players_deleted` |

Other admin work has its own event: `tournament_created`, `tournament_deleted`, `table_saved`, `players_imported`, `players_exported`, `accounts_sent`, `password_reset_requested`.
The events carry no name and no account id. Split them with the user property `role` (`super_admin`, `club_admin`, `editor` or `player`, the strongest role of the account) to compare administrators and editors.

`reason` of `action_failed` is `network`, `timeout`, `auth`, `conflict`, `client_error`, `server_error` or `unexpected`.
Only `server_error` and `unexpected` also create an `app_error` and an error report. The others are normal events, such as a user with no network.

## Add a screen or an action

`AnalyticsCoverageTest` fails until the new code counts itself:

- **Screen:** add the route with `screen<MyRoute> { ... }`. The name of the route class, without `Route`, is the screen name. A screen outside the navigation goes in `TrackedScreen("Name") { ... }`.
- **Dialog or bottom sheet:** wrap it in `TrackedDialog("Name") { ... }`. The name is a fixed word.
- **Tab:** use `CompactTab(trackingName = ...)`, or call `TrackedTab(name)` while the tab is selected.
- **Write to the server:** end the call with `.trackAction(telemetry, TelemetryAction.X)` in the admin app, or `.track(telemetry, TelemetryEvent.X)`. A new word goes in `TelemetryEvent.kt`, in its `all` list and in this file. When another function counts the press, add the call to `writesCountedElsewhere` of the test with the reason.
- **Link:** open it with `rememberOpenLink(TelemetryLink.X)`.

## Time on screen and user journeys

- **Time:** `view_time` gives the seconds of each screen, dialog and tab. It works the same on every platform. A view counts at most 30 minutes, because an app can wait in the background. The web does not send the last view when the user closes the tab.
- **Journeys:** GA4 builds them from the order of `screen_view`, `dialog_view` and `tab_view`. Open Explore > Path exploration and start from `screen_view`.
- **Funnels:** in Explore > Funnel exploration use for example `screen_view Tournaments` > `tournament_created`, or `hand_previewed` > `hand_recorded`.

## The error log

`POST /telemetry/errors` receives a report. The route is public, because a crash can happen before sign-in. App Check and a limit of 30 reports per minute for each address protect it.

- Equal errors share one group in the collection `errorGroups`. The group id comes from the error type, the area and the first three lines of the stack.
- A group holds a count, the first and last time, a sample message and stack trace, and the count for each platform and app.
- The newest reports of a group are in `errorGroups/{id}/reports`. Firestore deletes reports after 30 days and groups after 90 days without a new report. The rule is the TTL on the field `expireAt` in `firebase/firestore.indexes.json`.
- Each report has a `reportId`. The same value is the parameter `report_id` of the event `app_error` or `app_crash` in Analytics.

### Read the error log

- Admin app: administrators open **DEV > App errors** in the top bar of the Tournaments screen. The screen lists the problems, newest first.
  - Filters: search text, period, app, platform, type (crash or handled) and production only. The sort is by last time or by count.
  - A click on a row opens the stack trace, the counts for each platform and app, and the newest reports with their `reportId`. A button copies the stack trace.
  - The period filter goes to the server. The screen reads every page of that period (200 problems for each request), so no problem is left out. The other filters work on the loaded problems.
  - The reports in the detail load 50 at a time. A button loads the next 50.
- Admin API: `GET /admin/error-groups` lists the groups, newest first, in pages of up to 200 (`limit`). `since` (milliseconds) keeps the groups seen at that time or later. While the answer has a `nextCursor`, send its `at` and `id` as `cursorAt` and `cursorId` to read the next page. `GET /admin/error-groups/{id}` gives one group with its stack trace and a page of its reports (`limit` up to 200, same cursor with `nextReportCursor`). Only admins can call them.
- Firebase console: open Firestore and the collection `errorGroups`.

### Cross the log with Analytics

1. In GA4, a user with `report_id` in `app_error` shows which screen, role, platform and version had the error.
2. In the error log, the report with the same `reportId` has the stack trace.
3. With the BigQuery export of GA4 you can join both in SQL: `event_params.report_id` with the field `reportId` of an export of `errorGroups`.

## Setup in the Firebase console

Do these steps one time. The Firebase project is `mahjong-tournament-suite`.

### 1. Turn on Google Analytics

1. Open Project settings > Integrations > Google Analytics.
2. Link a GA4 property. Create one if the project has none.
3. In the GA4 property, open Admin > Data collection and modification > Data retention. Set event data retention to 14 months.

### 2. Android

1. In Project settings > General, add the Android app `com.etologic.mahjongtournamentsuite`.
2. Download its `google-services.json`.
3. Save the file as `androidApp/google-services.json`.
   The file holds no secret. You can commit it, so CI builds and the UI tests also send data.
4. Build and run the app. Accept the consent screen. Check the events in DebugView (step 6).

If you already filled the App Check values in the manifest, keep them. App Check uses its own named Firebase app.

### 3. Web (both apps)

1. In Project settings > General, add two web apps: admin and player. You do not need to select Firebase Hosting for them.
2. Copy `apiKey`, `appId` and `measurementId` of each web app.
3. Fill them in at the top of:
   - `adminApp/src/webMain/resources/telemetry.js`
   - `playerApp/src/wasmJsMain/resources/telemetry.js`
4. Deploy the two hosting sites.

### 4. Desktop

1. In GA4, open Admin > Data streams and select the stream of the web apps.
2. The measurement id (`G-...`) is already in `DesktopTelemetryConfig` in
   `data/src/jvmMain/kotlin/com/etologic/mahjongtournamentsuite/data/telemetry/PlatformTelemetry.jvm.kt`.
3. Open "Measurement Protocol API secrets" and create a secret.
4. The repository is public, so the secret is not in the code. Add it to `local.properties` of the machine that builds
   the desktop app: `mts.ga4.apiSecret=...`. The variable `MTS_GA4_API_SECRET` also works, for example on CI.
   The build of the data module puts it in the resource `mts-desktop-telemetry.properties`. A build without it sends nothing.
5. The desktop events appear in the stream of the admin web app. The user property `platform = desktop` tells them apart.
6. The Measurement Protocol does not read the system of the computer by itself. Each desktop request sends it in the
   `device` field: category `desktop`, the system (`Windows`, `Macintosh` or `Linux`, the names GA4 shows for the
   web), its version (on Windows the 10 or 11 of the name, because Java says 10.0 for both) and the language. GA4
   shows them in Tech details under Operating system and OS version (Ernesto 2026-11-29).

### 5. Server

1. Deploy the functions: the route `/telemetry/errors` and the admin routes `/admin/error-groups`.
2. Deploy the Firestore settings: `firebase deploy --only firestore:indexes`. This creates the TTL rules for `errorGroups` and `reports`.
3. Check that the TTL policies are active in Firestore > Time-to-live.

### 6. Custom definitions in GA4

GA4 shows a custom parameter in reports only after you register it.
Open Admin > Custom definitions > Create custom dimension.

| Dimension name | Scope | Parameter or property |
| --- | --- | --- |
| Action | Event | `action` |
| Reason | Event | `reason` |
| Outcome | Event | `outcome` |
| Report id | Event | `report_id` |
| View | Event | `view` |
| View kind | Event | `kind` |
| Screen | Event | `screen` |
| Dialog | Event | `dialog` |
| Tab | Event | `tab` |
| Statistics scope | Event | `scope` |
| Import format | Event | `format` |
| App | User | `app` |
| Role | User | `role` |
| Platform | User | `platform` |
| Environment | User | `env` |
| Language | User | `language` |

Create custom metrics (scope "Event", unit "Standard") for `players`, `rounds`, `hands`, `seconds` and `ms`. Use "Seconds" as the unit of `seconds` and "Milliseconds" as the unit of `ms`.

### 7. Check the data

1. Android: run `adb shell setprop debug.firebase.analytics.app <applicationId>`. Open Admin > DebugView in GA4.
2. Web: use the Chrome extension "Google Analytics Debugger". Events show in DebugView.
3. Wait up to 24 hours for the standard reports. DebugView and Realtime show events at once.
4. Optional: link BigQuery in Project settings > Integrations. It keeps every event for your own queries.

## Privacy

- The consent screen is the legal basis. The text is in `consent_*` of the `ui` module, in all languages.
- The data has no direct personal data. Analytics still stores an identifier of the device or the browser.
- Ask a lawyer to check the text of the consent screen before you publish the apps.

## Tests

| Test | What it checks | How to run |
| --- | --- | --- |
| `Ga4RulesTest` (domain) | Names of events, parameters and user properties follow the rules of GA4. The lists `all` hold every constant. | `./gradlew :domain:jvmTest` |
| `AdminActionTrackingTest` (adminApp) | Every write of the admin app sends one `admin_action`, with `ok` or `failed`. | `./gradlew :adminApp:jvmTest` |
| `AnalyticsCoverageTest` (ui) | Reads the sources of both apps: every route uses `screen<>`, every screen shows inside a route or `TrackedScreen`, every dialog and bottom sheet is in a `TrackedDialog`, every tab is a `CompactTab` or has a `TrackedTab`, every repository function that changes data is called from a function that counts it, every link uses `rememberOpenLink`, and every event and word is sent and described here. Not in CI until the release (the build skips it when `CI` is set). | `./gradlew :ui:jvmTest --tests '*AnalyticsCoverageTest*'` |
| `telemetryJs.test.ts` (firebase/functions) | Both copies of `telemetry.js` run in a fake page with a fake SDK: consent, events, crash reports, limits. The crash body passes `parseErrorReport` of the server. | `cd firebase/functions && npm test` |
| `DesktopTelemetryTest` (data) | The desktop app posts the right body to a local server, only after consent. | `./gradlew :data:jvmTest` |
| `Ga4ValidationSmokeTest` (data) | Google accepts every event of the app. It uses the validation address of the Measurement Protocol, which stores nothing. | `./gradlew :data:jvmTest`. It does nothing without the API secret. |

The smoke test uses the settings of the desktop app: the public measurement id, and the API secret from
`mts.ga4.apiSecret` in local.properties or from the variable `MTS_GA4_API_SECRET`. With the secret on your computer it
runs with the other tests of `data`. In the CI, the job "Kotlin tests" passes the repository secret `MTS_GA4_API_SECRET`
(GitHub > Settings > Secrets and variables > Actions). Without the secret the test prints that it checks nothing.
`MTS_GA4_MEASUREMENT_ID` checks another data stream. Run it alone after you add or change an event:

```
./gradlew :data:jvmTest --tests '*Ga4ValidationSmokeTest*'
```

A pass means that the format is valid. It does not mean that GA4 counted the event. Only DebugView (step 7) or the BigQuery export shows that.

The tests of `telemetry.js` fill in the empty settings and replace the loader of the SDK with `window.mtsSdkLoader`. The page never sets that loader.

## Add a new event

1. Add the name to `TelemetryEvent` in the `domain` module.
2. Call `result.track(telemetry, TelemetryEvent.X)` in the presenter, or `telemetry.event(...)`.
3. For a new dialog, wrap it in `TrackedDialog("Name")`. For a new tab, call `TrackedTab("Name")` while it is selected. A new route is tracked by `screen<T>`.
4. Add the name to the list `all` of its object. `Ga4RulesTest` fails when a constant is missing from the list or breaks a rule of GA4.
5. Add the event to the table on this page.
6. Keep the parameters to fixed words and counts. Register a new parameter in GA4 if a report needs it.
