#!/usr/bin/env bash
# Prints the size in bytes of every published jar, aar, klib and zip of each module, from Maven Local.
# Run it after scripts/pack-test.sh. It reports only: a budget needs a few releases of numbers first.
set -euo pipefail

root=$(cd "$(dirname "$0")/.." && pwd)
version=$(sed -n 's/^VERSION_NAME=//p' "$root/gradle.properties")
repo="${MAVEN_LOCAL:-$HOME/.m2/repository}/io/github/jantursky"

report=$(
  printf '%-62s %10s\n' "artifact" "bytes"
  # Every module and variant is a sibling directory, such as crease-jvm and crease-cover-iosarm64.
  for dir in "$repo"/*/"$version"; do
    [ -d "$dir" ] || continue
    for file in "$dir"/*.jar "$dir"/*.aar "$dir"/*.klib "$dir"/*.zip; do
      [ -f "$file" ] || continue
      printf '%-62s %10s\n' "$(basename "$file")" "$(wc -c < "$file" | tr -d ' ')"
    done
  done
)
echo "$report"
if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  { echo "### Published artifact sizes"; echo '```'; echo "$report"; echo '```'; } >> "$GITHUB_STEP_SUMMARY"
fi
