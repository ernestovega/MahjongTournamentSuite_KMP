#!/usr/bin/env python3
"""What the end-to-end UI tests never touch: the screens and the buttons of the app that no test runs.

The desktop end-to-end tests (suite/src/e2eTest, Test · UI (desktop)) record the lines of the app they run when
E2E_COVERAGE_AGENT points to the JaCoCo agent (suite/build.gradle.kts). This script turns those records into a short
report: for every screen file of the admin part, the player part and the shared UI, the share of lines the tests ran,
and the buttons (lines with an onClick or a button) that they never pressed.

    E2E_COVERAGE_AGENT=/path/jacocoagent.jar E2E_BACKEND_URL=http://127.0.0.1:5055/api ./gradlew :suite:jvmTest
    scripts/e2e-ui-coverage.py --cli /path/jacococli.jar [--exec suite/build/e2e-coverage] [--out build/e2e-ui-coverage.md]

See docs/ui-test-coverage.md.
"""

import argparse
import glob
import os
import re
import subprocess
import sys
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MODULES = ["adminApp", "playerApp", "ui", "designsystem", "suite"]
# Lines that hold something a person presses.
PRESS = re.compile(r"onClick|Button\(|onCheckedChange|onSelect|onValueChange|onDismiss|onConfirm|clickable|onLongClick|Fab\(|MenuItem\(")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--cli", required=True, help="jacococli.jar")
    parser.add_argument("--exec", default=os.path.join(ROOT, "suite/build/e2e-coverage"), help="folder or .exec files")
    parser.add_argument("--out", default=os.path.join(ROOT, "build/e2e-ui-coverage.md"))
    parser.add_argument("--min-lines", type=int, default=1, help="files with fewer missed lines are left out")
    args = parser.parse_args()

    execs = sorted(glob.glob(os.path.join(args.exec, "*.exec"))) if os.path.isdir(args.exec) else [args.exec]
    if not execs:
        sys.exit(f"No .exec files in {args.exec}")
    classes, sources = [], []
    for module in MODULES:
        for path in glob.glob(os.path.join(ROOT, module, "build/classes/kotlin/jvm/main")):
            classes += ["--classfiles", path]
        for path in glob.glob(os.path.join(ROOT, module, "src/*Main/kotlin")):
            sources += ["--sourcefiles", path]
    xml_path = os.path.join(os.path.dirname(args.out), "e2e-ui-coverage.xml")
    os.makedirs(os.path.dirname(args.out), exist_ok=True)
    subprocess.run(["java", "-jar", args.cli, "report", *execs, *classes, *sources, "--xml", xml_path, "--html", xml_path[:-4] + "-html"], check=True, stdout=subprocess.DEVNULL)

    source_paths = {}
    for module in MODULES:
        for path in glob.glob(os.path.join(ROOT, module, "src/*Main/kotlin/**/*.kt"), recursive=True):
            rel = path.split("/kotlin/", 1)[1]
            source_paths.setdefault(rel, path)

    rows = []
    for package in ET.parse(xml_path).getroot().iter("package"):
        for sourcefile in package.iter("sourcefile"):
            rel = package.get("name") + "/" + sourcefile.get("name")
            if "/presentation/" not in rel and "/player/" not in rel:
                continue
            missed_lines = [int(line.get("nr")) for line in sourcefile.iter("line") if int(line.get("ci")) == 0 and int(line.get("mi")) > 0]
            covered = sum(1 for line in sourcefile.iter("line") if int(line.get("ci")) > 0)
            total = covered + len(missed_lines)
            if total == 0 or len(missed_lines) < args.min_lines:
                continue
            text = []
            path = source_paths.get(rel)
            if path:
                text = open(path, encoding="utf-8").read().splitlines()
            presses = [(nr, text[nr - 1].strip()) for nr in missed_lines if nr - 1 < len(text) and PRESS.search(text[nr - 1])]
            rows.append((rel, covered, total, missed_lines, presses))

    rows.sort(key=lambda row: (row[1] / row[2], -row[2]))
    all_covered = sum(r[1] for r in rows)
    all_total = sum(r[2] for r in rows)
    out = ["# What the end-to-end UI tests never touch", ""]
    out.append(f"Screen code run by the tests: **{all_covered}/{all_total} lines ({100 * all_covered / max(all_total, 1):.1f} %)**, "
               f"{sum(len(r[4]) for r in rows)} buttons never pressed.")
    out += ["", "| File | Lines run | Buttons never pressed |", "| --- | --- | --- |"]
    for rel, covered, total, _, presses in rows:
        out.append(f"| `{rel.split('/')[-1]}` | {covered}/{total} ({100 * covered / total:.0f} %) | {len(presses)} |")
    out.append("")
    for rel, covered, total, missed, presses in rows:
        if not presses:
            continue
        out.append(f"## {rel}")
        for nr, line in presses:
            out.append(f"- L{nr}: `{line[:110]}`")
        out.append("")
    open(args.out, "w", encoding="utf-8").write("\n".join(out))
    print("\n".join(out[:6]))
    print(f"Report: {args.out}")


if __name__ == "__main__":
    main()
