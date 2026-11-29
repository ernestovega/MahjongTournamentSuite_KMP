# Flathub (Linux)

The Linux app is also on Flathub as `io.github.ernestovega.MahjongTournamentSuite_KMP`, so it installs and updates from the software centre
of most distributions (`flatpak install flathub io.github.ernestovega.MahjongTournamentSuite_KMP`).

| | |
|---|---|
| Recipe | `packaging/flatpak/io.github.ernestovega.MahjongTournamentSuite_KMP.yml`, a copy of the one in the Flathub repository `flathub/io.github.ernestovega.MahjongTournamentSuite_KMP` |
| What it packs | `mts-linux-x64.tar.gz` of the GitHub release (`scripts/linux-tarball.sh`): the app of `:suite:createDistributable`, with its Java runtime, plus the desktop entry, the icon and the MetaInfo |
| Updates | The Flathub bot (`x-checker-data`) sees each new `desktop-v*` release and opens the pull request that changes the url and the sha256; with `automerge-flathubbot-prs` it merges it when it builds |
| In the app | The recipe sets `-Dmts.distribution=flathub`, so the app does not look for releases on GitHub (`DesktopUpdates.kt`) |
| Check | The step **Flatpak** of the Linux job of Publish · Desktop builds the Flatpak from the tarball of the run, runs the Flathub linter and leaves `MTS.flatpak` in the artifact `flatpak-bundle` |

The id is `io.github.ernestovega.MahjongTournamentSuite_KMP` because Flathub checks it with the GitHub account and this repository: no domain to prove. The name in the software centre is MTS.

## Once: the submission

1. Fork <https://github.com/flathub/flathub> and make a branch from `new-pr`.
2. Add `io.github.ernestovega.MahjongTournamentSuite_KMP.yml` (with the url of the newest release in place of `@VERSION@` and its
   `sha256sum` in place of `@SHA256@`) and a `flathub.json`:

   ```json
   { "only-arches": ["x86_64"], "automerge-flathubbot-prs": true }
   ```
3. Open the pull request against `new-pr`, titled `Add io.github.ernestovega.MahjongTournamentSuite_KMP`. A Flathub reviewer answers there;
   when it is accepted, Flathub makes the repository `flathub/io.github.ernestovega.MahjongTournamentSuite_KMP` and invites the GitHub
   account to it.
4. Log in to <https://flathub.org> with GitHub > Developer portal > the app > Verification, so it shows as verified.

## Notes

- x86_64 only, like the DEB: the release has no Linux ARM build.
- Java draws only on X11, so the sandbox has `--socket=x11` (XWayland on Wayland).
- The data stays in `~/.var/app/io.github.ernestovega.MahjongTournamentSuite_KMP/` (`--persist`), not in the home folder of the DEB.
