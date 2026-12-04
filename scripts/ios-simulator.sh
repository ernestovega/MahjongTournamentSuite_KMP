#!/bin/bash
# Prints the id of an available simulator whose name matches $1 (a Python regular expression), on the newest iOS
# runtime that the selected Xcode can run: not newer than its iOS simulator SDK. A runner image can carry newer
# runtimes than its Xcode (2026-12-04: xcodebuild then finds no device). Prints nothing when none matches.
set -euo pipefail
sdk=$(xcrun --sdk iphonesimulator --show-sdk-version)
xcrun simctl list devices available -j | python3 -c '
import json, re, sys
pattern, sdk = sys.argv[1], tuple(int(p) for p in sys.argv[2].split("."))
def version(key):
    match = re.search(r"\.iOS-([0-9-]+)$", key)
    return tuple(int(p) for p in match.group(1).split("-")) if match else None
runtimes = sorted(
    ((version(key), devices) for key, devices in json.load(sys.stdin)["devices"].items() if version(key)),
    key=lambda item: item[0], reverse=True,
)
for runtime, devices in runtimes:
    if runtime[:len(sdk)] > sdk:
        continue
    for device in reversed(devices):
        if re.search(pattern, device["name"]):
            print(device["udid"])
            sys.exit(0)
' "$1" "$sdk"
