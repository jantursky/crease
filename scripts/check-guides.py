#!/usr/bin/env python3
"""Fails when a guide page has no Kotlin sample or no "Try this" line.

Every apps/docs/docs/guides/*.mdx page must contain a Kotlin fence that imports com.jantursky.crease,
and a line starting with "Try this" that names a demo example, a preview or a crease-test helper.
Run `python3 scripts/check-guides.py`.
"""

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
GUIDES = sorted((ROOT / "apps/docs/docs/guides").glob("*.mdx"))
FENCE = re.compile(r"^```kotlin[^\n]*\n(.*?)^```", re.S | re.M)
TRY_THIS = re.compile(r"^Try this", re.M)


def problems(page: Path) -> list[str]:
    text = page.read_text()
    found = []
    samples = [block for block in FENCE.findall(text) if "import com.jantursky.crease" in block]
    if not samples:
        found.append("no Kotlin sample importing com.jantursky.crease")
    if not TRY_THIS.search(text):
        found.append('no line starting "Try this"')
    return found


def main() -> int:
    failing = {}
    for page in GUIDES:
        issues = problems(page)
        if issues:
            failing[page.relative_to(ROOT).as_posix()] = issues
    if failing:
        print("Guides that do not meet the rules:")
        for name, issues in failing.items():
            for issue in issues:
                print(f"  {name}: {issue}")
        return 1
    print(f"All {len(GUIDES)} guides have a Kotlin sample and a \"Try this\" line.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
