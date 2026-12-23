# Mahjong Tournament Suite: feature catalogue

*State on 23 November 2026, taken from the code on `main` and from `docs/`.*

## Contents

1. [What it is](#1-what-it-is)
2. [Platforms and how the two parts fit](#2-platforms-and-how-the-two-parts-fit)
3. [Roles and permissions](#3-roles-and-permissions)
4. [Player: the app for players and the public](#4-player-the-app-for-players-and-the-public)
5. [Admin: the management app](#5-admin-the-management-app)
6. [Shared by both apps](#6-shared-by-both-apps)
7. [A tournament from start to finish](#7-a-tournament-from-start-to-finish)
8. [Under the hood](#8-under-the-hood)
9. [Quality, tests and rehearsals](#9-quality-tests-and-rehearsals)

---

## 1. What it is

Mahjong Tournament Suite (MTS) runs Mahjong tournaments with MCR rules (Mahjong Competition Rules, the EMA rules). It covers the whole cycle:

> **Registrations → draw → rounds with a clock → hands entered at the table → live ranking → report for the EMA → historical statistics.**

It has two parts:

| Part | For whom | Key idea |
|---|---|---|
| **Player** | Players and anyone interested | Everything is public. An account only says «who I am» and lets you enter hands at your own table. |
| **Admin (Management)** | Organizers, Club Admins and table editors | Set up and run the tournament, from the registrations to the final report. |

---

## 2. Platforms and how the two parts fit

| Platform | Player | Admin |
|---|:-:|:-:|
| **Android** (one «MTS» app) | ✅ starts here | ✅ «Manager app» button for staff |
| **Web** (Wasm) `mts.mahjongmadrid.com` | ✅ `/` | ✅ `/admin/` |
| **Desktop** (one «MTS» app: macOS, Windows, Linux) | ✅ starts here | ✅ «Manager app» button for staff |

- **Desktop app**: the same suite as Android, installed from the GitHub releases ([desktop-release.md](desktop-release.md)).
- **One Android app**: it starts in Player. If the account is staff, the «Manager app» button opens the Admin part and «Player app» goes back.
- **On the web**, after signing in, staff choose «Player app» or «Manager app».
- **Direct links**: `/t/<id>` opens a tournament, `/<short-name>` (for example `/6thmmc`) opens its registrations, or the tournament after the draw, and `/<short-name>/my-table` opens your table. On Android the app takes every address of the site (App Links) and opens it where the web does; the pages that are not the app (privacy policy, Green Book, API docs) go on to the browser.
- **Browser back/forward** work like the app's back button on both web apps.

---

## 3. Roles and permissions

| Role | What it can do |
|---|---|
| **No account** | See every public tournament: tables, rankings, statistics, registered people. Register by confirming an email. |
| **Player** | The above, plus «My tournaments», marking «me», and setting seats and entering hands and penalties at their own table while the round is open. |
| **Editor** | Run the tournaments assigned to them: players, tables, hands, clock, round control, export. |
| **Club Admin** | Run the tournaments of their organizations (clubs or federations) and the accounts of their staff; create EMA players; edit their club's page. |
| **Super Admin** | Everything: organizations, accounts, the full EMA registry, custom roles, global activity, errors, DEV menu. |
| **Custom roles** | The Super Admin creates roles based on Editor or Club Admin with the permission boxes they choose, and can add or remove single permissions for one person. |

Organizations: each tournament has a main organizer and co-organizers. The tournament's logo and color come from the main organizer.

---

## 4. Player: the app for players and the public

### 4.1 Tournament list

- **Tabs Mine · All · Statistics** (2026-12-09: no «In play» tab; «Mine» is short so it fits with large letters; the floating «Go to my table» button takes you to your table).
  - *Mine* (signed in only): the tournaments where you are registered, waiting, playing or played. It opens by itself once if you are playing one now.
  - *All*: first the tournaments in progress where you play; then the rest by date, from the newest or upcoming to the oldest.
- **Search and combinable filters** (My tournaments and All): status, country, date (all, a year, a month or between dates). The search folds into a magnifier button when it does not fit beside FILTERS.
- **The card**: status, name, dates with the flag of the country and, before the draw, the registrations with «Register». A tap opens the tournament; the venue, the schedule and the contact are in its Info tab.
- **Corner ribbon** on your tournaments: *Playing* (pink), *Played*, *Registered* (blue) or *Waiting list* (amber).
- **Places** in played tournaments: podium, team, best hand and chicken hand, with medal colors and a tooltip.

### 4.2 Registrations (before the draw)

- Only the tabs **Info · Registrations** show.
- **Places and a numbered waiting list**, visible to everyone: name, flag, EMA number, status and team. A place that
  frees up goes to the first of the waiting list at once, with an email to that person and to the organization.
- **Register**
  - With an EMA account: a place or the waiting list at once.
  - Without an account: find yourself in the EMA registry, enter your email and confirm with a link. That link manages your registration without an account.
  - «I have no EMA number»: sends a message to the organization.
- **Fee and extra options**: the summary shows the fee. The form asks the extra options of the tournament (lunch, dinners, a menu, a text), each with what it adds to or takes from the fee, and shows the total. The person changes them until the last day of each option, and never once the tournament starts. After the draw, the Info tab keeps «Your registration» with the same lines and Edit.
- **My registration**: food restrictions (private, with explicit consent), team and cancellation (the organization gets an email).
- **Teams**: no captain. Each person writes the name of its team, picking it from the suggestions of the teams of the tournament that look like it («Red Dragons · 3/4»); the same name with other capitals or accents is the same team, and a full team (4) refuses anyone else. Only the organization changes the team of another person, and the Manager warns of incomplete teams with names alike. A reminder goes out one week before the close to anyone without a full team.

### 4.3 Inside a tournament

Tabs (2026-12-09, at most five, always with their names): **Me · Ranking · Tables · Stats · Info** for a player of the tournament (Stats since 2026-12-17), **Info · Ranking · Tables** for everyone else. The first tab is where it opens; «Register» on a card opens the registrations. Back leaves the tournament from that first tab. The chosen tab is remembered.

- **Me** (2026-12-17): first your rank, points and score; then **My results**, all your rounds in one card, with the table of the round in play (or the next one) marked in pink, each row opening its table, the rank evolution round by round (R1, R2...) and **See more stats**, which opens the Stats tab. **Share** in the header of that card shares it as an image, with the tournament, your name and the address of the apps. Then your team: its place and points, each of its players with place, points and score, and **See team**.
- **Stats**: a player selector (you first, any player of the tournament) over the page of that player: place, statistics, tables round by round, the floating «Share my results» and the button to the statistics of all their tournaments.
- **Tables**: every table by round with live results, opening on the round in play. No sub-tabs: your own tables are in Me.
- **Ranking**: one list at a time, chosen with the arrows ‹ › around its name (a swipe also changes it, and a tap on the name opens the list of all the rankings), with dots under the name for where you are: players (with photo), teams, chicken hands, best hands, best hand scores and best table scores. Before the first hand it says that the ranking comes later and lists the players. A tap on a player or a team opens its page. A round button next to the search shows the ranking of **now** or as it was **after a past round**, and **Share** opens a preview of the ranking on screen and shares it as a PNG image.
- **Hidden results**: when the tournament hides its results until the prize giving, the ranking stays frozen after the last visible round with a notice (or says it is hidden, when every round is hidden). The tables of the hidden rounds show who plays but not the results, except to the players of each table, who keep seeing and entering their own hands.
- **Info**: progress, round times, venue, agenda, contact and organizers with their logo, and at the end **Tournament statistics**, per round or for the whole tournament.
- **Team page**: one page with its place, members, team statistics and tables.

### 4.4 Player page

One page, no tabs (2026-12-09), in this order:
- Header with photo, name, flag and EMA number.
- **Results**: a table with Round, Table, Seat (wind), Table points, Score, running totals and Place after each round, with a small chart of the place after each round under it. A **Share** button turns it into a PNG image (share sheet on Android, share or download on the web).
- **Statistics** of the player in the tournament.
- **Tables** of the player in the tournament, and a button with the statistics of all the tournaments of that player.

### 4.5 The table

- **Seats**: the players of the table choose East, South and West from 10 minutes before the round until the first hand; the one left is North.
- **Enter hands**: winner, who discarded (or self-draw), value, and **penalties**. Each player is a big card with the full name across its whole width (two lines when long, «…» at the end of the second), and «#N», their wind and their flag as tags on the top edge of the card. **Add win** goes across the width, with **Add draw** and **Add penalty** under it. The value has its title above the field. After a save a large notice says «✓ Hand N saved» (or «Penalty saved») with a short vibration, and the list of hands reminds the players of the table to tell the staff about a mistake. The score of the hand in the check goes on its own card under the green and red boxes. The chicken hand box turns off by itself above 16 points, with no text about the limit.
- **Hand list**: «Paid» before the player who paid, «Self-draw» on a self-drawn hand.
- **Live**: animation of a new, corrected or deleted hand; totals that count up with «+N». It looks the same on the phone that saves and on the others.
- **Differences** between players (can be hidden per tournament).
- **Time left** in the round, using the server's time (a wrong phone clock does not matter).
- **Completed table**: final result and every hand in detail.
- From the top bar: **Combinations**, **Penalties** and **Green Book**.

### 4.6 Getting to your table

- **«Table N · Round R» reminder** when you open the app, from 10 minutes before the round: «Go to my table» or «Later». It says how long until the start or since the gong, or «Waiting for the starting gong».
- **Floating «Go to my table» button** on every screen while your round is in play.
- **Tournament QR code**: one QR code, in the venue or on the tables, that opens Me and your table in play, or the next one.
- **Score sheets**: a PDF of A4 sheets to fill in at the tables, blank or one for each table of each round with its round and table written in. The chicken hand column follows the tournament, the last column is a «Sum 0» box, the logo of the main organizer always and the EMA logo optionally. See docs/score-sheets.md.

### 4.7 Statistics (all public)

- **One screen with a row of filters**: player, tables against a rival (only players that the player met), tournament, country of the tournaments, country of the players (or «No country») and dates (all, a year, a month or between dates). The filters survive a reload.
- **Player**
  - **Skills** radar: win rate, self-draw rate, deal-in rate and average hand value.
  - **Places**: ring, average place and a chart of the last 10/20/50/all tables, colored by tournament.
  - **Totals**, with a ring of hands won, lost and drawn.
  - **Records**: best table, best hand, streaks, tables without dealing in, chicken hands, highest penalty.
  - **Best rivals**: the 3 toughest rivals, with the criteria in the tooltip of the info icon beside the title (the help of every statistics card is in a tooltip, Ernesto 14-dic-2026).
  - **By round**: place, score, skills and hands of each round.
  - **By tournament**: one card per tournament, with search and a date range.
  - With one tournament chosen, the **Standing** card shows a small chart of the place after each round.
- **Tournament**: summary; tops for points, win rate, deal-in rate and self-draws; hands per round; average time per hand; records.
- **Team**: the same as a player, with team sums and a breakdown per person.

### 4.8 Rules and help

- **Combinations**: the 81 MCR combinations with tile pictures and descriptions, translated.
- **Penalties**: reference table.
- **Green Book**: the rulebook as a PDF in English and Spanish (on Android it downloads and stays saved), and a link to the Russian edition.
- **Contact** (a form to the organization), **Privacy** and **Rules** in the ⋮ menu.

### 4.9 Account and preferences

- Signing in is optional; password recovery with a confirmation of the email.
- **Profile**: photo, alias, theme (light, dark or system), **text size** (Normal, Large or Extra large, on top of the size of the device), language, sign out, delete the account and withdraw the analytics consent.
- **Large text**: a text never gets smaller than the size the user chose. Numbers always show whole (the component grows or its margins shrink), names take up to two lines and end with «…» only at the end of the second, and the icons beside a text (winds, flags, small icons) grow with the text. The wind is its icon alone, without its name beside it.
- **8 languages**: English, Spanish, French, Italian, German, Swedish, Dutch and Russian. The app follows the device language until you choose one. A one-time notice says the translations are made by AI, with a button to write in.
- **Automatic refresh**: every 15 s in a tournament in progress, every 5 s for its players while their round is in play, and every 2 s at your own table.

---

## 5. Admin: the management app

### 5.1 Tournaments and organizations

- **Tournament list** by role: all, those of your organizations, or those assigned to you.
- **Create a tournament** with the «New tournament» floating button at the bottom right of the list
  - Individual or teams: players, rounds, dates, schedule, venue (with Google Places), short name, contact, organizers.
  - Or **«Open registrations»**: the tournament starts with no players and the draw happens at the close.
- **Settings**: public or not, differences at the tables, match length, schedule and agenda.
- **Prizes**: which categories give prizes and to how many places in each (only the 1st, the first 3...).
- **Organizations** (clubs and federations): a grid of cards with search and a country filter, logo, color and an optional club venue.

### 5.2 Draw of the pairings

- It draws every round at once: nobody meets the same rival twice in the whole tournament and, in team tournaments, two teammates never share a table. The order of the tables and seats is random too.
- **Two methods**: seat by seat and, when the first one does not finish in time, a second method by swaps. It solves hard cases such as 28 or 40 players over 7 rounds, or dense teams.
- **More rounds than fit without repeats** go in blocks: each block has no repeated rival, with a perfect pattern for 16, 28, 40, 64 and 256 players. A block by swaps has a time limit, tries again and then allows one more meeting, so a started tournament always gets its rounds left.
- **«How does the draw work?»**: a dialog with a flowchart and plain words (how it works, what it guarantees, and why it is 100 % random). It is in the Player too.

### 5.3 Registrations

- **Settings on the screen itself**: status (open or close), places, last day and public link with a Copy button.
- **List** with search, chips (All, With a place, Waiting list, Email not confirmed, and With problems after an import) and how many have paid.
- **Per person**: change email, team, food or paid; give a place; move to the waiting list; remove (with or without an email).
- **Fee and extra options**: the fee (one currency per tournament) and up to 20 options of four types (yes/no, one option, several, text), each option with a price, a default, a last day to change it, «required» and «only after a yes to...». Counts per answer, Extras and Fee columns, «X expected · Y paid», and an optional email to the people already registered when an option is added. It keeps working after the draw, from the Players screen.
- **Import** the Google Form or an exported file (CSV or Excel, up to 500 rows): the button opens the file picker, and a review shows the problems of each row and warns how many registrations go away, because the file **replaces** the list (no emails are sent).
  - Rows with problems (invalid, repeated or unknown EMA number, invalid email) are imported too and marked in the list. **Edit** picks the right person from the EMA registry, and a new email clears the email problem.
- **Export CSV**, which can be imported again.
- **Automatic emails**: confirmation to the person, cancellations and a weekly report to the organization (Sunday evening). The registrations close by themselves the day after the last day.
- **Make the draw**: checks that the people with a place are a multiple of 4, at least 16, that none has an EMA number problem of the import, and that the teams are complete.

### 5.4 Players, teams and accounts

- **Tournament players**: slots with a fixed number «#N», EMA number, import, substitutions, and each player's tables per round in a strip of its row (R1…Rn, the round in play filled; beside the name when it fits, under it when not, and sideways scroll with many rounds).
  - The details of a player list every round: table, wind of the seat, the other three players and whether the table is done, in play or not started.
  - The list also groups by **Table**: the tables of one round (the one in play by default, arrows to change it), each with its four players by seat and its state.
  - The top bar has **Teams**, **ID cards** and **ID list** at the left, and Import and Export at the right. There is no Invitations dialog since 30-nov: the invitations go out from the selection.
  - A panel at the left (the **Filters** button on a phone) groups the list by team, country or nothing, and filters it by account (ready, no account, no email), payment, substitute, team and country, each value with its count.
  - Each team header has a pencil to edit the team. The box of each row (or of the whole list) selects players for a bar with **Invite**, **Remind** and **Mark as paid**; a dialog says how many invitations and reminders go out before sending, and then asks for the emails of the players without account nor email (a player left blank gets nothing).
  - A click on a player opens its details at the right (over the whole screen on a phone): change or clear the player, the account and its email with Invite or Remind, the registration (paid switch and extra options), the tables by round, the team and the substitution.
- **Invitations** by email (in bulk) and reminders, from the selection of the list or the details of a player.
- **Change the number of players** before the first hand: mark the people who leave or add tables, review, and a new draw. Those who stay keep their number and team, and everyone affected gets an email.
  - In a team tournament a **Teams** step completes the teams that lose people: «Complete the teams» with the proposal, or drag people between teams by hand. Every team must end with 4, and the server checks it again.
- **Teams** (opens from Players): name and members.
- **EMA registry**: EMA players with photo (public), hide from the public, create, edit and delete, and every country plus «No country».
- **Accounts**: create players and staff, permissions, deactivate, delete, password email. Each screen deletes only its own: deleting an account does not delete the EMA player, nor the other way round.
- **Roles**: standard (read only, can be duplicated) and custom, with permission boxes and how many accounts use each one.

### 5.5 During the tournament

- **Round editor**: round › table, with players, seats, points and the 16 hands (winner, discard, value, «Done»), penalties and manual totals.
- **Top bar**: Timer, Ranking, QR and Players, the screens used during the rounds; Tables IDs, Score sheets, Stats, EMA report and Activity in a **More** menu, with Credits apart at its end.
- **Several editors at once**: the server always wins. If someone else saved first, a dialog says so and lists what you had typed. Before saving, it warns about hands not marked as done.
- **Tables**: all of them, with their status and filters.
- **Round clock**
  - It lives in one place, **Timer control**. Round control shows the time and a button to it. On Android and iOS the Timer keeps its own buttons too, as the ranking.
  - Start, pause, resume, set the time and «started N min ago».
  - Play opens hand entry to the players. When the time ends, the server closes the tables by itself.
  - It works without network: it retries with the time of the press. It turns red in the last 15 min.
  - There is also an independent, local-only clock for any use.
- **Round control** (plan B)
  - Open or close hand entry and seats by hand, per round or per table; mark tables as completed or in play.
  - A warning for **open tables in finished rounds**, with a badge per round and a Review dialog to close them in bulk.
- **Hidden results until the prize giving**: a tournament setting hides the results from a round on (the last round by default). The server gives the public and the players the tables of those rounds without hands or points, and leaves them out of the public statistics; each player still sees their own table, and the admins see everything. **Reveal results** in Round control (with confirmation) shows them to everyone within a minute, and **Hide again** undoes a reveal by mistake. The big-screen ranking asks before it shows hidden results in the room. At the prize giving, with «Show first 3» off, **Reveal 3rd / 2nd / 1st place** uncovers the podium of each list (players, teams, chicken hands, best hands) one place at a time.
- **Big-screen ranking**: to project in the venue; it pages by itself through players, teams, chicken hands and best hands. On the desktop and the web it shows no buttons: opening it also opens **Ranking control** in the main window (or tab), which runs it from the same computer: play and pause, the list on screen, the reveal of the podium, rows, seconds, logos and theme. With one projection open, its top bar button becomes **Open another window**: every projection follows the same control and pages on its own, and the control shows the first one open (then the next when it closes). On Android and iOS the buttons stay on the ranking.
- **Tournament QR code**: a big QR code in a separate window to project ("QR" button), with the logo of the main organizer (or its initial) and «Or just open the app:» with the main site. The «Tables IDs» dialog previews and downloads a PDF of cards per table (big number + QR code, tournament name in grey) with 1, 2, 4, 6 or 8 per A4 sheet.
- **Statistics**: the same as the Player, with the same filters.

### 5.6 Printing and export

- **ID cards (PDF)**, two-sided, with the tournament's short name, color and logo.
  - Optional back side, or repeat the front.
  - **Extra sheets of substitutes** (blank, to write by hand) and of **staff** (with names).
- **EMA report**: the results table in the EMA's format, saved as a CSV for Excel.
- **Registrations CSV** (see 5.3).

### 5.7 Oversight

- **Activity**: who changed what and when, with filters and search, global or per tournament. It includes the runs of maintenance scripts.
- **App errors**: errors grouped from every platform.
- **DEV menu** (Super Admin): design system catalogue and a link to the architecture docs.

---

## 6. Shared by both apps

- **Design**: own design system (`:designsystem`), light and dark theme, phone and desktop layout of each screen, fading edges and scrollbars on every list, buttons with text except on narrow screens.
- **Checkboxes, switches and radio buttons** also change when you tap their text.
- **Sign-in** shared, with Contact, Privacy and «Forgot password?».
- **Profile** shared (photo, theme, language).
- **Analytics** (GA4) with consent, and an own error log.
- **Keyboard support** on desktop: Tab, arrows, Enter and the numeric keypad Enter.

---

## 7. A tournament from start to finish

```mermaid
flowchart LR
  A["Create tournament<br/>with registrations"] --> B["Registrations<br/>Player + Google Form import"]
  B --> C["Close and<br/>Make the draw"]
  C --> D["Print ID cards<br/>and table QR cards"]
  D --> E["Round: seats,<br/>Play on the clock"]
  E --> F["Players enter hands<br/>· live ranking"]
  F --> G["Time over:<br/>tables close by themselves"]
  G --> E
  G --> H["EMA report<br/>· shareable results"]
  H --> I["Public historical<br/>statistics"]
```

---

## 8. Under the hood

- **Client**: Kotlin Multiplatform + Compose Multiplatform (Android, Wasm, JVM). Modules `domain`, `data`, `ui`, `designsystem`, `playerApp`, `adminApp`, `androidApp`. Koin, Ktor, kotlinx.serialization and Navigation Compose.
- **Backend**: one HTTP Cloud Function `api` (Node 22 + Express, TypeScript) in Madrid, plus jobs in Belgium (round close with Cloud Tasks and the hourly registrations job).
- **Data**: Firestore and Storage with rules that deny everything; only the backend writes. Firebase Auth with custom claims. App Check in monitor mode.
- **Public API** `/public/...` with CDN caching for the Player; API documented with Swagger at `/api-docs/`.
- **Environments**: production and staging (`mts---staging.web.app`, «MTS Staging» APK).
- **Deploys**: GitHub Actions (Firebase, web and Google Play), with separate versions for web, app and backend.

---

## 9. Quality, tests and rehearsals

- **Unit and multiplatform tests** of domain, data and backend, plus integration tests on the Firebase emulators.
- **E2E tests** on Android emulators: whole tournaments (journey tests), in parallel on 3 emulators.
- **Automatic screenshots** (Roborazzi) of every screen and dialog, in all 8 languages, with a web gallery that keeps the history of 30 versions to compare.
- **Analytics coverage**: a test fails when a screen or action has no event.
- **Game day**: bots that simulate real tournaments (small, medium and large) against staging, including edge cases such as substitutions, network loss, ties, registrations through the UI and changing the number of players. All green.
