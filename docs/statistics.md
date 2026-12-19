# Statistics

Both apps show the same statistics. One shared use case computes them: `CalculateStatisticsUseCase` in `:domain`.
`LoadStatisticsUseCase` loads one tournament through the existing repositories and revision cache.
`LoadStoredStatisticsUseCase` shows a person or a group of tournaments from the sums that the server keeps (see Server statistics store).
All statistics are public: every role, and a guest, sees the statistics of every public tournament (rule of 2026-11-19).

## Rules
- A table counts when it is completed. It counts with hands or with manual totals.
- A table with manual totals takes its scores, points and positions from the totals, because the signed score sheet
  wins. Its done hands still count in the hand statistics (hands won, self-draws, deal-ins, best hands, rivals...),
  even when they do not add up to the totals: they are what was really played.
- Hand statistics use only completed tables that have entered hands. Totals-only tables have no hand data.
- A hand counts when it is done (or its table is completed) and has a valid result. Rules match `handScoring.ts`.
- The place at a table comes from the score. Equal scores share the place.
- Rates need at least 8 hands before a leaderboard shows them.
- **Top players** is a spider web with the four corners of the skills chart: best win rate (top), best self-draw rate
  (right, with at least 3 won hands), lowest deal-in rate (bottom) and best hand average value (left). At the end of
  each axis a block shows the stat, the photo of the best player, the name and the value (a tap opens the player).
  The shaded shape is the average player as a share of the best one (for deal-in, best ÷ average), so outside is
  always better. On a phone the web is a tall diamond between the blocks.
- A person is linked to the slots with the same EMA number.

## What the screens show
The tournament and table views use plain rows with a title. The player view uses three big cards (`PlayerStatisticsPanel`).
The two apps use a wider viewport (1100 dp) for the person view.
- **Player**: cards in this order: Skills, Places, Totals, Records, Best Rivals. The Skills and Places cards have no title. On wide screens the header and Skills are on the left, Places on the right, and Totals use the full width below.
  - **Totals**: tournaments, tables, hands, a ring chart of the hands won, lost and drawn (the outer ring shows the way of each win or loss, and the chicken hands as a part of the wins by discard).
  - **Records**: in this order: highest table score, highest hand score, hands won on a table, best tables won streak, best hands won streak, hands without a deal-in, most chicken hands (total), most chicken hands on a table, and last highest penalty got (the biggest single penalty, `TableResult.maxPenalty`). No highest rank (removed 2026-11-15). Runs of tables and hands join across all tables of the player in play order, also from one tournament to the next. A table without entered hands does not break a run of hands. Data: `TableResult.winRun` and `noDealInRun` (`HandRun`: best, start, end).
  - **Best Rivals**: the top 3 opponents (the name of each rival with five big numbers: shared tables, finished above you, your discards to him/her, his/her self-draws, his/her wins on a discard of another player) with at least 2 shared tables. The score is `10 * tables behind + 5 * discards + 3 * self-draws + 1 * wins on another player's discard`, divided by the shared tables. The weights are in `RivalWeights`. Every number counts only the tables that you and the rival played together. The tooltip of the card says this and lists the four criteria and their weights, without reasons. An opponent is the EMA number, or `tournamentId#slotId` without one (`RivalTally.opponent`).
  - **Skills**: a radar chart with four axes. Win rate (wins per hand, full at 40%), self-draw rate (self-draws per win, full at 50%), deal-in rate (deal-ins per hand, full at 25%) and hand value (average winning hand, from the 8 point minimum to 32). The full values are in `skillsOf`.
  - **Places**: a ring chart with the count and share of each place, the average place, and a chart of the place in the last 10, 20, 50 or all tables. Each dot has the date and time of the round under it.
  - **By tournament** (scope My tournaments in the player app, Player tournaments in the admin app): one card for each tournament, with the tables, hands, best table score, rank, a skills chart and a places ring chart. The newest tournament comes first and the five newest are open. Only five show at the start. "Show 5 more" and "Show all" show more. A select field of the tournaments (its search field filters the list) scrolls to one tournament. A "From" and a "To" date show only the tournaments in that range. The ranks load for the tournaments on screen only.
- **Tournament**: summary (tables completed, hands played, draw rate, average winning hand, highest hand), top lists (points, win rate, deal-in rate, self-draws).
  - One row of round chips chooses the whole tournament or one round, and every card shows that round (`TournamentStatistics.forRound`). A round without a completed table has no chip. The row scrolls sideways; in the player app it stays above the scrolling cards.
  - No Totals card for one tournament (removed 2026-11-18: tables and rounds were not needed; the ring shows the hands of the chosen round). The group view keeps Totals: tournaments, tables, players, hands. **Hands**: ring chart of wins by discard, by self-draw and drawn, and average hands per table, average winning hand and penalties. The ring has no part for lost hands: in a tournament every win is a loss of another player. With the whole tournament chosen and three or more rounds with hands, a line chart under the ring shows the share of each way to end a hand in each round, with the percentage of each guide line (a tap shows the round in a bubble). The averages, the time per hand and the penalties close the card. **Time per hand**: since 2026-11-18 the server stamps each hand when it becomes done (`doneAtMs`, `doneStamps` in `tableManagerService.ts`; undone clears it). The time of a hand is the gap to the done hand right before it, counted only between 1 and 30 minutes (`handTimesMs`), so hands entered in a row at the end of a table or after a break leave no time. The value shows only when some hand has a time. **Records**: highest hand value, most points from one hand, best table score, most hands won at one table, and the runs; for one round the run of tables is hidden (one table per player). No highest penalty.
- **Table**: result table (place, score, points, wins, deal-ins), hands, score after each hand.
- The player header shows photo, name, country and EMA number. The tournament header shows logo, name and dates.

## Where the buttons are
- **Statistics icon**: `StatisticsIcon` in `:ui` (Insights). Every statistics button, tab and screen uses it. The ranking icon is `Leaderboard`.
- **Player app**: the tab "Statistics" of the tournaments screen (the last one, after "My tournaments" and "All") opens with the player of the account, or with all tournaments and players without one. "Tournament statistics" at the end of the Info tab of a tournament opens with that tournament. The Table and Player screens have a top bar button.
- **Admin app**: the statistics button is on the right of the top bar of the Tournaments, Tournament, Players, Teams and Tables screens.

## One screen with filters
Both apps show one statistics screen, without tabs: a row of filters on top (`StatisticsFilterBar`) and the statistics under it (`FilteredStatistics`), both in `:ui`. Each active filter is a chip; a tap on the chip removes it. Without filters the row says "All tournaments and players". The **Filters** button opens `StatisticsFiltersDialog`: player, rival, tournament, country of the tournaments, country of the players (with "No country") and the years from and to. Nothing changes until **Apply**; **Clear** empties the fields. The filters combine (`StatisticsFilters`) and are kept across a page refresh (`encode`/`decode`).
- A chosen country of the players narrows the list of the players. The country and the years of the tournaments narrow the list of the tournaments.
- **Tables against** (the rival) shows only with a player on the screen, and lists only the players with an EMA number who shared a table with that player (`opponentsOf`). Choosing another player in the dialog hides it until Apply. The country of the players does not apply with a player (the field is disabled). Another player clears the rival.
- On a phone the row of filters hides with the tab rows when the statistics scroll down (`HideOnScrollTabs`) and shows again when they scroll back up by the same distance, or when the filters change. A small move back as the finger stops does not show them.

What shows depends on the filters (`StatisticsFilters.view`):
| View | Filters | Shows |
| --- | --- | --- |
| Person | a player | The player cards over the kept tournaments, then one card for each tournament. With a rival the screen compares first: **Head to head** (`HeadToHeadCard`, both players side by side with the better number in bold) and **Shared tables** (`SharedTablesCard`, place and points of each one, newest first), from `headToHead()`, which loads the rival too; then the player cards over only the tables against that rival (`PersonStatisticsData.only`), without the tournament list. |
| Table | a tournament, a round and a table | The table. Only a table entry point sets round and table. |
| Seat | a tournament and a seat | The standing, the place after each round and the player cards of that tournament. A tap on a player of a tournament opens it. |
| Tournament | a tournament, no country of the players | The tournament, with the round chips. |
| Group | anything else | Totals (tournaments, tables, players, hands), Hands, Records and the top players of the kept tournaments and players. |

A tap on a player or a rival opens that person with the filters of the tournaments kept.

## Server statistics store
The server keeps the statistics up to date. A request never builds them.
When a table that is or was complete changes (save, reset, edit), the same Firestore transaction updates the store (`statisticsStore.ts`, called from `saveTableStateInTransaction` and `resetTable`). Other saves do not touch it.
The update uses the table and hands that the transaction already holds. The memory use is the size of one table, whatever the number of tournaments.

| Collection | Content |
| --- | --- |
| `statsTables/{tournamentId}_{round}_{table}` | The digest of one completed table: the table totals and one result for each seat (`buildTableDigest` in `statisticsDigest.ts`). `emaIds` lets a query find the tables of a player. |
| `statsPlayers/{emaId}` | The sums of one player over all tournaments. `leaderWinRate` and `leaderDealInRate` exist only with at least 8 hands, so the leaderboard queries skip other players. |
| `statsTournaments/{tournamentId}` | Points and score of every slot, the team of every slot, and the chicken hands and best hand of every slot at every table. The standings read only this document. |
| `statsGlobal/overview-{0..7}` | The sums of all tournaments, in 8 shards. A request adds the shards. |
| `statsTournamentSummaries/{tournamentId}` | The table sums and the sums of each person of one tournament (`statisticsGroups.ts`). `statsTournaments.revision` goes up on every change; a read rebuilds a summary whose revision or `SUMMARY_VERSION` is old, from the `statsTables` of the tournament. A group reads one summary for each tournament. |

An update subtracts the stored digest of the table and adds the new one, so an edit does not count twice.
`TableResult` has `rivals`, `winRun` and `noDealInRun` since digest version 3, and `maxPenalty` since version 4. Change `DIGEST_VERSION` when the rules change, then run the backfill.

Requests (they read a fixed number of documents, or the tables of one player):
- `GET /tournaments/statistics/groups` (any account) and `GET /public/statistics/groups` (anyone): the statistics of a group of tournaments. Filters: `tournaments` (ids, comma separated, up to 200), `tournamentCountry` (two letters), `playerCountry` (EMA code, or `none` for no country), `from` and `to` (ISO dates of the first day). The country of a player is read from the EMA registry at the time of the request. With a country of the players, only the tournaments where one of them played count. Hidden players are left out of the persons.
- `GET /tournaments/statistics/overview` (any account): the sums, the highest hand, the number of tournaments, and the players of three leaderboards (top 5 each).
- `GET /tournaments/statistics/me` (any account): the results of the player of the account. The account sees only the tournaments that it can see in the tournament list.
- `GET /tournaments/statistics/persons/:emaId` (every signed-in account): the same for another player. The results come only from the tournaments that the account can see. A player picks the other player from `GET /players`, which lists only the people that the player plays with.
- `GET /tournaments/statistics/me/standings?tournaments=a,b` and `.../persons/:emaId/standings?tournaments=a,b`: the final place of the player in up to 25 tournaments, with the place of the team, the place by chicken hands and the place of the best hand. The apps ask only for the tournaments on screen.

The tournament scope with one tournament loads the hands of that tournament. The person scopes use the server store in both apps and load no hands.

Other events that call the store:
- Assigning an EMA number to a slot after tables started builds the statistics of the tournament again (`refreshTournamentStats`).
- Deleting a tournament takes its numbers out of the sums first (`removeTournamentStats`).

### Backfill
Run once after the first deploy, and again after a change of `DIGEST_VERSION`. It works one table at a time and is safe to repeat.
```
cd firebase/functions
npm run backfill:statistics          # preview
npm run backfill:statistics:apply    # write
```
It also deletes the old `tournaments/{id}/cache/statistics` documents.

## Player level

- The **skill score** is the mean of the four skill axes of the skills chart, from 0 to 100. `SkillScale` in `Statistics.kt` has the axis limits.
- The **level** comes from the score: Beginner (under 30), Intermediate (30-44), Advanced (45-59), Expert (60-74), Master (75 or more).
- A player needs 8 hands for a level. The level is provisional under 100 hands.
- The limits are a first estimate on an absolute scale. Calibrate them with real data before the team uses them to compare or seed players.

### Feature flag

- The Firebase Remote Config key `levels_enabled` (boolean) controls all level UI. The default is off.
- The server reads the key and serves it on the public route `GET /config`. The server caches the value for 60 seconds.
- Both apps load the flags at start. The flags go to the UI through `LocalFeatureFlags`.
- When the flag is off, the apps hide the medals, the level badge, the skill score and the score change. The skills chart stays.

### Where the level shows

- **Statistics screens**: a large medal with a ribbon (`LevelRibbonBadge`) above the skills chart, with the skill score and an info icon.
- **Player app, table lists**: a small medal (`LevelMedalTag`) before the name of each player. A tooltip gives the level and the score.
- **Player app, table screen**: the medal shows the level after the round of the table. Under the name, an arrow shows how much the table changed the skill score. The change needs a score before and after the round.
- **Scope**: in the player app the level uses only the completed tables of the open tournament. It is provisional until 100 hands. A level over all tournaments needs the person results of the server store, which only the admin app loads.
- **Icons**: sprout (Beginner), tree (Intermediate), flame (Advanced), star (Expert), black hole (Master). The ring has one more lit segment for each level.
