#!/usr/bin/env bash
# Packs the Linux app that `./gradlew :suite:createDistributable` built, with its desktop entry, icon and MetaInfo,
# into mts-linux-x64.tar.gz. It goes into the GitHub release, and the Flatpak of Flathub repackages it
# (packaging/flatpak, docs/flathub.md). Runs on the Linux job of Publish · Desktop.
#
#   scripts/linux-tarball.sh <version> <out.tar.gz>
set -euo pipefail

VERSION=${1:?version, such as 1.0.546}
OUT=${2:?the .tar.gz to write}
ROOT=$(cd "$(dirname "$0")/.." && pwd)
APP="$ROOT/suite/build/compose/binaries/main/app/MTS"
ID=io.github.ernestovega.MahjongTournamentSuite_KMP
[ -x "$APP/bin/MTS" ] || { echo "No $APP/bin/MTS: run ./gradlew :suite:createDistributable first."; exit 1; }

STAGE=$(mktemp -d)
DIR="$STAGE/mts-linux-x64"
mkdir -p "$DIR/share"
cp -a "$APP" "$DIR/MTS"
cp "$ROOT/packaging/flatpak/$ID.desktop" "$ROOT/packaging/flatpak/$ID.png" "$DIR/share/"
sed -e "s/@VERSION@/$VERSION/g" -e "s/@DATE@/$(date -u +%F)/g" \
  "$ROOT/packaging/flatpak/$ID.metainfo.xml" > "$DIR/share/$ID.metainfo.xml"

mkdir -p "$(dirname "$OUT")"
OUT_ABS="$(cd "$(dirname "$OUT")" && pwd)/$(basename "$OUT")"
tar -C "$STAGE" -czf "$OUT_ABS" mts-linux-x64
rm -rf "$STAGE"
echo "Linux $VERSION: $OUT_ABS"
