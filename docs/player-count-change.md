# Change the number of players of a tournament

Last minute withdrawals can leave a table short, and late people can fill one more. Before the first hand, the admin
app takes whole tables out of a tournament that has its draw, or adds them, and makes the draw of every round again.
During the tournament people can still leave in groups of 4, and the rounds left are drawn again.

## Where

- **Players** of the tournament: the top bar button **Number of players**.
- **Edit tournament > Data**: the button **Change the number of players**, below Players, Rounds and Tries. It is hidden
  while the registrations are open (the number of places is still free there).

Both need the right to configure the tournament (`tournament.configure`): a super admin, an admin, the club admin of an
organizer, or an editor of the tournament with that right. An account without it does not see the button.

## When

Before the first hand the number can go down or up (the steps below). Once some table has data (a hand, a manual
total or a completed table) people can only leave, and the rounds after the last one with data are drawn again (see
**During the tournament**). When it is not possible, the button looks off and its screen explains why:

| Reason | Code of the server |
| --- | --- |
| Every round already has data: no round is left to draw | `NO_ROUNDS_LEFT` (409) |
| A round that would be drawn again already has data (a race with a table) | `ROUND_STARTED` (409, with the round) |
| The tournament is finished | `TOURNAMENT_COMPLETED` (409) |
| The registrations are closed and the draw is not made yet | `DRAW_PENDING` (409) |

## The steps

The change has its own screen (`PlayerCountRoute`, `PlayerCountScreen.kt`), opened from Players and from Edit
tournament > Data. It survives a reload of the web, and a row of steps at the top says where the organizer is:
**Who leaves or comes**, **Teams** (only in a team tournament where some team loses people), **Review** and
**Done**. The ⓘ next to the numbers explains the change in short.

1. **Who leaves or comes.** The top says the number now and after the change ("After" only shows when it fits in
   tables of 4).
   - **Who comes?** − and + add whole tables of 4, before the first hand, up to 400 players. The new slots are empty,
     numbered after the highest one, to assign afterwards in Players (or Teams). In a tournament with registrations,
     the new places can go to people of the waiting list, in its order, up to the number of new places.
   - **Who leaves?** The organizer marks the people who leave, and the screen counts them: "Marked: 7. Mark 1 more or
     unmark 3." In a team tournament people are marked too, never whole teams (Ernesto, 24-nov): each line shows the
     team of the person, and the search finds people by the name of their team. A team that loses someone is completed
     again in the next step. At least 16 players stay, so the list
     stops there.
   - Adding and removing never go together: tables can only be added with nobody marked, and people can only be
     marked with no table added. The screen says so where it applies.
   - A search field above each list (people, waiting list) finds them by name, slot number, EMA number or team. It
     only hides lines: the people marked stay marked.
   - **Continue** only works when the choice fits in whole tables.
   **Teams** (Ernesto, 24-nov). The teams that lost people, each with who is left ("Dragons (3 of 4)"). Each person
   has a button with their team: its menu moves them to another of those teams. **Propose** completes them with few
   moves (`PlayerCountRules.proposeTeams`: the most complete incomplete team takes the players of the least complete
   one), and **Undo** undoes the moves. **Continue** only works when every team has 4 players: no team stays
   incomplete after this step (Ernesto, 24-nov). Changing who leaves forgets the moves. People can also be dragged by the handle on their left and dropped on a team with room. People keep their slot number; only their team changes.
2. **Review.** The screen says what is deleted (the tables of every round, the people who leave, their
   registrations, and with teams the people who change team), what is added
   and what is kept (the other players with their EMA player, account and email, the
   rounds with their times and clocks). The button **How does the draw work?** explains the draw, as when a tournament
   is created. The red **Make the new draw** asks one last time, in a short red dialog, because it cannot be undone.
3. **Draw.** The app computes the new draw of every round, as at the creation (docs/draw.md: the first way, and the
   second one when the first takes too long; nobody meets twice; with teams, four
   teams at each table), and sends it. The server checks it again and saves it in one go. While it runs, the screen
   shows the tries and cannot be left. **Done** then says how many people got an email and who must be told by hand.

## During the tournament

Decided with Ernesto on 22-nov, done on 1-dic (`services/playerCountDuring.ts`, the same route with `fromRound`):

- The first round drawn again is the round after the last one where some table has data
  (`PlayerCountRules.firstRoundToDraw`). The rounds before it stay as they were played. With data in every round the
  screen is locked (`NO_ROUNDS_LEFT`): a person who leaves then is a substitution in Players.
- People only leave, in groups of 4: no added tables and no waiting list. The screen shows the notice "The tournament
  is in play…" and the steps are **Who leaves**, **Teams**, **Review** and **Done**.
- The people who leave are not deleted: their slot gets `withdrawal = {fromRound, keepsResults}` and keeps its EMA
  player, account and registration. They stay in every ranking (Admin, Player, projection), struck through, with
  "left from round N" or "left from round N, results annulled" next to the name. A team whose four people left is struck through too.
- **Points of the people who leave** (the head referee chooses in Review): the rounds they played count and they get
  0 in the rest, or every round is annulled (0 everywhere). The ranking ignores the rounds per `PlayerWithdrawal`.
- **Teams.** The teams that lose people are completed in the step Teams as before. A person who changes team keeps
  the old one in `formerTeams` (`{team, untilRound}`), and the head referee chooses where the points of that person
  go: to the team of each round (default) or all to the new team (`teamPointsToCurrent`).
- **Every team by hand** (Ernesto, 1-dic): besides **Propose**, the switch **Show every team** in the step Teams lists
  every team, also the complete ones, so anyone can move between any teams with the menu or by dragging. A person
  taken out of a complete team leaves room for someone else; **Continue** still needs every team with 4. The switch
  works before the first hand too.
- **The draw** (`DrawTournamentScheduleUseCase.roundsLeft`): only the rounds left, on the people who stay, with the
  rounds played as history, so nobody meets a rival of the rounds played again; with teams, four teams at each table
  (by the teams of now). Each block searches with new tries for up to 2 minutes with the usual limit of meetings
  (Ernesto, 1-dic: "at least a couple of minutes"); only then the limit goes up by one, and again every 2 minutes,
  with 10 minutes in all (`roundsLeftStrictSearch`, `roundsLeftLimit`). **Done** says when someone meets a rival once
  more than usual (`extraMeetings`). The server checks the draw again with the same rules
  (`roundsLeftProblem` in `tournamentDraw.ts`).
- **The server** refuses a round to draw that already has data (`ROUND_STARTED`, a table that started meanwhile),
  replaces the tables of those rounds with a higher version, deletes the tables left over, writes the withdrawals and
  team moves, sets the new number, and puts everything back on any failure. The activity log records the change with
  `fromRound` and `keepResults`.
- **Emails** (Ernesto, 1-dic: offered, never forced). Review asks "Emails": send one to the people who stay and the
  people who leave (the default), or none. With emails (`sendEmails`), the people who stay get their new tables of
  the rounds left, and their new team when it changed; the people who leave get the round they leave from and whether
  their results still count (`duringStayEmail`, `duringLeaveEmail` in `playerCountEmails.ts`, in 8 languages, the
  contact as reply-to). **Done** lists who got none. Without emails, **Done** reminds the organizer to tell the room,
  and the apps already show the new tables.
- People who left in an earlier change are not listed again; integrity checks (`tournamentIntegrity.ts`) count only
  active people and know which team each one had in each round.

## What the server does

`POST /tournaments/{tournamentId}/player-count` (`firebase/functions/src/services/playerCountChange.ts`):

- The people who stay keep their data and their slot number, and teams that stay keep their team number and their
  slots (Ernesto, 22-nov): after a removal the numbers have gaps, and the new slots and teams take the numbers after
  the highest ones, never a gap. The app draws on 1..N as always and puts that draw on the real numbers
  (`onSlots` in `DrawTournamentScheduleUseCase.kt`: without history any renaming keeps every rule). A draw of an older
  app, on 1..N, is still accepted: then the people who stay take the lowest numbers in their order, as before.
- A team that keeps some of its people keeps its number and its name, and must have 4 players again: the people who
  stay may move to another team of the tournament (the step Teams), never to a new team number. A team with fewer
  than 4 is refused (`PARTIAL_TEAM`). A new team
  (added tables) still needs 4 slots. The old way (a draw on 1..N) still wants whole teams (`PARTIAL_TEAM`).
- The removed slots, and the teams left without people, are deleted, and so are the old tables. The new tables are written with a higher version,
  so every phone and screen loads the new draw.
- With registrations: the people who leave lose their registration. The people of the waiting list who get a place
  are confirmed. A maximum of places, when there was one, becomes the new number.
- Every person affected gets an email (`playerCountEmails.ts`, in the language of the registration or of the
  organization, with the contact email as reply-to): the players who stay (new tables, and their player number when it
  changes), the people who leave, and the people of the waiting list who get a place. The answer of the server lists
  who got none (no address, or the send failed), and the app shows them by name so the organizer tells them.
- The activity log records `tournament.playerCount` with the old and new number, who left and who came, and how many
  people were told.
- Any failure while writing puts the old draw back.

Other codes: `BAD_PLAYER_COUNT` (not a multiple of 4, under 16 or over 400), `SAME_PLAYER_COUNT`, `BAD_REMOVED_SLOTS`,
`PARTIAL_TEAM`, `BAD_WAITING`, `NOT_WAITING`, `NO_REGISTRATIONS` and `BAD_DRAW`. The app shows each one with its own
text.

## Tests

- Backend: `playerCountDuring.test.ts` and `playerCountDuring.integration.test.ts` (during the tournament, with and
  without emails), `playerCountEmails.test.ts` (every email in 8 languages), `playerCountChange.test.ts` (the plan of the change, with kept numbers and with the 1..N draws of older apps), `playerCountChange.integration.test.ts` (Firestore
  emulator: data kept, teams, registrations, rollback, blocked states), `api/playerCount.integration.test.ts` (route,
  permissions, activity) and the matrix of `rolePermissions.integration.test.ts`.
- App: `PlayerCountRulesTest`, `DrawOnSlotsTest`, `DrawRoundsLeftTest`, `DrawRoundsInBlocksUseCaseTest` (the strict search for its time, then one more meeting, with a
  clock of its own) and `CalculateTournamentRankingsUseCaseTest` (domain), `PlayerCountPresenterTest`, `PlayerCountUiTest` (the whole screen, the count of the marked people, added tables, back, teams,
  waiting list, server errors, locked states, both entry points and permissions; during the tournament: whole
  tables only, emails on and off, every team by hand with the points choice, people who left before), the request in
  `DefaultTournamentRepositoryOrganizerCallsTest`, `AdminActionTrackingTest`.
- Screenshots: `player-count-remove`, `player-count-search`, `player-count-add`, `player-count-confirm`,
  `player-count-working`, `player-count-done`, `player-count-locked` and `dialogs/player-count-sure`.
- Game day: `corners` creates its tournament with 32 players and takes a table out before the first hand, and after
  round 1 four more people leave, without emails (docs/scenarios.md; the report checks that nobody who left sits at a
  table of a later round).
