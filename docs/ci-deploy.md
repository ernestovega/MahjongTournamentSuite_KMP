# Automatic Firebase deploy

## How code reaches production (since 2026-12-17)

Ernesto, 2026-12-17 ("CI y despliegues: auditoría y propuesta"): test early, and publish only what was already tested.
Three levels, each with one job:

| When | Workflow | What | Time |
|---|---|---|---|
| Every push to `develop` | **CI · develop** (`ci.yml`) | Backend unit and integration tests, version check, repository scripts and translations, Kotlin tests in three parts (the admin app in two halves, and the rest), both web apps built, iOS compile. It never blocks a merge: it runs after the push; pushes that arrive while a run is going wait as one pending run (the newest push replaces the older pending one), so the next run tests all the branches merged meanwhile together. A red run is fixed the same day, before more work is merged on top of it. | about 25 min |
| Every push to `develop` | **Deploy · Staging** (`staging.yml`) | Staging always has the newest `develop`, as before. | about 18 min |
| Every night | **Test · Nightly** (`nightly.yml`) | The slow tests (below). When they are green, the commit gets the tag `candidate/<date>`. | about 2 h |
| When Ernesto asks | **Release** (`release.yml`) | Publishes a candidate: staging and its smoke test, production and its smoke test, then the stores that are ticked. Tags `release/<date>`. Tests nothing again. | 35 min (web and backend), up to 80 with TestFlight |

Branches:

- `develop` is the default branch. Work happens on branches that start from `develop`, and they are merged into
  `develop` and pushed, without a pull request.
- `main` is production. It changes only when Ernesto asks for a release, and only to a candidate:
  `git fetch origin --tags && git push origin "candidate/<date>^{commit}:refs/heads/main"` (a fast-forward; `main` is
  always an ancestor of `develop`). A push to `main` deploys nothing by itself.
- Then **Actions > Release > Run workflow**, from `main`, with the boxes of what to publish: web and backend, Android
  (Google Play), Play listing, iOS (TestFlight), App Store listing (and submit), desktop (and Microsoft Store). Google
  Cloud lets only workflows of `main` sign in to production. Release refuses a `main` whose files are not those of a
  candidate.
- Before a release that changes screens, run **Test · Screenshots · Record** on `develop` once (references and store
  screenshots), then wait for a green night.
- **Rollback**: Release with `rollback_to` = an earlier `release/<date>` tag deploys that commit's web and backend to
  production at once (no staging, no stores).
- **Hotfix** (Ernesto, 2026-12-17): push the fix to `develop`, wait for its **CI · develop** (about 25 minutes, green),
  move `main` to that commit and run Release with **hotfix** ticked: it accepts a commit that passed only the quick
  tests. Staging and the smoke tests still run; the release tag ends in `-hotfix`. The next night tests it whole.
  Plan B: **Deploy · Production** started by hand on `main` (the old gate: every test again, staging, a game day, about
  3 hours).
- Microsoft Store is uploaded by hand with the `.msix` of the desktop job.
- Benchmark of production after each Release (`benchmark.yml`).

## Workflow

The workflow `.github/workflows/firebase.yml` (shown in GitHub as **Deploy · Production**) has two parts. Its tests run in GitHub runners, which are free because the repository is public. Only the deploy goes to Firebase.

- **Build and test** runs on every pull request to `main`. It first checks that every changed product has a higher version ([versioning.md](versioning.md)). Five checks run at the same time:
  - **Functions tests**: the unit tests of the functions.
  - **Functions integration tests**: the integration tests on the Firebase Auth and Firestore emulators.
  - **Kotlin tests**: ktlint and the tests of all modules.
  - **Repository scripts, translations and web start tests**: one step each for the Node tests of `scripts/` (recovery, game day, smoke), the tests of `scripts/versions.py`, the check that every language has the same texts (`scripts/check-localization.py`) and the start diagnostics of the Player web app.
  - **Build web apps**: both Wasm web apps.

  The UI tests do not run here until the apps are in production. Run them by hand: see [Instrumented UI tests](instrumented-ui-tests.md).

  The last job, named **Build and test**, fails when any check fails. The ruleset of `main` requires only this job. Nothing is deployed.
- **Production** (`deploy-production.yml`) runs from Release, or from this workflow started by hand on `main` after every test and a deploy to staging (plan B, below). It deploys hosting (one site with both web apps, see [web-hosting.md](web-hosting.md)), functions, Firestore rules and indexes, and Storage rules. The `predeploy` steps in `firebase.json` build the web apps and the functions.

  At the end, a **smoke test** (`scripts/smoke/smoke.mjs`, a few seconds) checks that both web apps load with every one of
  their scripts, that `/version.json` and `/api/health` give the versions of `main`, that `/api/public/tournaments` has
  data and that the App Links file is served. Each check tries again for up to two minutes while Hosting and the API
  take the new version. A failure makes the run red (GitHub emails the owner) but does not undo the deploy. The
  staging deploy runs the same check against staging, without the App Links file (`MTS_SMOKE_APP_LINKS=off`: at its
  `*.web.app` address staging answers it with an empty list, and the staging app has its own package). By hand: `node scripts/smoke/smoke.mjs`
  (`MTS_SITE_URL=https://mts---staging.web.app` for staging).

- **Publish to Google Play** runs only when the workflow is started by hand on `main` (Actions > Deploy · Production > Run workflow). The upload on every push is paused since 2026-11-11. It builds and uploads each Android app whose version code is not on Google Play yet. See [android-release.md](android-release.md#automatic-upload-to-google-play).

### Every night

Every test runs on `develop` every night (the game day once a week). Since 2026-12-17: nothing runs when `develop` has
not changed since the last candidate (start it by hand with `force`); desktop and web run their whole UI suites, Android
and iOS a short set of key journeys on weekdays (`SHORT_ADMIN` and `SHORT_PLAYER` in `nightly.yml`) and their whole
suites on Sundays (or by hand with `full`); **Build · iOS** runs every night instead of on each push; a workflow that
fails runs its failed jobs once more, and when that passes the night stays green and lists it as unstable (fix it that
week); the Kotlin line coverage may not drop more than 0.5 points below the last candidate (it is written in the
message of each candidate tag). A green night tags the commit `candidate/<date>`. GitHub started its own `schedule` runs 11 to 15
hours late in December 2026, so since 2026-12-16 (audit, Ernesto) one workflow, **Test · Nightly** (`nightly.yml`),
starts them all by hand on `develop` and waits for them. A Claude scheduled task of Ernesto's account starts it at
03:07 Madrid time, as Ernesto, so the failure email reaches him; its own `schedule` (04:47 UTC) is only a backup that
does nothing when the night already ran. The summary of its run links each workflow; it fails when any of them fails.

| Workflow | What |
|---|---|
| Deploy · Production | The five checks of **Build and test**, and **Test coverage**: it measures the coverage again and shows the table of tests per part of the code in the summary of the run (`scripts/test-coverage.py --measure`). Nothing is deployed. |
| Test · Screenshots | Compares every screen with its reference image and the store screenshots with the current screens, and lists the differences in the summary. Differences do not fail it (the references are recorded once before each release, see [screenshot-tests.md](screenshot-tests.md#when-they-run-and-when-to-record-ernesto-2026-12-14)); a crash or the UX audit does. |
| Test · UI (emulators), (desktop), (iOS simulator) | The UI tests of both parts on the GitHub emulators, the desktop and the iOS simulator. |
| Test · Game day · Auto (Sundays only) | Weekly, because it costs money. Deploys `develop` to staging and plays a tournament: `small` on even weeks of the year, `corners` on odd weeks. |
| Test · Web E2E | The Player web app in Chromium (Playwright) against the local test backend. See [e2e/web/README.md](../e2e/web/README.md). |

The production benchmark keeps its own schedule (05:07 UTC), since a late start does not matter there:

| Time | Workflow | What |
|---|---|---|
| 05:07 | Check · Production benchmark | The times of production (see [benchmark.md](benchmark.md)). |

Two tests guard the lists themselves: `testList.test.ts` fails when a unit test of the functions is not in `npm test`,
or an integration test is outside the folders of `npm run test:integration`. The scripts job runs the tests of
`scripts/rehearsal/test` and `scripts/smoke/test` too.

### Plan B: the old gate before production

Until 2026-12-17 this was the only way to production. It stays as plan B, started by hand on `main` (Deploy · Production
> Run workflow > main); a push to `main` no longer starts it. Each run:

1. runs the five checks of **Build and test** (without the version check: a push has no base branch), and at the same
   time the test coverage, the screenshots (`screenshots.yml`, verify), the UI tests on Android emulators
   (`ui-tests.yml`), on the iOS simulator (`ios-e2e.yml`), on desktop (`desktop-e2e.yml`) and on the web
   (`web-e2e.yml`), and **Build · iOS** (`ios.yml`, the iOS tests and the XCUITests). Each one is a job of the run;
2. deploys `main` to staging (**Deploy to staging first**, the deploy job of `staging.yml`);
3. plays a small game day on that staging (**Game day in staging**, `scenario.yml` with `small`, about an hour);
4. deploys to production, and on a run by hand publishes to Google Play, only when all of that passed.

Before merging `develop` into `main`, run **Test · Screenshots · Record** on `develop` once: it records the references
of the screenshot tests and the store screenshots that changed, and commits them (see
[screenshot-tests.md](screenshot-tests.md#when-they-run-and-when-to-record-ernesto-2026-12-14)). Without it the
screenshots of the gate fail.

Anything that fails stops the run, and production keeps the version it had. A run takes about three hours. After a
deploy that passed, **Check · Production benchmark** runs against production by itself.

**Publish · TestFlight**, **Publish · Desktop** (the release and the Microsoft Store) and a submit of **Publish · App
Store listing** can still be started alone: they start with a job that checks that Release or Deploy · Production passed
on `main` on the same commit; without it they stop. Release calls them itself after its deploy. The deploy and Google
Play jobs live in `deploy-production.yml`, shared by Release and the old gate.

The deploy uses `--force`, so a function removed from the code is also deleted in Firebase. Two deploys never run at the same time: a newer push waits for the running one.

## Credentials

The deploy signs in to Google Cloud with Workload Identity Federation. No key is stored in GitHub. Only workflows of this repository that run on `main` can sign in to production. Staging also lets in `develop`.

One-time setup:

1. Open [Google Cloud Shell](https://shell.cloud.google.com) with a project owner account.
2. Run:

   ```bash
   curl -fsSL https://raw.githubusercontent.com/ernestovega/MahjongTournamentSuite_KMP/main/scripts/setup-github-deploy.sh | bash
   ```

3. Add the two values the script prints as repository variables in GitHub: **Settings > Secrets and variables > Actions > Variables**.
   - `GCP_WORKLOAD_IDENTITY_PROVIDER`
   - `GCP_DEPLOY_SERVICE_ACCOUNT`

The script creates the service account `github-deployer` with these roles: Firebase Admin, Cloud Functions Admin, Cloud Run Admin, Service Account User, Artifact Registry Admin, Cloud Build Editor, Cloud Scheduler Admin, Cloud Tasks Admin, Secret Manager Admin, Cloud Datastore Index Admin and Service Usage Consumer. The UI tests workflow (`ui-tests.yml`) uses the same account to run Firebase Test Lab, with Firebase Test Lab Admin, Firebase Analytics Viewer and Storage Admin.

Function secrets (`MTS_ID_TOOLKIT_API_KEY`, `MTS_SMTP_URI`, `PLACES_API_KEY`, `MTS_SUPPORT_EMAIL`) stay in Secret Manager. The workflow does not change them. Each one must exist before it is bound in `firebase/functions/src/index.ts`, or the deploy fails. `MTS_SUPPORT_EMAIL` is the mailbox that gets the messages of the "Need help?" form of the sign-in; the apps never see it.

## Protect main

`main` has no ruleset since 2026-11-10 (Ernesto): releases are a local merge of `develop` into `main` and a push, with
no pull request. The gate (above) runs every test before production instead. To protect `main` again with a pull
request, add a branch ruleset in **Settings > Rules > Rulesets** that requires the check **Build and test**; the
repository deletes the head branch of a merged pull request, so a pull request from `develop` would delete `develop`.

## Kotlin style (ktlint)

The check **Kotlin tests** runs `./gradlew ktlintCheck`. The rules are in `.editorconfig`. The code that existed before the check has about 10 000 style warnings. They are in `ktlint-baseline.xml` of each module, so only new code fails.

- Check on your computer: `./gradlew ktlintCheck`.
- Fix the style of the files you changed: `./gradlew ktlintFormat`.
- Fix old code in a module and make its baseline smaller: fix the files, then run `./gradlew :<module>:ktlintGenerateBaseline`.

## Dependency updates

`.github/dependabot.yml` makes Dependabot open pull requests to `develop` every week. It covers Gradle, npm (root and `firebase/functions`) and GitHub Actions. Nothing checks them on `develop`. The checks run when you release `develop` to `main`.

## Plan and status

- **Done:** deploy on push to `main` behind the gate (every test and staging first), nightly tests on `develop`, ktlint and Dependabot.
- **Idea:** UI tests of the web apps with Playwright, in Chromium, Firefox and WebKit. The first tests would check that the app starts and draws the canvas.
- **Pending, no date:** a release pipeline for the Android apps: build, signing, Play Store. R8 code and resource shrinking is on for release builds since 2026-11-13; the libraries are obfuscated since 2026-11-26, the app code keeps its names (`androidApp/proguard-rules.pro`).
