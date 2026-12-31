#!/usr/bin/env bash
# Trains every recipe with every seed, one after the other, and goes on where it stopped.
# All of them see each seed before the next seed begins, so the comparison is fair at any moment.
# Started more than once with the same name, each one takes the next training that nobody else runs.
# Usage: MARIO_ROM=<file> scripts/compare.sh <name> <million frames> <threads> "<seeds>" "<recipes>"
set -euo pipefail
cd "$(dirname "$0")/.."
batch="$1"
export CLASSES="runs/$batch/classes"
if [[ ! -d "$CLASSES" ]]; then
  mkdir -p "runs/$batch"
  cp -r target/classes "$CLASSES"
  echo "$(git rev-parse HEAD)$(git diff --quiet HEAD -- src || echo ' with changes')" > "runs/$batch/commit.txt"
fi
COMMIT="$(cat "runs/$batch/commit.txt")"
export COMMIT
for seed in $4; do
  for recipe in $5; do
    run="$batch/${recipe//,/-}-seed$seed"
    exec 9> "runs/$batch/${recipe//,/-}-seed$seed.lock"
    if ! flock -n 9 || [[ -f "runs/$run/verdict.csv" ]]; then
      continue
    fi
    rm -rf "runs/${run:?}"
    echo "$(date +%T) $run"
    scripts/train.sh "$run" "$2" "$seed" "$recipe" "$3" > "runs/$batch/${recipe//,/-}-seed$seed.log" 2>&1
    tail -1 "runs/$batch/${recipe//,/-}-seed$seed.log"
  done
done
