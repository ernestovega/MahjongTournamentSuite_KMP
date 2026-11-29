#!/usr/bin/env bash
# Builds the two web apps and puts them in one folder for Firebase Hosting (firebase.json runs it before a deploy).
# The site mts.mahjongmadrid.com serves the player app at / and the admin app at /admin/. Both share the session.
set -euo pipefail
cd "$(dirname "$0")/.."

./gradlew :playerApp:wasmJsBrowserDistribution :adminApp:wasmJsBrowserDistribution

out=build/hosting
rm -rf "$out"
mkdir -p "$out/admin"
cp -R playerApp/build/dist/wasmJs/productionExecutable/. "$out/"
cp -R adminApp/build/dist/wasmJs/productionExecutable/. "$out/admin/"
# firebase.json lets browsers keep every .wasm file for a year without asking again. That is only safe while the
# name of each file is the hash of its content, so a new build gets new names.
if find "$out" -name '*.wasm' | grep -Ev '/[0-9a-f]{16,}\.wasm$'; then
  echo "A .wasm file above has no content hash in its name. Fix the build or the cache rule in firebase.json." >&2
  exit 1
fi
# The API page (Swagger UI) at /api-docs/. See docs/architecture/api.md.
mkdir -p "$out/api-docs"
cp docs/api/index.html docs/api/swagger-init.js docs/api/openapi.json "$out/api-docs/"
cp third_party/swagger-ui/swagger-ui-bundle.js third_party/swagger-ui/swagger-ui.css "$out/api-docs/"
# The published web version, for python3 scripts/versions.py status. See docs/versioning.md.
web_version=$(sed -n 's/^web-versionName *= *"\([^"]*\)".*/\1/p' gradle/libs.versions.toml)
[ -n "$web_version" ] || { echo "web-versionName is missing in gradle/libs.versions.toml" >&2; exit 1; }
# The build: a hash of every file of the site, so two builds with the same version still differ when a file does.
build=$(cd "$out" && find . -type f | LC_ALL=C sort | xargs sha256sum | sha256sum | cut -c1-16)
printf '{"web":"%s","build":"%s"}\n' "$web_version" "$build" > "$out/version.json"
# Each page knows its own build, so recovery.js can tell a tab of an old build to reload (2026-11-29).
for page in "$out/index.html" "$out/admin/index.html"; do
  sed -i.bak "s|<head>|<head>\n    <meta name=\"mts-web-build\" content=\"$build\">|" "$page" && rm -f "$page.bak"
  grep -q 'name="mts-web-build"' "$page" || { echo "Could not write the build in $page" >&2; exit 1; }
done
echo "Web hosting files in $out (web $web_version)"
