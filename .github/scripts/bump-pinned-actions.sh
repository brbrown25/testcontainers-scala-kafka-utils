#!/usr/bin/env bash
set -euo pipefail

# Checks the actions pinned via UseRef.Public(...) calls in build.sbt against each one's latest
# major-version tag, and patches build.sbt in place for any that are behind.
#
# Why this exists instead of Dependabot's github-actions ecosystem: that ecosystem only reads
# `uses:` lines in committed workflow YAML, but .github/workflows/ci.yml here is *generated* from
# these build.sbt calls (sbt-github-actions) -- build.sbt is the real source of truth. A
# Dependabot PR patching only the generated YAML would immediately fail its own CI: every job
# runs `githubWorkflowCheck`, which rejects a committed ci.yml that disagrees with what
# regenerating from build.sbt would produce. Patching build.sbt directly, then regenerating,
# keeps the two in sync the way a real contributor would.
#
# actions/checkout's own version isn't tracked here: it's baked into sbt-github-actions' own
# internal step template, not a UseRef.Public(...) call in this file -- bumping it means bumping
# the sbt-github-actions plugin itself in project/plugins.sbt, which Scala Steward already does.

declare -A ACTIONS=(
  ["sbt/setup-sbt"]="v1"
  ["codecov/codecov-action"]="v4"
  ["actions/setup-java"]="v4"
  ["nick-fields/retry"]="v3"
)

changed=false

for repo in "${!ACTIONS[@]}"; do
  current="${ACTIONS[$repo]}"
  latest=$(gh api "repos/$repo/tags" --paginate --jq '.[].name' \
    | grep -E '^v[0-9]+$' \
    | sort -V \
    | tail -1)

  if [[ -z "$latest" ]]; then
    echo "::warning::Could not determine a latest major-version tag for $repo; leaving at $current"
    continue
  fi

  if [[ "$latest" != "$current" ]]; then
    echo "Bumping $repo: $current -> $latest"
    owner="${repo%%/*}"
    name="${repo##*/}"
    sed -i.bak "s/UseRef\\.Public(\"$owner\", \"$name\", \"$current\")/UseRef.Public(\"$owner\", \"$name\", \"$latest\")/g" build.sbt && rm -f build.sbt.bak
    changed=true
  else
    echo "$repo is up to date at $current"
  fi
done

if [[ "$changed" == "true" ]]; then
  echo "changed=true" >> "$GITHUB_OUTPUT"
else
  echo "changed=false" >> "$GITHUB_OUTPUT"
fi
