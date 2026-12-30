#!/usr/bin/env bash
# Trains with low priority and writes down everything that is needed to repeat the run.
# The recipe is "plain" or some of final, goal, places and stomp, separated by commas.
# Usage: MARIO_ROM=<file> scripts/train.sh <name> <million frames> <seed> [recipe] [threads] [population]
set -euo pipefail
cd "$(dirname "$0")/.."
: "${MARIO_ROM:?Set MARIO_ROM to your own cartridge with Super Mario Bros. and Duck Hunt}"
folder="runs/$1"
if [[ -e "$folder" ]]; then
  echo "$folder already exists: runs are never overwritten" >&2
  exit 1
fi
mkdir -p "$folder"
{
  echo "commit=${COMMIT:-$(git rev-parse HEAD)$(git diff --quiet HEAD -- src || echo ' with changes')}"
  echo "romSha1=$(sha1sum "$MARIO_ROM" | cut -d' ' -f1)"
  echo "started=$(date -Iseconds)"
} > "$folder/origin.txt"
exec nice -n 19 "${JAVA_HOME:+$JAVA_HOME/bin/}java" -Xmx1g -XX:+UseSerialGC -cp "${CLASSES:-target/classes}:$(cat target/classpath.txt)" \
  dev.omatheusmesmo.insertbrain.Training "$MARIO_ROM" "$folder" "$2" "$3" "${5:-4}" "${6:-64}" "${4:-plain}"
