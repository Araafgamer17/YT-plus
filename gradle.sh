#!/bin/sh
set -eu

SCRIPT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
WRAPPER="$SCRIPT_DIR/gradlew"

if [ ! -f "$WRAPPER" ]; then
    echo "Error: gradlew not found at $WRAPPER" >&2
    exit 1
fi

if [ "$#" -eq 0 ]; then
    exec sh "$WRAPPER" assembleDebug
else
    exec sh "$WRAPPER" "$@"
fi
