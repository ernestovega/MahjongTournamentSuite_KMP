# AGENTS

## Project Summary

This repository is a Kotlin Multiplatform application for `MahjongTournamentSuite`.

Supported targets:

- Android
- iOS (in progress, see `docs/ios-release.md`)
- Desktop (JVM)
- Web (Wasm)

The backend is a Firebase Cloud Function with an Express API in `firebase/functions` (TypeScript). See `docs/backend.md`.

## Architecture

The project uses a simple Clean Architecture split:

- `domain`
  - pure business rules
  - repository interfaces
  - use cases
  - app-level result/error models
  - avoid platform/framework code here

- `data`
  - repository implementations
  - network setup
  - logging
  - date/time handling
  - platform-specific infrastructure
  - depends on `domain`

- `adminApp`
  - presentation layer
  - Compose UI
  - navigation
  - DI bootstrap
  - depends on `domain` and `data`

- `ui`
  - Compose components, theme, texts and telemetry shared by both apps

- `playerApp`
  - the player app (Android, desktop and web), same layers as `adminApp`

- `androidApp`
  - Android application entry point only
  - `androidApp` (`com.etologic.mahjongtournamentsuite`) is the one Android app of the suite: it opens `playerApp` and
    switches to `adminApp` for admins and editors (`SuiteRoot`). See `docs/android-release.md`.

- `suite`
  - `SuiteRoot`, shared by the Android app, the iOS app and the desktop app (`jvmMain`, packaged with Compose
    Desktop), and the `Shared` framework of iOS (`iosMain`)

- `iosApp`
  - the Xcode project of the iOS app: SwiftUI entry point, Firebase SDKs, icons, Info.plist. See `docs/ios-release.md`.

- `firebase`
  - Cloud Functions API, Firestore and Storage rules (clients never read Firestore directly), indexes

## Libraries Currently Intended

- Koin for DI
- Kotlin Coroutines
- kotlinx.serialization
- Ktor client
- Navigation Compose
- Kermit
- kotlinx-datetime
- Kotlin test
- kotlinx-coroutines-test

Do not add more libraries casually. Keep the setup lean and only add new dependencies when there is an actual feature need.

## Dependency And Build Expectations

- Kotlin: `2.3.20`
- AGP: `9.0.1`
- Gradle: `9.3.1`
- Compose Multiplatform: `1.13.0`

The project is already migrated to the AGP 9-compatible KMP structure:

- `androidApp` is isolated from KMP shared modules
- KMP Android modules use `com.android.kotlin.multiplatform.library`

## Common Commands

Build Android:

```bash
./gradlew :androidApp:assembleDebug
```

Run desktop (the suite; installers and releases in `docs/desktop-release.md`):

```bash
./gradlew :suite:run
```

Run web (Wasm):

```bash
./gradlew :adminApp:wasmJsBrowserDevelopmentRun
```

Run web (Wasm) on the local test backend (see `docs/test-environment.md`):

```bash
(cd firebase/functions && npm run e2e:backend)
MTS_API_TARGET=http://localhost:5055 ./gradlew :playerApp:wasmJsBrowserDevelopmentRun
```

Run tests:

```bash
./gradlew :domain:jvmTest :data:jvmTest :ui:jvmTest :adminApp:jvmTest :playerApp:jvmTest
(cd firebase/functions && npm test)                 # backend unit tests
(cd firebase/functions && npm run test:integration) # backend tests on the emulators
```

The JVM tests compile `commonMain` for the JVM only, so a JVM-only call there (`toSortedMap`, `toSortedSet`,
`String.format`, `java.*`...) passes them and breaks the web deploy. `CommonCodeIsMultiplatformTest` (domain) catches the
usual ones; after changing common code, also run the Wasm compile, which is the full check:

```bash
./gradlew :domain:compileKotlinWasmJs :data:compileKotlinWasmJs :designsystem:compileKotlinWasmJs :ui:compileKotlinWasmJs :adminApp:compileKotlinWasmJs :playerApp:compileKotlinWasmJs
```

Coverage of the JVM tests: `./gradlew koverHtmlReportCoverage`. Check the style with `./gradlew ktlintCheck`; never run
`ktlintFormat` on the whole repository.

## Current Known Warnings

These are currently tolerated unless they become actionable:

- Android packaging warning about `libandroidx.graphics.path.so` not being stripped
- Kotlin/webpack/npm warnings during JS/Wasm tasks
- Gradle configuration-time npm aggregation warnings for Kotlin web tasks

Treat those as tooling noise unless a specific failure appears.

## Versions

The web, the admin app (Android and desktop) and the backend (`firebase/`) have independent versions in `gradle/libs.versions.toml`. Every release to `main` must bump the version of each product it changes (`python3 scripts/versions.py check`; the **Build and test** check of a pull request to `main` runs it too). Run `python3 scripts/versions.py check` before pushing, and bump with `python3 scripts/versions.py bump <web|admin|backend>`, which only raises the patch (third number). Never change MAJOR or MINOR: the owner does that by hand. `python3 scripts/versions.py status` shows the published version of each product next to the one on main. Details: `docs/versioning.md`.

## Editing Guidance

- Preserve the `domain` -> `data` -> `adminApp` / `playerApp` direction.
- Avoid putting networking, logging, or platform checks in `domain`.
- Avoid leaking Ktor/Firebase/Android/Compose types into `domain`.
- Prefer plain Koin DSL wiring unless there is a strong reason to introduce compiler/codegen tooling.
- Keep Compose navigation and presentation concerns in `adminApp`.
- Keep `androidApp` thin.

## Testing Guidance

- Unit tests belong primarily in `domain` and `data`.
- Compose UI tests run on the JVM (`jvmTest`). Android instrumented UI tests are described in `docs/instrumented-ui-tests.md`.
- If adding tests, prefer focused common tests before platform-specific ones.
- Hand scoring and table points exist on the server (`handScoring.ts`), in the admin table editor and in the player hand details. `testdata/scoring-cases.json` holds shared cases with their correct results; `scoringCases.test.ts` and the `ScoringCasesTest` of `adminApp` and `playerApp` check them. When a scoring rule changes, change the cases first, then make every side pass.
- Work goes to `develop` (the default branch): a push to `develop` deploys staging, never production, and runs the quick
  tests (CI · develop, about 25 minutes). It never blocks a merge, but a red CI · develop is fixed before more work is
  merged on top of it: check it after you push. Never push to `main` unless the owner asks for a release in so many
  words; then `main` moves only to a commit tagged `candidate/<date>` (a green night) and Actions > Release, run on
  `main`, publishes it (see `docs/ci-deploy.md`, "How code reaches production"). A push to `main` deploys nothing by
  itself. Run the Kotlin, integration and script tests locally before pushing.
- Screenshot tests (Roborazzi, `docs/screenshot-tests.md`) are out of the daily work (owner, 2026-12-14): in a task never
  record their references (`recordRoborazziJvm`) nor fix a screenshot difference, and never regenerate the store
  screenshots. Keep sending the owner before/after pictures of every visual change. They run only at night: Test ·
  Nightly first runs Test · Screenshots · Record on `develop`, which commits the references and store screenshots that
  changed (owner, 2026-12-17), and then tests that commit. The UX audit of `jvmTest` still applies to every task.
- `docs/test-scenarios-coverage.md` starts with a table of the tests of each part of the code, by kind, with the
  coverage. `scripts/test-coverage.py` writes it. When you add or remove tests, run `python3 scripts/test-coverage.py`
  and commit the table with them. Measure the coverage again (`--measure`, about 15 minutes, Java 21) after a large
  change of tests; the nightly run of Build and test also measures it and shows the table in its summary. Never edit the table by hand.

## Keyboard Focus And Interaction

Apply these rules to every new or changed screen, dialog, list, and interactive component:

- Give each screen and dialog a logical initial focus target.
- Restore focus to the control that opened a dialog or sub-screen when the user returns.
- Support forward navigation with Tab and reverse navigation with Shift+Tab.
- Keep focus inside each active screen or dialog. Tab on the last control must return to the first control. Shift+Tab on the first control must return to the last control.
- Support logical spatial navigation with the arrow keys.
- Tab never types in a field: a field of several lines gets `Modifier.tabMovesFocus()` (`MtsOutlinedTextField` already
  has it); `MultiLineFieldTabConventionTest` checks it.
- In every text field, Left and Right move the caret within the text first. Move focus only when Left is at the start or Right is at the end. Preserve selections and do not move focus from an active selection.
- Keep list focus in place while the next item is visible.
- Scroll a list only when focus moves past its first or last visible item.
- Keep left and right navigation within the controls of the current list item when applicable.
- Activate buttons and custom clickable controls with Enter and Numpad Enter.
- Show the shared soft focus highlight around focused buttons and clickable controls.
- Use the shared focus components in `presentation/components/KeyboardFocus.kt`.
- Use `Modifier.appFocusGroup()` for new focus regions.
- Use the Tournament players screen and its assignment dialog as the reference behavior.

## Dialog Size And Layout

Apply these rules to every new or changed dialog:

- Use the standard platform width for `AlertDialog`.
- Let the dialog wrap its content and keep the platform edge padding.
- Do not set `usePlatformDefaultWidth = false` for a routine form, picker, or confirmation dialog.
- Do not combine a fractional `fillMaxWidth()` with a fixed `widthIn()` on a dialog.
- The text of every `AlertDialog` (ui) scrolls by itself, so large letters or a small phone never cut it. A dialog whose
  text has its own scroll passes `textScrolls = true` (or `confirmButton = ButtonsInContent`); every `ScreenColumn`
  scrolls or holds the list that scrolls. `DefensiveScrollConventionTest` (ui jvmTest) checks both.
- A dialog has no Close, OK, Done or Cancel button that only closes it: a cross in its top right corner does
  (`ClosableDialogTitle`, ui; tests press `DIALOG_CLOSE_TAG`, e2e press "Close"). A dialog with no other button passes
  `confirmButton = NoDialogButtons`, so its content scrolls to the bottom edge. Buttons that act (Save, Delete...)
  stay. Pickers (date, time, colour), screens and inline editors keep their OK and Cancel.
  `DialogCloseButtonConventionTest` (ui jvmTest) checks it.
- Limit scrollable content height when needed. Do not force the dialog width to fit a list or text field.
- Use a custom dialog width only when the content needs a large canvas, preview, or data table.
- Document the reason beside each custom width and keep safe edge padding on small windows.

## Error Presentation

- Show screen-level operation errors in `AppErrorDialog`.
- Do not show screen-level errors as text above or inside the screen content.
- Clear the error state when the user dismisses the dialog.
- Keep field validation next to the related field or control.
- Keep warnings and other non-error status messages in their relevant content area.

## Scrollable Lists And Pointer Input

- Every scrolling list, column or row has its fading edges and scrollbar (shown only while scrolling): `Modifier.scrollIndicators(state)`
  on a lazy list, `verticalScrollWithIndicators()` / `horizontalScrollWithIndicators()` instead of `verticalScroll()` /
  `horizontalScroll()` (see docs/design-system.md, "Scroll indicators").
- `LazyColumnWithScrollbar` and `ScrollableColumnWithScrollbar` (ui) already include them.
- Keep each row's hover and click target within that row's bounds.
- Test list changes with mouse hover, mouse click, wheel scrolling, and keyboard navigation.
- For desktop regression tests, use coordinate-based mouse input. A semantics click can bypass pointer interception.

## Buttons

- Every button ignores a second press within 500 ms. A double click or a double tap must never run an action twice.
- Use the `Focused*` buttons (`FocusedButton`, `FocusedTextButton`, `FocusedOutlinedButton`, `FocusedIconButton`, `FocusedAssistChip`) when the button needs the keyboard focus ring.
- Use the `Debounced*` buttons (`DebouncedButton`, `DebouncedTextButton`, `DebouncedOutlinedButton`, `DebouncedIconButton`, `DebouncedExtendedFloatingActionButton`) for the same look and layout as the Material button.
- Import them with an alias, for example `import ...components.DebouncedButton as Button`.
- Never import a raw Material button. `ButtonConventionTest` fails when a source file does.
- The text of a button is `ButtonText`, never `Text`: every button shows its text in capitals, while screen readers
  and tests get the text as written. `ButtonTextConventionTest` fails when a button content uses `Text`.
- Menu items, chips that toggle a filter, checkboxes and switches have no threshold on purpose. They must stay fast to use.

## One Card, One Notice, One Bold

- Every card is an `MtsCard` with an `MtsCardStyle` (`Raised`, `Flat`, `Inset`, `Outlined`, `Plain`, `Tile`); every
  notice or banner is an `MtsNotice`. A tile (`Raised` card or `StatCard`) inside another card gets a thin
  grey border by itself (`MtsCardDefaults.tileBorder()`, `LocalMtsCardColor`), so its face shows: never take it away. Never put a
  scroll inside another scroll in the same direction: show the content whole, or move a long list to a dialog behind a
  button. Never a Material `Card`/`OutlinedCard`/`ElevatedCard` or a `Surface` with the
  corners of a card outside `designsystem`.
- A text that stands out uses `style = <type scale>.emphasized()` (or `emphasizedIf`), never its own `fontWeight`.
  Text sizes come from the type scale, never a literal `.sp`.
- Before writing a composable that draws a box, a chip, a row or a styled text, search `designsystem` and `ui` for one
  that is almost the same and reuse or extend it. Two copies with small differences are a bug.
- `DesignSystemConventionTest` (ui jvmTest) guards this. See docs/design-system.md, "One card, one notice, one bold".
- `python3 scripts/find-duplicates.py` lists blocks repeated across files and composables with the same name in more
  than one file. Run it before adding UI, and every regular audit goes through its report (docs/audit.md).

## One Lit Area Per Control

- A control lights up in one place only, in its own shape. Material buttons, chips, cards and ripples already draw
  their hover and focus layer; never add a fill behind them.
- `FocusHighlightContainer` draws only a pink (tertiary) focus ring right on the drawn edge of the control, in its `shape`, by default. Pass
  `lightsUpContent = true` only when the control inside has `indication = null`; the container then fills its area.
- For a custom focus mark use `Modifier.focusRing`, not a `background` that follows `collectIsHoveredAsState` or
  `collectIsFocusedAsState`.
- A clickable card uses `MtsCard(onClick = ...)` (a surface `Surface(onClick = ...)`), so the ripple follows its round
  corners. A folding card header is clickable edge to edge, with its margins inside the click area. Their hover is
  drawn with the outline of the face (`Modifier.faceClickable`, designsystem), not the clipped Material ripple, so the
  tile never seems to grow by a pixel under the mouse (`MtsCardHoverTest`).
- The hover and focus layers are stronger than the Material default (`MtsRippleConfiguration` in `MtsTheme`), so a
  hovered filled button shows the change.
- Only one mark at a time, by the last input used (`MtsInputModality`, kept up to date by `InputModalityTracker` in
  `ui`): with the mouse only the hover shows; with the keyboard only the pink ring (Material's own focus layer is off
  in `MtsRippleConfiguration`). A mouse press moves the focus to the pressed control (`Modifier.focusOnMousePress`),
  so Tab and the arrows go on from there. Custom focus marks read `keyboardInUse()`.
- The ring goes just inside the drawn edge (inset), so no parent clips it. Chips, tabs and segmented buttons use
  `MtsFilterChip`, `MtsInputChip`, `MtsTab`, `MtsTextTab` and `MtsSegmentedButton` (designsystem `MtsFocusRing.kt`), never
  the raw Material ones.
- `SingleHighlightUiTest` and `SingleHighlightConventionTest` (ui jvmTest) guard these rules.

## Explanatory Texts

- A text that explains a control, a section or a dialog goes in a tooltip behind an info icon, never in plain view.
- Use `InfoTip`, `TextWithInfo` or `MtsDialogTitleWithInfo` (ui `InfoTip.kt`), or the `info` parameter of the fields,
  `SectionCard` (`titleAction`) and `StatCard`. Errors, warnings, states and the consequences in a confirmation stay visible.
- `ExplanatoryTextConventionTest` (ui jvmTest) guards this. See docs/design-system.md, "Explanations".

## Checkboxes, Switches And Radio Buttons

- A tap on the text of a checkbox, switch or radio button changes it, like a tap on the box.
- Use `MtsCheckboxRow`, `MtsSwitchRow` and `MtsRadioRow` (`:designsystem`): the whole line is one control.
- Never pass a click to a Material `Checkbox`, `Switch` or `RadioButton` beside a text. `LabeledControlsTest` fails when a source file does.

## Tournament Player Presentation

- Treat tournament player records as schedule slots.
- Use only the slot ID, team, and EMA assignment when presenting a slot.
- Never display the stored slot name or country. These fields can contain old data.
- Resolve names, countries, and photos from the assigned EMA player record.
- Show `Player <ID>` for an unassigned slot.
- Show 🌐 when a displayed player has no country.
- Treat the EMA pseudo-country code `EU` as an empty guest country and show 🌐.

## Statistics

Statistics are described in `docs/statistics.md`.
One use case in `:domain` computes them for both apps.
Usage data goes to Firebase Analytics. Errors go to the error log. Administrators read the error log in the App errors screen. See `docs/telemetry.md`.
