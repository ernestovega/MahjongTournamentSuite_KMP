# Multi-editor sync

Several people can edit one tournament at the same time. This page describes how the app and the backend keep their data in step.

## Rules

- **The server always wins.** When the server has a newer version of a table, the editor shows the server data. The app never merges fields.
- **Every replacement is shown.** A dialog names the table. If the user had typed values, the dialog lists them so the user can type them again.
- **A save names the version it is based on.** The backend refuses a save from an old version with HTTP 409. The 409 answer carries the current table.
- **A user must save or discard before leaving a table.** At most one table can have unsaved changes.
- **A hand without Done is confirmed.** A changed hand with a valid result (winner and score) and Done off does not
  count. That can be on purpose, or a Done that the editor forgot to mark again after a correction, so Save first shows
  "Mark them as done?" with the hands grouped by round and table, and three buttons: "Mark as done and save" (the
  main one: it ticks Done on those hands and saves; off when a hand cannot be done, such as a half filled penalty),
  "Save without marking" and "Cancel" (`HandsNotDoneDialog`, `TableManagerEditorState.changedValidHandsNotDone`,
  `TableManagerEditorState.markHandsDone`). A hand cleared to delete it, a completed
  table and a table with Manual scores are not asked about.

## How the app finds changes

1. The backend keeps `dataVersions.tableVersions` on the tournament document. Example: `{"1_3": 7}`. Each save and each reset writes the new version of its table.
2. `GET /tournaments/{id}/sync/manifest` returns these versions in one Firestore read.
3. The table editor calls the manifest on a schedule (`PollSchedule`):

| User state | Interval |
|---|---|
| Active, no unsaved edits | 10 s |
| Active, unsaved edits | 5 s |
| No input for 2 minutes | 30 s |
| No input for 5 minutes | Stops. A dialog asks the user to continue. |

4. `TableChangeDetector` compares the manifest with the versions the app holds. Only a **higher** server version is a change. A lower version means the manifest was read before the user's own save.
5. The app loads only the changed tables. `RoundEditorSync` skips a check while a save or a load runs.

## Cache rules

- `SessionRepositoryCache` returns a cached value for 10 seconds after the server confirmed it. After that it waits for one revision check. It never returns old data and refreshes in the background.
- Cached requests of one screen share one manifest request for 2 seconds (`shared`).
- A tournament manifest also answers the global revision checks for those 2 seconds (`sharedAndSeed`): the tournament list, the EMA players, the accounts and the profile do not ask `GET /sync/manifest` again. The player tournament screen first calls `prefetchRevisions`, so a refresh without changes costs **one request**, and a change costs that request plus the download of what changed. A write still drops every shared answer, and the next read asks again.
- A save, a reset or a conflict marks the cached copies old.
- `RefreshMode.CACHED` returns any held value and never asks the server. Only a write that made the value old, or an empty cache, causes a load.
- `TournamentTableStore` holds all tables with their hands for the rankings. The first ranking load makes one request. After that the ranking makes **no request**, also when it opens again. The table editor keeps the store current: its saves, its loads and its polling feed it. When polling finds a change in a round that is not open, it loads that table too.
- The manifest also carries the revisions that all tournaments share: tournaments, EMA players, countries and accounts. So one poll sees everything that can change.
- Polling watches every revision. A higher number marks the cached copies that depend on it as old, and the next read fetches them. The editor reloads the player names (players or EMA players changed) and the tournament settings (tournaments changed) at once. A reload that fails is tried again at the next poll.
- The generated files (ID cards, ID list, EMA report) follow the same rule. They are reused without any request until polling marks them old. The EMA export first runs one poll, then uses the held data like the ranking.
- The ranking screen loads once and stays still while it is open. The EMA export forces a fresh load.
- A new draw (the draw of the registrations, a change of the number of players) raises the `draw` revision of the tournament manifest. Tables then disappear or get other players without a save, so `tableVersions` does not show it: the app drops every table it holds, also the copy saved on the device, and loads them all again. The saved copy of the tables keeps the `draw` revision it belongs to.
- Every write marks old the cached data it changes, also when the server raises the revision anyway, so the next read does not wait for the 10 seconds. The registrations mark the tournament list old (it shows the counters), and the draw the whole tournament. The organizations mark the tournament list old (it shows the organizers).
- `CacheCoverageTest` (`:data:jvmTest`, every night in CI) gives every request of `FunctionsBackendApi` a policy: cached, live with a reason, a write that marks the cache old, or a write of data that nothing caches. A new request without a policy, a cached read outside the cache, a write that marks nothing old, or a revision of the server that the app never reads fails the test.

## Answers saved on the device

- Some answers are also saved on the device, so a new start of the app does not download them again: the tournaments list, the players and the teams of a tournament, the EMA players and all tables with their hands. The web apps use the local storage of the browser. Android uses the cache folder of the app, and the desktop app uses `~/.mahjongtournamentsuite/cache`.
- A saved answer keeps the revision it was loaded at. After a new start, the app asks the server for the revision first (one manifest request) and uses the saved answer only when the revision is the same. The saved tables are compared table by table with `tableVersions`.
- A saved answer is never fresh. `RefreshMode.CACHED` also checks its revision once, because polling does not know that it may be old.
- Signing in or out removes every saved answer. The answers of one account are never read for another account.
- When the local storage of the browser is full, the app removes its saved answers and saves the newest one. A failed read or write never stops the app. It only loads from the server.
- Each saved answer records the field names of its type, also the nested ones. A new app version whose answer types have other fields ignores the old answers. The web cache uses at most about 3 MB of local storage, so the session and the settings always find room.

## Backend rules

- A save runs in one Firestore transaction. It reads the table and its 16 hand documents **by document**, not by query. A query locks a range, and then editors of different tables wait for each other.
- Only a save that completes a table runs the "other incomplete tables" query. It uses `limit(2)`.
- The answer of a save is built from the data the transaction wrote. The client needs no second read.
- The global `_meta/dataVersions` document changes only when a table completes or reopens.
- `tablesWithProgress` on the tournament document counts the tables with data. Changing a player after results start is checked with it. `progressTracked: true` marks a tournament that keeps the counter.
- Reset is a transaction and **admin only**.
- The change log (`tournaments/{id}/changes`) records who changed which fields, with the old and the new value. Totals that follow from the hands are left out.

## Data revision and file names

- The **data revision** is the sum of the versions of all tables. Every save and every reset adds 1. It is written `r123`.
- The tournament screen shows it under the title: `Results r123 · checked 15:30:12`. The time is the last poll that the server answered. The ranking shows `Results r123 · loaded 15:30:12` in its top left corner.
- Generated files carry the date and time in their name: `<tournament>-<kind>-<yyyymmdd-hhmm>.<ext>`. The EMA report also has the revision of the results it holds: `Madrid-Open-ema-report-r123-20261011-1530.xlsx`. ID cards and the ID list depend on players, not on results, so they have no revision.
- The same `r123` in the screen and in a file name means the same data.

## Data requirements

- Every table has its 16 hand documents. A save needs all 16. New tournaments get them at creation.
- The tournament document has `tablesWithProgress`. Saves and resets keep it.
- A save of a table without hands fails with 404. A save always needs `expectedVersion`.


## Tests

| Layer | Command |
|---|---|
| Backend unit tests | `cd firebase/functions && npm test` |
| Backend with the Firestore emulator | `cd firebase/functions && npm run test:integration` (needs JDK 21) |
| App logic and UI tests | `./gradlew :data:jvmTest :adminApp:jvmTest` |
| Web target | `./gradlew :data:wasmJsTest :adminApp:wasmJsTest` (needs headless Chrome) |

The emulator does not make a blind write wait for a transaction that read the same document. Production Firestore does. So the test for "change a player while the first result is saved" checks consistency only.

## Known limits

- The only ways to write a table are `PUT .../state` (needs a version) and `POST .../reset` (admin). The old routes without a version check are gone.
- Locks, autosave and a viewer for the change log are not built.
- A new tournament is written children first and the tournament document last. If any write fails, everything written is deleted, so no tournament is left without hands.
- Two last tables that complete at the same moment, and two saves of the same table, wait for each other for about 3 seconds on the emulator. They are rare.
