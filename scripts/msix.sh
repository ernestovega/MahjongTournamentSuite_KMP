#!/usr/bin/env bash
# Packs the Windows app that `./gradlew :suite:createDistributable` built into an MSIX for the Microsoft Store.
# Runs on a Windows runner (Git Bash) with the Windows SDK, as the Windows job of Publish · Desktop does.
# See docs/desktop-release.md, "Microsoft Store".
#
#   scripts/msix.sh <version> <out.msix>
#
# The identity comes from Partner Center > the app > Product management > Product identity:
#   MSSTORE_IDENTITY_NAME            Package/Identity/Name, such as 12345Etologic.MTS
#   MSSTORE_PUBLISHER                Package/Identity/Publisher, such as CN=1A2B3C4D-...
#   MSSTORE_PUBLISHER_DISPLAY_NAME   Package/Properties/PublisherDisplayName
# Without them the package is built with placeholders: it is good to look at, not to upload.
#
# The package is not signed: the Store signs it when it is published.
set -euo pipefail

VERSION=${1:?version, such as 1.0.546}
OUT=${2:?the .msix to write}
ROOT=$(cd "$(dirname "$0")/.." && pwd)
APP="$ROOT/suite/build/compose/binaries/main/app/MTS"
[ -f "$APP/MTS.exe" ] || { echo "No $APP/MTS.exe: run ./gradlew :suite:createDistributable first."; exit 1; }

# The Store wants four numbers and the last one at 0.
if ! [[ "$VERSION" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then echo "The version must be X.Y.Z, not $VERSION."; exit 1; fi
PACKAGE_VERSION="$VERSION.0"

NAME=${MSSTORE_IDENTITY_NAME:-}
PUBLISHER=${MSSTORE_PUBLISHER:-}
PUBLISHER_NAME=${MSSTORE_PUBLISHER_DISPLAY_NAME:-}
if [ -z "$NAME" ] || [ -z "$PUBLISHER" ] || [ -z "$PUBLISHER_NAME" ]; then
  echo "::warning::No MSSTORE_IDENTITY_NAME, MSSTORE_PUBLISHER or MSSTORE_PUBLISHER_DISPLAY_NAME: the MSIX has placeholders and the Store will not take it."
  NAME=${NAME:-Etologic.MTS}
  PUBLISHER=${PUBLISHER:-CN=Etologic}
  PUBLISHER_NAME=${PUBLISHER_NAME:-Etologic}
fi

STAGE=$(mktemp -d)
cp -R "$APP"/. "$STAGE"/
cp -R "$ROOT/suite/msix/Assets" "$STAGE/Assets"

# Tells the app that it came from the Store, which updates it: it then does not look for releases on GitHub
# (DesktopUpdates.kt).
CFG="$STAGE/app/MTS.cfg"
[ -f "$CFG" ] || { echo "No $CFG."; exit 1; }
if grep -q '^\[JavaOptions\]' "$CFG"; then
  sed -i 's/^\[JavaOptions\]$/[JavaOptions]\njava-options=-Dmts.distribution=msstore/' "$CFG"
else
  printf '\n[JavaOptions]\njava-options=-Dmts.distribution=msstore\n' >> "$CFG"
fi
grep -q 'mts.distribution=msstore' "$CFG"

xml_escape() { sed -e 's/&/\&amp;/g' -e 's/</\&lt;/g' -e 's/>/\&gt;/g' -e 's/"/\&quot;/g' <<< "$1"; }
sed_value() { sed -e 's/[\\|&]/\\&/g' <<< "$1"; }
sed \
  -e "s|@IDENTITY_NAME@|$(sed_value "$(xml_escape "$NAME")")|" \
  -e "s|@PUBLISHER@|$(sed_value "$(xml_escape "$PUBLISHER")")|" \
  -e "s|@PUBLISHER_DISPLAY_NAME@|$(sed_value "$(xml_escape "$PUBLISHER_NAME")")|" \
  -e "s|@VERSION@|$PACKAGE_VERSION|" \
  "$ROOT/suite/msix/AppxManifest.xml" > "$STAGE/AppxManifest.xml"
if grep -q '@[A-Z_]*@' "$STAGE/AppxManifest.xml"; then echo "AppxManifest.xml still has placeholders."; exit 1; fi

# makeappx comes with the Windows SDK of the runner. The newest one.
MAKEAPPX=$(ls "/c/Program Files (x86)/Windows Kits/10/bin/"*/x64/makeappx.exe 2>/dev/null | sort -V | tail -1)
[ -n "$MAKEAPPX" ] || { echo "No makeappx.exe: the Windows SDK is missing."; exit 1; }

mkdir -p "$(dirname "$OUT")"
# Git Bash would turn /d, /p and /o into paths.
MSYS_NO_PATHCONV=1 "$MAKEAPPX" pack /d "$(cygpath -w "$STAGE")" /p "$(cygpath -w "$OUT")" /o
rm -rf "$STAGE"
echo "MSIX $PACKAGE_VERSION ($NAME): $OUT"
