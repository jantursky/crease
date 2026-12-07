#!/usr/bin/env python3
"""Fails when the built docs site is missing a page in llms.txt or llms-full.txt, or the FAQ markup drifts.

Run after `bun run build:docs`. Every page in the docs navigation must be listed in
apps/docs/dist/llms.txt (the changelog is listed but not repeated in full) and have its title in
llms-full.txt, and every question and answer in the FAQPage JSON-LD of /prior-art must appear in the
visible page text.
Run `python3 scripts/check-llms.py`.
"""

import html
import json
import re
import sys
from pathlib import Path

DOCS = Path(__file__).resolve().parent.parent / "apps/docs"
DIST = DOCS / "dist"


def pages() -> dict[str, str]:
    """Route to title for every docs page."""
    found = {}
    for path in sorted((DOCS / "docs").rglob("*.mdx")):
        relative = path.relative_to(DOCS / "docs")
        if relative.parts[0].startswith("_"):
            continue
        title = re.search(r"^title: (.+)$", path.read_text(), re.M)
        route = "/" + relative.with_suffix("").as_posix()
        found[route.removesuffix("/index") or "/"] = title.group(1).strip().strip("'\"") if title else route
    return found


def visible_text(page: str) -> str:
    body = re.sub(r"<script.*?</script>|<style.*?</style>", " ", page, flags=re.S)
    return re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", "", body)))


def main() -> int:
    errors = []
    for name in ("llms.txt", "llms-full.txt"):
        if not (DIST / name).exists():
            errors.append(f"{name} is missing from apps/docs/dist. Build the docs first.")
    if errors:
        print("\n".join(errors))
        return 1
    index = (DIST / "llms.txt").read_text()
    full = (DIST / "llms-full.txt").read_text()
    for route, title in pages().items():
        if not re.search(rf"\]\(https://[^)\s]*{re.escape(route) if route != '/' else ''}\)", index):
            errors.append(f"llms.txt has no entry for {route}")
        if route != "/changelog" and f"# {title}" not in full:
            errors.append(f"llms-full.txt has no section titled {title!r} ({route})")
    if "](/" in index:
        errors.append("llms.txt has relative links. Set deployment.site in apps/docs/blume.config.ts.")

    prior = (DIST / "prior-art/index.html").read_text()
    markup = re.search(r'<script type="application/ld\+json">(\{"@context":"https://schema\.org","@type":"FAQPage".*?\})</script>', prior, re.S)
    if not markup:
        errors.append("prior-art has no FAQPage JSON-LD")
    else:
        text = visible_text(prior)
        for entry in json.loads(markup.group(1))["mainEntity"]:
            for value in (entry["name"], entry["acceptedAnswer"]["text"]):
                if value not in text:
                    errors.append(f"FAQ text is not visible on /prior-art: {value[:60]}...")
    if errors:
        print("\n".join(errors))
        return 1
    print(f"llms.txt and llms-full.txt cover {len(pages())} pages; the FAQ markup matches the page text.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
