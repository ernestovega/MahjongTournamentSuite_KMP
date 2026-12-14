#!/usr/bin/env python3
"""Which PNGs under the given folders really changed after recording them again (docs/screenshot-tests.md).

Recording writes every image again, and the bytes of a PNG can change while its pixels do not. For each PNG that git
sees as modified, this compares its pixels with the committed one (taken from Git LFS) and restores the file when
they are the same, so only real changes are left to commit. New images are kept.

    python3 scripts/screenshots-changed.py [--check] [--summary FILE] PATH...

It prints one line per changed or new image. --check exits with 1 when any changed or is new (nothing is restored
for a commit, but the identical ones are restored anyway). --summary appends a Markdown list to FILE (for
$GITHUB_STEP_SUMMARY). Needs Pillow.
"""

import argparse
import io
import subprocess
import sys

from PIL import Image


def git(*args: str, data: bytes | None = None) -> bytes:
    return subprocess.run(["git", *args], input=data, capture_output=True, check=True).stdout


def committed_png(path: str) -> bytes | None:
    try:
        blob = git("cat-file", "-p", f"HEAD:{path}")
    except subprocess.CalledProcessError:
        return None
    if blob.startswith(b"version https://git-lfs"):
        blob = git("lfs", "smudge", "--", path, data=blob)
    return blob


def same_pixels(old: bytes, new_path: str) -> bool:
    with Image.open(io.BytesIO(old)) as a, Image.open(new_path) as b:
        if a.size != b.size:
            return False
        # RGBA bytes: a difference in any channel counts (getbbox of a difference would only look at alpha).
        return a.convert("RGBA").tobytes() == b.convert("RGBA").tobytes()


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true")
    parser.add_argument("--summary")
    parser.add_argument("paths", nargs="+")
    args = parser.parse_args()

    status = git("status", "--porcelain", "--untracked-files=all", "--", *args.paths).decode().splitlines()
    changed, added = [], []
    for line in status:
        code, path = line[:2], line[3:].strip('"')
        if not path.endswith(".png"):
            continue
        if code == "??":
            added.append(path)
        elif "M" in code:
            old = committed_png(path)
            if old is not None and same_pixels(old, path):
                git("checkout", "--", path)
            else:
                changed.append(path)

    for path in changed:
        print(f"changed {path}")
    for path in added:
        print(f"new     {path}")
    if args.summary:
        with open(args.summary, "a", encoding="utf-8") as out:
            if not changed and not added:
                out.write(f"No image changed in {', '.join(args.paths)}.\n\n")
            else:
                out.write(f"{len(changed)} changed and {len(added)} new in {', '.join(args.paths)}:\n\n")
                for path in changed[:300]:
                    out.write(f"- changed `{path}`\n")
                for path in added[:300]:
                    out.write(f"- new `{path}`\n")
                out.write("\n")
    return 1 if args.check and (changed or added) else 0


if __name__ == "__main__":
    sys.exit(main())
