#!/usr/bin/env python3
"""Checks that every language folder has the same keys and placeholders as the English base.

Run it from the repository root: python3 scripts/check-localization.py
It exits with 1 when a text is missing, is extra, uses other placeholders than the English text, or is used by no code.
"""
import re
import subprocess
import sys
from pathlib import Path

MODULES = ["ui", "playerApp", "adminApp"]
ERRORS = []


def read(path: Path) -> tuple[set[str], dict[str, list[str]]]:
    text = path.read_text(encoding="utf-8")
    keys = set(re.findall(r'<(?:string|plurals) name="([^"]+)"', text))
    placeholders = {
        name: sorted(re.findall(r"%\d\$[sd]", body))
        for name, body in re.findall(r'<string name="([^"]+)">(.*?)</string>', text, re.S)
    }
    return keys, placeholders


for module in MODULES:
    base = Path(module) / "src/commonMain/composeResources"
    # strings.xml is in every language. Another file may be missing in a language without a translation yet.
    for english_file in sorted((base / "values").glob("*.xml")):
        english_keys, english_placeholders = read(english_file)
        for folder in sorted(base.glob("values-*")):
            file = folder / english_file.name
            if not file.exists():
                continue
            keys, placeholders = read(file)
            for key in sorted(english_keys - keys):
                ERRORS.append(f"{file}: missing {key}")
            for key in sorted(keys - english_keys):
                ERRORS.append(f"{file}: extra {key}")
            for key, found in placeholders.items():
                if key in english_placeholders and english_placeholders[key] != found:
                    ERRORS.append(f"{file}: placeholders of {key} differ from English")


def used_names() -> set[str]:
    """Every name that the code reads as `Res.string.x` / `Res.plurals.x`, or writes as a quoted word (keys built by name)."""
    sources = subprocess.run(
        ["git", "ls-files", "*.kt", "*.kts", "*.mjs", "*.swift"], capture_output=True, text=True, check=True
    ).stdout.split()
    names: set[str] = set()
    for source in sources:
        if not Path(source).is_file():  # deleted in the working tree but not yet in git
            continue
        text = Path(source).read_text(encoding="utf-8", errors="ignore")
        names.update(re.findall(r"\b(?:string|plurals)\.([A-Za-z0-9_]+)", text))
        names.update(re.findall(r'"([a-z0-9_]+)"', text))
    return names


# A text that no screen reads only costs translations: it goes away in every language. Only strings.xml: the reference
# screens (combinations, rules) read their files by the name of each entry.
USED = used_names()
for module in MODULES:
    english_file = Path(module) / "src/commonMain/composeResources/values/strings.xml"
    if english_file.exists():
        english_keys, _ = read(english_file)
        for key in sorted(english_keys - USED):
            ERRORS.append(f"{english_file}: {key} is used by no code")

print("\n".join(ERRORS) if ERRORS else "All language folders match the English texts.")
sys.exit(1 if ERRORS else 0)
