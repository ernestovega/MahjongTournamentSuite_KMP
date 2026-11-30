# QR code of a tournament

A tournament has one QR code. A player who scans it with the phone camera opens the tournament in the player app, on
its tables tab, and over it their own table: the table in play, or the next one. The same code goes on every physical
table, on a card with the number of the table in big, so the card also tells the players which table is which.

## The link

- A tournament with a public link (`registration.slug`, see registrations.md): `https://mts.mahjongmadrid.com/<slug>/my-table`,
  for example `/6thmmc/my-table`.
- Any other tournament: `https://mts.mahjongmadrid.com/t/<tournament id>/my-table`.
- `mesa` works in place of `my-table`, for a link typed by hand. The old links of the cards of one table
  (`/<slug>/table/<n>`) open the same as `my-table`.

The admin app builds the link with `Tournament.myTableQrLink` (domain) and the web of the players `PublicSite.url`
(data): the address of the page on the web, production or the Firebase address of the project on Android. The backend
builds the same link with `myTableQrLink` of `tableQrService.ts` and `PLAYER_APP_URL`, so staging prints staging links.

## What the player app opens

`registrationLinkOf` reads the link (`RegistrationLink.myTable`). The app opens the tournament on the tables tab
(`TournamentRoute.myTables`, "Me"), and `TableQrLinkPresenter` looks for the table of the signed-in account
(`Tournament.myQrTable`):

1. its table in the round in play, or in the round that starts within the seating time (the same round as the reminder
   of the own table), when that table is not closed yet;
2. else its table in the next round that has not started, the first one not closed.

Without an account in the tournament, before the draw, in a finished tournament, or when the player has played all
their tables, the app shows only the tables tab. Back from the table shows the tournament.

The Android app opens every address of `https://mts.mahjongmadrid.com` when it is installed (App Links), where the web
opens it: `MainActivity` has an `autoVerify` intent filter for the whole host, and `siteLinkOf` (playerApp,
Registrations.kt) reads the address. The web keeps one address while the player moves around, so these are its only
entry addresses:
- `/`: the tournaments; `/t/<id>` and `/?tournament=<id>`: that tournament;
- `/<slug>`, `/registration?t=&k=` (and the old `/inscripcion/...`): the tournament on its registration;
- `/<slug>/my-table` (and the old `/table/` and `/mesa/`): My tables and the table of the player;
- `/support`: the support form; `/admin/...`: the management part.
The other pages (privacy policy, Green Book, `/version`, `/api-docs`) go on to the browser, named in the intent so the
address does not come back to the app (`<queries>` for the browsers). Typing an address in the browser never opens an
app on Android: only a tapped link or a scanned code does. The site serves `/.well-known/assetlinks.json`
(a rewrite of firebase.json to `playerApp/src/wasmJsMain/resources/assetlinks.json`) with the SHA-256 fingerprints of the
signing keys of the app. Without the app, or before Android verifies the site, the link opens in the
browser. The staging app does not take the links.

## Admin

Two buttons of the top bar of the tournament screen:

- "QR" (next to Timer and Ranking) always opens the screen "QR Control" (`TableQrControlScreen`, route
  `TableQrControlRoute`), like the Ranking opens its control (Ernesto, 2026-11-30). The projection opens from there:
  "Open projection" in the top bar (and in the card shown while none is open), and with one open "Open another
  projection", so the room can have several screens. The control chooses the theme of the projection, Light, black on
  white, or Dark, with the code white on dark too (iOS and Android cameras read it; an old scanner app may not, then
  use light), and its language; every open window follows them at once (`TableQrDisplayLink`, over the
  BroadcastChannel of the ranking on the web).
  The projection is a window of its own (a browser tab on the web, a window on the desktop, an activity on Android, a
  sheet on iOS) with the code as big as it fits. On a wide screen, beside the code: the logo of the main organizer (or
  its initial on its color when it has no logo) and the name of the tournament at the top, the sentence to scan in big
  in the middle (on two lines), and "Or just open the app:" over the main site (only the host, `mts.mahjongmadrid.com`,
  not the full link) at the bottom, all centred. A margin of 8 % of the shorter side of the window (at least 24 dp)
  keeps the code and the texts clear of its edges (`TableQrProjectionScreen`, screen `TableQrProjection`). The window
  gets the name, the link, the logo address and the name and color of the organizer, so it loads nothing and needs no
  session;
- "Tables IDs" (in the "More" menu) opens a dialog like the one of the ID cards (`TablesIdsDialog`, dialog
  `CreateTablesIds`): 1, 2, 4, 6 or 8 cards per A4 sheet, the size of each card, a preview of the first sheet, and
  "Create PDF", which makes `GET /tournaments/{id}/table-qr-codes?perSheet=1|2|4|6|8` (permission `tournament.view`). Each card
  (the table ID) has the logo of the main organizer in the top left corner (a full padding from the edges, clear of the cut), the name of the tournament, the word
  "TABLE" and its number as big as the card allows on the left, and on the right one sentence, "Or just open the app:" and the main site (only the host) over the
  code; dashed lines show where to cut. Without a logo the corner shows a circle of the color of the organizer with its
  first letter, like the app (also when the logo cannot be read). The name of the tournament is grey, so the number stands out. Every card is landscape: 1 = 297 x 210 mm, 2 = 210 x 148.5 mm, 4 = 148.5 x 105 mm,
  6 = 148.5 x 70 mm, 8 = 105 x 74.25 mm; the sheet is landscape for 1, 4 and 6 cards and portrait for 2 and 8. The cards are always in English, whatever the language of the app. Before the draw the tournament has no
  tables and the PDF is not offered. The export counts `table_qr_exported`.

## Tests

- Backend: `tableQrService.test.ts` (link, texts, cards per sheet, landscape cards, pages, a logo that cannot be read).
- App: `TableQrLinkPresenterTest` and `RegistrationLinkTest` (the links), `SitePagesLinkTest` (every folder and file of
  the site goes to the browser in the Android app, and the backend refuses their names as link names),
  `TableQrTextsTest` (main site, name for the initial), `TournamentScreenUiTest` (QR in the bar opens QR Control, Tables IDs in More), `TableQrControlScreenUiTest`,
  and the screenshots `table-qr-projection` and the dialogs `tables-ids`, `tables-ids-6`, `tables-ids-8` (admin).
