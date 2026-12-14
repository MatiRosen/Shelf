#!/usr/bin/env bash
# Runs a Shelf hook script with the first Python 3.9+ found on PATH.
# `python3` is tried first; on Windows it can be a Microsoft Store alias that does not run, so `python` is the fallback.
for py in python3 python; do
  if "$py" -c "import sys; sys.exit(0 if sys.version_info >= (3, 9) else 1)" >/dev/null 2>&1; then
    exec "$py" "$@"
  fi
done
echo "Shelf hooks need Python 3.9 or newer on PATH; skipping $1" >&2
exit 0
