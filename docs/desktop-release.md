# Desktop app

The desktop app is the suite, like the Android and iOS apps: it opens the player part, and admins and editors switch to
the admin part with the button of the top bar (`SuiteRoot`). It runs on macOS (Apple silicon and Intel), Windows and Linux.

| | |
|---|---|
| Module | `:suite` (`jvmMain/DesktopMain.kt`), packaged with Compose Desktop (jpackage) |
| Version | The admin version (`admin-versionName`), like the Android and iOS apps. See [versioning.md](versioning.md) |
| Backend | Production only |
| Installers | macOS `.dmg` for Apple silicon and for Intel (signed and notarized), Windows `.msi` (per user, no administrator), Linux `.deb` |
| Where | GitHub releases tagged `desktop-v<version>`; Windows also in the Microsoft Store (`.msix`), Linux also on Flathub ([flathub.md](flathub.md)) |
| Updates | At start the app asks GitHub for the newest `desktop-v*` release and offers it in a dialog (`DesktopUpdates.kt`) |

## Run it

```bash
./gradlew :suite:run       # the suite, as installed
./gradlew :adminApp:run    # the admin part alone, with its own sign-in (development)
```

Build an installer on its own system (jpackage cannot build for another one):

```bash
./gradlew :suite:packageDmg   # macOS
./gradlew :suite:packageMsi   # Windows
./gradlew :suite:packageDeb   # Linux
```

The installer lands in `suite/build/compose/binaries/main/<format>/`.

## Publish

1. Bump the admin version if the current one already has a desktop release: `python3 scripts/versions.py bump admin`.
2. Actions > **Publish · Desktop** > Run workflow on `main`. On another branch (`develop`) it only builds the
   installers and leaves them in the artifacts of the run, to try them; see docs/ci-deploy.md.
3. The workflow builds the three installers on macOS, Windows and Linux runners, signs and notarizes the DMG, and
   creates the release `desktop-v<version>` with the three files. A version that already has a release stops the run.

The page of the apps of the web (`/download`, `AppDownloads.kt`) links the three files of the latest release and shows
the version of the newest `desktop-v*` tag, which it reads from the GitHub API in the browser. The Android row shows the
newest `android-v*` tag, which the Google Play job of Deploy · Production creates once the version is on Google Play.
The Intel DMG (`MTS-macos-x64.dmg`, built on the `macos-15-intel` runner) shows under the Mac once
`AppDownloads.macIntel` is true: turn it on after the first release that has the file.

### Secrets

| Secret | What |
|---|---|
| `MAC_DEVELOPER_ID_P12` | The *Developer ID Application* certificate with its private key, exported as `.p12`, in base64 |
| `MAC_DEVELOPER_ID_P12_PASSWORD` | The password of that `.p12` |
| `APP_STORE_CONNECT_API_KEY` | The `.p8` key that TestFlight uses too. `notarytool` sends the DMG to Apple with it |
| `MTS_GA4_API_SECRET` | The analytics of the desktop app (`data/build.gradle.kts`) |

Without `MAC_DEVELOPER_ID_P12` the DMG is built unsigned: macOS then blocks it (Open anyway in System Settings >
Privacy & Security).

### The Developer ID certificate

Only the Account Holder of the Apple Developer account can create it. On the Mac:

1. Xcode > Settings > Accounts > the team > Manage Certificates > + > **Developer ID Application**.
2. Keychain Access > My Certificates > right click on *Developer ID Application: …* > Export > `.p12` with a password.
3. `base64 -i DeveloperID.p12 | pbcopy` and paste it in the secret `MAC_DEVELOPER_ID_P12`; the password goes in
   `MAC_DEVELOPER_ID_P12_PASSWORD`.

The certificate lasts five years. Apps signed before it expires keep opening.

## Microsoft Store

The Windows job also packs the app into `MTS-windows-x64.msix` (`scripts/msix.sh`, manifest and tiles in
`suite/msix/`) and leaves it in the artifact `msstore-msix` of the run. It is not signed and not in the GitHub release:
the Store signs it when it publishes it. The package sets `-Dmts.distribution=msstore`, so the app does not look for
releases on GitHub (`DesktopUpdates.kt`): the Store updates it. The version is `<admin version>.0`.

From `main`, the input **microsoft_store** of Publish · Desktop sends it to Partner Center with the `msstore` CLI:
`draft` uploads it to a new submission and stops, `submit` sends that submission to certification.

### Once: the account and the app

1. Partner Center account, individual (free): <https://storedeveloper.microsoft.com> > Get started. Microsoft checks
   the identity with an ID document and a selfie.
2. Apps and games > New product > **MSIX or PWA app** > reserve the name (MTS, or a longer one if it is taken).
3. The app > Product management > **Product identity**. The repository variables (Settings > Secrets and variables >
   Actions > Variables), which are not secret:

   | Variable | From Product identity |
   |---|---|
   | `MSSTORE_IDENTITY_NAME` | Package/Identity/Name |
   | `MSSTORE_PUBLISHER` | Package/Identity/Publisher (`CN=…`) |
   | `MSSTORE_PUBLISHER_DISPLAY_NAME` | Package/Properties/PublisherDisplayName |
   | `MSSTORE_PRODUCT_ID` | Store ID (`9N…`) |

   Without the first three the MSIX is built with placeholders and the Store refuses it.
4. The first submission is made by hand, because the API only updates an app that already has one: run Publish ·
   Desktop (any branch, with the variables set), download the artifact `msstore-msix`, and in Partner Center fill
   Pricing (free, all markets), Properties (category Productivity or Sports), Age ratings, the Store listing (English
   at least, one screenshot of 1366×768 or more) and Packages (the `.msix`). In Submission options, the restricted
   capability `runFullTrust` needs a line: "MTS is a desktop app (Java runtime packaged with the app) that runs as a
   full trust process.".
5. For the next ones from CI: Account settings > User management > **Microsoft Entra applications** > Create Azure AD
   application (or add one), role **Manager**, and a new key. The repository secrets:

   | Secret | What |
   |---|---|
   | `MSSTORE_TENANT_ID` | The tenant ID of the Entra application |
   | `MSSTORE_CLIENT_ID` | The client ID of the Entra application |
   | `MSSTORE_CLIENT_SECRET` | Its key. It expires: make a new one before |
   | `MSSTORE_SELLER_ID` | Account settings > Legal info > Developer > Seller ID |

## Notes

- Windows finds the installed app by `upgradeUuid` (`suite/build.gradle.kts`) and replaces it with a new version. It
  must never change.
- The Windows installer is not signed: SmartScreen warns the first time (More info > Run anyway). A code signing
  certificate would remove the warning.
- The session, the caches and the settings live in `~/.mahjongtournamentsuite` and the Java preferences, shared with
  `:adminApp:run`.
- The windows that the admin part opens apart (timer, rankings, QR of the tables) are windows of the desktop app.
