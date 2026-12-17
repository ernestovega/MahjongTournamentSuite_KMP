# Instrumented UI tests

The instrumented UI tests run the real Android app on an emulator. One app (`androidApp`) holds the admin part and the player part; the tests of each part are in their own package. The app talks to the real API code.
The API runs on the Firebase Auth and Firestore emulators on your computer.
No test touches the production project.

## One copy of the tests for every platform

Since 2-dec the common UI tests live once, in `suite/src/e2eTest/kotlin` (support code in `suite/src/e2eSupport/kotlin`),
and run on four platforms against the same local backend:

| Platform | How | Workflow |
| --- | --- | --- |
| Android emulator | `androidApp` compiles the same folder into its `androidTest` (`run-e2e-tests.sh`) | Test · UI (emulators) |
| iOS simulator | `:suite:iosSimulatorArm64Test` | Test · UI (iOS simulator) |
| Desktop (JVM) | `E2E_BACKEND_URL=http://127.0.0.1:5055/api ./gradlew :suite:jvmTest`, in four parts on CI | Test · UI (desktop) |
| Web (Chromium and WebKit, the engine of Safari) | Playwright in `e2e/web` | Test · Web E2E |

What differs between them, and how the tests handle it:

- The desktop and the web open Timer Control, Ranking Control and QR Control instead of the Timer and the ranking
  with their own buttons. `RankingAndTimerTest` tests the phone and tablet way and ends at once on the desktop;
  `TimerAndRankingControlTest` tests the control screens and ends at once on a phone or a tablet.
- The desktop has no back of the system: tests of the system back end at once when `E2ePlatform.hasSystemBack` is false.
- The desktop runs as the suite (`DesktopSuite.isSuite`), with both parts, like the app that ships.
- The local backend has no request limits (`setRateLimitsOffForTests`), because every test signs in from the same
  address, and it sends support messages to a test mailbox (`GET /__e2e/mail`).
- A button ignores a second press within half a second: a test that presses the same button twice waits 700 ms.

## What runs where

| Part | Where it lives | What it does |
| --- | --- | --- |
| Local backend | `firebase/functions/src/scripts/startE2eBackend.ts` | Starts the API on port 5055. Fills the emulators with an EMA registry, accounts and the `test-*` tournaments. |
| Seed data | `firebase/functions/src/scripts/seedTestTournaments.ts` | Writes 13 tournaments for the normal, corner and error cases. |
| Admin part tests | `androidApp/src/androidTest/.../e2e` | Compose UI tests of the admin part. They start the app in the admin part (`MainActivity.EXTRA_SECTION`). |
| Player part tests | `androidApp/src/androidTest/.../player/e2e` | Compose UI tests of the player part, including hand entry, and the switch between the two parts (`SuiteSwitchTest`). |
| Test runner script | `scripts/run-e2e-tests.sh` | Runs the tests and starts again the tests that hit the harness error. |
| Parallel runner | `scripts/run-e2e-parallel.py` | Runs both parts on several emulators at once, each with its own local backend. |
| Backend address | `BackendUrlOverride` in `data/src/androidMain` | Tests point the app to `http://10.0.2.2:5055/api`. Release builds never set it. |
| Debug network rule | `androidApp/src/debug/res/xml/network_security_config.xml` | Allows plain http to `10.0.2.2` in debug builds only. |

## Run the tests

1. Start the local backend. Keep the terminal open. Use JDK 21.
   `cd firebase/functions && npm run e2e:backend`
2. Start an emulator.
   - Admin part: use the tablet image `Pixel_Tablet`. The admin part is a desktop style tool. On a phone it hides the buttons in menus.
   - Player part: use a phone. Set the size to a normal phone with `adb shell wm size 1080x2400` and `adb shell wm density 420`.
     On a very small screen the sign-in button leaves the visible area.
3. Turn off the Google autofill service on the emulator. Its "Save password?" window covers the app after a sign-in.
   `adb shell settings put secure autofill_service null`
   The run script does this for you.
4. Run the tests.
   - Admin part: `scripts/run-e2e-tests.sh admin`
   - Player part: `scripts/run-e2e-tests.sh player`
   - One class: `scripts/run-e2e-tests.sh admin com.etologic.mahjongtournamentsuite.e2e.SignInTest`
   - Set `ANDROID_SERIAL` when more than one emulator runs.

The plain Gradle task `./gradlew :androidApp:connectedDebugAndroidTest` also works, for the tests of both parts on one device. It does not start failed tests again.

## Run the tests on several emulators at once

`scripts/run-e2e-parallel.py` does all the steps above by itself and splits the tests over several emulators.
Use JDK 21 and run it from the repository root on the Mac. Do not start `npm run e2e:backend` first: the script starts its own backends.

- Both parts on 3 new emulators: `scripts/run-e2e-parallel.py`
- One part, 2 emulators: `scripts/run-e2e-parallel.py --app player -n 2` (`--app admin` for the admin part)
- Some classes or methods: `--tests com.etologic.mahjongtournamentsuite.e2e.SignInTest,com.etologic.mahjongtournamentsuite.player.e2e.PlayerHomeTest`
- Emulators that already run: `--serials emulator-5554,emulator-5556`. The script then only changes their screen size, and resets it at the end.
- `--show` shows the emulator windows, `--avd NAME` picks the AVD, `--no-build` skips Gradle, `--keep` leaves emulators and backends running.

How it works:

- It boots N emulators of one AVD with `-read-only`, so the same AVD runs several times. The default AVD is the first with "tablet" in its name.
- Every emulator gets its own backend: Auth and Firestore emulators on ports 9300+10·i, API on port 5060+i, project `demo-mts-e2e-<i+1>`.
  The tests reset the `test-*` tournaments, so two emulators on one backend would break each other's tests.
  The app gets the address in the `e2eBackendUrl` argument (`http://10.0.2.2:506i/api`).
- Before an emulator takes tests, the script checks that it reaches its backend. If it does not reach `10.0.2.2` within a minute, the script tries `adb reverse` and `http://127.0.0.1:506i/api`.
  An emulator that reaches neither takes no tests, and the other emulators run them.
- The tests go out in groups of 5 from one queue. An emulator that finishes takes the next group, so both parts share the emulators. Both parts use the same APKs; the script picks the tests of each part by package.
  Before an admin group the screen becomes a landscape tablet (1920x1200, density 240). Before a player group it becomes a phone (1080x2400, density 420).
- It runs the AndroidX Test Orchestrator with `adb shell am instrument`, not Gradle, because one Gradle build cannot run different tests on different devices.
  It takes the orchestrator and test services APKs from the Gradle cache, or from Google Maven.
- Tests that hit the harness error run again, up to four times, as with `run-e2e-tests.sh`.
- Everything goes to `build/e2e-parallel/`: `results.tsv`, the backend logs, the raw output and logcat of every emulator, and the screenshots of failed tests.
- Every emulator needs about 2 to 4 GB of memory and every backend about 1 GB. Three emulators fit on a Mac with 16 GB.

The tests use the AndroidX Test Orchestrator. Every test starts in a new process with empty app data.
A failed test saves a screenshot in `/sdcard/Download/e2e` on the device. The error message also lists the texts that were on the screen.

## Run the tests on GitHub

The workflow `.github/workflows/ui-tests.yml` runs the same tests from GitHub. Until the apps are in production it runs only by hand, in **Actions > Test · UI (emulators) > Run workflow**. Pick where it runs, the app, and optionally test classes.
In both cases the runner starts the local backend on the emulators, like `npm run e2e:backend`. No test touches the production project.

### On an emulator in the GitHub runner (default)

- Free, because the repository is public.
- The admin part runs on a `pixel_tablet` emulator and the player part on a `pixel_6` emulator, both API 34. Both jobs build the same app.
- It uses `scripts/run-e2e-tests.sh`, so only the tests that hit the harness error start again.
- The results, the reports, the screenshots of failed tests and the backend log are saved as artifacts of the run.

### In Firebase Test Lab

- Test Lab devices cannot reach the runner, so a temporary Cloudflare tunnel gives the backend a public https address.
- The tests get that address in the `e2eBackendUrl` instrumentation argument. Without it they use `http://10.0.2.2:5055/api`.
- The admin app runs on a `MediumTablet.arm` device in landscape and the player app on a `MediumPhone.arm` device. Both use API 34, English and UTC. The run can pick other devices.
  The runner also uses UTC, so the seeded round times match the device.
- Test Lab runs every failed test again up to 3 times. This also retries real failures.
- The results, videos, logs and screenshots are in the Firebase console under **Test Lab**. The run saves the backend and tunnel logs as artifacts.
- It uses the same Google Cloud sign-in as the deploy. See [Automatic Firebase deploy](ci-deploy.md).
- Test Lab has a free daily quota. A full run of both apps uses more than that, so it costs money on the Blaze plan.

### On the pull request to main

On the GitHub emulator the admin part runs in three shards, each on its own emulator and backend (`E2E_SHARD=index/count` of `scripts/run-e2e-tests.sh`): whole, it took more than the two hours of a job (17-dic-2026). A list of tests and Test Lab run each part whole.

The pull request from `develop` to `main` does not run the UI tests until the apps are in production, because a run of both apps takes close to an hour. Run them by hand before a release that changes the apps. To run them again in the pull request, add the job `ui-tests` back to `.github/workflows/firebase.yml` (it calls this workflow with `runner: github-emulator` and `app: both`) and add it to the `needs` of **Build and test**.

## What the tests cover

243 tests: 173 for the admin part and 70 for the player part. All pass on the emulator, except 2 that skip on purpose:
`ScenarioOrganizerTest` and `RehearsalPlayerTest` run only with their own arguments.

| Class | Tests | Area |
| --- | ---: | --- |
| `SignInTest` | 11 | Sign in, wrong password, empty fields, disabled account, no network, reset password, session restore, logout. |
| `TournamentListTest` | 13 | List rows, switches, roles (super admin, editor, editor without tournaments, player), permission error for a player. |
| `TournamentScreenTest` | 13 | Rounds, table chips, finished, running and not started tournaments, totals tables, back, editor access. |
| `TableStatesTest` | 10 | Penalty explanation, hand counts, totals with a wrong sum, incomplete rounds, chicken column on and off. |
| `PlayersScreenTest` | 12 | Columns, filters, searches, open slots, linked accounts, large tournament. |
| `TeamsScreenTest` | 7 | Team list, searches, unicode team names, open slots, back to the players and to the tournament. |
| `PlayerAssignmentTest` | 8 | Clear, substitute and team edit dialogs. |
| `EditTournamentTest` | 16 | Edit dialog tabs (General, Venue, Organizers, Schedule, Data), cancel, save, agenda rows, match time, delete with confirmation, editor is refused. |
| `CreateTournamentTest` | 20 | Form defaults, validation messages, match time, and a valid creation with a main organizer that opens the new tournament. |
| `SelectFieldsTest` | 3 | The country and time zone select fields of the new tournament form. |
| `TableEditingTest` | 13 | Hand entry in the admin table editor, the Completed switch, an editor save, and conflicts with another editor. Each save waits until the server has it. |
| `RoundControlTest` | 7 | Round control, the plan B of the Timer: the clock of a round, what the players can do, and an editor of the tournament who uses it. |
| `ToolsDialogsTest` | 4 | ID card and invitation dialogs. |
| `InvitationsTest` | 4 | Invite from the selection of the players list: the send asks for a missing email, a typed email, a valid email, email refused by the mailbox. |
| `GlobalScreensTest` | 11 | App users, App errors, EMA registry, statistics, theme. |
| `StatisticsTest` | 6 | The Statistics screen of a tournament: the tournament and table filters, a table not completed, the whole tournament, back. |
| `RankingAndTimerTest` | 13 | Ranking board paging and rows. The Timer opens from a tournament, waits for the gong, and Play and Pause change the clock of the round on the server. |
| `ScenarioOrganizerTest` | 1 | A long organizer scenario in phases. It runs only with its own arguments. |
| `PlayerSignInTest` | 8 | Player app sign in and errors. |
| `PlayerHomeTest` | 12 | Tournament card, the Playing or Played ribbon, My tournaments tab, schedule and map in Info, roles, theme, sign out. |
| `PlayerTournamentTest` | 14 | Tabs, my tables, all tables, ranking, info. |
| `PlayerStatisticsTest` | 10 | Tournament and personal statistics, and the message for an account with no EMA number. |
| `PlayerHandEntryTest` | 10 | Add draw, add win (discard and self-draw), penalty dialog, review, cancel. |
| `PlayerRoundStartTest` | 4 | Waiting for the gong until the Timer starts the round, and a player who sets the seats of a table without seats. |
| `PlayerMatchTimeTest` | 3 | Extra time and time over at the end of a match. |
| `PlayerRankingSearchTest` | 2 | The search box of the ranking filters its lines. |
| `OrganizationsTest` | 7 | Clubs: the list, create, edit, delete, the unsaved changes question, an editor without New organization. |
| `RolesTest` | 5 | Users > Roles: standard and custom roles, duplicate, rename, delete, a name already taken. |
| `ActivityTest` | 5 | The activity of a tournament and of all of them: a table saved on the server, its details, the filters. |
| `RegistrationsTest` | 5 | The Registrations screen of the organizer: open and close, add a person with the EMA search, remove. |
| `PlayerCountTest` | 6 | Number of players: groups of 4, the review, an added table, cancel, a finished tournament. |
| `TimerAndRankingControlTest` | 8 | Timer, Ranking and QR Control of the desktop and the web, the projections, the alerts of the tournament. |
| `PlayerRegistrationTest` | 3 | The registration of a signed-in player: Confirm, the place, the cancellation. |
| `PlayerRulesTest` | 6 | Combinations (search, fold), Penalties overview. |
| `PlayerProfileTest` | 6 | The profile: data, the private alias, the version that copies with a tap, delete account, close. |
| `PlayerInfoMenuTest` | 5 | The More menu: credits, how the draw works, Support with a message that reaches the mailbox. |
| `SuiteSwitchTest` | 4 | The switch between the player part and the admin part on a phone. |
| `RehearsalPlayerTest` | 1 | The automatic player of a rehearsal (`docs/rehearsal.md`). It runs only with the rehearsal arguments. |
| `TournamentJourneyTest` | 1 | A whole tournament from the admin app: the form, the picker for a player, Play on the Timer for each round, tables that the phones fill in, the last hand in the table editor and the ranking. |
| `PlayerTournamentJourneyTest` | 1 | A whole tournament from the phone of one player: seats before the gong, hands from this phone and from the other phones of the table, the hand 16 that closes the table, the last hand of the tournament and the ranking. |

## Journey tests

`TournamentJourneyTest` (admin app) and `PlayerTournamentJourneyTest` (player app) play a whole new tournament of 16 players and 2 rounds.
The app under test plays one person. The other people play through the API of the local backend, as from their own devices: the organizers create, assign and press Play, and the 16 players set the seats and write the hands from their phones.

- Each test makes its own players with `POST /__e2e/journey-players`: EMA players 10000901 to 10000916, each with a player account `journey01@e2e.test` to `journey16@e2e.test`.
- At the end the test deletes the tournament and calls `DELETE /__e2e/journey-players`, so the counts that other tests check (accounts, EMA players) stay the same.
- Slot 1 wins the hands of its tables and the other tables only draw, so slot 1 is first in the final ranking.
- Each test takes 2 to 4 minutes.

## Test accounts

Every account uses the password `Passw0rd!-e2e`.

| Email | Role | Notes |
| --- | --- | --- |
| `admin@e2e.test` | Admin | Sees every tournament. |
| `editor@e2e.test` | Editor | Member of `test-live-ongoing`, `test-min-16`, `test-incomplete-states` and `test-last-table`. |
| `outsider@e2e.test` | Editor | Member of no tournament. |
| `disabled@e2e.test` | Editor | The account is disabled. |
| `player@e2e.test` | Player | Sits at a table of the live tournament that has 11 hands. |
| `seated@e2e.test` | Player | Sits at a table that has seats and no hands. |
| `waiting@e2e.test` | Player | Has no seat in the running round yet. |
| `done@e2e.test` | Player | Sits at a finished table. |
| `stranger@e2e.test` | Player | Plays in no tournament. |

## Restore data after a test

A test that changes data calls `E2eApi.reset("test-id")`. The backend then writes the original data of that tournament again.
The route `POST /__e2e/reset?only=test-a,test-b` exists only in the local backend script. It is not part of the real API.

## Known limits

- The Compose test harness sometimes resumes an app coroutine on a thread that is not the main thread.
  The app then fails with "must be called on the main thread" or "State must be at least 'CREATED'".
  The same code works on a device. `scripts/run-e2e-tests.sh` starts only those tests again, up to four times. Other errors fail at once.
- Most tests start with a saved session file, not with the sign-in screen. Only `SignInTest` and `PlayerSignInTest` use the sign-in form.
- Round 4 of the live tournament starts 15 minutes before the seed run. The apps allow hands only while a round plays (120 minutes by default). Tests that enter hands call `E2eApi.reset("test-live-ongoing")` first. Start the backend again if it ran for a long time.
- The emulator must use the time zone of the computer, because the seed writes round times in that zone. The run script sets it.
- A test never closes the activity at its end. The orchestrator ends the process.
- Dates show in the language of the emulator. Tests do not check dates.
- The tests do not send real emails. The local backend keeps them in memory: `GET /__e2e/mail`.
