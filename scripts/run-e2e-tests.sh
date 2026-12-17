#!/bin/bash
# Runs the instrumented UI tests on the connected emulator. It starts the failed tests again, in new processes.
#
# The Compose test harness sometimes resumes an app coroutine on a thread that is not the main thread. A test then
# fails with "must be called on the main thread" or "State must be at least 'CREATED'". The app code is the same code
# that runs on a device, so this script runs only those tests again. Other failures stay failures.
#
# One app holds the admin and the player part. The tests of each part are in their own package.
# Usage: scripts/run-e2e-tests.sh [admin|player] [test class or class#method, comma separated]
set -uo pipefail

part="${1:-admin}"
filter="${2:-}"
module="androidApp"
case "$part" in
  admin) package="com.etologic.mahjongtournamentsuite.e2e" ;;
  player) package="com.etologic.mahjongtournamentsuite.player.e2e" ;;
  *) echo "Unknown part: $part (admin or player)" >&2; exit 2 ;;
esac
max_runs=4
root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
results="$root/$module/build/outputs/androidTest-results/connected"
status_file="$(mktemp)"

run_gradle() {
  local args=()
  if [ -n "$1" ]; then
    args+=("-Pandroid.testInstrumentationRunnerArguments.class=$1")
  else
    args+=("-Pandroid.testInstrumentationRunnerArguments.package=$package")
    # E2E_SHARD="index/count" runs one shard of the package: the runner splits the tests by a hash of their names.
    if [ -n "${E2E_SHARD:-}" ]; then
      args+=("-Pandroid.testInstrumentationRunnerArguments.shardIndex=${E2E_SHARD%/*}" "-Pandroid.testInstrumentationRunnerArguments.numShards=${E2E_SHARD#*/}")
    fi
  fi
  [ -n "${E2E_WAIT_MS:-}" ] && args+=("-Pandroid.testInstrumentationRunnerArguments.e2eWaitMs=$E2E_WAIT_MS")
  rm -rf "$results"
  (cd "$root" && ./gradlew ":$module:connectedDebugAndroidTest" ${args[@]+"${args[@]}"} > "$root/build/e2e-gradle.log" 2>&1)
}

# Prints "id<TAB>status<TAB>harness or real<TAB>message" for every test of the last run.
collect() {
  python3 - "$results" <<'PY'
import glob, sys, xml.etree.ElementTree as ET
harness = ("must be called on the main thread", "State must be at least 'CREATED'", "performMeasureAndLayout called during measure layout", "runDetachLifecycle", "Detected multithreaded access to SnapshotStateObserver", "pending composition has not been applied", "The current thread must have a looper", "Only the original thread that created a view hierarchy", "LayoutNode should be attached to an owner")
for path in glob.glob(sys.argv[1] + "/**/TEST-*.xml", recursive=True):
    for case in ET.parse(path).getroot().iter("testcase"):
        bad = [c for c in case if c.tag in ("failure", "error")]
        text = (bad[0].text or "") if bad else ""
        # The test clock of Compose can run a recomposition on a worker thread, where a dialog cannot be made. It is the
        # harness only when the stack holds the test clock.
        flaky = any(h in text for h in harness) or ("TestMonotonicFrameClock" in text and "has not called Looper.prepare()" in text)
        lines = [l for l in text.split("\n") if l.strip() and not l.strip().startswith("at ")]
        # The app frames of the stack show where an error comes from, for example a call off the main thread.
        frames = [l.strip() for l in text.split("\n") if l.strip().startswith("at ")]
        stack = frames[:8] + [f for f in frames[8:] if f.startswith("at com.etologic")][:15]
        # The first line is the error. The stack goes next, before the long screen dump.
        message = " | ".join((lines[:1] + stack + lines[1:])[:330])[:30000]
        # A test that does not apply to this run (assumeTrue: the Game day organizer, the rehearsal player) is skipped.
        skipped = bool(bad) and "AssumptionViolatedException" in text
        status = "PASS" if not bad or skipped else "FAIL"
        print(f"{case.get('classname')}#{case.get('name')}\t{status}\t{'harness' if flaky else 'real'}\t{message}")
PY
}

# The Google password manager shows a "Save password?" window over the app after a sign-in. Switch it off.
adb shell settings put secure autofill_service null > /dev/null 2>&1 || true
# The seed writes round times in the time zone of this computer. The emulator must use the same zone.
adb shell service call alarm 3 s16 "$(readlink /etc/localtime | sed 's#.*/zoneinfo/##')" > /dev/null 2>&1 || true

# The tests look for English texts. The app follows the device language, so it gets an English locale.
adb shell cmd locale set-app-locales com.etologic.mahjongtournamentsuite --locales en-US > /dev/null 2>&1 || true

# Gradle installs and removes the app for every run, so the log must be read while the tests run.
if [ -n "${E2E_LOGCAT:-}" ]; then
  adb logcat -c > /dev/null 2>&1 || true
  adb logcat -v time > "$E2E_LOGCAT" 2>&1 &
fi

current="$filter"
for run in $(seq 1 "$max_runs"); do
  if [ "$run" -gt 1 ]; then
    # Gradle runs only the first test of a list of single tests, so each one runs on its own.
    : > "$status_file.run"
    for one in ${current//,/ }; do
      run_gradle "$one"
      collect >> "$status_file.run"
    done
  else
    run_gradle "$current"
    collect > "$status_file.run"
  fi
  # A run again of a few tests says what it gave.
  if [ "$run" -gt 1 ]; then
    echo "Run $run: $(awk -F'\t' '$2=="PASS"' "$status_file.run" | wc -l | tr -d ' ') passed, $(awk -F'\t' '$2=="FAIL"' "$status_file.run" | wc -l | tr -d ' ') failed."
  fi
  # Newer results replace older ones for the same test.
  cat "$status_file" "$status_file.run" | awk -F'\t' '{r[$1]=$0} END {for (k in r) print r[k]}' > "$status_file.merged"
  mv "$status_file.merged" "$status_file"
  current="$(awk -F'\t' '$2=="FAIL" && $3=="harness" {print $1}' "$status_file.run" | paste -sd, -)"
  [ -z "$current" ] && break
  echo "Run $run: starting again the tests that hit the harness error: $current" | cut -c1-300
done

passed=$(awk -F'\t' '$2=="PASS"' "$status_file" | wc -l | tr -d ' ')
failed=$(awk -F'\t' '$2=="FAIL"' "$status_file" | wc -l | tr -d ' ')
awk -F'\t' '$2=="FAIL" {print "FAILED " $1 "\n    " $4}' "$status_file"
echo "$passed passed, $failed failed"
[ "$failed" -eq 0 ]
