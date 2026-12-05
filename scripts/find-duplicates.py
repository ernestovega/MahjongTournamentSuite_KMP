#!/usr/bin/env python3
"""Finds repeated code in the Kotlin of the apps, for the audit (docs/audit.md).

Two reports:
1. Blocks of code repeated in two or more files: windows of MIN_LINES lines that are the same after dropping blank
   lines, comments and imports, and after trimming the indent. Overlapping windows are merged into one block.
2. Composables with the same name defined in more than one file: often two copies of one component.

Usage: python3 scripts/find-duplicates.py [--min-lines N] [--top N]
A hit is a question, not a verdict: either the code moves to designsystem/ui (or a shared function), or it is a real
difference and stays. Tests and generated code are left out.
"""
import argparse
import hashlib
import re
from collections import defaultdict
from pathlib import Path

ROOTS = ["designsystem", "ui", "adminApp", "playerApp", "suite", "androidApp", "shared"]
TRIVIAL = re.compile(r"^[)\]}(,{ ]*$|^(else|return|true|false|null)\b.{0,12}$")


def source_files(repo: Path):
    for root in ROOTS:
        for f in (repo / root / "src").rglob("*.kt") if (repo / root / "src").exists() else []:
            parts = f.relative_to(repo).parts
            if any(p.endswith("Test") or p in ("test", "build", "generated") for p in parts):
                continue
            yield f


def normalized_lines(text: str):
    text = re.sub(r"/\*.*?\*/", lambda m: "\n" * m.group(0).count("\n"), text, flags=re.S)
    out = []
    for number, line in enumerate(text.splitlines(), 1):
        line = re.sub(r"//.*$", "", line).strip()
        if not line or line.startswith(("import ", "package ", "@file:")):
            continue
        out.append((number, line))
    return out


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--min-lines", type=int, default=10)
    parser.add_argument("--top", type=int, default=40)
    args = parser.parse_args()
    repo = Path(__file__).resolve().parent.parent

    windows = defaultdict(list)
    composables = defaultdict(set)
    for f in source_files(repo):
        text = f.read_text(encoding="utf-8")
        for m in re.finditer(r"@Composable\s+(?:(?:private|internal|public)\s+)?fun\s+(?:[\w.<>, ]+\.)?(\w+)\s*\(", text):
            composables[m.group(1)].add(str(f.relative_to(repo)))
        lines = normalized_lines(text)
        for i in range(len(lines) - args.min_lines + 1):
            chunk = [l for _, l in lines[i:i + args.min_lines]]
            if sum(1 for l in chunk if not TRIVIAL.match(l)) < args.min_lines * 0.7:
                continue
            key = hashlib.sha1("\n".join(chunk).encode()).hexdigest()
            windows[key].append((str(f.relative_to(repo)), lines[i][0], lines[i + args.min_lines - 1][0]))

    # Merge overlapping windows of the same pair of places into blocks.
    blocks = defaultdict(lambda: [10**9, 0])
    for places in windows.values():
        if len(places) < 2:
            continue
        files = sorted({p[0] for p in places})
        if len(files) < 2:
            continue  # Repeated lines inside one file (lists, tables) are mostly noise; the audit reads files whole.
        sig = tuple(files) + (len(places),)
        for path, start, end in places:
            b = blocks[(sig, path)]
            b[0], b[1] = min(b[0], start), max(b[1], end)
    groups = defaultdict(list)
    for (sig, path), (start, end) in blocks.items():
        groups[sig].append((path, start, end))
    ranked = sorted(groups.values(), key=lambda g: -max(e - s for _, s, e in g))
    print(f"## Repeated blocks (>= {args.min_lines} lines), biggest first\n")
    for g in ranked[:args.top]:
        size = max(e - s + 1 for _, s, e in g)
        print(f"- ~{size} lines in {len(g)} places: " + "; ".join(f"{p}:{s}-{e}" for p, s, e in sorted(g)))
    print(f"\n{len(ranked)} repeated blocks in total.\n")

    print("## Composables with the same name in more than one file\n")
    # Only components (capitalized): a lowercase composable returns a value (a color, a label) and names repeat.
    same = {n: fs for n, fs in composables.items() if len(fs) > 1 and n[0].isupper()}
    for name, files in sorted(same.items(), key=lambda kv: (-len(kv[1]), kv[0])):
        print(f"- {name}: " + ", ".join(sorted(files)))
    print(f"\n{len(same)} names in total.")


if __name__ == "__main__":
    main()
