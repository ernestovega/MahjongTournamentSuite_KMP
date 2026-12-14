# Staging

Staging is a second Firebase project with the same backend and web apps as production and test data only. Use it to
rehearse a whole tournament before a release, with real devices, emulators and bots. Nothing in staging reaches the
production data.

## What is where

| Part | Staging |
| --- | --- |
| Firebase project | The repository variable `STAGING_FIREBASE_PROJECT` |
| Player web | `https://<project>.web.app` |
| Admin web | `https://<project>.web.app/admin/` |
| API | `https://europe-southwest1-<project>.cloudfunctions.net/api` |
| Android app | Build type `staging`: package `com.etologic.mahjongtournamentsuite.staging`, name "MTS Staging" |

## Set it up once

1. Create the Firebase project, on the Blaze plan. Firestore in `eur3`, Storage in the location of production,
   Authentication with email and password.
2. Add a web app and copy its `apiKey`. Add an Android app with the package
   `com.etologic.mahjongtournamentsuite.staging` and put its `google-services.json` in `androidApp/src/staging/`.
3. In Google Cloud Shell, from a clone of the repository: `PROJECT_ID=<project> bash scripts/setup-github-deploy.sh`.
   For staging it lets the workflows of `main` and `develop` sign in (production only `main`).
   It also enables the Cloud Billing API, which the deploy of the functions needs and cannot enable itself.
4. In the Secret Manager of staging: `MTS_SMTP_URI` and `PLACES_API_KEY` (copies of production) and
   `MTS_ID_TOOLKIT_API_KEY` (the `apiKey` of step 2).
5. In GitHub, the variables `STAGING_FIREBASE_PROJECT`, `STAGING_GCP_WORKLOAD_IDENTITY_PROVIDER` and
   `STAGING_GCP_DEPLOY_SERVICE_ACCOUNT` (the two values that step 3 prints), and the secret `STAGING_ADMIN_EMAIL`.
6. Put `mts.staging.project=<project>` in `gradle.properties`.

## Deploy and seed

- Every push to `develop` deploys it here and builds the staging APK (see [ci-deploy.md](ci-deploy.md#branches)).
  By hand: Actions > Deploy · Staging > Run workflow, action `deploy`, on `develop` (or on `main`, to see production's
  code with test data; the next push to `develop` replaces it). The functions read
  `.env.<project>`, written by the workflow: invitation links to the staging web and photos in the staging bucket.
  The staging web apps send no Analytics and no App Check token to production.
- The same workflow, action `seed`: countries, the admin account of `STAGING_ADMIN_EMAIL` (a new one gets the
  password reset email) and the EMA players of `firebase/functions/src/scripts/stagingPlayers.ts`
  (the people registered for the next tournament, plus fictitious 9999xxxx numbers). The players marked `byHand` are left for the rehearsal, which creates them in Player base.

- Action `tournaments`: the tournaments of the production seed (`seed:tournaments -- --target=staging --set=production`, see
  [testing-tournament-scenarios.md](testing-tournament-scenarios.md)), with players from the EMA registry of staging,
  and then the statistics rebuilt. Run it after the copy of the EMA registry (below), so the players match production.
  It writes only those tournament ids and their organizations, and no accounts: the testers' accounts are linked only
  in production. The real past tournaments of production (`legacy-*`) are not part of the seed.

- Action `cleanup-preview` / `cleanup`: lists / deletes the accounts and tournaments that game days and tests left, so
  the EMA numbers are free to link again (`firebase/functions/src/scripts/cleanupTestData.ts`). It keeps the EMA
  registry, the testers (by EMA number), the staging admin and its bot accounts, the store testers and the tournaments
  listed in the script. `cleanup` exports Firestore to `gs://<project>-backups` (EU) first. The same
  script with `--target=prod` cleans only tournaments of production (legacy-* always stay); it runs on the Mac.
- Every game day (and the action `cleanup-game-days`) first removes the game days and calibrations older than 24 h and
  the accounts of all but the 3 newest game days (`cleanup:test-data -- --game-days`), so staging does not fill up again.
- `npm run copy:testers-to-staging -- --target=staging [--apply]` (as an owner of both projects) gives each tester of
  `scripts/testers.ts` its production account in staging, with its EMA number. It sends no email.
- `npm run set:tester-roles -- --target=<staging|prod> [--apply]` gives each tester the role of `scripts/testers.ts`
  (Ernesto is the only super admin; the others are club admins of Mahjong Madrid or Mahjong Valencia).
- `npm run seed:real-organizations -- --target=<staging|prod> [--apply]` writes the real Spanish associations of
  `scripts/realOrganizations.ts` (the FEMJ and its clubs) with their logo (`assets/organizations/<id>.png`) and web site,
  and moves the tournaments and club admins of the old test organizations of Madrid, the federation and Asturias to
  them. An association that exists keeps what an admin changed.

## The Android app

`./gradlew :androidApp:assembleStaging` builds the staging app, signed with the debug key. It installs next to the real
app. Without `mts.staging.project` the app calls an address that does not exist, never production.
`-Pmts.testBuildType=staging` runs the instrumented tests on the staging app.

## All the EMA players of production

The seed creates only the players of the rehearsal. To have the whole registry of production, with the photos, an owner
of both projects runs in Google Cloud Shell, from `firebase/functions`:

```
npm ci && npm run build
node lib/scripts/copyEmaPlayersToStaging.js --to=<project>           # preview
node lib/scripts/copyEmaPlayersToStaging.js --to=<project> --apply   # copy
```

It only reads production. Every write goes to the staging project.
