#!/bin/sh

# Convenience POSIX shell wrapper that invokes ./gradlew
set -eu
SCRIPT_DIR=$(CDPATH='' cd -- "$(dirname -- "$0")" && pwd)
exec sh "$SCRIPT_DIR/gradlew" "$@"
