#!/usr/bin/env bash
set -euo pipefail

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
jq --slurp --slurpfile checked gradle/licenses.json --from-file gradle/licenses.jq build/dist/*.cdx.json > "$work/components.json"
jq -r '.metadata.component, .components[]? | select(.purl | contains("project_path=")) | "\(.name)-\(.version).jar"' build/dist/*.cdx.json |
  tr -d '\r' > "$work/own"
status=0
count=0
: > "$work/rows"

while IFS= read -r jar; do
  if grep -qxF -- "${jar##*/}" "$work/own"; then
    continue
  fi
  sum=$(if command -v shasum > /dev/null; then shasum -a 256 -- "$jar"; else sha256sum -- "$jar"; fi | sed 's/^\\//' | cut -d ' ' -f 1)
  count=$((count + 1))
  mkdir "$work/$count"
  if ! jq -r -e --arg sum "$sum" --arg source "$work/$count" '
    first(.components[] | select(any(.hashes[]?; .content == $sum)))
    | [.name, .version, .licenses[0].expression // "unknown", $source] | @tsv
  ' "$work/components.json" >> "$work/rows"; then
    echo "the bill of materials does not know ${jar##*/}" >&2
    status=1
  fi
  { unzip -Z1 "$jar" | tr -d '\r' | grep -iE '(^|/)((licen[cs]e|copying|copyright|notice|third-?party)[^/]*|licenses?/[^/]+|AL2\.0)$' | grep -vE '\.(class|kotlin_module)$' || true; } |
    while IFS= read -r entry; do
      if grep -qiE '(^|/)(notice|third)[^/]*$' <<< "$entry"; then kind=notice; else kind=license; fi
      unzip -p "$jar" "$entry" > "$work/$count/$kind.${entry//[^A-Za-z0-9.]/-}"
    done
done < <(find . -path '*/build/install/*/lib/*.jar' -not -path './build/locks/*' | LC_ALL=C sort)

if [ "$status" != 0 ]; then
  exit "$status"
fi
.github/notices.sh "$1" < "$work/rows"
