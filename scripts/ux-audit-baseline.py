#!/usr/bin/env python3
"""Writes <module>/ux-audit-baseline.txt from the findings of the last screenshot run.

Every screenshot test also runs the UX audit (screenshotTesting UxAudit.kt): content cut with no scroll to reach it,
squeezed texts, short words broken in two lines and cut numbers. A finding that is not in the baseline of its module
fails the test. Run the screenshot tests with MTS_UX_AUDIT=report first, so every finding is written:

    MTS_UX_AUDIT=report ./gradlew :designsystem:jvmTest :ui:jvmTest :adminApp:jvmTest :playerApp:jvmTest --tests '*Screenshot*'
    python3 scripts/ux-audit-baseline.py

The baseline only shrinks: fix a finding and run this again to drop its lines. See docs/screenshot-tests.md.
"""
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
MODULES = ["designsystem", "ui", "adminApp", "playerApp"]
HEADER = """# Known findings of the UX audit of the screenshots, still to fix (see screenshotTesting UxAudit.kt).
# One line per finding: <screenshot>/<variant>: "<text>" (<kind>). A finding that is not here fails the test.
# Written by scripts/ux-audit-baseline.py; fix findings and run it again so the list only shrinks.
"""


def main() -> int:
    for module in MODULES:
        out = ROOT / module / "build" / "outputs" / "ux-audit"
        lines = []
        if out.exists():
            for file in sorted(out.rglob("*.txt")):
                name = file.relative_to(out).with_suffix("").as_posix()
                lines += [f"{name}: {line.strip()}" for line in file.read_text().splitlines() if line.strip()]
        target = ROOT / module / "ux-audit-baseline.txt"
        if lines:
            target.write_text(HEADER + "\n".join(sorted(set(lines))) + "\n")
        elif target.exists():
            target.unlink()
        print(f"{module}: {len(set(lines))} findings")
    return 0


if __name__ == "__main__":
    sys.exit(main())
