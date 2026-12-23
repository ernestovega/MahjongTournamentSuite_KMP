# Registrations

The registrations of a tournament replace the Google Form and its spreadsheet. A tournament with registrations is
created without players and without a draw. People register from the player app or from the public link. When the
registrations close, the organizer makes the draw with the confirmed people, with the same algorithm as the creation of
a tournament.

Decisions of the owner (19-nov-2026): the creation without players, the waiting list (by hand at first, by itself since 25-nov-2026), no
accounts from the registrations, private food restrictions with consent, optional teams that must be complete before
the draw, a public list without hidden people, a button to cancel, the public link of the tournament, the Players tab of
the player app, and the import of the old Google Form.

## Life of a tournament with registrations

1. **Creation** (admin, Create tournament > "Open registrations"). The organizer can set the number of places and the
   last day to register. The tournament has `drawPending: true` and `registration` (its settings), and no players,
   tables or rounds. The public link is the short name of the tournament at the root of the site, in English and as short as
   possible, for example `https://mts.mahjongmadrid.com/6thmmc` (owner, 22-nov-2026). It opens the registrations while
   the tournament waits for its draw, and the tournament itself after the draw. The old links
   `/inscripcion/<slug>` still work.
2. **Open.** People register. Each one gets a place (`CONFIRMED`) while there are places, and then goes to the
   numbered waiting list (`WAITING`). Without a limit of places everyone gets a place. A place that frees up goes to
   the first of the waiting list at once (see "Waiting list" below).
3. **Closed.** The organizer closes the registrations (Close registrations on the Registrations screen), or the hourly job closes them the day
   after the last day, in the time zone of the tournament, and emails the organization who still has no EMA number and
   the waiting list. Nobody is removed for a missing EMA number. They can open again: nothing is lost.
4. **Draw** (admin, Registrations > Make the draw, only when closed). The app checks the people with a place: a
   multiple of 4, at least 16, and in a tournament with teams every team with 4 people. Then it computes the rounds
   and the tables on the device, puts the people in the slots in a random order (a registration team takes one team of
   the draw), and the server writes everything (`POST /tournaments/{id}/draw`). The tournament then works as any other.

## The person who registers

- **With an account that has an EMA number:** Register shows the data of the account (name, EMA number, email) and the
  food restrictions of its profile, already with their consent. The person changes what it needs and confirms: the place or the
  waiting list comes at once.
- **An EMA number that has an account, without signing in** (Ernesto, 1-dic): as soon as the person picks it, the form
  asks to sign in instead of asking for an email (`GET /registrations/{t}/account/{emaId}` says `hasAccount`, and
  nothing else of the account; only to the account itself it gives the `foodRestrictions` of its profile). Who does not
  remember the account changes the password from the sign-in screen, or writes to the organization (the contact of the
  tournament). The server refuses it anyway with `SIGN_IN_REQUIRED` (409), also from another signed-in account, and
  sends no email.
- **An account without an EMA number** (Ernesto, 2-dic): no Register button, only "I have no EMA number" and the
  contact of the organization. Who has a number asks the organization to add it to the account: the form never links
  an EMA number to an account.
- **Without an account:** the person finds itself in the EMA registry, writes an email, and gets a link to confirm.
  Until it opens the link the registration is `PENDING`: nobody else sees it, and it is deleted after 48 hours.
  The link of the emails (`/registration?t=<tournament>&k=<token>`, the old `/inscripcion/gestionar?...` still works) confirms the email and keeps a token in
  the app (the web leaves it out of the address at once). With that token the person manages its registration without
  an account.
- **No EMA number:** "I have no EMA number" registers the person with the number pending (see "Without an EMA
  number"). The registrations never create accounts or EMA players.

- **Food restrictions** (allergies, intolerances, diets) are private: only the organizers and the person see them. The
  organizers see them only after their organization accepts, once, to use them only for the food of its tournaments
  (`POST /tournaments/:id/registrations/food-terms`, kept as `foodTermsAcceptedAt` and `foodTermsAcceptedBy` on the
  organization, or on a tournament without one). Until then the list sends them empty, the Manager shows a notice with
  the commitment, and an edit never overwrites them (Ernesto, 2026-12-18).
  They can be health data, so the app asks for an explicit consent. Since 2026-12-02 (Ernesto) they belong to the
  profile of the account (`users/{uid}.foodRestrictions`, `PUT /auth/me/food-restrictions`, a field of the profile
  dialog in both apps): a new account has none; each registration of the account starts with them; the person can
  always change them in a registration (they change with time, or only for one tournament). The first registration
  fills an empty profile. Later, a signed-in person who changes them is asked where the change goes (Ernesto,
  2026-12-02, `FoodScopeDialog`): "Only for this tournament" or "In my profile too" (the registration call sends
  `saveToProfile: false` for the first; old apps send nothing and the profile changes), and which of its other
  registrations in tournaments that have not ended change too (they start unchecked). `GET /auth/me/food-restrictions`
  gives the profile and those registrations (not the pending ones), and `PUT /auth/me/food-restrictions` with
  `profile` and `tournaments` applies the choice. A change in the profile dialog changes the profile always and asks
  the same about the registrations. Each registration keeps its own copy (`foodRestrictions` of the registration) for the organizers of
  its tournament, so leaving a tournament or a change for another one never changes what an organizer sees, and
  the copy goes away with the registration. A change of the organizers stays in their registration. Without an
  account only the registration keeps them. They were stored by person in `personPrivate/{emaId}` before: the hourly
  job moves them into the registrations of the tournaments that still use them and into an empty profile
  (`migrateLegacyFoodRestrictions`), and until then the registrations read them there.
- **Cancel:** "Cancel my registration", with a confirmation. The organization gets an email.

## Without an EMA number

Asked by Ernesto on 2026-12-01. The person registers like everyone else (name, country, email, food, extra options)
and keeps the place while the EMA number is pending. Only the federation of the person's own country can register it at
the EMA. Since 2026-12-02 (Ernesto) the app asks for **no national ID, address, phone or photo**, whatever the country:
the person reads that it writes to its federation itself, privately, gives it what it asks for, and writes the number
in "Your registration" ("I have my EMA number", `PUT /registrations/{id}/me/ema`) once the registration is confirmed.
The number must be in the EMA registry, and the organization gets an email to check it. The organization also gets an
email when the person registers (reply-to the person); if the person sends the number to the organization instead, the
organizer adds the EMA player and picks it with "Choose the new EMA player" in the Edit of the registration: the
registration takes the number (`changeEmaNumber`) and the person gets an email with it. The person reads that, without
the number at the close, the organization decides whether it keeps the place.

The first version (1-2 dic, staging only) asked the people of the country of the tournament for those details
(`emaRequest` and `emaRequestPhotos/` in Storage). Nothing reads them any more; the purge and `deleteNoEmaData` still
delete what staging kept.

**At the close nobody is removed for a missing EMA number** (Ernesto, 2026-12-02): the organizer decides who stays
and who comes in, and then makes the draw. A cancellation before the draw still gives the place to the first of the
waiting list. The day after `closesOn` the hourly job sends the organization one
email (`reportAtClose`, once per close date: `registration.closeReportSentFor`) with the people still without an EMA
number and the waiting list in order, with the counts. Nothing
is sent when there is nothing to decide.

The registration id is `noema-<16 hex>`; `problems` holds `EMA_PENDING`, which blocks the draw like the other EMA
problems. The public list and the CSV show "EMA pending" / an empty EMA number. Without an account the email link is
still needed (`PENDING` until it is opened); the same email and name reuse the pending registration, and an email
registers at most 5 people an hour per tournament. Route: `POST /registrations/{id}/no-ema` with `register: true` (the
apps before 2026-12 send no `register` and only write a message to the organization, which still works).

## Waiting list

Owner, 25-nov-2026: a free place goes to the waiting list by itself, and the organization and the person always get an
email. `promoteFromWaitingList` (registrationsCore.ts) does it, in a transaction, so a place is never given twice:

- **When:** a person with a place cancels, an organizer removes a person with a place, or an organizer gives more
  places. Open or closed registrations alike, but only before the draw (`drawPending`) (Ernesto confirmed it again on
  2026-12-02). After the draw the registrations are over, and the change of the number of players fills new tables
  from the waiting list by hand.
- **Who:** the first of the waiting list (the order of registration), one per free place. The team does not matter:
  in a tournament with teams the promoted person keeps its team, or has none and sees the red warning.
- **Not:** in a tournament without a number of places (a person waits there only because an organizer put it there),
  and when an organizer moves a person to the waiting list by hand.
- **Emails:** the promoted person gets "You have a place" with the link of its registration. The organization gets
  one email: a cancellation and who took its place together, or "Place from the waiting list" after a removal or more
  places. `registrationLog` keeps a `promoted` entry.

The organizer can still give a place by hand above the limit (Give a place), as before. The player app tells a person
on the waiting list that a free place comes by itself, with an email.

Tests: `registrationPromotion.integration.test.ts` and `registrationEmails.test.ts` (backend),
`WaitingListPromotionTest` (domain), `RegistrationsProblemsUiTest` (admin: the Remove dialog names who gets the place),
`RegistrationsTabUiTest` (player), the web E2E `e2e/web/tests/registrations.test.mjs` (a person cancels on the web and
the one who waited sees its place) and the game day (`scripts/rehearsal/registrations.mjs`: the place, the email of the
organization and the email of the person, in staging).

## Teams

Only in a tournament with teams. A team has 4 people and a name. The team is optional when a person registers, but it
must be complete before the draw.

- There is no captain (Ernesto, 2026-12-23). Each person writes the name of its team in its registration
  (`POST /registrations/{id}/me/team` with `name`; `PUT` does the same for the apps before then). The name is the same
  team when it is the same but for capitals, accents, spaces and signs (`teamKey`, registrationsOwn.ts): the person
  joins it, or else a new team is made. An empty name is refused; leaving is `DELETE /registrations/{id}/me/team`, and
  the last one out of a team deletes it.
- While the person writes, the Player shows the teams of the tournament that look like the text (`TeamNames`, ui: the
  same start, the text inside, an article more or less, about one typo in 4 letters), with «3/4» or «Complete», so that
  the members pick the same team instead of writing it again.
- A full team (4 people with the registration confirmed) refuses anyone else with `TEAM_FULL`, before the person leaves
  its old team: to get in, it talks to the organization. Only the organization renames a team or changes the team of
  another person (admin, Change > Team, which joins or makes the team by its name the same way).
- The Manager marks as a problem the people of an incomplete team whose name looks like that of another team
  (`SIMILAR_TEAM`, worked out in the app), for the organization to put them together.
- One week before the last day (at 10:00 of the tournament), the people without a complete team get a reminder. If
  they do nothing, the organization chooses their team (admin, Change > Team).

## Public list

`GET /public/tournaments/{id}/registrations`: order, name, flag, EMA number, status, position, team and photo. No emails,
no food restrictions and no registration date. There are no hidden people in this list.

The photo (`photoUrl`) is the one of the account of the person, or else the one of its EMA player (both are public),
the same order as the profile of an account. `photosOf` (registrationsLists.ts) keeps them 5 minutes in memory,
because every viewer reads the list every minute. The organizers' list has the same photo.

The Players tab of the player app (screenshots `tournament-registrations` and `tournament-registrations-team-missing`):

- A card with the rows Status, Places and Last day, each with a line that says what its value means, as in the
  Registrations screen of the organizers.
- A card with the own registration (place, waiting list, email to confirm) and its button, or "Do you want to play?"
  with Register and I have no EMA number.
- In a tournament with teams, a person with a place and no team sees a big red warning on top, with Set up my team.
- Each person has its photo after the position, and "EMA <number> · team" under the name.

## Organizers

Admins, club admins of the organizers, and editors assigned to the tournament (permission `tournament.playerEmails`)
see the screen and manage the people. Only who configures the tournament (`tournament.configure`: super admins and
club admins of the organizers, or a custom permission) changes the settings and makes the draw: an editor sees the
settings without Change or Close registrations, and no Make the draw (screenshot `registrations-editor`).

Admin app, Registrations (opens from the tournament while `drawPending`, and after the draw from the top bar of its
Players screen, for the payments and the extra options):

- Settings on the screen itself, no settings dialog: one card with a row per setting (title, value in words, buttons).
  Status says what it means ("Anyone with the link can register. Close the registrations to make the draw." / "Nobody
  can register now. The draw can be made.") and has Close or Open registrations; Make the draw shows in that row once
  they are closed. Places ("14 of 16 places taken", waiting list and emails not confirmed), Last day ("Until ...,
  included") and Link to register have Change, which turns the value into its field with Cancel and Save. The link
  also has Copy (a short message at the bottom, no dialog). On a phone each row has the title and icon buttons in one
  line and the value under it; wider screens show the text of every button.
- Add a person is beside the search (an icon button on a phone; alone when nobody has registered yet).
- One list, without a big card around it: search, a chip per list (one line that scrolls sideways on a phone) with its count (All, With a place, Waiting list,
  Email not confirmed) and how many with a place have paid. A wide screen shows a table (#, photo, player with flag
  and EMA number, email, team, food, paid, menu); a phone shows each person in three lines. Names and photos come from
  the EMA registry. Food restrictions are an icon with a tooltip, and a warning shows when two people share an email
  (one account cannot share an email).
- Each person: Change (email, team, food, paid), Give a place, Move to the waiting list, Remove (with or without an
  email to the person). The confirmation of Remove of a person with a place names who of the waiting list gets
  it (`AdminRegistrations.takesThePlaceOf`, the same rule as the server).
- Export CSV (top bar): the list as a CSV file with the columns of the import (Timestamp, Email, First name, Last
  name, EMA number, Country, Team, Food restrictions), plus Status and Paid, which the import leaves out. The app makes
  it from the list it shows (`RegistrationsCsv`), in the order places, waiting list, pending. It is the example of the
  import and goes back in as it is (it replaces the list of the tournament where it is imported). UTF-8
  with BOM and CRLF, so Excel opens it well. A cell that starts like a formula (`=`, `+`, `-`, `@`, tab) gets an
  apostrophe first, so a spreadsheet shows it as text and never runs it (names and food restrictions come from anybody
  who registers); the import takes that apostrophe off again (`withoutFormulaGuard`).
- Import (top bar), of the Google Form or of an exported file (CSV or Excel, up to 500 rows): opens the file picker at
  once, then a review of the rows. The file REPLACES the list: the review warns how many registrations are there now,
  and the import removes them all, and their teams, without emails. Every row is imported, also the rows with
  problems (EMA number not valid, twice in the file or not in the EMA registry, email not valid): they keep their
  problems and the list marks them, with a "With problems" filter, so the organizer fixes them there. A row without a
  valid EMA number gets the id `row-<line>` and keeps the text of the file (`fileEmaId`); "Choose the right person" in
  its Edit gives it the EMA number, with the name and country of the registry. A new email clears INVALID_EMAIL. The
  draw refuses while a person with a place has a problem with the EMA number (IMPORT_PROBLEMS). The name and the
  country come from the EMA registry, not from the file. The import never sends emails.
- Emails to the organization (the contact email of the tournament): each cancellation, each place that the waiting
  list takes, and a weekly report on Sunday at 21:00 of the tournament, until the draw.

## Fee and extra options

Asked by Ernesto on 29-nov-2026: many tournaments offer the lunch during the tournament (without it the fee is lower)
or optional dinners, and the registration shows the fee. The fee is information only: nobody pays in the app, and the
registration never needs it.

- **Fee**: `registration.feeCents` (null: no fee) and `registration.currency` (ISO code, EUR by default; one currency
  per tournament). The organizer changes it in the Fee row of the settings card, also after the draw. The person sees
  it in the summary of the Players tab ("Fee · 60 €").
- **Extra options** (`registration.extras`, at most 20): each one has a title, an explanation, a type, its options
  with what each adds to the fee (negative lowers it, for example "No lunch −15 €"), the options marked at first, a
  "required" flag, a last day to change the answer (`changeUntil`, inclusive) and, optionally, an earlier yes/no
  question that it depends on (`dependsOn`: it shows only after a yes). Types: `YES_NO` (its options are `yes` and
  `no`), `ONE`, `MANY` (2 to 20 options each) and `TEXT` (up to 300 characters, no price). The server gives the ids
  of new options (`[a-z0-9]{1,24}`); the app makes the ids of the choices of a list, so a default can be picked before
  saving.
- **Answers**: `registrations/{emaId}.extras`, a map `{fieldId: {optionIds, text}}`. They are private: the person and
  the organizers see them, the public list never. Answers of a hidden question are dropped. An unknown question or
  option is refused with 409 `EXTRAS_CHANGED` (the form is old: open it again), a missing required answer with
  `EXTRAS_REQUIRED`.
- **Who changes them, and until when**: the person, from its registration, until the last day of each option, and
  never from the day the tournament starts (the local date of the venue, `isLocked` on both sides). A change after that
  is refused with `EXTRAS_LOCKED`; sending the same answer again is no change. The organizers change any answer at any
  time, also after the draw (`adminUpdateRegistration` allows paid, food and extras after the draw; email, status,
  team and EMA number still need `drawPending`).
- **Total**: fee plus the prices of the marked options of the visible questions (`totalCents`, the same rule in
  `registrationExtras.ts` and `RegistrationExtras.kt`). The apps show it as information.
- **New option for people already registered**: Save with "Tell the registered people by email" sends one email to
  each person with a place or on the waiting list, with the titles of the new options and the link to its
  registration (`extrasAddedEmail`, 8 languages). The answer says how many emails went (`notified`).
- **API**: `PUT /tournaments/{id}/registration-options` (`tournament.configure`) with `{feeCents, currency, extras,
  notify}` replaces the fee and the whole list; the old `registration-settings` route does not touch them, so older
  apps keep working. `POST /registrations/{id}` and `PUT /registrations/{id}/me` take `extras` (left out: no change),
  and so do the organizer's add and change of a person.
- **Admin**: the Extra options section under the settings (add, change, move up and down, remove; each row with how
  many people chose each answer, counting people with a place or waiting), the Extras and Fee columns of the list
  (chips of the chosen options, a crossed-out chip for a no), the line "X expected · Y paid" over the list, the
  options in the Change dialog of a person with its total, and in the CSV one column per option plus `Total (EUR)`.
- **Player**: the form of the registration asks the options (defaults marked, required ones checked, total under
  it); the own registration shows the fee, each answer with its price, the total and the last day to change them; Edit
  changes them. After the draw the Info tab keeps a "Your registration" card with the same lines and Edit (without
  team or cancel).
- **Analytics**: admin actions `registration_fee_updated`, `registration_extra_added`, `registration_extra_updated`,
  `registration_extra_moved`, `registration_extra_removed` and `registration_extras_notified`; registration action
  `extras_updated` (the person changed its answers; a change of only the food restrictions stays `food_updated`).
  See docs/telemetry.md.

## Data

| Where | What |
| --- | --- |
| `tournaments/{id}` | `drawPending`, `registration` (status, maxPlayers, closesOn, slug, counters, feeCents, currency, extras) |
| `tournaments/{id}/registrations/{emaId}` | status, position, email, team, paid, source, extras (the answers), the token of its links, dates |
| `tournaments/{id}/registrationTeams/{teamId}` | name (no captain since 2026-12-23; old documents may keep a `captainEmaId` that nothing reads) |
| `tournaments/{id}/registrationLog` | the changes for the weekly report |
| `registrationSlugs/{slug}` | the tournament of a public link |

A new tournament from the app has no link name yet (the app sends an empty one). The API then makes the shortest free one:
the short name without spaces (`6thmmc`), then with the year of its start (`6thmmc2027`), then with `-2`, `-3`...
A link name cannot be a page of the site (`admin`, `api`, `api-docs`, `privacy`, `support`, `green-book`, `t`,
`registration`, `inscripcion`...): `RESERVED_SLUGS` in `registrationSettings.ts` (the player web has the same list in
`Registrations.kt`). A new top-level page of the site must go in both lists. The organizer can change
it later in the Public link tile of the Registrations screen.
| `registrations/{id}.foodRestrictions` and `users/{uid}.foodRestrictions` | the food restrictions of a registration and of a profile, with `foodConsentAt` (`personPrivate/{id}` only until the hourly job moves them) |
| `registrations/{noema-id}.emaRequest`, `emaRequestPhotos/` (Storage) | only staging leftovers of 1-2 dic (the app no longer asks for them), deleted with the purge |

The scheduled function `registrationsHourly` deletes the expired pending registrations, closes on the last day, sends
the team reminders and the weekly report. Cloud Scheduler does not exist in Madrid, so the schedule runs in Belgium
(`europe-west1`) and only calls the function `registrationsHourRun` in Madrid, which does the work there because the
SMTP server accepts only some countries. That function checks the Google ID token of the call: only the service
account of the functions can run it (`registrationHourRelay.ts`).

### How long the data is kept

The privacy policy promises it (section "Tournament registrations"). Every night at 03:00 UTC the hourly job runs
`purgeFinishedRegistrations` (`registrationJobs.ts`): 30 days after `eventEndDate` each registration loses its email and
its `manageToken` and its food restrictions (and a pending EMA number its `emaRequest` and photo), and `registrationLog`
is deleted. The tournament gets `registrationsPurgedAt`, so it is done once. An account keeps its food restrictions in
its profile, and deletes them there.

## Code

- Backend: `firebase/functions/src/services/registration*.ts`, `api/routes/registrations.routes.ts` (the person),
  `tournaments.routes.ts` (organizers), `tournaments.registrations.routes.ts` (registrations and draw), `public.routes.ts` (public list and links).
- Domain: `model/Registration.kt`, `model/RegistrationExtras.kt` (fee, options, total, money), `RegistrationRepository`, `assignRegistrationsToDraw`.
- Backend of the fee and the options: `services/registrationExtras.ts`.
- Admin: `RegistrationsScreen`, `RegistrationExtrasPanel` (the options and their dialog), `RegistrationsPresenter`, the switch in `CreateTournamentScreen`.
- Shared UI: `RegistrationExtrasForm.kt` (the form of the options, the summary and the total, for both apps).
- Player: `Registrations.kt` (Players tab, dialogs, links, the Your registration card of the Info tab), `main.kt` of the web (`/<slug>`, `/registration`, the old `/inscripcion/...`).
- Analytics: the `registration` event with its actions, and the admin actions (docs/telemetry.md).

## Tests

- Export and import share `testdata/registrations-export.csv`: `RegistrationsCsvTest` checks that the export writes it,
  and `registrationImport.test.ts` that the import reads it.
- Backend: `registrationSettings.test.ts`, `registrationImport.test.ts`, `registrationEmails.test.ts`,
  `registrationPromotion.integration.test.ts` (the waiting list fills the free places), `registrations.integration.test.ts` (the import that replaces the list, rows with problems and their fix, the draw
  refused with IMPORT_PROBLEMS)
  (emulators), and the routes in `rolePermissions.integration.test.ts`.
- Kotlin: `AssignRegistrationsToDrawTest` (domain), `DefaultRegistrationRepositoryTest` (data: problems, fileEmaId,
  replaced, newEmaId), `RegistrationsTabUiTest` (player), `RegistrationsCsvTest`, `RegistrationsPresenterTest` (the draw
  refuses by name: count, EMA problems of the import, incomplete teams) and `RegistrationsProblemsUiTest` (the rows with
  problems and the With problems filter) (admin)
  and the screenshots `registrations`, `registrations-list` and `registrations-editor` (admin), `tournament-registrations` and `tournaments-registration-guest` (player).
- Fee and extra options: `registrationExtras.test.ts` and `registrationExtras.integration.test.ts` (backend),
  `RegistrationExtrasTest` (domain), `DefaultRegistrationRepositoryTest` (data), `RegistrationExtrasUiTest`,
  `RegistrationSettingsPanelUiTest` and `RegistrationsCsvTest` (admin), `RegistrationsTabUiTest` (player), and the
  screenshots `dialogs/registration-extra`, `dialogs/registration-extra-new` (admin), `tournament-registrations-manage`
  and `tournament-info-registration` (player).
- Game day: the job "Registrations before the tournament" of every scenario runs the whole process in staging
  (`scripts/rehearsal/registrations.mjs`, docs/scenarios.md).
