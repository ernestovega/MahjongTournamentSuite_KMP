# Screenshot tests

Every screen of both apps is drawn with fake data and compared with a reference image. A change that moves, recolors or
resizes something on a screen fails the test and shows where.

## How they work

- Tool: [Roborazzi](https://github.com/takahirom/roborazzi) on the JVM (Compose Desktop). It needs no emulator and uses
  the same desktop Compose UI tests as the rest of `jvmTest`, with the fake repositories in Koin.
- Each screen is drawn in six variants: phone (412×915 dp, compact), tablet (800×1280 dp, medium) and desktop
  (1440×900 dp, expanded), each one light and dark. Density 1. A component gallery is drawn on the phone only
  (`componentVariants`), and a dialog on the phone and the desktop (`dialogVariants`), light and dark.
- Every screen is also drawn on the phone, light, in each of the other seven languages (`phone-light-<language>.png`:
  de, es, fr, it, nl, ru, sv), and every dialog on a small phone (`narrow-light-<language>.png`, 360×760 dp). They show
  the texts that are missing, cut or too long in a language. A new screen or dialog gets them from `allVariants`,
  `dialogVariants` or `componentDialogVariants`.
- Every screen, dialog and component is also drawn on the phone, light, with the large text of the accessibility settings:
  `phone-light-font150.png` and `phone-light-font200.png` (1.5× and 2×, Android allows up to 2×). They show the texts
  that are cut or overlap for a player who needs bigger letters. With large text a `ready` text pushed below the window
  does not fail the test: the screen is captured as it is. A test with its own list of variants adds `phoneWithLargeText`
  (Ernesto, 2026-12-09: every case at 200 %). The end-to-end tests of the player have `e2eLargeText` (`PlayerLargeTextTest`),
  which runs a test at 200 % on Android (the font size of the emulator), iOS and the desktop.
- A `ready` step that waits for or clicks a text must find it in every language: it takes the text from the resources
  with `playerText("key")`, `adminText("key")` or `uiText("key")` (`resourceText` of `:screenshotTesting`), never an
  English literal. Names and numbers of the fake data are the same in every language.
- The images are in `<module>/screenshots/<name>/<size>-<theme>[-<language>].png`:
  - `designsystem`: the catalog and the galleries of its components (`components/...`).
  - `ui`: the shared components (`components/...`) and the shared dialogs (`dialog-...`).
  - `adminApp`: every screen, including the Timer and the standalone ranking, and its dialogs (`dialogs/...`).
  - `playerApp`: every screen and tab, the table, and the statistics of the tournament, a player and the account.
- The helpers are in the `:screenshotTesting` module: `screenshots()` and `screenshotsInMtsTheme()`. Each app has its
  own frame: `adminScreenshots()` (adminApp) and `playerScreenshots()` (playerApp).
- The data must be the same on every run: fixed dates (never `Clock.System.now()`), fixed ids and no network images.
  The fake data is `ScreenshotData`: every tournament is in the past except the upcoming one, in 2099, because the
  screens compare dates with today. A screen that shows the time takes a `Clock` (see `RankingStandaloneScreen`), and
  the tests run in UTC.
- A screen that loads in the background needs a `ready` step, usually `waitForText(...)`. When it is not ready in
  time, the test saves what it drew to `build/outputs/roborazzi/not-ready/`.

## UX audit

Every screenshot also checks the screen as a user would see it (`screenshotTesting` `UxAudit.kt`, 12-dic-2026): in
every window (the screen, its dialogs, menus and popups) it looks for

- content cut by a dialog, a box or the window with no scroll that brings it into view (vertical or horizontal),
- texts squeezed by a column with no room left (shown in part or not at all),
- short words (8 letters or fewer, such as "2nd", "2025", "Yes") broken in two lines,
- numbers cut, ended with "…" or broken in two lines (numbers always show whole), also a date or a year at the end of
  a longer text that ends with "…",
- separators (`MtsDivider` and `MtsSectionDivider`, marked with `MtsSeparator`) with more empty space on one side than
  on the other (`SeparatorAudit.kt`, 14-dic-2026: the space around a separator is always symmetric). It measures the
  picture, from the line to the first pixel that is not background, over the whole width of the line; more
  than 3 dp of difference is a finding (a side with no text, icon or
  button within 64 dp is not compared): `"<text above>" | "<text below>" (separator not centred)`. Not compared
  either: a line that does not show (under a panel or a dialog), one in the last 32 dp of the window (the fading edge
  of a scroll), and one with a filled area across its whole width on one side (a highlighted row, a header band).

In one variant of each screenshot (the desktop, or else the first light one at normal size in English) it also presses
Tab through the window on top (`KeyboardAudit.kt`, 13-dic-2026) and reports

- controls (a click or a text field) that Tab never reaches: `"<name>" (no Tab)`,
- a Tab that takes the focus out of a dialog to the screen behind it: `"<name>" (Tab leaves the dialog)`.

A component drawn on its own (`componentVariants`) ignores the bottom of the window, since it sits in a screen that
scrolls. `UxAuditUiTest` (ui) shows what it catches and what it lets pass.

Findings go to `<module>/build/outputs/ux-audit/<screenshot>/<variant>.txt`. The known ones still to fix are in
`<module>/ux-audit-baseline.txt`; any other fails the test, on Linux only (macOS measures text in its own way, see
"Fonts"). To refresh the baseline after fixing findings:

```bash
MTS_UX_AUDIT=report ./gradlew :designsystem:jvmTest :ui:jvmTest :adminApp:jvmTest :playerApp:jvmTest --tests '*Screenshot*'
python3 scripts/ux-audit-baseline.py
```

The baseline only shrinks: never add a line by hand to let a new screen in.

## Fonts

The apps draw their text with the system font, which is a different font on macOS and on each Linux. On Linux, the
build points fontconfig to `screenshotTesting/fonts/fonts.conf`, so the tests see only the bundled Inter (for the text)
and the font of the titles. This way the images are the same in the cloud, in GitHub Actions and on any Linux machine.

macOS draws text in its own way, so **the reference images are recorded on Linux only** (a cloud session or the
workflow). On a Mac, `recordRoborazziJvm` is fine to look at the screens, but do not commit those images, and
`verifyRoborazziJvm` will fail on the text.

## Commands

```bash
./gradlew verifyRoborazziJvm   # compare with the reference images (every module), fail on a difference
./gradlew compareRoborazziJvm  # compare and write the differences, without failing on them
./gradlew recordRoborazziJvm   # write the reference images again (only the release recording does it, see above)
./gradlew :adminApp:recordRoborazziJvm --tests '*TournamentsScreenshotTest'   # one test
```

A plain `jvmTest` draws the screens but compares nothing. When a verify fails, `build/outputs/roborazzi/` of the module
has the actual image (`*_actual.png`) and the comparison (`*_compare.png`).

## When they run and when to record (Ernesto, 2026-12-14)

The screenshot tests are out of the daily work: they compared every task with references that nobody reviewed, and a
wanted change made them fail. So:

- **In a task, never record the references** and never fix a screenshot difference. A plain `jvmTest` draws the screens
  and still runs the UX audit, which does fail on new findings. Keep sending the owner before/after pictures of a visual
  change: that is how the owner reviews it.
- **Every night, by itself** (Ernesto, 2026-12-17: «que se lance el record siempre que se detecten cambios»): Test ·
  Nightly (`nightly.yml`), when `develop` has something new, first runs **Test · Screenshots · Record** on `develop` and
  waits for it, then tests the commit it left (so the night's candidate always carries up-to-date images). Then
  `screenshots.yml` compares (`compareRoborazziJvm`) and should find no difference. Nobody records by hand any more;
  a visual change never fails a test, it shows up in Record's summary and in the gallery.
- **Test · Screenshots · Record** (`screenshots-record.yml`, also by hand on `develop` if you want it sooner) records every reference and makes the store screenshots again (`StoreScreenshotsTest`:
  Google Play phone and tablet, App Store iPhone and iPad), keeps only the images whose pixels changed
  (`scripts/screenshots-changed.py`), commits them to `develop` and lists in its summary the stores that need an upload:
  Google Play (Release on main with *play_listing*), the App Store (Publish · App Store listing) and
  the Microsoft Store (by hand in Partner Center, the tablet images of `docs/play-store/tablet/`). The night's summary
  says whether Record committed images. The store texts (`docs/play-store/listing.md`, App Store texts) are not made
  by any workflow: they are written by hand (or by Claude) when a visible feature changes.

## GitHub Actions

- `.github/workflows/screenshots.yml` (Test · Screenshots): every night in `compare`, and by hand in `compare` or
  `verify`. Job **Screenshot tests** compares the references and uploads the differences as an artifact; job
  **Store screenshots up to date** makes the store screenshots and compares them with the committed ones.
- `.github/workflows/screenshots-record.yml` (Test · Screenshots · Record): run by the nightly before its tests, above.

The images of main, their history and comparisons are on a web page: docs/screenshot-gallery.md.

## Git LFS

The reference images are in Git LFS (`.gitattributes`). Install it once on each machine: `brew install git-lfs` and
`git lfs install`. Without it, the images are small text pointers and `verifyRoborazziJvm` fails.
